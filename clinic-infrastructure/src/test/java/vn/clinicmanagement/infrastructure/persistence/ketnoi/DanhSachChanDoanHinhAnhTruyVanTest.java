package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.DanhSachChanDoanHinhAnhRepository;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DanhSachChanDoanHinhAnhTruyVanTest {
    private final LocalDate day = LocalDate.of(2026, 12, 20);

    @Test void facilityScopeKeepsFacilityAndRoomValidationWithoutDepartmentPredicate() {
        var jdbc = new Jdbc();
        read(jdbc, new PhamViXemDanhSach(1, 1, null, true), day, day, false, null);
        String sql = jdbc.queries.get(0);
        assertTrue(sql.contains("lk.maCoSo=?"));
        assertTrue(sql.contains("kq.maCoSo=lk.maCoSo"));
        assertFalse(sql.contains("COALESCE(p.maKhoa,lk.maKhoa)=?"));
        assertEquals(3, jdbc.params.size());
        assertEquals(1, jdbc.params.get(1));
        assertEquals(Timestamp.valueOf(day.atStartOfDay()), jdbc.params.get(2));
    }

    @Test void oneQueryCombinesOrderAndDetailsWithDepartmentAndDateBounds() {
        var jdbc = new Jdbc();
        var rows = read(jdbc, new PhamViXemDanhSach(1, 4, null), day, day, false, null);
        assertEquals(1, jdbc.queries.size());
        assertTrue(jdbc.queries.get(0).contains("COALESCE(p.maKhoa,lk.maKhoa)=?"));
        assertTrue(jdbc.queries.get(0).contains("cd.thoiGianChiDinh>=?"));
        assertEquals(1, jdbc.params.get(1)); assertEquals(4, jdbc.params.get(2));
        assertEquals(Timestamp.valueOf(day.atStartOfDay()), jdbc.params.get(3));
        assertEquals(Timestamp.valueOf(day.plusDays(1).atStartOfDay()), jdbc.params.get(4));
        assertEquals("BN1", rows.get(0).thongTin().patientCode());
        assertEquals("Dịch vụ", rows.get(0).chiDinh().service());
        assertEquals("Kết luận", rows.get(0).thongTin().conclusion());
    }

    @Test void doctorAndHistoryUseTheirOwnPredicates() {
        var jdbc = new Jdbc();
        read(jdbc, new PhamViXemDanhSach(1, 4, 7), null, null, false, "BN1");
        assertTrue(jdbc.queries.get(0).contains("lk.maBacSi=?"));
        assertTrue(jdbc.queries.get(0).contains("bn.maBenhNhanFormat=?"));
        assertFalse(jdbc.queries.get(0).contains("cd.thoiGianChiDinh>=?"));
        assertEquals(7, jdbc.params.get(2)); assertEquals("BN1", jdbc.params.get(3));
    }

    @Test void releaseDateAndDeletedPatientPreserveLegacyBehavior() {
        var jdbc = new Jdbc(); jdbc.deleted = true;
        var rows = read(jdbc, new PhamViXemDanhSach(1, 4, null), day, day, true, null);
        assertTrue(jdbc.queries.get(0).contains("cd.thoiGianTraKetQua>=?"));
        assertNull(rows.get(0).thongTin());
    }

    @Test void differentFacilityIsRejectedBeforeQuery() {
        var jdbc = new Jdbc();
        var tx = new JdbcGiaoDichQuanLy(jdbc::connection);
        var repo = new DanhSachChanDoanHinhAnhRepository(new JdbcConnectionProvider(tx));
        assertThrows(SecurityException.class, () -> repo.docDanhSach(1, new PhamViXemDanhSach(2, 4, null), day, day, false, null));
        assertTrue(jdbc.queries.isEmpty());
    }

    private List<vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong> read(
            Jdbc jdbc, PhamViXemDanhSach scope, LocalDate from, LocalDate to, boolean release, String patient) {
        var tx = new JdbcGiaoDichQuanLy(jdbc::connection);
        var repo = new DanhSachChanDoanHinhAnhRepository(new JdbcConnectionProvider(tx));
        return tx.inTransaction(() -> {
            try { return KetQua.success(repo.docDanhSach(1, scope, from, to, release, patient)); }
            catch (SQLException ex) { throw new IllegalStateException(ex); }
        }).valueOrThrow();
    }

    private static class Jdbc {
        final List<String> queries = new ArrayList<>();
        final Map<Integer, Object> params = new HashMap<>();
        boolean deleted;
        Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class}, (p,m,a) -> switch(m.getName()) {
                case "prepareStatement" -> { queries.add((String)a[0]); yield statement(); }
                case "setAutoCommit", "commit", "rollback", "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        PreparedStatement statement() {
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{PreparedStatement.class}, (p,m,a) -> switch(m.getName()) {
                case "setInt", "setString", "setTimestamp" -> { params.put((Integer)a[0],a[1]); yield null; }
                case "executeQuery" -> result();
                case "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        ResultSet result() {
            int[] index = {0};
            var fields = Map.of("id", 9, "tenBenhNhan", "A", "tenDichVu", "Dịch vụ", "bacSiChiDinh", "B",
                    "trangThai", "CHO_THUC_HIEN", "maBenhNhanFormat", "BN1", "ketLuan", "Kết luận");
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ResultSet.class}, (p,m,a) -> switch(m.getName()) {
                case "next" -> ++index[0] == 1;
                case "getInt" -> fields.get(a[0]);
                case "getString", "getObject" -> fields.get(a[0]);
                case "getBoolean" -> deleted;
                case "getDate", "getTimestamp", "getBigDecimal" -> null;
                case "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
    }
}
