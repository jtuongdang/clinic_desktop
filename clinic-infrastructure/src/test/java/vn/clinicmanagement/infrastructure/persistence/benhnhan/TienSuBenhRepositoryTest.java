package vn.clinicmanagement.infrastructure.persistence.benhnhan;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TienSuBenhRepositoryTest {
    private static final int MA_BENH_NHAN = 52;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;

    @Test
    void queryFiltersByExactPairApprovedCategoriesAndActiveNonNullScope() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(historyRow()));
        Persistence luuTru = persistence(jdbc);

        KetQua<List<TienSuBenh>> ketQua = luuTru.transactions.inTransaction(() ->
                KetQua.success(luuTru.repository.getTienSuTheoBenhNhanTrongPhamVi(
                        MA_BENH_NHAN, MA_CO_SO, MA_KHOA)));

        assertTrue(ketQua.isSuccess());
        assertEquals(Map.of(1, MA_BENH_NHAN, 2, MA_CO_SO, 3, MA_KHOA),
                jdbc.cacCauLenh.get(0).cacLienKetThanhVien);
        String sql = jdbc.cacCauLenh.get(0).sql;
        assertTrue(sql.contains("maBenhNhan=? AND maCoSo=? AND maKhoa=?"));
        assertTrue(sql.contains("maCoSo IS NOT NULL AND maKhoa IS NOT NULL"));
        assertTrue(sql.contains("isDeleted=0"));
        assertTrue(sql.contains("loaiTienSu IN ('BENH_NEN', 'DI_UNG', 'PHAU_THUAT')"));
        assertFalse(sql.contains("TIEN_SU_GIA_DINH"));
        assertFalse(sql.contains("THOI_QUEN_SINH_HOAT"));
    }

    @Test
    void mapsApprovedHistoryAndScopeMetadataWithoutLosingClinicalDescription() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(historyRow()));
        Persistence luuTru = persistence(jdbc);

        List<TienSuBenh> ketQua = luuTru.transactions.inTransaction(() ->
                KetQua.success(luuTru.repository.getTienSuTheoBenhNhanTrongPhamVi(
                        MA_BENH_NHAN, MA_CO_SO, MA_KHOA))).valueOrThrow();

        assertEquals(1, ketQua.size());
        TienSuBenh lichSu = ketQua.get(0);
        assertEquals(91, lichSu.getId());
        assertEquals(MA_BENH_NHAN, lichSu.getMaBenhNhan());
        assertEquals(LoaiTienSu.DI_UNG, lichSu.getLoaiTienSu());
        assertEquals("synthetic allergy narrative", lichSu.getMoTa());
        assertEquals(MA_CO_SO, lichSu.getMaCoSo());
        assertEquals(MA_KHOA, lichSu.getMaKhoa());
        assertEquals(2L, lichSu.getVersion());
        assertEquals(LocalDateTime.of(2026, 11, 6, 1, 2, 3), lichSu.getCreatedAt());
        assertEquals(MA_NHAN_VIEN, lichSu.getCreatedBy());
        assertFalse(lichSu.isDeleted());
    }

    @Test
    void emptyDatabaseResultReturnsAnEmptyList() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of());
        Persistence luuTru = persistence(jdbc);

        List<TienSuBenh> ketQua = luuTru.transactions.inTransaction(() ->
                KetQua.success(luuTru.repository.getTienSuTheoBenhNhanTrongPhamVi(
                        MA_BENH_NHAN, MA_CO_SO, MA_KHOA))).valueOrThrow();

        assertTrue(ketQua.isEmpty());
        assertEquals(1, jdbc.cacCauLenh.size());
    }

    @Test
    void invalidIdentifiersAreRejectedBeforeOpeningJdbcConnection() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of());
        Persistence luuTru = persistence(jdbc);

        assertThrows(IllegalArgumentException.class,
                () -> luuTru.repository.getTienSuTheoBenhNhanTrongPhamVi(0, MA_CO_SO, MA_KHOA));
        assertTrue(jdbc.cacCauLenh.isEmpty());
    }

    @Test
    void activeUpdateLookupIncludesHistoryPatientExactPairAndActiveFilters() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(historyRow()));
        Persistence luuTru = persistence(jdbc);
        luuTru.transactions.inTransaction(() -> KetQua.success(luuTru.repository
                .findTienSuHieuLucTheoIdTrongPhamVi(91, MA_BENH_NHAN, MA_CO_SO, MA_KHOA)));
        RecordedStatement cauLenh = jdbc.cacCauLenh.get(0);
        assertEquals(Map.of(1, 91, 2, MA_BENH_NHAN, 3, MA_CO_SO, 4, MA_KHOA), cauLenh.cacLienKetThanhVien);
        assertTrue(cauLenh.sql.contains("WHERE id=? AND maBenhNhan=? AND maCoSo=? AND maKhoa=?"));
        assertTrue(cauLenh.sql.contains("isDeleted=0"));
        assertTrue(cauLenh.sql.contains("maCoSo IS NOT NULL AND maKhoa IS NOT NULL"));
    }

    @Test
    void insertAndUpdateUseTrustedOwnershipAndOptimisticActiveScopePredicates() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of());
        Persistence luuTru = persistence(jdbc);
        TienSuBenh created = new TienSuBenh();
        created.setMaBenhNhan(MA_BENH_NHAN);
        created.setLoaiTienSu(LoaiTienSu.DI_UNG);
        created.setMoTa("synthetic allergy narrative");
        created.setOwnershipScope(MA_CO_SO, MA_KHOA);
        created.setCreatedBy(MA_NHAN_VIEN);
        assertTrue(luuTru.transactions.inTransaction(() ->
                KetQua.success(luuTru.repository.them(created))).isSuccess());
        RecordedStatement chen = jdbc.cacCauLenh.get(0);
        assertTrue(chen.sql.contains("maCoSo, maKhoa, createdAt, createdBy"));
        assertTrue(chen.sql.contains("SYSUTCDATETIME()"));
        assertTrue(chen.sql.contains("OUTPUT INSERTED.id INTO @GeneratedKeys"));
        assertEquals(MA_CO_SO, chen.cacLienKetThanhVien.get(4));
        assertEquals(MA_KHOA, chen.cacLienKetThanhVien.get(5));

        TienSuBenh changed = new TienSuBenh();
        changed.setId(91);
        changed.setMaBenhNhan(MA_BENH_NHAN);
        changed.setLoaiTienSu(LoaiTienSu.BENH_NEN);
        changed.setMoTa("synthetic updated narrative");
        changed.setOwnershipScope(MA_CO_SO, MA_KHOA);
        changed.setUpdatedBy(MA_NHAN_VIEN);
        assertTrue(luuTru.transactions.inTransaction(() ->
                KetQua.success(luuTru.repository.capNhat(changed, 2L))).valueOrThrow());
        RecordedStatement capNhat = jdbc.cacCauLenh.get(1);
        assertTrue(capNhat.sql.contains("WHERE id=? AND maBenhNhan=? AND maCoSo=? AND maKhoa=?"));
        assertTrue(capNhat.sql.contains("maCoSo IS NOT NULL AND maKhoa IS NOT NULL AND isDeleted=0 AND version=?"));
        assertEquals(91, capNhat.cacLienKetThanhVien.get(4));
        assertEquals(MA_BENH_NHAN, capNhat.cacLienKetThanhVien.get(5));
        assertEquals(MA_CO_SO, capNhat.cacLienKetThanhVien.get(6));
        assertEquals(MA_KHOA, capNhat.cacLienKetThanhVien.get(7));
        assertEquals(2L, capNhat.cacLienKetThanhVien.get(8));
    }

    private static Map<String, Object> historyRow() {
        Map<String, Object> dong = new LinkedHashMap<>();
        dong.put("id", 91);
        dong.put("maBenhNhan", MA_BENH_NHAN);
        dong.put("loaiTienSu", "DI_UNG");
        dong.put("moTa", "synthetic allergy narrative");
        dong.put("maCoSo", MA_CO_SO);
        dong.put("maKhoa", MA_KHOA);
        dong.put("version", 2L);
        dong.put("createdAt", Timestamp.valueOf(LocalDateTime.of(2026, 11, 6, 1, 2, 3)));
        dong.put("createdBy", MA_NHAN_VIEN);
        dong.put("updatedAt", null);
        dong.put("updatedBy", null);
        dong.put("isDeleted", false);
        dong.put("deletedAt", null);
        dong.put("deletedBy", null);
        return dong;
    }

    private static final int MA_NHAN_VIEN = 17;

    private static Persistence persistence(SyntheticJdbc jdbc) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        return new Persistence(quanLyGiaoDich, new TienSuBenhRepository(nguonKetNoi));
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

    private record Persistence(
            JdbcGiaoDichQuanLy transactions,
            TienSuBenhRepository repository) {}

    private static final class SyntheticJdbc {
        final Connection ketNoiThanhVien;
        final List<RecordedStatement> cacCauLenh = new ArrayList<>();
        private final List<Map<String, Object>> cacDongThanhVien;

        SyntheticJdbc(List<Map<String, Object>> rows) {
            this.cacDongThanhVien = rows;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit", "commit", "rollback", "close" -> null;
                        case "prepareStatement" -> prepareStatement((String) args[0]);
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticPatientHistoryConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement prepareStatement(String sql) {
            RecordedStatement cauLenh = new RecordedStatement(sql, cacDongThanhVien);
            cacCauLenh.add(cauLenh);
            return cauLenh.lenhTruyVanThanhVien;
        }
    }

    private static final class RecordedStatement {
        final String sql;
        final Map<Integer, Object> cacLienKetThanhVien = new LinkedHashMap<>();
        final PreparedStatement lenhTruyVanThanhVien;
        private final List<Map<String, Object>> cacDongThanhVien;

        RecordedStatement(String sql, List<Map<String, Object>> rows) {
            this.sql = sql;
            this.cacDongThanhVien = rows;
            lenhTruyVanThanhVien = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setInt" -> {
                            cacLienKetThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "setString", "setLong" -> { cacLienKetThanhVien.put((Integer) args[0], args[1]); yield null; }
                        case "executeQuery" -> resultSet();
                        case "execute" -> true;
                        case "executeUpdate" -> 1;
                        case "getResultSet" -> generatedKeyResultSet();
                        case "getUpdateCount" -> -1;
                        case "getMoreResults" -> false;
                        case "close" -> null;
                        case "toString" -> "SyntheticPatientHistoryStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet resultSet() {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] < cacDongThanhVien.size();
                        case "getInt" -> ((Number) currentRow(conTro).get(args[0])).intValue();
                        case "getLong" -> ((Number) currentRow(conTro).get(args[0])).longValue();
                        case "getBoolean" -> (Boolean) currentRow(conTro).get(args[0]);
                        case "getString" -> (String) currentRow(conTro).get(args[0]);
                        case "getObject" -> currentRow(conTro).get(args[0]);
                        case "getTimestamp" -> (Timestamp) currentRow(conTro).get(args[0]);
                        case "close" -> null;
                        case "toString" -> "SyntheticPatientHistoryResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet generatedKeyResultSet() {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] == 0;
                        case "getInt" -> 101;
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private Map<String, Object> currentRow(int[] cursor) {
            if (cursor[0] < 0 || cursor[0] >= cacDongThanhVien.size()) {
                throw new IllegalStateException("ResultSet cursor is not on a row.");
            }
            return cacDongThanhVien.get(cursor[0]);
        }
    }
}
