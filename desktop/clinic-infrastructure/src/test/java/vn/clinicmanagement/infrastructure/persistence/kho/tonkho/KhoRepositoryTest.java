package vn.clinicmanagement.infrastructure.persistence.kho.tonkho;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiKho;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KhoRepositoryTest {

    @Test
    void searchItemsQueriesActiveItemsAndAttachesTonKho() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Map<String, Object> dongPhanTu = new HashMap<>();
        dongPhanTu.put("id", 7);
        dongPhanTu.put("maItem", "THUOC007");
        dongPhanTu.put("tenItem", "Paracetamol (Mypara 500) 500mg");
        dongPhanTu.put("loaiItem", "THUOC");
        dongPhanTu.put("hoatChat", "Paracetamol");
        dongPhanTu.put("hamLuong", "500mg");
        dongPhanTu.put("donViCoBan", "Viên");
        dongPhanTu.put("quyCachDongGoi", "Hộp 10 vỉ x 10 viên");
        dongPhanTu.put("giaNhapMacDinh", new BigDecimal("150"));
        dongPhanTu.put("giaBanMacDinh", new BigDecimal("210"));
        dongPhanTu.put("tonToiThieu", new BigDecimal("10"));
        dongPhanTu.put("tonToiDa", new BigDecimal("5000"));
        dongPhanTu.put("dangBaoChe", "Viên nén");
        dongPhanTu.put("nuocSanXuat", "Việt Nam");
        dongPhanTu.put("hangSanXuat", "Pharmedic");
        dongPhanTu.put("soDangKy", "VD-12345");
        dongPhanTu.put("hoatDong", true);
        jdbc.cacDongPhanTu = List.of(dongPhanTu);

        Map<String, Object> dongTonKho = new HashMap<>();
        dongTonKho.put("id", 91);
        dongTonKho.put("maKho", 1);
        dongTonKho.put("maItem", 7);
        dongTonKho.put("soLo", "LO-2026-01");
        dongTonKho.put("hanSuDung", Date.valueOf(LocalDate.of(2028, 12, 31)));
        dongTonKho.put("soLuongTon", new BigDecimal("4601"));
        dongTonKho.put("giaNhap", new BigDecimal("150"));
        dongTonKho.put("giaBan", new BigDecimal("210"));
        jdbc.cacDongTonKho = List.of(dongTonKho);
        JdbcGiaoDichQuanLy giaoDich = transactionManager(jdbc.createConnection());
        KhoRepository khoLuuTru = new KhoRepository(new JdbcConnectionProvider(giaoDich));

        List<MatHang> cacPhanTu = giaoDich.inTransaction(() -> KetQua.success(khoLuuTru.findMatHang("Para", true)))
                .getValue().orElseThrow();

        assertEquals(1, cacPhanTu.size());
        MatHang dauTien = cacPhanTu.get(0);
        assertEquals(7, dauTien.getId());
        assertEquals("THUOC007", dauTien.getMaItem());
        assertEquals(LoaiMatHang.THUOC, dauTien.getLoaiItem());
        assertEquals(new BigDecimal("210"), dauTien.getGiaBanMacDinh());
        assertEquals(1, dauTien.getTonKhos().size());
        assertEquals(new BigDecimal("4601"), dauTien.getTonKhos().get(0).getSoLuongTon());
        assertTrue(jdbc.daThucThiCacSql.stream().anyMatch(s -> s.contains("FROM Item WHERE isDeleted = 0")));
        assertTrue(jdbc.daThucThiCacSql.stream().anyMatch(s -> s.contains("FROM TonKho WHERE isDeleted = 0")));
    }

    @Test
    void getKhoByIdMapsKhoLeToLoaiKhoThuoc() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Map<String, Object> dongKho = new HashMap<>();
        dongKho.put("id", 1);
        dongKho.put("maCoSo", 1);
        dongKho.put("tenKho", "Kho Thuốc Ngoại Trú");
        dongKho.put("loaiKho", "KHO_LE");
        dongKho.put("trangThai", "HOAT_DONG");
        dongKho.put("maNguoiPhuTrach", 2);
        jdbc.cacDongKho = List.of(dongKho);
        JdbcGiaoDichQuanLy giaoDich = transactionManager(jdbc.createConnection());
        KhoRepository khoLuuTru = new KhoRepository(new JdbcConnectionProvider(giaoDich));

        Kho kho = giaoDich.inTransaction(() -> KetQua.success(khoLuuTru.findKhoTheoId(1).orElseThrow()))
                .getValue().orElseThrow();

        assertEquals("Kho Thuốc Ngoại Trú", kho.getTenKho());
        assertEquals(LoaiKho.THUOC, kho.getLoaiKho());
        assertEquals(1, kho.getMaCoSo());
    }

    private static JdbcGiaoDichQuanLy transactionManager(Connection connection) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
            Object nhaCungCap = Proxy.newProxyInstance(
                    loaiNhaCungCap.getClassLoader(),
                    new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> connection);
            var hamKhoiTao = JdbcGiaoDichQuanLy.class.getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", ex);
        }
    }

    private static final class SyntheticJdbc {
        private final List<String> daThucThiCacSql = new ArrayList<>();
        private List<Map<String, Object>> cacDongPhanTu = List.of();
        private List<Map<String, Object>> cacDongTonKho = List.of();
        private List<Map<String, Object>> cacDongKho = List.of();

        private Connection createConnection() {
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "close" -> null;
                        case "prepareStatement" -> prepareStatement((String) args[0]);
                        default -> null;
                    });
        }

        private PreparedStatement prepareStatement(String sql) {
            daThucThiCacSql.add(sql);
            List<Map<String, Object>> cacDongTruyVan;
            if (sql.contains("FROM TonKho")) {
                cacDongTruyVan = cacDongTonKho;
            } else if (sql.contains("FROM Kho")) {
                cacDongTruyVan = cacDongKho;
            } else {
                cacDongTruyVan = cacDongPhanTu;
            }
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "executeQuery" -> resultSet(cacDongTruyVan);
                        case "executeUpdate" -> 1;
                        case "close" -> null;
                        default -> null;
                    });
        }

        private ResultSet resultSet(List<Map<String, Object>> rowsToIterate) {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] < rowsToIterate.size();
                        case "getInt" -> {
                            Object val = rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                            yield val instanceof Number n ? n.intValue() : 0;
                        }
                        case "getObject" -> rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                        case "getString" -> {
                            Object val = rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                            yield val != null ? val.toString() : null;
                        }
                        case "getBigDecimal" -> {
                            Object val = rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                            yield val instanceof BigDecimal bd ? bd : null;
                        }
                        case "getDate" -> {
                            Object val = rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                            yield val instanceof Date d ? d : null;
                        }
                        case "getBoolean" -> Boolean.TRUE.equals(rowsToIterate.get(conTro[0]).get(String.valueOf(args[0])));
                        case "close" -> null;
                        default -> null;
                    });
        }
    }
}
