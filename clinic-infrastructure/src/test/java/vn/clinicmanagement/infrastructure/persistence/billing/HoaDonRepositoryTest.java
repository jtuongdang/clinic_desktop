package vn.clinicmanagement.infrastructure.persistence.billing;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class HoaDonRepositoryTest {
    private static final int MA_HOA_DON = 71;
    private static final int MA_LUOT_KHAM = 18;
    private static final int MA_BENH_NHAN = 24;
    private static final int MA_CO_SO = 3;

    @Test
    void saveInsertsAndUpdatesInvoiceWithItsLines() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Persistence luuTru = persistence(jdbc);
        HoaDon hoaDon = invoice();
        hoaDon.addChiTiet(line());

        assertSame(hoaDon, inTransaction(luuTru, () -> luuTru.repository.save(hoaDon)));
        assertEquals(400, hoaDon.getId());
        assertEquals(401, hoaDon.getChiTietHoaDons().get(0).getId());
        assertEquals(400, hoaDon.getChiTietHoaDons().get(0).getMaHoaDon());
        assertEquals(2, jdbc.cacCauLenh.size());
        assertTrue(jdbc.cacCauLenh.get(0).sql.startsWith("INSERT INTO HoaDon"));
        assertEquals("HD-SYNTH-71", jdbc.cacCauLenh.get(0).cacLienKetThanhVien.get(1));
        assertEquals(new BigDecimal("725.00"), jdbc.cacCauLenh.get(0).cacLienKetThanhVien.get(6));
        assertTrue(jdbc.cacCauLenh.get(1).sql.startsWith("INSERT INTO ChiTietHoaDon"));
        assertEquals(400, jdbc.cacCauLenh.get(1).cacLienKetThanhVien.get(1));

        hoaDon.setTongTien(new BigDecimal("800.00"));
        hoaDon.getChiTietHoaDons().get(0).setDonGia(new BigDecimal("800.00"));
        inTransaction(luuTru, () -> luuTru.repository.save(hoaDon));
        assertEquals(1L, hoaDon.getVersion());
        assertTrue(jdbc.cacCauLenh.get(2).sql.startsWith("UPDATE HoaDon"));
        assertTrue(jdbc.cacCauLenh.get(3).sql.startsWith("UPDATE ChiTietHoaDon"));
        assertEquals(401, jdbc.cacCauLenh.get(3).cacLienKetThanhVien.get(16));
        assertEquals(400, jdbc.cacCauLenh.get(3).cacLienKetThanhVien.get(17));
        assertEquals(new BigDecimal("800.00"), jdbc.cacCauLenh.get(3).cacLienKetThanhVien.get(5));
        assertEquals(401, hoaDon.getChiTietHoaDons().get(0).getId());
        assertTrue(jdbc.cacCauLenh.stream().noneMatch(item -> item.sql.startsWith("DELETE")));
    }

    @Test
    void invoiceLookupsHydrateLinesFromSyntheticRows() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.bangCacDongTheo.put("HoaDon", List.of(invoiceRow()));
        jdbc.bangCacDongTheo.put("ChiTietHoaDon", List.of(lineRow()));
        Persistence luuTru = persistence(jdbc);

        HoaDon soTheo = inTransaction(luuTru,
                () -> luuTru.repository.getBySoHoaDon("HD-SYNTH-71")).orElseThrow();
        HoaDon theoLuotKham = inTransaction(luuTru,
                () -> luuTru.repository.getByLuotKham(MA_LUOT_KHAM)).orElseThrow();
        List<HoaDon> theoBenhNhan = inTransaction(luuTru,
                () -> luuTru.repository.getByBenhNhan(MA_BENH_NHAN));

        assertEquals(MA_HOA_DON, soTheo.getId());
        assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN, soTheo.getTrangThai());
        assertEquals(1, soTheo.getChiTietHoaDons().size());
        assertEquals("synthetic service", soTheo.getChiTietHoaDons().get(0).getMoTa());
        assertSame(soTheo, soTheo.getChiTietHoaDons().get(0).getHoaDon());
        assertEquals(MA_HOA_DON, theoLuotKham.getId());
        assertEquals(1, theoBenhNhan.size());
        assertEquals("HD-SYNTH-71", jdbc.cacCauLenh.get(0).cacLienKetThanhVien.get(1));
        assertTrue(jdbc.cacCauLenh.get(0).sql.contains("soHoaDon=?"));
        assertEquals(MA_BENH_NHAN, jdbc.cacCauLenh.get(4).cacLienKetThanhVien.get(1));
        assertTrue(jdbc.cacCauLenh.get(4).sql.contains("maBenhNhan=?"));
    }

    @Test
    void receiptAndDebtWritesAndReadsUseSyntheticJdbcRows() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.bangCacDongTheo.put("PhieuThu", List.of(receiptRow()));
        jdbc.bangCacDongTheo.put("CongNoBenhNhan", List.of(debtRow()));
        Persistence luuTru = persistence(jdbc);
        PhieuThu phieuThu = new PhieuThu();
        phieuThu.setMaHoaDon(MA_HOA_DON);
        phieuThu.setSoTien(new BigDecimal("125.00"));
        phieuThu.setPhuongThuc(PhuongThucThanhToan.CHUYEN_KHOAN);
        phieuThu.setNguoiThu(9);
        phieuThu.setGhiChu("synthetic receipt");
        CongNoBenhNhan congNo = new CongNoBenhNhan();
        congNo.setMaHoaDon(MA_HOA_DON);
        congNo.setMaBenhNhan(MA_BENH_NHAN);
        congNo.setSoTienNo(new BigDecimal("600.00"));
        congNo.setSoTienDaTra(new BigDecimal("125.00"));
        congNo.setHanThanhToan(LocalDate.of(2026, 12, 1));
        congNo.setTrangThai(TrangThaiCongNo.DANG_NO);

        inTransaction(luuTru, () -> {
            luuTru.repository.savePhieuThu(phieuThu);
            luuTru.repository.saveCongNo(congNo);
            return null;
        });
        List<PhieuThu> cacPhieuThu = inTransaction(luuTru,
                () -> luuTru.repository.getPhieuThuByHoaDon(MA_HOA_DON));
        var congNoTheoHoaDon = inTransaction(luuTru,
                () -> luuTru.repository.getCongNoByHoaDon(MA_HOA_DON)).orElseThrow();
        List<CongNoBenhNhan> cacKhoanNoTheoBenhNhan = inTransaction(luuTru,
                () -> luuTru.repository.getCongNoByBenhNhan(MA_BENH_NHAN));

        assertEquals(400, phieuThu.getId());
        assertEquals(401, congNo.getId());
        assertTrue(jdbc.cacCauLenh.get(0).sql.startsWith("INSERT INTO PhieuThu"));
        assertEquals("CHUYEN_KHOAN", jdbc.cacCauLenh.get(0).cacLienKetThanhVien.get(4));
        assertTrue(jdbc.cacCauLenh.get(1).sql.startsWith("INSERT INTO CongNoBenhNhan"));
        assertEquals(LocalDate.of(2026, 12, 1), jdbc.cacCauLenh.get(1).cacLienKetThanhVien.get(5));
        assertEquals(1, cacPhieuThu.size());
        assertEquals(PhuongThucThanhToan.CHUYEN_KHOAN, cacPhieuThu.get(0).getPhuongThuc());
        assertEquals(new BigDecimal("475.00"), congNoTheoHoaDon.getSoTienConLai());
        assertEquals(1, cacKhoanNoTheoBenhNhan.size());
    }

    @Test
    void invalidInvoiceDoesNotAcquireJdbcConnection() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        HoaDon hoaDon = invoice();
        hoaDon.setMaLuotKham(0);

        assertThrows(IllegalArgumentException.class, () -> persistence(jdbc).repository.save(hoaDon));
        assertTrue(jdbc.cacCauLenh.isEmpty());
    }

    private static HoaDon invoice() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setSoHoaDon("HD-SYNTH-71");
        hoaDon.setMaLuotKham(MA_LUOT_KHAM);
        hoaDon.setMaBenhNhan(MA_BENH_NHAN);
        hoaDon.setMaCoSo(MA_CO_SO);
        hoaDon.setNgayLap(LocalDateTime.of(2026, 11, 7, 9, 0));
        hoaDon.setTongTien(new BigDecimal("725.00"));
        hoaDon.setSoTienBaoHiemChiTra(new BigDecimal("100.00"));
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("625.00"));
        hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
        return hoaDon;
    }

    private static ChiTietHoaDon line() {
        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setLoaiDoiTuong("DICH_VU");
        dongChiTiet.setMaDoiTuong(6);
        dongChiTiet.setMoTa("synthetic service");
        dongChiTiet.setSoLuong(BigDecimal.ONE);
        dongChiTiet.setDonGia(new BigDecimal("725.00"));
        return dongChiTiet;
    }

    private static Map<String, Object> invoiceRow() {
        Map<String, Object> dong = auditRow();
        dong.put("id", MA_HOA_DON);
        dong.put("soHoaDon", "HD-SYNTH-71");
        dong.put("maLuotKham", MA_LUOT_KHAM);
        dong.put("maBenhNhan", MA_BENH_NHAN);
        dong.put("maCoSo", MA_CO_SO);
        dong.put("ngayLap", Timestamp.valueOf(LocalDateTime.of(2026, 11, 7, 9, 0)));
        dong.put("tongTien", new BigDecimal("725.00"));
        dong.put("soTienBaoHiemChiTra", new BigDecimal("100.00"));
        dong.put("soTienBenhNhanChiTra", new BigDecimal("625.00"));
        dong.put("daThanhToan", new BigDecimal("125.00"));
        dong.put("soTienTamUng", BigDecimal.ZERO);
        dong.put("soTienGiamGia", BigDecimal.ZERO);
        dong.put("chietKhauPhanTram", BigDecimal.ZERO);
        dong.put("lyDoGiamGia", null);
        dong.put("soTienHoanTra", BigDecimal.ZERO);
        dong.put("soHoaDonDienTu", null);
        dong.put("maTraCuuHddt", null);
        dong.put("trangThai", "THANH_TOAN_MOT_PHAN");
        dong.put("ghiChu", "synthetic");
        return dong;
    }

    private static Map<String, Object> lineRow() {
        Map<String, Object> dong = auditRow();
        dong.put("id", 91);
        dong.put("maHoaDon", MA_HOA_DON);
        dong.put("loaiDoiTuong", "DICH_VU");
        dong.put("maDoiTuong", 6);
        dong.put("moTa", "synthetic service");
        dong.put("soLuong", BigDecimal.ONE);
        dong.put("donGia", new BigDecimal("725.00"));
        dong.put("doiTuongThanhToan", "THU_PHI");
        dong.put("giaBHYT", BigDecimal.ZERO);
        dong.put("tyLeHuong", 0);
        dong.put("soTienBHYT", BigDecimal.ZERO);
        dong.put("soTienMienGiam", BigDecimal.ZERO);
        dong.put("soTienBenhNhan", new BigDecimal("725.00"));
        return dong;
    }

    private static Map<String, Object> receiptRow() {
        Map<String, Object> dong = auditRow();
        dong.put("id", 93);
        dong.put("maHoaDon", MA_HOA_DON);
        dong.put("soTien", new BigDecimal("125.00"));
        dong.put("ngayThu", Timestamp.valueOf(LocalDateTime.of(2026, 11, 7, 10, 0)));
        dong.put("phuongThuc", "CHUYEN_KHOAN");
        dong.put("nguoiThu", 9);
        dong.put("ghiChu", "synthetic receipt");
        return dong;
    }

    private static Map<String, Object> debtRow() {
        Map<String, Object> dong = auditRow();
        dong.put("id", 94);
        dong.put("maHoaDon", MA_HOA_DON);
        dong.put("maBenhNhan", MA_BENH_NHAN);
        dong.put("soTienNo", new BigDecimal("600.00"));
        dong.put("soTienDaTra", new BigDecimal("125.00"));
        dong.put("hanThanhToan", java.sql.Date.valueOf(LocalDate.of(2026, 12, 1)));
        dong.put("trangThai", "DANG_NO");
        return dong;
    }

    private static Map<String, Object> auditRow() {
        Map<String, Object> dong = new LinkedHashMap<>();
        dong.put("version", 0L);
        dong.put("createdAt", Timestamp.valueOf(LocalDateTime.of(2026, 11, 7, 9, 0)));
        dong.put("createdBy", null);
        dong.put("updatedAt", null);
        dong.put("updatedBy", null);
        dong.put("isDeleted", false);
        dong.put("deletedAt", null);
        dong.put("deletedBy", null);
        return dong;
    }

    private static Persistence persistence(SyntheticJdbc jdbc) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        return new Persistence(quanLyGiaoDich, new HoaDonRepository(nguonKetNoi));
    }

    private static JdbcGiaoDichQuanLy transactionManager(Connection connection) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy$ConnectionSupplier");
            Object nhaCungCap = Proxy.newProxyInstance(loaiNhaCungCap.getClassLoader(), new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> connection);
            Constructor<JdbcGiaoDichQuanLy> hamKhoiTao = JdbcGiaoDichQuanLy.class
                    .getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", exception);
        }
    }

    private static <T> T inTransaction(Persistence persistence, Supplier<T> operation) {
        KetQua<T> ketQua = persistence.transactions.inTransaction(() -> KetQua.success(operation.get()));
        return ketQua.valueOrThrow();
    }

    private record Persistence(JdbcGiaoDichQuanLy transactions, HoaDonRepository repository) {}

    private static final class SyntheticJdbc {
        final List<RecordedStatement> cacCauLenh = new ArrayList<>();
        final Map<String, List<Map<String, Object>>> bangCacDongTheo = new LinkedHashMap<>();
        private int maKeTiepThanhVien = 400;
        final Connection ketNoiThanhVien;

        SyntheticJdbc() {
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit", "commit", "rollback", "close" -> null;
                        case "prepareStatement" -> prepareStatement((String) args[0]);
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticBillingConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement prepareStatement(String sql) {
            RecordedStatement cauLenh = new RecordedStatement(this, sql);
            cacCauLenh.add(cauLenh);
            return cauLenh.lenhTruyVanThanhVien;
        }

        private List<Map<String, Object>> rowsFor(String sql) {
            if (sql.contains("FROM ChiTietHoaDon")) return bangCacDongTheo.getOrDefault("ChiTietHoaDon", List.of());
            if (sql.contains("FROM PhieuThu")) return bangCacDongTheo.getOrDefault("PhieuThu", List.of());
            if (sql.contains("FROM CongNoBenhNhan")) return bangCacDongTheo.getOrDefault("CongNoBenhNhan", List.of());
            if (sql.contains("FROM HoaDon")) return bangCacDongTheo.getOrDefault("HoaDon", List.of());
            throw new UnsupportedOperationException("Unexpected synthetic query: " + sql);
        }

        private ResultSet generatedKeyResultSet() {
            int generated = maKeTiepThanhVien++;
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] == 0;
                        case "getInt" -> generated;
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    private static final class RecordedStatement {
        final String sql;
        final Map<Integer, Object> cacLienKetThanhVien = new LinkedHashMap<>();
        final PreparedStatement lenhTruyVanThanhVien;
        private final SyntheticJdbc jdbc;

        RecordedStatement(SyntheticJdbc jdbc, String sql) {
            this.jdbc = jdbc;
            this.sql = sql;
            lenhTruyVanThanhVien = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setBoolean", "setInt", "setLong", "setString", "setObject", "setBigDecimal", "setTimestamp" -> {
                            cacLienKetThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "executeQuery" -> sql.startsWith("SELECT")
                                ? resultSet(jdbc.rowsFor(sql)) : jdbc.generatedKeyResultSet();
                        case "executeUpdate" -> 1;
                        case "close" -> null;
                        case "toString" -> "SyntheticBillingStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet resultSet(List<Map<String, Object>> rows) {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] < rows.size();
                        case "getInt" -> ((Number) currentRow(rows, conTro).get(args[0])).intValue();
                        case "getLong" -> ((Number) currentRow(rows, conTro).get(args[0])).longValue();
                        case "getBoolean" -> (Boolean) currentRow(rows, conTro).get(args[0]);
                        case "getString" -> (String) currentRow(rows, conTro).get(args[0]);
                        case "getObject", "getBigDecimal" -> currentRow(rows, conTro).get(args[0]);
                        case "getTimestamp" -> (Timestamp) currentRow(rows, conTro).get(args[0]);
                        case "getDate" -> (java.sql.Date) currentRow(rows, conTro).get(args[0]);
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private static Map<String, Object> currentRow(List<Map<String, Object>> rows, int[] cursor) {
            if (cursor[0] < 0 || cursor[0] >= rows.size()) {
                throw new IllegalStateException("ResultSet cursor is not on a row.");
            }
            return rows.get(cursor[0]);
        }
    }
}
