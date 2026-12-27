package vn.clinicmanagement.infrastructure.persistence.hethong;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeThongRepositoryTest {
    @Test
    void returnsTheValueForAnActiveSystemParameter() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(
                new ParameterRow("SESSION_IDLE_TIMEOUT_MINUTES", "15", false)));
        Harness boKiemThu = new Harness(jdbc);

        assertEquals(Optional.of("15"), boKiemThu.read("SESSION_IDLE_TIMEOUT_MINUTES"));
        assertEquals("SESSION_IDLE_TIMEOUT_MINUTES", jdbc.khoaGioiHan);
        assertTrue(jdbc.sql.contains("WHERE maThamSo=? AND isDeleted=0"));
        assertTrue(jdbc.daThucThiTrongGiaoDich);
    }

    @Test
    void returnsEmptyWhenTheParameterIsAbsent() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of());
        Harness boKiemThu = new Harness(jdbc);

        assertEquals(Optional.empty(), boKiemThu.read("UNKNOWN_PARAMETER"));
        assertEquals("UNKNOWN_PARAMETER", jdbc.khoaGioiHan);
        assertTrue(jdbc.sql.contains("WHERE maThamSo=? AND isDeleted=0"));
    }

    @Test
    void excludesSoftDeletedParameterRows() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(
                new ParameterRow("SESSION_IDLE_TIMEOUT_MINUTES", "99", true)));
        Harness boKiemThu = new Harness(jdbc);

        assertEquals(Optional.empty(), boKiemThu.read("SESSION_IDLE_TIMEOUT_MINUTES"));
        assertTrue(jdbc.sql.contains("isDeleted=0"));
    }

    @Test
    void hydratesPermissionMatrixBaseMetadataAndFiltersDeletedRows() {
        LocalDateTime createdAt = LocalDateTime.of(2025, 3, 4, 5, 6);
        LocalDateTime updatedAt = LocalDateTime.of(2025, 4, 5, 6, 7);
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(), List.of(
                matrixRow(6, 23, 3L, createdAt, 12, updatedAt, 13, false, null, null),
                matrixRow(7, 23, 4L, createdAt, 12, updatedAt, 13, true, updatedAt, 14)));
        Harness boKiemThu = new Harness(jdbc);

        List<MaTranPhanQuyen> maTran = boKiemThu.readMatrix(23);

        assertEquals(1, maTran.size());
        MaTranPhanQuyen quyen = maTran.get(0);
        assertEquals(6, quyen.getId());
        assertEquals(23, quyen.getMaVaiTro());
        assertEquals("reception", quyen.getPhanHe());
        assertEquals(HanhDongQuyen.XEM, quyen.getHanhDong());
        assertEquals(PhamViDuLieu.KHOA_PHONG, quyen.getPhamViDuLieu());
        assertTrue(quyen.isDuocPhep());
        assertEquals(3L, quyen.getVersion());
        assertEquals(createdAt, quyen.getCreatedAt());
        assertEquals(12, quyen.getCreatedBy());
        assertEquals(updatedAt, quyen.getUpdatedAt());
        assertEquals(13, quyen.getUpdatedBy());
        assertFalse(quyen.isDeleted());
        assertNull(quyen.getDeletedAt());
        assertNull(quyen.getDeletedBy());
        assertEquals(23, jdbc.gioiHanMaVaiTro);
        assertTrue(jdbc.sql.contains("version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy"));
        assertTrue(jdbc.sql.contains("WHERE maVaiTro=? AND isDeleted=0"));
        assertTrue(jdbc.daThucThiTrongGiaoDich);
    }

    private static Map<String, Object> matrixRow(
            int id, int roleId, long version, LocalDateTime createdAt, int createdBy,
            LocalDateTime updatedAt, int updatedBy, boolean deleted,
            LocalDateTime deletedAt, Integer deletedBy) {
        Map<String, Object> dong = new LinkedHashMap<>();
        dong.put("id", id);
        dong.put("maVaiTro", roleId);
        dong.put("phanHe", "reception");
        dong.put("hanhDong", HanhDongQuyen.XEM.name());
        dong.put("phamViDuLieu", PhamViDuLieu.KHOA_PHONG.name());
        dong.put("duocPhep", true);
        dong.put("version", version);
        dong.put("createdAt", Timestamp.valueOf(createdAt));
        dong.put("createdBy", createdBy);
        dong.put("updatedAt", Timestamp.valueOf(updatedAt));
        dong.put("updatedBy", updatedBy);
        dong.put("isDeleted", deleted);
        dong.put("deletedAt", deletedAt == null ? null : Timestamp.valueOf(deletedAt));
        dong.put("deletedBy", deletedBy);
        return dong;
    }

    @Test
    void migrationSeedsBothDefaultsIdempotentlyWithoutUpdatingExistingValues() throws IOException {
        String diCu;
        try (var luong = getClass().getResourceAsStream(
                "/migrations/V5__Seed_Session_Timeout_Parameters.sql")) {
            assertNotNull(luong);
            diCu = new String(luong.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertEquals(2, occurrences(diCu, "IF NOT EXISTS"));
        assertTrue(diCu.contains(
                "WHERE maThamSo = 'SESSION_IDLE_TIMEOUT_MINUTES'"));
        assertTrue(diCu.contains(
                "VALUES ('SESSION_IDLE_TIMEOUT_MINUTES', N'Thời gian không hoạt động của phiên', N'15'"));
        assertTrue(diCu.contains(
                "WHERE maThamSo = 'SESSION_ABSOLUTE_TIMEOUT_HOURS'"));
        assertTrue(diCu.contains(
                "VALUES ('SESSION_ABSOLUTE_TIMEOUT_HOURS', N'Tuổi thọ tối đa của phiên', N'12'"));
        assertFalse(diCu.toUpperCase().contains("UPDATE THAMSOHETHONG"));
    }

    private static int occurrences(String text, String value) {
        int soLuong = 0;
        int doLech = 0;
        while ((doLech = text.indexOf(value, doLech)) >= 0) {
            soLuong++;
            doLech += value.length();
        }
        return soLuong;
    }

    private static final class Harness {
        private final HeThongRepository khoLuuTruThanhVien;
        private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;

        private Harness(SyntheticJdbc jdbc) {
            quanLyGiaoDichThanhVien = transactionManager(jdbc.ketNoiThanhVien);
            khoLuuTruThanhVien = new HeThongRepository(new JdbcConnectionProvider(quanLyGiaoDichThanhVien));
        }

        private Optional<String> read(String key) {
            KetQua<Optional<String>> ketQua = quanLyGiaoDichThanhVien.inTransaction(
                    () -> KetQua.success(khoLuuTruThanhVien.getGiaTriThamSoHeThong(key)));
            assertTrue(ketQua.isSuccess());
            return ketQua.getValue().orElseThrow();
        }

        private List<MaTranPhanQuyen> readMatrix(int roleId) {
            KetQua<List<MaTranPhanQuyen>> ketQua = quanLyGiaoDichThanhVien.inTransaction(
                    () -> KetQua.success(khoLuuTruThanhVien.getMaTranQuyenTheoVaiTro(roleId)));
            assertTrue(ketQua.isSuccess());
            return ketQua.getValue().orElseThrow();
        }

        private static JdbcGiaoDichQuanLy transactionManager(
                java.sql.Connection connection) {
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
    }

    private record ParameterRow(String key, String value, boolean deleted) {}

    private static final class SyntheticJdbc {
        private final java.sql.Connection ketNoiThanhVien;
        private final List<ParameterRow> cacDongThanhVien;
        private final List<Map<String, Object>> cacDongMaTran;
        private String sql;
        private String khoaGioiHan;
        private int gioiHanMaVaiTro;
        private boolean giaoDichHoatDong;
        private boolean daThucThiTrongGiaoDich;

        private SyntheticJdbc(List<ParameterRow> rows) {
            this(rows, List.of());
        }

        private SyntheticJdbc(List<ParameterRow> rows, List<Map<String, Object>> matrixRows) {
            this.cacDongThanhVien = rows;
            this.cacDongMaTran = matrixRows;
            ketNoiThanhVien = (java.sql.Connection) Proxy.newProxyInstance(
                    java.sql.Connection.class.getClassLoader(),
                    new Class<?>[]{java.sql.Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit" -> {
                            giaoDichHoatDong = !(boolean) args[0];
                            yield null;
                        }
                        case "prepareStatement" -> {
                            sql = (String) args[0];
                            yield preparedStatement();
                        }
                        case "commit", "rollback", "close" -> {
                            giaoDichHoatDong = false;
                            yield null;
                        }
                        case "isClosed" -> false;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private java.sql.PreparedStatement preparedStatement() {
            return (java.sql.PreparedStatement) Proxy.newProxyInstance(
                    java.sql.PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{java.sql.PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setString" -> {
                            khoaGioiHan = (String) args[1];
                            yield null;
                        }
                        case "setInt" -> {
                            gioiHanMaVaiTro = (int) args[1];
                            yield null;
                        }
                        case "executeQuery" -> {
                            daThucThiTrongGiaoDich = giaoDichHoatDong;
                            if (sql.contains("FROM MaTranPhanQuyen")) {
                                List<Map<String, Object>> khop = cacDongMaTran.stream()
                                        .filter(row -> ((Number) row.get("maVaiTro")).intValue() == gioiHanMaVaiTro)
                                        .filter(row -> !((boolean) row.get("isDeleted")))
                                        .toList();
                                yield resultSet(khop);
                            }
                            List<ParameterRow> khop = new ArrayList<>();
                            for (ParameterRow dong : cacDongThanhVien) {
                                if (dong.key().equals(khoaGioiHan)
                                        && (!sql.contains("isDeleted=0") || !dong.deleted())) {
                                    khop.add(dong);
                                }
                            }
                            yield resultSet(khop.stream()
                                    .map(row -> Map.<String, Object>of("giaTri", row.value()))
                                    .toList());
                        }
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private static java.sql.ResultSet resultSet(List<Map<String, Object>> matching) {
            int[] conTro = {-1};
            return (java.sql.ResultSet) Proxy.newProxyInstance(
                    java.sql.ResultSet.class.getClassLoader(),
                    new Class<?>[]{java.sql.ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] < matching.size();
                        case "getString" -> matching.get(conTro[0]).get(args[0]);
                        case "getInt" -> ((Number) matching.get(conTro[0]).get(args[0])).intValue();
                        case "getLong" -> ((Number) matching.get(conTro[0]).get(args[0])).longValue();
                        case "getBoolean" -> (boolean) matching.get(conTro[0]).get(args[0]);
                        case "getObject", "getTimestamp" -> matching.get(conTro[0]).get(args[0]);
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}
