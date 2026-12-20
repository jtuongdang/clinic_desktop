package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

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
    void cashierBatchHydratesMultipleInvoicesWithSixReadQueriesAndScopeParameters() {
        var jdbc = new SyntheticJdbc();
        var secondInvoice = invoiceRow(); secondInvoice.put("id", 72); secondInvoice.put("maLuotKham", 19);
        var secondLine = lineRow(); secondLine.put("id", 82); secondLine.put("maHoaDon", 72);
        var firstInvoice = invoiceRow(); firstInvoice.put("soTienHoanTra", new BigDecimal("12.00"));
        var receipt = receiptRow(); receipt.put("soTien", new BigDecimal("137.00"));
        var refund = auditRow(); refund.put("id", 94); refund.put("maHoaDon", MA_HOA_DON);
        refund.put("soTien", new BigDecimal("12.00"));
        refund.put("ngayHoan", Timestamp.valueOf(LocalDateTime.of(2026, 11, 7, 11, 0)));
        refund.put("phuongThuc", "TIEN_MAT"); refund.put("nguoiHoan", 9); refund.put("lyDo", "synthetic refund");
        jdbc.bangCacDongTheo.put("HoaDon", List.of(firstInvoice, secondInvoice));
        jdbc.bangCacDongTheo.put("ChiTietHoaDon", List.of(lineRow(), secondLine));
        jdbc.bangCacDongTheo.put("PhieuThu", List.of(receipt));
        jdbc.bangCacDongTheo.put("PhieuHoanTra", List.of(refund));
        var transactions = transactionManager(jdbc.ketNoiThanhVien);
        var reader = new vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository(
                new JdbcConnectionProvider(transactions));
        var rows = transactions.inTransaction(() -> KetQua.success(
                reader.taiNhieuHoaDon(List.of(19, MA_LUOT_KHAM), MA_CO_SO, 5, 9).orElseThrow()))
                .valueOrThrow();
        assertEquals(List.of(72, MA_HOA_DON), rows.stream().map(row -> row.hoaDon().id()).toList());
        assertEquals(1, rows.get(0).hoaDon().cacDong().size());
        assertEquals(0, rows.get(0).hoaDon().cacPhieuThu().size());
        assertEquals(1, rows.get(1).hoaDon().cacPhieuThu().size());
        assertEquals(0, rows.get(0).hoaDon().cacKhoanHoanTien().size());
        assertEquals(new BigDecimal("12.00"), rows.get(1).hoaDon().cacKhoanHoanTien().get(0).soTien());
        assertEquals(new BigDecimal("12.00"), rows.get(1).hoaDon().soTienHoanTien());
        assertEquals(new BigDecimal("500.00"), rows.get(1).hoaDon().soTienConLai());
        assertEquals(6, jdbc.cacCauLenh.size());
        var query = jdbc.cacCauLenh.get(0);
        assertTrue(query.sql.contains("l.maKhoa=?"));
        assertTrue(query.sql.contains("l.maBacSi=?"));
        assertTrue(query.sql.contains("h.maCoSo=?"));
        assertEquals(MA_CO_SO, query.cacLienKetThanhVien.get(1));
        assertEquals(5, query.cacLienKetThanhVien.get(4));
        assertEquals(9, query.cacLienKetThanhVien.get(5));
        assertTrue(jdbc.cacCauLenh.stream().allMatch(q -> q.sql.startsWith("SELECT") || q.sql.startsWith("WITH")));
    }

    @Test
    void saveInsertsAndUpdatesInvoiceWithItsLines() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Persistence luuTru = persistence(jdbc);
        HoaDon hoaDon = invoice();
        hoaDon.addChiTiet(line());

        assertSame(hoaDon, inTransaction(luuTru, () -> luuTru.repository.luu(hoaDon)));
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
        inTransaction(luuTru, () -> luuTru.repository.luu(hoaDon));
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
                () -> luuTru.repository.findTheoSoHoaDon("HD-SYNTH-71")).orElseThrow();
        HoaDon theoLuotKham = inTransaction(luuTru,
                () -> luuTru.repository.getHoaDonTheoLuotKham(MA_LUOT_KHAM)).orElseThrow();
        List<HoaDon> theoBenhNhan = inTransaction(luuTru,
                () -> luuTru.repository.getHoaDonTheoBenhNhan(MA_BENH_NHAN));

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
                () -> luuTru.repository.getPhieuThuTheoHoaDon(MA_HOA_DON));
        var congNoTheoHoaDon = inTransaction(luuTru,
                () -> luuTru.repository.findCongNoTheoHoaDon(MA_HOA_DON)).orElseThrow();
        List<CongNoBenhNhan> cacKhoanNoTheoBenhNhan = inTransaction(luuTru,
                () -> luuTru.repository.getCongNoTheoBenhNhan(MA_BENH_NHAN));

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

        assertThrows(IllegalArgumentException.class, () -> persistence(jdbc).repository.luu(hoaDon));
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
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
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
            if (sql.contains("SELECT DISTINCT h.maLuotKham") || sql.contains("FROM LuotKham")) return List.of();
            if (sql.contains("FROM PhieuHoanTra")) return bangCacDongTheo.getOrDefault("PhieuHoanTra", List.of());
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
                        case "executeQuery" -> sql.startsWith("SELECT") || sql.startsWith("WITH")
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
