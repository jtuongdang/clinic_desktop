package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ChiTietXetNghiemTruyVanTest {
    @Test void adminDetailsKeepFacilityBoundaryWithoutLoginDepartment() {
        var jdbc = new SyntheticJdbc(); var transactions = transaction(jdbc.connection());
        var reader = new ChiTietXetNghiemTruyVan(new JdbcConnectionProvider(transactions));
        var rows = transactions.inTransaction(() -> KetQua.success(reader.doc(List.of(1),
                new PhamViXemDanhSach(1, 1, null, true)))).valueOrThrow();
        assertEquals(Set.of(1), rows.keySet());
        assertTrue(jdbc.sql.get(0).contains("v.maCoSo=?"));
        assertFalse(jdbc.sql.get(0).contains("COALESCE(p.maKhoa,v.maKhoa)=?"));
        assertEquals(2, jdbc.bindings.get(0).size());
    }
    @Test void readsAllResultsAndSettingsWithTwoQueriesOnTheBorrowedConnection() {
        var jdbc = new SyntheticJdbc(); var transactions = transaction(jdbc.connection());
        var reader = new ChiTietXetNghiemTruyVan(new JdbcConnectionProvider(transactions));
        var rows = transactions.inTransaction(() -> KetQua.success(reader.doc(List.of(2, 1), new PhamViXemDanhSach(1, 4, null)))).valueOrThrow();
        assertEquals(List.of(2, 1), new ArrayList<>(rows.keySet()));
        assertEquals(0, rows.get(2).cacChiSo().size()); assertEquals(2, rows.get(1).cacChiSo().size());
        assertEquals("5.1", rows.get(1).cacChiSo().get(0).getGiaTri());
        assertEquals("Đơn vị giả lập", rows.get(1).cauHinh().donViXetNghiem());
        assertTrue(rows.get(1).cauHinh().khongInPhieuRieng());
        assertEquals("", rows.get(2).cauHinh().donViXetNghiem());
        assertEquals(2, jdbc.sql.size());
        assertTrue(jdbc.sql.get(0).contains("COALESCE(p.maKhoa,v.maKhoa)=?"));
        assertTrue(jdbc.sql.get(0).contains("k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0"));
        assertTrue(jdbc.sql.stream().allMatch(sql -> sql.startsWith("SELECT")));
        assertEquals(1, jdbc.bindings.get(0).get(1)); assertEquals(4, jdbc.bindings.get(0).get(4));
    }

    @Test void doctorReadUsesTheAssignedDoctorPredicate() {
        var jdbc = new SyntheticJdbc(); var transactions = transaction(jdbc.connection());
        var reader = new ChiTietXetNghiemTruyVan(new JdbcConnectionProvider(transactions));
        transactions.inTransaction(() -> KetQua.success(reader.doc(List.of(1), new PhamViXemDanhSach(1, 2, 6)))).valueOrThrow();
        assertTrue(jdbc.sql.get(0).contains("v.maBacSi=?"));
        assertFalse(jdbc.sql.get(0).contains("COALESCE(p.maKhoa"));
        assertEquals(6, jdbc.bindings.get(0).get(3));
    }

    @Test void noAuthorizedOrdersMeansNoResultQuery() {
        var jdbc = new SyntheticJdbc(); jdbc.empty = true;
        var transactions = transaction(jdbc.connection());
        var reader = new ChiTietXetNghiemTruyVan(new JdbcConnectionProvider(transactions));
        assertTrue(transactions.inTransaction(() -> KetQua.success(reader.doc(List.of(1), new PhamViXemDanhSach(2, 4, null)))).valueOrThrow().isEmpty());
        assertEquals(1, jdbc.sql.size());
    }

    private static JdbcGiaoDichQuanLy transaction(Connection connection) {
        try {
            var type = Class.forName(JdbcGiaoDichQuanLy.class.getName() + "$ConnectionSupplier");
            var supplier = Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type}, (p, m, a) -> connection);
            var constructor = JdbcGiaoDichQuanLy.class.getDeclaredConstructor(type); constructor.setAccessible(true);
            return constructor.newInstance(supplier);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static class SyntheticJdbc {
        final List<String> sql = new ArrayList<>(); final List<Map<Integer, Object>> bindings = new ArrayList<>();
        boolean empty;
        Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class}, (p, m, a) -> switch (m.getName()) {
                case "prepareStatement" -> { sql.add((String) a[0]); yield statement(sql.size() == 1); }
                case "setAutoCommit", "commit", "rollback", "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        PreparedStatement statement(boolean config) {
            var params = new HashMap<Integer, Object>(); bindings.add(params);
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{PreparedStatement.class}, (p, m, a) -> switch (m.getName()) {
                case "setInt" -> { params.put((Integer) a[0], a[1]); yield null; }
                case "executeQuery" -> result(config);
                case "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        ResultSet result(boolean config) {
            List<Map<String, Object>> rows = config ? headers() : List.of(
                    Map.of("id", 11, "maChiDinhDichVu", 1, "tenChiSo", "Chỉ số giả lập A", "giaTri", "5.1"),
                    Map.of("id", 12, "maChiDinhDichVu", 1, "tenChiSo", "Chỉ số giả lập B", "giaTri", "6.2"));
            int[] index = {-1};
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ResultSet.class}, (p, m, a) -> switch (m.getName()) {
                case "next" -> ++index[0] < rows.size();
                case "getInt" -> ((Number) rows.get(index[0]).get(a[0])).intValue();
                case "getString" -> (String) rows.get(index[0]).getOrDefault(a[0], "");
                case "getLong" -> 0L;
                case "getTimestamp", "getObject" -> null;
                case "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        List<Map<String, Object>> headers() {
            if (empty) return List.of();
            var first = new HashMap<String, Object>(); first.put("id", 1); first.put("giaTriXml", xml());
            var second = new HashMap<String, Object>(); second.put("id", 2); second.put("giaTriXml", null);
            return List.of(first, second);
        }
        String xml() {
            try {
                var props = new Properties(); props.setProperty("labUnit", "Đơn vị giả lập"); props.setProperty("noSeparateResult", "true");
                var out = new java.io.ByteArrayOutputStream(); props.storeToXML(out, "Giả lập", java.nio.charset.StandardCharsets.UTF_8);
                return out.toString(java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException ex) { throw new AssertionError(ex); }
        }
    }
}
