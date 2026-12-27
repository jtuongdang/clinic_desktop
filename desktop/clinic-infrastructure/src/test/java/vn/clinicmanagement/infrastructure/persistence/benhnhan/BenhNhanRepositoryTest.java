package vn.clinicmanagement.infrastructure.persistence.benhnhan;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenhNhanRepositoryTest {
    private static final List<String> CAC_COT_DANG_KY = List.of(
            "ho", "ten", "ngaySinh", "gioiTinh", "dienThoai", "email", "soCCCD", "diaChi",
            "nguoiLienHeTen", "nguoiLienHeDienThoai", "noiSinh", "soNhaThonPho", "ngayCapCCCD",
            "noiCapCCCD", "noiLamViec");

    @Test
    void selectMapsEveryApprovedPatientRegistrationField() {
        RegistrationJdbc jdbc = new RegistrationJdbc();
        jdbc.dongChonThanhVien = registrationRow();
        Persistence luuTru = persistence(jdbc);

        KetQua<BenhNhan> ketQua = luuTru.transactions.inTransaction(
                () -> KetQua.success(luuTru.repository.findTheoId(17).orElseThrow()));

        assertTrue(ketQua.isSuccess());
        assertSelectedRegistrationColumns(jdbc.sql);
        assertRegistrationFields(ketQua.getValue().orElseThrow());
    }

    @Test
    void insertAndUpdateBindEveryApprovedPatientRegistrationField() {
        RegistrationJdbc jdbc = new RegistrationJdbc();
        Persistence luuTru = persistence(jdbc);
        BenhNhan benhNhan = syntheticRegistrationPatient();

        KetQua<Integer> ketQuaChen = luuTru.transactions.inTransaction(() -> {
            luuTru.repository.them(benhNhan);
            return KetQua.success(benhNhan.getId());
        });

        assertTrue(ketQuaChen.isSuccess());
        assertEquals(77, ketQuaChen.getValue().orElseThrow());
        assertSelectedRegistrationColumns(jdbc.sql);
        assertInsertRegistrationBindings(jdbc.cacThamSoThanhVien);

        benhNhan.setId(17);
        benhNhan.setVersion(3L);
        KetQua<Integer> ketQuaCapNhat = luuTru.transactions.inTransaction(() -> {
            luuTru.repository.capNhat(benhNhan);
            return KetQua.success(benhNhan.getVersion().intValue());
        });

        assertTrue(ketQuaCapNhat.isSuccess());
        assertEquals(4, ketQuaCapNhat.getValue().orElseThrow());
        assertSelectedRegistrationColumns(jdbc.sql);
        assertUpdateRegistrationBindings(jdbc.cacThamSoThanhVien);
    }

    @Test
    void successfulDeleteAdvancesDatabaseAndEntityVersionsOnce() {
        SyntheticJdbc jdbc = new SyntheticJdbc(7);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        BenhNhanRepository khoLuuTru = new BenhNhanRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(17);
        benhNhan.setVersion(7L);
        benhNhan.setDeletedBy(4);

        KetQua<Integer> ketQua = quanLyGiaoDich.inTransaction(() -> {
            khoLuuTru.xoa(benhNhan);
            return KetQua.success(1);
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(1, ketQua.getValue().orElseThrow());
        assertEquals(8L, jdbc.phienBanCsdl);
        assertEquals(8L, benhNhan.getVersion());
        assertTrue(jdbc.daXoaKhoiCsdl);
        assertTrue(benhNhan.isDeleted());
    }

    @Test
    void staleDeleteLeavesDatabaseAndEntityStateUnchanged() {
        SyntheticJdbc jdbc = new SyntheticJdbc(9);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        BenhNhanRepository khoLuuTru = new BenhNhanRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(17);
        benhNhan.setVersion(8L);

        KetQua<Integer> ketQua = quanLyGiaoDich.inTransaction(() -> {
            try {
                khoLuuTru.xoa(benhNhan);
                throw new AssertionError("Expected stale-version conflict.");
            } catch (IllegalStateException conflict) {
                assertEquals("Hồ sơ đã thay đổi hoặc không còn tồn tại.", conflict.getMessage());
                return KetQua.success(0);
            }
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(0, ketQua.getValue().orElseThrow());
        assertEquals(9L, jdbc.phienBanCsdl);
        assertFalse(jdbc.daXoaKhoiCsdl);
        assertEquals(8L, benhNhan.getVersion());
        assertFalse(benhNhan.isDeleted());
    }

    @Test
    void scopedCccdLookupRequiresBothFacilityAndDepartmentOnLinkedVisit() {
        String sql = BenhNhanRepository.scopedCccdSql();

        assertTrue(sql.contains("EXISTS (SELECT 1 FROM LuotKham lk"));
        assertTrue(sql.contains("lk.maBenhNhan=BenhNhan.id"));
        assertTrue(sql.contains("lk.maCoSo=?"));
        assertTrue(sql.contains("lk.maKhoa=?"));
        assertTrue(sql.contains("lk.isDeleted=0"));
        assertFalse(sql.contains("OR lk.maCoSo"));
    }

    @Test
    void scopedIdLookupRequiresBothFacilityAndDepartmentOnLinkedVisit() {
        String sql = BenhNhanRepository.scopedIdSql();

        assertTrue(sql.contains("WHERE id=? AND isDeleted=0 AND EXISTS"));
        assertTrue(sql.contains("lk.maBenhNhan=BenhNhan.id"));
        assertTrue(sql.contains("lk.maCoSo=?"));
        assertTrue(sql.contains("lk.maKhoa=?"));
        assertTrue(sql.contains("lk.isDeleted=0"));
    }

    @Test
    void scopedSearchRequiresBothFacilityAndDepartmentOnNondeletedVisitAndCapsResults() {
        String sql = BenhNhanRepository.scopedSearchSql(500);

        assertTrue(sql.contains("TOP (50)"));
        assertTrue(sql.contains("lk.maCoSo=?"));
        assertTrue(sql.contains("lk.maKhoa=?"));
        assertTrue(sql.contains("lk.isDeleted=0"));
        assertTrue(sql.contains("EXISTS (SELECT 1 FROM LuotKham lk"));
    }

    @Test
    void mapsOnlyTheActiveCccdIndexViolationWithoutLeakingTheDuplicateValue() {
        for (int maLoi : new int[]{2601, 2627}) {
            SQLException sqlNgoaiLe = new SQLException(
                    "Cannot insert duplicate key row with unique index 'UX_BenhNhan_Active_CCCD'. "
                            + "The duplicate key value is (CCCD:synthetic-cccd-value).",
                    "23000", maLoi);

            RuntimeException thatBai = BenhNhanRepository.persistenceFailure(sqlNgoaiLe);

            assertInstanceOf(BenhNhanDinhDanhXungDotNgoaiLe.class, thatBai);
            assertNull(thatBai.getCause());
            assertTrue(thatBai.getMessage().contains("Định danh"));
            assertFalse(thatBai.getMessage().contains("synthetic-cccd-value"));
        }
    }

    @Test
    void doesNotMapOtherSqlServerUniqueKeysToDuplicateCccd() {
        for (int maLoi : new int[]{2601, 2627}) {
            SQLException sqlNgoaiLe = new SQLException(
                    "Cannot insert duplicate key row with unique index 'UX_BenhNhan_MaBenhNhanFormat'. "
                            + "The duplicate key value is (synthetic-patient-code).",
                    "23000", maLoi);

            RuntimeException thatBai = BenhNhanRepository.persistenceFailure(sqlNgoaiLe);

            assertFalse(thatBai instanceof BenhNhanDinhDanhXungDotNgoaiLe);
            assertInstanceOf(IllegalStateException.class, thatBai);
            assertTrue(thatBai.getCause() == sqlNgoaiLe);
        }
    }

    @Test
    void doesNotMapDuplicateCodesWithoutTheCccdIndexName() {
        SQLException sqlNgoaiLe = new SQLException("Duplicate key: synthetic-value", "23000", 2601);

        RuntimeException thatBai = BenhNhanRepository.persistenceFailure(sqlNgoaiLe);

        assertFalse(thatBai instanceof BenhNhanDinhDanhXungDotNgoaiLe);
        assertInstanceOf(IllegalStateException.class, thatBai);
    }

    @Test
    void keepsNonDuplicateSqlErrorsAsPersistenceFailures() {
        SQLException sqlNgoaiLe = new SQLException("Synthetic database failure", "42000", 102);

        RuntimeException thatBai = BenhNhanRepository.persistenceFailure(sqlNgoaiLe);

        assertInstanceOf(IllegalStateException.class, thatBai);
        assertTrue(thatBai.getCause() == sqlNgoaiLe);
    }

    private static Persistence persistence(RegistrationJdbc jdbc) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        BenhNhanRepository khoLuuTru = new BenhNhanRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        return new Persistence(quanLyGiaoDich, khoLuuTru);
    }

    private static Map<String, Object> registrationRow() {
        Map<String, Object> dong = new LinkedHashMap<>();
        dong.put("id", 17);
        dong.put("ho", "Synthetic Nguyen");
        dong.put("ten", "An");
        dong.put("ngaySinh", Date.valueOf("1992-04-15"));
        dong.put("gioiTinh", "F");
        dong.put("dienThoai", "synthetic-phone-01");
        dong.put("email", "synthetic.person@example.invalid");
        dong.put("soCCCD", "synthetic-cccd-01");
        dong.put("diaChi", "Synthetic address");
        dong.put("nguoiLienHeTen", "Synthetic contact");
        dong.put("nguoiLienHeDienThoai", "synthetic-contact-phone-01");
        dong.put("noiSinh", "Synthetic birthplace");
        dong.put("soNhaThonPho", "Synthetic street");
        dong.put("ngayCapCCCD", null);
        dong.put("noiCapCCCD", "Synthetic issuing office");
        dong.put("noiLamViec", "Synthetic workplace");
        dong.put("version", 3L);
        dong.put("createdAt", null);
        dong.put("createdBy", null);
        dong.put("updatedAt", null);
        dong.put("updatedBy", null);
        dong.put("isDeleted", false);
        dong.put("deletedAt", null);
        dong.put("deletedBy", null);
        return dong;
    }

    private static BenhNhan syntheticRegistrationPatient() {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setHo("Synthetic Nguyen");
        benhNhan.setTen("An");
        benhNhan.setNgaySinh(LocalDate.of(1992, 4, 15));
        benhNhan.setGioiTinh(vn.clinicmanagement.domain.common.enums.GioiTinh.F);
        benhNhan.setDienThoai(" synthetic-phone-01 ");
        benhNhan.setEmail("synthetic.person@example.invalid");
        benhNhan.setSoCCCD(" synthetic-cccd-01 ");
        benhNhan.setDiaChi("Synthetic address");
        benhNhan.setNguoiLienHeTen("Synthetic contact");
        benhNhan.setNguoiLienHeDienThoai("synthetic-contact-phone-01");
        benhNhan.setNoiSinh("Synthetic birthplace");
        benhNhan.setSoNhaThonPho("Synthetic street");
        benhNhan.setNgayCapCCCD(null);
        benhNhan.setNoiCapCCCD("Synthetic issuing office");
        benhNhan.setNoiLamViec("Synthetic workplace");
        return benhNhan;
    }

    private static void assertSelectedRegistrationColumns(String sql) {
        assertTrue(sql.startsWith("SELECT") || sql.startsWith("INSERT") || sql.startsWith("UPDATE"));
        for (String cot : CAC_COT_DANG_KY) {
            assertTrue(sql.contains(cot), "SQL should include patient registration column " + cot);
        }
    }

    private static void assertRegistrationFields(BenhNhan patient) {
        assertEquals("Synthetic Nguyen", patient.getHo());
        assertEquals("An", patient.getTen());
        assertEquals(LocalDate.of(1992, 4, 15), patient.getNgaySinh());
        assertEquals(vn.clinicmanagement.domain.common.enums.GioiTinh.F, patient.getGioiTinh());
        assertEquals("synthetic-phone-01", patient.getDienThoai());
        assertEquals("synthetic.person@example.invalid", patient.getEmail());
        assertEquals("synthetic-cccd-01", patient.getSoCCCD());
        assertEquals("Synthetic address", patient.getDiaChi());
        assertEquals("Synthetic contact", patient.getNguoiLienHeTen());
        assertEquals("synthetic-contact-phone-01", patient.getNguoiLienHeDienThoai());
        assertEquals("Synthetic birthplace", patient.getNoiSinh());
        assertEquals("Synthetic street", patient.getSoNhaThonPho());
        assertNull(patient.getNgayCapCCCD());
        assertEquals("Synthetic issuing office", patient.getNoiCapCCCD());
        assertEquals("Synthetic workplace", patient.getNoiLamViec());
    }

    private static void assertInsertRegistrationBindings(Map<Integer, Object> parameters) {
        assertEquals("Synthetic Nguyen", parameters.get(2));
        assertEquals("An", parameters.get(3));
        assertEquals(LocalDate.of(1992, 4, 15), parameters.get(4));
        assertEquals("F", parameters.get(5));
        assertEquals("synthetic-phone-01", parameters.get(6));
        assertEquals("synthetic.person@example.invalid", parameters.get(7));
        assertEquals("synthetic-cccd-01", parameters.get(8));
        assertEquals("Synthetic address", parameters.get(9));
        assertEquals("Synthetic street", parameters.get(10));
        assertEquals("Synthetic birthplace", parameters.get(11));
        assertNull(parameters.get(12));
        assertEquals("Synthetic issuing office", parameters.get(13));
        assertEquals("Synthetic workplace", parameters.get(14));
        assertEquals("Synthetic contact", parameters.get(21));
        assertEquals("synthetic-contact-phone-01", parameters.get(22));
    }

    private static void assertUpdateRegistrationBindings(Map<Integer, Object> parameters) {
        assertEquals("Synthetic Nguyen", parameters.get(1));
        assertEquals("An", parameters.get(2));
        assertEquals(LocalDate.of(1992, 4, 15), parameters.get(3));
        assertEquals("F", parameters.get(4));
        assertEquals("synthetic-phone-01", parameters.get(5));
        assertEquals("synthetic.person@example.invalid", parameters.get(6));
        assertEquals("synthetic-cccd-01", parameters.get(7));
        assertEquals("Synthetic address", parameters.get(8));
        assertEquals("Synthetic street", parameters.get(9));
        assertEquals("Synthetic birthplace", parameters.get(10));
        assertNull(parameters.get(11));
        assertEquals("Synthetic issuing office", parameters.get(12));
        assertEquals("Synthetic workplace", parameters.get(13));
        assertEquals("Synthetic contact", parameters.get(20));
        assertEquals("synthetic-contact-phone-01", parameters.get(21));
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

    private record Persistence(JdbcGiaoDichQuanLy transactions, BenhNhanRepository repository) {}

    private static final class RegistrationJdbc {
        private final Connection ketNoiThanhVien;
        private Map<String, Object> dongChonThanhVien = Map.of();
        private Map<Integer, Object> cacThamSoThanhVien = new LinkedHashMap<>();
        private String sql = "";

        private RegistrationJdbc() {
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit", "commit", "rollback", "close" -> null;
                        case "prepareStatement" -> prepareStatement((String) args[0]);
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticRegistrationConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement prepareStatement(String statement) {
            sql = statement;
            cacThamSoThanhVien = new LinkedHashMap<>();
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setString", "setObject", "setInt", "setLong", "setDate", "setTimestamp",
                                "setBoolean" -> {
                            cacThamSoThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "executeQuery" -> resultSet(statement.startsWith("SELECT") ? dongChonThanhVien : Map.of());
                        case "executeUpdate" -> 1;
                        case "close" -> null;
                        case "toString" -> "SyntheticRegistrationPreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet resultSet(Map<String, Object> row) {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] == 0;
                        case "getInt" -> {
                            Object giaTri = value(row, args[0], 77);
                            yield giaTri == null ? 0 : ((Number) giaTri).intValue();
                        }
                        case "getLong" -> {
                            Object giaTri = value(row, args[0], 0L);
                            yield giaTri == null ? 0L : ((Number) giaTri).longValue();
                        }
                        case "getString" -> {
                            Object giaTri = value(row, args[0], null);
                            yield giaTri == null ? null : giaTri.toString();
                        }
                        case "getDate" -> value(row, args[0], null);
                        case "getTimestamp" -> value(row, args[0], null);
                        case "getObject" -> value(row, args[0], null);
                        case "getBoolean" -> Boolean.TRUE.equals(value(row, args[0], false));
                        case "close" -> null;
                        case "toString" -> "SyntheticRegistrationResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private Object value(Map<String, Object> row, Object column, Object scalar) {
            return column instanceof String ten2 ? row.get(ten2) : scalar;
        }
    }

    private static final class SyntheticJdbc {
        private final Connection ketNoiThanhVien;
        private long phienBanCsdl;
        private boolean daXoaKhoiCsdl;
        private boolean giaoDichHoatDong;
        private final Map<Integer, Object> cacThamSoThanhVien = new LinkedHashMap<>();

        private SyntheticJdbc(long version) {
            phienBanCsdl = version;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit" -> {
                            giaoDichHoatDong = !(boolean) args[0];
                            yield null;
                        }
                        case "prepareStatement" -> preparedStatement();
                        case "commit", "rollback", "close" -> {
                            giaoDichHoatDong = false;
                            yield null;
                        }
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement preparedStatement() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setObject", "setInt", "setLong" -> {
                            cacThamSoThanhVien.put((int) args[0], args[1]);
                            yield null;
                        }
                        case "executeUpdate" -> {
                            long phienBanMongDoi = ((Number) cacThamSoThanhVien.get(3)).longValue();
                            if (phienBanMongDoi == phienBanCsdl && !daXoaKhoiCsdl) {
                                phienBanCsdl++;
                                daXoaKhoiCsdl = true;
                                yield 1;
                            }
                            yield 0;
                        }
                        case "close" -> null;
                        case "toString" -> "SyntheticPreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}
