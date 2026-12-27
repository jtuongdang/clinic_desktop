package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NhanVienTruyCapPhanCongRepositoryTest {
    @Test
    void mapsEveryActiveAssignedRoleIdAndCodeWithEmployeeBinding() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(
                roleRow(4, "DOCTOR"),
                roleRow(9, "PHARMACIST")));
        Harness boKiemThu = new Harness(jdbc);
        List<VaiTro> cacVaiTro = boKiemThu.read(repo -> repo.getVaiTroDaPhanCong(27));

        assertEquals(List.of(4, 9), cacVaiTro.stream().map(VaiTro::getId).toList());
        assertEquals(List.of("DOCTOR", "PHARMACIST"),
                cacVaiTro.stream().map(VaiTro::getTenVaiTro).toList());
        assertEquals(27, jdbc.gioiHanCacThamSo.get(1));
        assertTrue(jdbc.sql.contains("INNER JOIN NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id"));
        assertTrue(jdbc.sql.contains("INNER JOIN VaiTro vt ON vt.id=nvt.maVaiTro"));
        assertTrue(jdbc.sql.contains("nv.hoatDong=1"));
        assertTrue(jdbc.sql.contains("nv.isDeleted=0"));
        assertTrue(jdbc.sql.contains("nvt.isDeleted=0"));
        assertTrue(jdbc.sql.contains("vt.isDeleted=0"));
        assertTrue(jdbc.sql.contains("vt.version, vt.createdAt, vt.createdBy, vt.updatedAt, vt.updatedBy, "
                + "vt.isDeleted, vt.deletedAt, vt.deletedBy"));
        assertEquals(2L, cacVaiTro.get(0).getVersion());
        assertEquals(LocalDateTime.of(2025, 1, 2, 3, 4), cacVaiTro.get(0).getCreatedAt());
        assertEquals(11, cacVaiTro.get(0).getCreatedBy());
        assertEquals(LocalDateTime.of(2025, 2, 3, 4, 5), cacVaiTro.get(0).getUpdatedAt());
        assertEquals(12, cacVaiTro.get(0).getUpdatedBy());
        assertFalse(cacVaiTro.get(0).isDeleted());
        assertNull(cacVaiTro.get(0).getDeletedAt());
        assertNull(cacVaiTro.get(0).getDeletedBy());
        assertTrue(jdbc.daThucThiTrongGiaoDich);
    }

    private static Map<String, Object> roleRow(int id, String name) {
        Map<String, Object> dong = new LinkedHashMap<>();
        dong.put("id", id);
        dong.put("tenVaiTro", name);
        dong.put("version", 2L);
        dong.put("createdAt", Timestamp.valueOf(LocalDateTime.of(2025, 1, 2, 3, 4)));
        dong.put("createdBy", 11);
        dong.put("updatedAt", Timestamp.valueOf(LocalDateTime.of(2025, 2, 3, 4, 5)));
        dong.put("updatedBy", 12);
        dong.put("isDeleted", false);
        dong.put("deletedAt", null);
        dong.put("deletedBy", null);
        return dong;
    }

    @Test
    void mapsOnlyAssignedFacilityDepartmentPairsAndEnforcesOwnershipAndActiveRows() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of(
                Map.of("maCoSo", 2, "tenCoSo", "Co so Dong", "maKhoa", 12, "tenKhoa", "Khoa Noi"),
                Map.of("maCoSo", 5, "tenCoSo", "Co so Tay", "maKhoa", 31, "tenKhoa", "Khoa Nhi")));
        Harness boKiemThu = new Harness(jdbc);
        List<NhanVienWorkPhamVi> cacPhamVi = boKiemThu.read(repo -> repo.getPhamViLamViecDaPhanCong(42));

        assertEquals(List.of(
                new NhanVienWorkPhamVi(2, "Co so Dong", 12, "Khoa Noi"),
                new NhanVienWorkPhamVi(5, "Co so Tay", 31, "Khoa Nhi")), cacPhamVi);
        assertEquals(42, jdbc.gioiHanCacThamSo.get(1));
        assertTrue(jdbc.sql.contains("INNER JOIN PhanQuyenCoSo pq ON pq.maNhanVien=nv.id"));
        assertTrue(jdbc.sql.contains("INNER JOIN NhanVienKhoa nk ON nk.maNhanVien=nv.id"));
        assertTrue(jdbc.sql.contains("INNER JOIN CoSo cs ON cs.id=pq.maCoSo"));
        assertTrue(jdbc.sql.contains("cs.tenCoSo AS tenCoSo"));
        assertTrue(jdbc.sql.contains("k.tenKhoa AS tenKhoa"));
        assertTrue(jdbc.sql.contains("k.maCoSo=cs.id AND k.maCoSo=pq.maCoSo"));
        assertTrue(jdbc.sql.contains("nv.hoatDong=1"));
        assertTrue(jdbc.sql.contains("nv.isDeleted=0"));
        assertTrue(jdbc.sql.contains("pq.isDeleted=0"));
        assertTrue(jdbc.sql.contains("cs.hoatDong=1"));
        assertTrue(jdbc.sql.contains("cs.isDeleted=0"));
        assertTrue(jdbc.sql.contains("nk.isDeleted=0"));
        assertTrue(jdbc.sql.contains("k.hoatDong=1"));
        assertTrue(jdbc.sql.contains("k.isDeleted=0"));
        assertTrue(jdbc.sql.contains("SELECT DISTINCT"));
        assertTrue(jdbc.daThucThiTrongGiaoDich);
    }

    @Test
    void returnsEmptyListsWhenEmployeeHasNoActiveAssignments() {
        SyntheticJdbc jdbc = new SyntheticJdbc(List.of());
        Harness boKiemThu = new Harness(jdbc);

        List<VaiTro> cacVaiTro = boKiemThu.read(repo -> repo.getVaiTroDaPhanCong(73));
        assertTrue(cacVaiTro.isEmpty());

        jdbc.reset(List.of());
        List<NhanVienWorkPhamVi> cacPhamVi = boKiemThu.read(repo -> repo.getPhamViLamViecDaPhanCong(73));
        assertTrue(cacPhamVi.isEmpty());
        assertEquals(73, jdbc.gioiHanCacThamSo.get(1));
        assertTrue(jdbc.daThucThiTrongGiaoDich);
    }

    @FunctionalInterface
    private interface RepositoryRead<T> {
        T execute(NhanVienRepository repository);
    }

    private static final class Harness {
        private final NhanVienRepository khoLuuTruThanhVien;
        private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;

        private Harness(SyntheticJdbc jdbc) {
            quanLyGiaoDichThanhVien = new JdbcGiaoDichQuanLy(() -> jdbc.ketNoiThanhVien);
            khoLuuTruThanhVien = new NhanVienRepository(new JdbcConnectionProvider(quanLyGiaoDichThanhVien));
        }

        private <T> T read(RepositoryRead<T> operation) {
            KetQua<T> ketQua = quanLyGiaoDichThanhVien.inTransaction(() -> KetQua.success(operation.execute(khoLuuTruThanhVien)));
            assertTrue(ketQua.isSuccess());
            return ketQua.getValue().orElseThrow();
        }
    }

    private static final class SyntheticJdbc {
        private final Connection ketNoiThanhVien;
        private List<Map<String, Object>> cacDongThanhVien;
        private String sql;
        private final Map<Integer, Object> gioiHanCacThamSo = new LinkedHashMap<>();
        private boolean giaoDichHoatDong;
        private boolean daThucThiTrongGiaoDich;

        private SyntheticJdbc(List<Map<String, Object>> rows) {
            this.cacDongThanhVien = rows;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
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
                        case "setInt" -> {
                            gioiHanCacThamSo.put((int) args[0], args[1]);
                            yield null;
                        }
                        case "executeQuery" -> {
                            daThucThiTrongGiaoDich = giaoDichHoatDong;
                            yield resultSet();
                        }
                        case "close" -> null;
                        case "toString" -> "SyntheticPreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet resultSet() {
            List<Map<String, Object>> cacDongKetQua = new ArrayList<>(cacDongThanhVien);
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] < cacDongKetQua.size();
                        case "getInt" -> ((Number) cacDongKetQua.get(conTro[0]).get(args[0])).intValue();
                        case "getString" -> (String) cacDongKetQua.get(conTro[0]).get(args[0]);
                        case "getLong" -> ((Number) cacDongKetQua.get(conTro[0]).get(args[0])).longValue();
                        case "getBoolean" -> (boolean) cacDongKetQua.get(conTro[0]).get(args[0]);
                        case "getObject", "getTimestamp" -> cacDongKetQua.get(conTro[0]).get(args[0]);
                        case "close" -> null;
                        case "toString" -> "SyntheticResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private void reset(List<Map<String, Object>> newRows) {
            cacDongThanhVien = newRows;
            sql = null;
            gioiHanCacThamSo.clear();
            daThucThiTrongGiaoDich = false;
        }
    }
}
