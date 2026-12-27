package vn.clinicmanagement.infrastructure.persistence.benhnhan;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaoHiemRepositoryTest {
    private static final List<String> CAC_COT_BAO_HIEM = List.of(
            "id", "maBenhNhan", "loaiBaoHiem", "soBaoHiem", "ngayBatDau", "ngayHetHan",
            "mucHuong", "maNoiSong", "maNoiDangKyKCB", "noiDangKyKCB", "diaChiThe",
            "dungTuyen", "coGiayKhaiSinh", "khongGiuThe", "mienCungChiTra", "ngayMienCungChiTra",
            "ngayDu5NamLienTuc", "version", "createdAt", "createdBy", "updatedAt", "updatedBy",
            "isDeleted", "deletedAt", "deletedBy");

    @Test
    void getLatestByPatientIdMapsAllColumnsIncludingNonBhytInsuranceType() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.cacDongThanhVien = List.of(syntheticInsuranceRow(101, 202, "BAO_HIEM_TAI_NAN"));
        Persistence luuTru = persistence(jdbc);

        KetQua<Optional<BaoHiem>> ketQua = luuTru.transactions.inTransaction(
                () -> KetQua.success(luuTru.repository.findBaoHiemMoiNhatTheoBenhNhan(202)));

        assertTrue(ketQua.isSuccess());
        assertSelectedInsuranceColumns(jdbc.sql);
        assertTrue(jdbc.sql.contains("WHERE maBenhNhan=? AND isDeleted=0 ORDER BY ngayHetHan DESC, id DESC"));
        assertEquals(202, jdbc.cacThamSoThanhVien.get(1));

        BaoHiem the = ketQua.getValue().orElseThrow().orElseThrow();
        assertEquals(101, the.getId());
        assertEquals(202, the.getMaBenhNhan());
        assertEquals(LoaiBaoHiem.BAO_HIEM_TAI_NAN, the.getLoaiBaoHiem());
        assertEquals("TN-999-888", the.getSoBaoHiem());
        assertEquals(LocalDate.of(2025, 1, 1), the.getNgayBatDau());
        assertEquals(LocalDate.of(2025, 12, 31), the.getNgayHetHan());
        assertEquals(80, the.getMucHuong());
        assertEquals("K1", the.getMaNoiSong());
        assertEquals("79014", the.getMaNoiDangKyKCB());
        assertEquals("BV Quan 1", the.getNoiDangKyKCB());
        assertEquals("123 Nguyen Trai, Q1", the.getDiaChiThe());
        assertTrue(the.isDungTuyen());
        assertTrue(the.isCoGiayKhaiSinh());
        assertFalse(the.isKhongGiuThe());
        assertTrue(the.isMienCungChiTra());
        assertEquals(LocalDate.of(2025, 6, 1), the.getNgayMienCungChiTra());
        assertEquals(LocalDate.of(2024, 1, 1), the.getNgayDu5NamLienTuc());
        assertEquals(5L, the.getVersion());
        assertEquals(LocalDateTime.of(2025, 1, 1, 8, 0, 0), the.getCreatedAt());
        assertEquals(10, the.getCreatedBy());
        assertEquals(LocalDateTime.of(2025, 2, 1, 9, 30, 0), the.getUpdatedAt());
        assertEquals(20, the.getUpdatedBy());
        assertFalse(the.isDeleted());
        assertNull(the.getDeletedAt());
        assertNull(the.getDeletedBy());
    }

    @Test
    void getLatestByPatientIdMapsUnknownLoaiBaoHiemToKhac() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.cacDongThanhVien = List.of(syntheticInsuranceRow(102, 202, "CUSTOM_UNKNOWN_TYPE"));
        Persistence luuTru = persistence(jdbc);

        KetQua<Optional<BaoHiem>> ketQua = luuTru.transactions.inTransaction(
                () -> KetQua.success(luuTru.repository.findBaoHiemMoiNhatTheoBenhNhan(202)));

        assertTrue(ketQua.isSuccess());
        BaoHiem the = ketQua.getValue().orElseThrow().orElseThrow();
        assertEquals(LoaiBaoHiem.KHAC, the.getLoaiBaoHiem());
    }

    @Test
    void getLatestByPatientIdReturnsEmptyWhenNoRecordFound() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.cacDongThanhVien = List.of();
        Persistence luuTru = persistence(jdbc);

        KetQua<Optional<BaoHiem>> ketQua = luuTru.transactions.inTransaction(
                () -> KetQua.success(luuTru.repository.findBaoHiemMoiNhatTheoBenhNhan(999)));

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.getValue().orElseThrow().isEmpty());
        assertEquals(999, jdbc.cacThamSoThanhVien.get(1));
    }

    @Test
    void getByIdMapsCardCorrectly() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.cacDongThanhVien = List.of(syntheticInsuranceRow(101, 202, "BHYT"));
        Persistence luuTru = persistence(jdbc);

        KetQua<Optional<BaoHiem>> ketQua = luuTru.transactions.inTransaction(
                () -> KetQua.success(luuTru.repository.findTheoId(101)));

        assertTrue(ketQua.isSuccess());
        assertSelectedInsuranceColumns(jdbc.sql);
        assertTrue(jdbc.sql.contains("WHERE id=? AND isDeleted=0"));
        assertEquals(101, jdbc.cacThamSoThanhVien.get(1));
        assertEquals(LoaiBaoHiem.BHYT, ketQua.getValue().orElseThrow().orElseThrow().getLoaiBaoHiem());
    }

    @Test
    void getByPatientIdReturnsAllMatchingCards() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.cacDongThanhVien = List.of(
                syntheticInsuranceRow(101, 202, "BHYT"),
                syntheticInsuranceRow(100, 202, "BAO_HIEM_TAI_NAN"));
        Persistence luuTru = persistence(jdbc);

        KetQua<List<BaoHiem>> ketQua = luuTru.transactions.inTransaction(
                () -> KetQua.success(luuTru.repository.getBaoHiemTheoBenhNhan(202)));

        assertTrue(ketQua.isSuccess());
        List<BaoHiem> cacThe = ketQua.getValue().orElseThrow();
        assertEquals(2, cacThe.size());
        assertEquals(101, cacThe.get(0).getId());
        assertEquals(100, cacThe.get(1).getId());
    }

    @Test
    void addBindsAll17ParametersWithDefaultNullLoaiBaoHiemSetsGeneratedIdAndRecordsUnitOfWork() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.maDaTao = 88;
        Persistence luuTru = persistence(jdbc);

        BaoHiem the = new BaoHiem();
        the.setLoaiBaoHiem(null); // Chủ động truyền `null` để kiểm tra giá trị mặc định là BHYT.
        the.setMaBenhNhan(202);
        the.setSoBaoHiem("DN4010123456789");
        the.setNgayBatDau(LocalDate.of(2025, 1, 1));
        the.setNgayHetHan(LocalDate.of(2025, 12, 31));
        the.setMucHuong(80);
        the.setMaNoiSong("K1");
        the.setMaNoiDangKyKCB("79014");
        the.setNoiDangKyKCB("BV Quan 1");
        the.setDiaChiThe("123 Nguyen Trai, Q1");
        the.setDungTuyen(true);
        the.setCoGiayKhaiSinh(false);
        the.setKhongGiuThe(true);
        the.setMienCungChiTra(true);
        the.setNgayMienCungChiTra(LocalDate.of(2025, 6, 1));
        the.setNgayDu5NamLienTuc(LocalDate.of(2024, 1, 1));
        the.setCreatedBy(10);

        KetQua<Integer> ketQuaChen = luuTru.transactions.inTransaction(() -> {
            luuTru.repository.them(the);
            return KetQua.success(1);
        });

        assertTrue(ketQuaChen.isSuccess());
        assertEquals(1, ketQuaChen.getValue().orElseThrow(), "Active transaction must record unit of work change");
        assertEquals(88, the.getId(), "add() must set generated ID on card");

        assertTrue(jdbc.sql.startsWith("INSERT INTO BaoHiem"));
        assertTrue(jdbc.sql.contains("OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"));
        assertEquals(17, jdbc.cacThamSoThanhVien.size());

        assertEquals(202, jdbc.cacThamSoThanhVien.get(1));
        assertEquals("BHYT", jdbc.cacThamSoThanhVien.get(2), "Null loaiBaoHiem must default to BHYT");
        assertEquals("DN4010123456789", jdbc.cacThamSoThanhVien.get(3));
        assertEquals(LocalDate.of(2025, 1, 1), jdbc.cacThamSoThanhVien.get(4));
        assertEquals(LocalDate.of(2025, 12, 31), jdbc.cacThamSoThanhVien.get(5));
        assertEquals(80, jdbc.cacThamSoThanhVien.get(6));
        assertEquals("K1", jdbc.cacThamSoThanhVien.get(7));
        assertEquals("79014", jdbc.cacThamSoThanhVien.get(8));
        assertEquals("BV Quan 1", jdbc.cacThamSoThanhVien.get(9));
        assertEquals("123 Nguyen Trai, Q1", jdbc.cacThamSoThanhVien.get(10));
        assertEquals(true, jdbc.cacThamSoThanhVien.get(11));
        assertEquals(false, jdbc.cacThamSoThanhVien.get(12));
        assertEquals(true, jdbc.cacThamSoThanhVien.get(13));
        assertEquals(true, jdbc.cacThamSoThanhVien.get(14));
        assertEquals(LocalDate.of(2025, 6, 1), jdbc.cacThamSoThanhVien.get(15));
        assertEquals(LocalDate.of(2024, 1, 1), jdbc.cacThamSoThanhVien.get(16));
        assertEquals(10, jdbc.cacThamSoThanhVien.get(17));
    }

    @Test
    void addPreservesNonBhytLoaiBaoHiem() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Persistence luuTru = persistence(jdbc);

        BaoHiem the = new BaoHiem();
        the.setLoaiBaoHiem(LoaiBaoHiem.BAO_HIEM_TAI_NAN);
        the.setMaBenhNhan(202);
        the.setSoBaoHiem("TN-999-888");

        KetQua<Integer> ketQuaChen = luuTru.transactions.inTransaction(() -> {
            luuTru.repository.them(the);
            return KetQua.success(the.getId());
        });

        assertTrue(ketQuaChen.isSuccess());
        assertEquals("BAO_HIEM_TAI_NAN", jdbc.cacThamSoThanhVien.get(2), "Non-BHYT loaiBaoHiem must be preserved");
    }

    @Test
    void updateBindsAll19ParametersPreservesNonBhytAndIncrementsVersionOnSuccessfulUpdate() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.ketQuaThucThiCapNhat = 1;
        Persistence luuTru = persistence(jdbc);

        BaoHiem the = new BaoHiem();
        the.setId(101);
        the.setVersion(3L);
        the.setLoaiBaoHiem(LoaiBaoHiem.BAO_HIEM_TAI_NAN);
        the.setMaBenhNhan(202);
        the.setSoBaoHiem("TN-999-888");
        the.setNgayBatDau(LocalDate.of(2025, 1, 1));
        the.setNgayHetHan(LocalDate.of(2025, 12, 31));
        the.setMucHuong(100);
        the.setMaNoiSong("K2");
        the.setMaNoiDangKyKCB("79015");
        the.setNoiDangKyKCB("BV Cho Ray");
        the.setDiaChiThe("456 Tran Hung Dao");
        the.setDungTuyen(false);
        the.setCoGiayKhaiSinh(true);
        the.setKhongGiuThe(false);
        the.setMienCungChiTra(false);
        the.setNgayMienCungChiTra(null);
        the.setNgayDu5NamLienTuc(null);
        the.setUpdatedBy(20);

        KetQua<Integer> ketQuaCapNhat = luuTru.transactions.inTransaction(() -> {
            luuTru.repository.capNhat(the);
            return KetQua.success(1);
        });

        assertTrue(ketQuaCapNhat.isSuccess());
        assertEquals(1, ketQuaCapNhat.getValue().orElseThrow());

        assertTrue(jdbc.sql.startsWith("UPDATE BaoHiem SET"));
        assertTrue(jdbc.sql.contains("WHERE id=? AND version=? AND isDeleted=0"));
        assertEquals(19, jdbc.cacThamSoThanhVien.size());

        assertEquals(202, jdbc.cacThamSoThanhVien.get(1));
        assertEquals("BAO_HIEM_TAI_NAN", jdbc.cacThamSoThanhVien.get(2), "Non-BHYT loaiBaoHiem must be preserved in update");
        assertEquals("TN-999-888", jdbc.cacThamSoThanhVien.get(3));
        assertEquals(LocalDate.of(2025, 1, 1), jdbc.cacThamSoThanhVien.get(4));
        assertEquals(LocalDate.of(2025, 12, 31), jdbc.cacThamSoThanhVien.get(5));
        assertEquals(100, jdbc.cacThamSoThanhVien.get(6));
        assertEquals("K2", jdbc.cacThamSoThanhVien.get(7));
        assertEquals("79015", jdbc.cacThamSoThanhVien.get(8));
        assertEquals("BV Cho Ray", jdbc.cacThamSoThanhVien.get(9));
        assertEquals("456 Tran Hung Dao", jdbc.cacThamSoThanhVien.get(10));
        assertEquals(false, jdbc.cacThamSoThanhVien.get(11));
        assertEquals(true, jdbc.cacThamSoThanhVien.get(12));
        assertEquals(false, jdbc.cacThamSoThanhVien.get(13));
        assertEquals(false, jdbc.cacThamSoThanhVien.get(14));
        assertNull(jdbc.cacThamSoThanhVien.get(15));
        assertNull(jdbc.cacThamSoThanhVien.get(16));
        assertEquals(20, jdbc.cacThamSoThanhVien.get(17), "Parameter 17 must be updatedBy");
        assertEquals(101, jdbc.cacThamSoThanhVien.get(18), "Parameter 18 must be id");
        assertEquals(3L, jdbc.cacThamSoThanhVien.get(19), "Parameter 19 must be version");

        assertEquals(4L, the.getVersion(), "Card version must increment by 1 on successful update");
        assertNotNull(the.getUpdatedAt(), "Card updatedAt must be updated");
    }

    @Test
    void updateThrowsIllegalStateExceptionOnZeroRowOptimisticLockConflict() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.ketQuaThucThiCapNhat = 0; // Mô phỏng trường hợp không có dòng nào được cập nhật.
        Persistence luuTru = persistence(jdbc);

        BaoHiem the = new BaoHiem();
        the.setId(101);
        the.setVersion(3L);
        the.setMaBenhNhan(202);

        KetQua<Integer> ketQuaCapNhat = luuTru.transactions.inTransaction(() -> {
            try {
                luuTru.repository.capNhat(the);
                throw new AssertionError("Expected optimistic lock conflict.");
            } catch (IllegalStateException conflict) {
                assertEquals("Thẻ BHYT đã thay đổi hoặc không còn tồn tại.", conflict.getMessage());
                return KetQua.success(0);
            }
        });

        assertTrue(ketQuaCapNhat.isSuccess());
        assertEquals(0, ketQuaCapNhat.getValue().orElseThrow(), "No unit-of-work changes should be recorded on conflict");
        assertEquals(3L, the.getVersion(), "Version should remain unchanged on optimistic lock failure");
    }

    @Test
    void updateThrowsIllegalArgumentExceptionWhenCardIdIsNull() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Persistence luuTru = persistence(jdbc);

        BaoHiem the = new BaoHiem();
        the.setId(null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> luuTru.repository.capNhat(the));
        assertEquals("Không thể cập nhật thẻ BHYT chưa có ID.", ex.getMessage());
    }

    private static void assertSelectedInsuranceColumns(String sql) {
        assertTrue(sql.startsWith("SELECT"), "Expected SELECT statement");
        for (String cot : CAC_COT_BAO_HIEM) {
            assertTrue(sql.contains(cot), "SQL should include insurance column " + cot);
        }
    }

    private static Map<String, Object> syntheticInsuranceRow(int id, int maBenhNhan, String loaiBaoHiem) {
        Map<String, Object> dong = new LinkedHashMap<>();
        dong.put("id", id);
        dong.put("maBenhNhan", maBenhNhan);
        dong.put("loaiBaoHiem", loaiBaoHiem);
        dong.put("soBaoHiem", "TN-999-888");
        dong.put("ngayBatDau", Date.valueOf("2025-01-01"));
        dong.put("ngayHetHan", Date.valueOf("2025-12-31"));
        dong.put("mucHuong", 80);
        dong.put("maNoiSong", "K1");
        dong.put("maNoiDangKyKCB", "79014");
        dong.put("noiDangKyKCB", "BV Quan 1");
        dong.put("diaChiThe", "123 Nguyen Trai, Q1");
        dong.put("dungTuyen", true);
        dong.put("coGiayKhaiSinh", true);
        dong.put("khongGiuThe", false);
        dong.put("mienCungChiTra", true);
        dong.put("ngayMienCungChiTra", Date.valueOf("2025-06-01"));
        dong.put("ngayDu5NamLienTuc", Date.valueOf("2024-01-01"));
        dong.put("version", 5L);
        dong.put("createdAt", Timestamp.valueOf("2025-01-01 08:00:00"));
        dong.put("createdBy", 10);
        dong.put("updatedAt", Timestamp.valueOf("2025-02-01 09:30:00"));
        dong.put("updatedBy", 20);
        dong.put("isDeleted", false);
        dong.put("deletedAt", null);
        dong.put("deletedBy", null);
        return dong;
    }

    private static Persistence persistence(SyntheticJdbc jdbc) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        BaoHiemRepository khoLuuTru = new BaoHiemRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        return new Persistence(quanLyGiaoDich, khoLuuTru);
    }

    private static JdbcGiaoDichQuanLy transactionManager(
            Connection connection) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
            Object nhaCungCap = Proxy.newProxyInstance(
                    loaiNhaCungCap.getClassLoader(),
                    new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> connection);
            Constructor<JdbcGiaoDichQuanLy> hamKhoiTao = JdbcGiaoDichQuanLy.class
                    .getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", ex);
        }
    }

    private record Persistence(
            JdbcGiaoDichQuanLy transactions,
            BaoHiemRepository repository) {}

    private static final class SyntheticJdbc {
        private final Connection ketNoiThanhVien;
        private List<Map<String, Object>> cacDongThanhVien = new ArrayList<>();
        private Map<Integer, Object> cacThamSoThanhVien = new LinkedHashMap<>();
        private String sql = "";
        private int ketQuaThucThiCapNhat = 1;
        private int maDaTao = 88;
        private boolean tuDongXacNhanGiaoDich = true;

        private SyntheticJdbc() {
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit" -> {
                            tuDongXacNhanGiaoDich = (boolean) args[0];
                            yield null;
                        }
                        case "getAutoCommit" -> tuDongXacNhanGiaoDich;
                        case "commit", "rollback", "close" -> null;
                        case "prepareStatement" -> prepareStatement((String) args[0]);
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticBaoHiemConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement prepareStatement(String statement) {
            sql = statement;
            cacThamSoThanhVien = new LinkedHashMap<>();
            List<Map<String, Object>> cacDongHoatDong = statement.startsWith("INSERT")
                    ? List.of(Map.of())
                    : cacDongThanhVien;
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setString", "setObject", "setInt", "setLong", "setDate", "setTimestamp",
                                "setBoolean" -> {
                            cacThamSoThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "executeQuery" -> resultSet(cacDongHoatDong);
                        case "executeUpdate" -> ketQuaThucThiCapNhat;
                        case "close" -> null;
                        case "toString" -> "SyntheticBaoHiemPreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet resultSet(List<Map<String, Object>> rowsToIterate) {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> {
                            conTro[0]++;
                            yield conTro[0] < rowsToIterate.size();
                        }
                        case "getInt" -> {
                            if (args[0] instanceof Number) {
                                yield maDaTao;
                            }
                            Object giaTri = currentVal(rowsToIterate, conTro[0], args[0]);
                            yield giaTri == null ? 0 : ((Number) giaTri).intValue();
                        }
                        case "getLong" -> {
                            Object giaTri = currentVal(rowsToIterate, conTro[0], args[0]);
                            yield giaTri == null ? 0L : ((Number) giaTri).longValue();
                        }
                        case "getString" -> {
                            Object giaTri = currentVal(rowsToIterate, conTro[0], args[0]);
                            yield giaTri == null ? null : giaTri.toString();
                        }
                        case "getDate" -> {
                            Object giaTri = currentVal(rowsToIterate, conTro[0], args[0]);
                            if (giaTri instanceof Date d) yield d;
                            if (giaTri instanceof LocalDate ld) yield Date.valueOf(ld);
                            yield null;
                        }
                        case "getTimestamp" -> {
                            Object giaTri = currentVal(rowsToIterate, conTro[0], args[0]);
                            if (giaTri instanceof Timestamp ts) yield ts;
                            if (giaTri instanceof LocalDateTime ldt) yield Timestamp.valueOf(ldt);
                            yield null;
                        }
                        case "getObject" -> currentVal(rowsToIterate, conTro[0], args[0]);
                        case "getBoolean" -> Boolean.TRUE.equals(currentVal(rowsToIterate, conTro[0], args[0]));
                        case "close" -> null;
                        case "toString" -> "SyntheticBaoHiemResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private Object currentVal(List<Map<String, Object>> rowsToIterate, int cursorIndex, Object column) {
            if (cursorIndex < 0 || cursorIndex >= rowsToIterate.size()) return null;
            return column instanceof String ten ? rowsToIterate.get(cursorIndex).get(ten) : null;
        }
    }
}
