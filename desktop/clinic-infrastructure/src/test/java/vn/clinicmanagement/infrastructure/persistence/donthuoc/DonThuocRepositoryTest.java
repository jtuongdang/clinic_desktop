package vn.clinicmanagement.infrastructure.persistence.donthuoc;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DonThuocRepositoryTest {

    @Test
    void getByLuotKhamIdLoadsPrescriptionHeadersAndJoinedMedicineDetails() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        Map<String, Object> dongTieuDe = new HashMap<>();
        dongTieuDe.put("id", 55);
        dongTieuDe.put("maLuotKham", 12);
        dongTieuDe.put("maBacSi", 3);
        dongTieuDe.put("maCoSo", 1);
        dongTieuDe.put("maKhoXuat", 1);
        dongTieuDe.put("ngayKe", Timestamp.valueOf(LocalDateTime.of(2026, 11, 18, 10, 30)));
        dongTieuDe.put("trangThai", "DA_DUYET");
        dongTieuDe.put("ghiChu", "Uống đủ nước");
        dongTieuDe.put("loiDanDonThuoc", "Tái khám sau 3 ngày");
        dongTieuDe.put("version", 1L);
        jdbc.cacDongTieuDe = List.of(dongTieuDe);

        Map<String, Object> dongChiTiet = new HashMap<>();
        dongChiTiet.put("id", 101);
        dongChiTiet.put("maDonThuoc", 55);
        dongChiTiet.put("maItem", 7);
        dongChiTiet.put("soLuongKe", new BigDecimal("10"));
        dongChiTiet.put("soLuongDaXuat", BigDecimal.ZERO);
        dongChiTiet.put("lieuDung", "1 gói/lần");
        dongChiTiet.put("tanSuat", "Ngày 2 lần");
        dongChiTiet.put("soNgay", 5);
        dongChiTiet.put("huongDan", "Uống trước ăn");
        dongChiTiet.put("donGiaKe", new BigDecimal("3357"));
        dongChiTiet.put("duongDung", "Uống");
        dongChiTiet.put("sang", new BigDecimal("1"));
        dongChiTiet.put("trua", BigDecimal.ZERO);
        dongChiTiet.put("chieu", new BigDecimal("1"));
        dongChiTiet.put("toi", BigDecimal.ZERO);
        dongChiTiet.put("itemCode", "THUOC004");
        dongChiTiet.put("itemName", "Gastropulgite 2.5g");
        dongChiTiet.put("itemUnit", "Gói");
        dongChiTiet.put("itemPack", "Hộp 30 gói");
        dongChiTiet.put("itemPrice", new BigDecimal("3357"));
        dongChiTiet.put("itemType", "THUOC");
        jdbc.cacDongChiTietThanhVien2 = List.of(dongChiTiet);
        JdbcGiaoDichQuanLy giaoDich = transactionManager(jdbc.createConnection());
        DonThuocRepository khoLuuTru = new DonThuocRepository(new JdbcConnectionProvider(giaoDich));

        List<DonThuoc> danhSach = giaoDich.inTransaction(() -> KetQua.success(khoLuuTru.getDanhSachDonThuocTheoLuotKham(12)))
                .getValue().orElseThrow();

        assertEquals(1, danhSach.size());
        DonThuoc rx = danhSach.get(0);
        assertEquals(55, rx.getId());
        assertEquals(TrangThaiDonThuoc.DA_DUYET, rx.getTrangThai());
        assertEquals("Uống đủ nước", rx.getGhiChu());
        assertEquals(1, rx.getChiTietDonThuocs().size());
        ChiTietDonThuoc chiTiet = rx.getChiTietDonThuocs().get(0);
        assertEquals("THUOC004", chiTiet.getItem().getMaItem());
        assertEquals("Gastropulgite 2.5g", chiTiet.getItem().getTenItem());
        assertEquals(new BigDecimal("10"), chiTiet.getSoLuongKe());
    }

    @Test
    void addPersistsHeaderAndDetailsAssigningGeneratedIds() {
        SyntheticJdbc jdbc = new SyntheticJdbc();
        jdbc.maKeTiepDaChen = 700;

        DonThuoc rx = new DonThuoc();
        rx.setMaLuotKham(12);
        rx.setMaBacSi(3);
        rx.setMaCoSo(1);
        rx.setMaKhoXuat(1);
        rx.setTrangThai(TrangThaiDonThuoc.DA_DUYET);
        rx.setGhiChu("Đơn mới");

        ChiTietDonThuoc chiTiet = new ChiTietDonThuoc();
        chiTiet.setMaItem(7);
        chiTiet.setSoLuongKe(new BigDecimal("6"));
        chiTiet.setDonGiaKe(new BigDecimal("210"));
        chiTiet.setDuongDung("Uống");
        chiTiet.setHuongDan("Uống sau ăn");
        rx.setChiTietDonThuocs(List.of(chiTiet));
        JdbcGiaoDichQuanLy giaoDich = transactionManager(jdbc.createConnection());
        DonThuocRepository khoLuuTru = new DonThuocRepository(new JdbcConnectionProvider(giaoDich));

        giaoDich.inTransaction(() -> {
            khoLuuTru.them(rx);
            return KetQua.success(rx);
        });

        assertNotNull(rx.getId());
        assertEquals(700, rx.getId());
        assertEquals(700, chiTiet.getMaDonThuoc());
        assertNotNull(chiTiet.getId());
        assertTrue(jdbc.daThucThiCacSql.stream().anyMatch(s -> s.contains("INSERT INTO DonThuoc")));
        assertTrue(jdbc.daThucThiCacSql.stream().anyMatch(s -> s.contains("INSERT INTO ChiTietDonThuoc")));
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
        private List<Map<String, Object>> cacDongTieuDe = List.of();
        private List<Map<String, Object>> cacDongChiTietThanhVien2 = List.of();
        private int maKeTiepDaChen = 100;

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
            boolean laChen = sql.contains("INSERT INTO");
            List<Map<String, Object>> cacDongTruyVan;
            if (laChen) {
                cacDongTruyVan = List.of(Map.of("GENERATED_ID", maKeTiepDaChen++));
            } else if (sql.contains("FROM ChiTietDonThuoc")) {
                cacDongTruyVan = cacDongChiTietThanhVien2;
            } else {
                cacDongTruyVan = cacDongTieuDe;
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
                            Map<String, Object> dong = rowsToIterate.get(conTro[0]);
                            Object val = args[0] instanceof Integer ? dong.get("GENERATED_ID") : dong.get(String.valueOf(args[0]));
                            yield val instanceof Number n ? n.intValue() : 0;
                        }
                        case "getLong" -> {
                            Object val = rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                            yield val instanceof Number n ? n.longValue() : 0L;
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
                        case "getTimestamp" -> {
                            Object val = rowsToIterate.get(conTro[0]).get(String.valueOf(args[0]));
                            yield val instanceof Timestamp ts ? ts : null;
                        }
                        case "close" -> null;
                        default -> null;
                    });
        }
    }
}
