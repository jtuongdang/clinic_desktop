package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.inventory.*;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.infrastructure.persistence.donthuoc.DonThuocRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryHamDayDuTest {
    @Test
    void purchaseAndStocktakeSaveHeadersAndDetailsAndReadThemBack() {
        JdbcFixture fixture = new JdbcFixture();
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy(fixture::connection);
        KhoRepository repository = new KhoRepository(new JdbcConnectionProvider(transactions));
        DonDatHang order = new DonDatHang();
        order.setSoDonDatHang("DDH-001");
        order.setMaNhaCungCap(7);
        order.setTongTien(BigDecimal.TEN);
        ChiTietDonDatHang line = new ChiTietDonDatHang();
        line.setMaItem(9);
        line.setSoLuongDat(BigDecimal.ONE);
        line.setDonGia(BigDecimal.TEN);
        order.getChiTiets().add(line);
        assertTrue(transactions.inTransaction(() -> KetQua.success(repository.saveYeuCauMuaHang(order))).isSuccess());
        assertEquals(41, order.getId());
        assertTrue(fixture.sql.stream().anyMatch(s -> s.startsWith("INSERT INTO dbo.ChiTietDonDatHang")));

        fixture.rows.put("SELECT * FROM dbo.DonDatHang", List.of(Map.of(
                "id", 41, "soDonDatHang", "DDH-001", "maNhaCungCap", 7,
                "ngayDat", Timestamp.valueOf(order.getNgayDat()), "tongTien", BigDecimal.TEN,
                "trangThai", "CHO_DUYET", "version", 2L)));
        fixture.rows.put("SELECT * FROM dbo.ChiTietDonDatHang", List.of(Map.of(
                "id", 42, "maItem", 9, "soLuongDat", BigDecimal.ONE,
                "soLuongDaNhan", BigDecimal.ZERO, "donGia", BigDecimal.TEN)));
        DonDatHang loaded = transactions.inTransaction(
                () -> KetQua.success(repository.findYeuCauMuaHangTheoId(41).orElseThrow())).valueOrThrow();
        assertEquals("DDH-001", loaded.getSoDonDatHang());
        assertEquals(1, loaded.getChiTiets().size());
        assertEquals(41, loaded.getChiTiets().get(0).getMaDonDatHang());
        assertEquals(2L, loaded.getVersion());

        KiemKe stocktake = new KiemKe();
        stocktake.setMaKho(3);
        KiemKeDem count = new KiemKeDem();
        count.setMaTonKho(11);
        count.setSoLuongThucTe(BigDecimal.TEN);
        count.setChenhLech(BigDecimal.TEN);
        stocktake.getCounts().add(count);
        assertTrue(transactions.inTransaction(() -> KetQua.success(repository.savePhieuKiemKe(stocktake))).isSuccess());
        fixture.rows.put("SELECT * FROM dbo.KiemKe", List.of(Map.of(
                "id", 41, "maKho", 3, "ngayKiemKe", Timestamp.valueOf(stocktake.getNgayKiemKe()),
                "trangThai", "MOI_TAO", "version", 0L)));
        fixture.rows.put("SELECT * FROM dbo.KiemKeDem", List.of(Map.of(
                "id", 43, "maTonKho", 11, "soLuongSoSach", BigDecimal.ZERO,
                "soLuongThucTe", BigDecimal.TEN, "chenhLech", BigDecimal.TEN)));
        KiemKe loadedCount = transactions.inTransaction(
                () -> KetQua.success(repository.findPhieuKiemKeTheoId(41).orElseThrow())).valueOrThrow();
        assertEquals(11, loadedCount.getCounts().get(0).getMaTonKho());
        assertEquals(BigDecimal.TEN, loadedCount.getCounts().get(0).getSoLuongThucTe());
    }

    @Test
    void failedDetailsRollBackAndStaleUpdateDoesNotReplaceDetails() {
        JdbcFixture fixture = new JdbcFixture();
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy(fixture::connection);
        KhoRepository repository = new KhoRepository(new JdbcConnectionProvider(transactions));
        KiemKe stocktake = new KiemKe();
        stocktake.setMaKho(3);
        stocktake.getCounts().add(new KiemKeDem());
        fixture.failBatch = true;
        assertTrue(transactions.inTransaction(() -> KetQua.success(repository.savePhieuKiemKe(stocktake))).isFailure());
        assertEquals(1, fixture.rollbacks);
        assertNull(stocktake.getId());

        fixture.failBatch = false;
        fixture.stale = true;
        stocktake.setId(41);
        fixture.sql.clear();
        assertTrue(transactions.inTransaction(() -> KetQua.success(repository.savePhieuKiemKe(stocktake))).isFailure());
        assertFalse(fixture.sql.stream().anyMatch(s -> s.startsWith("DELETE")));
        assertEquals(0L, stocktake.getVersion());
    }

    @Test
    void genericListsApplySpecificationPaginationAndRejectInvalidPages() {
        JdbcFixture fixture = new JdbcFixture();
        fixture.rows.put("SELECT id, maLuotKham", List.of(Map.of("id", 3), Map.of("id", 5)));
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy(fixture::connection);
        DonThuocRepository prescriptions = new DonThuocRepository(new JdbcConnectionProvider(transactions));
        transactions.inTransaction(() -> {
            assertEquals(2, prescriptions.getTatCa().size());
            ITieuChiLoc<DonThuoc> spec = criterion(d -> d.getId() == 5);
            assertEquals(1, prescriptions.demTheoTieuChi(spec));
            assertTrue(prescriptions.tonTaiTheoTieuChi(spec));
            var page = prescriptions.getTheoTrang(2, 1, null);
            assertEquals(5, page.getItems().get(0).getId());
            assertEquals(2, page.getTotalCount());
            assertTrue(prescriptions.getTheoTrang(100, 1, null).getItems().isEmpty());
            assertThrows(IllegalArgumentException.class, () -> prescriptions.getTheoTrang(0, 10, null));
            return KetQua.success(null);
        }).valueOrThrow();

        fixture.rows.clear();
        fixture.rows.put("SELECT id, maLuotKham", List.of(Map.of("id", 8), Map.of("id", 10)));
        ChiDinhDichVuRepository services = new ChiDinhDichVuRepository(new JdbcConnectionProvider(transactions));
        assertTrue(transactions.inTransaction(() -> {
            assertEquals(2, services.getTatCa().size());
            assertEquals(1, services.demTheoTieuChi(criterion(d -> d.getId() == 8)));
            assertEquals(10, services.getTheoTrang(2, 1, null).getItems().get(0).getId());
            assertThrows(IllegalArgumentException.class, () -> services.getTheoTrang(1, 0, null));
            return KetQua.success(null);
        }).isSuccess());
    }

    @Test
    void softDeleteUsesVersionAndDoesNotMutateEntityOnConflict() {
        JdbcFixture fixture = new JdbcFixture();
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy(fixture::connection);
        DonThuocRepository prescriptions = new DonThuocRepository(new JdbcConnectionProvider(transactions));
        DonThuoc prescription = new DonThuoc();
        prescription.setId(4);
        prescription.setUpdatedBy(2);
        assertTrue(transactions.inTransaction(() -> {
            prescriptions.xoa(prescription);
            return KetQua.success(null);
        }).isSuccess());
        assertTrue(prescription.isDeleted());
        assertEquals(1L, prescription.getVersion());
        assertEquals(2, prescription.getDeletedBy());

        fixture.stale = true;
        ChiDinhDichVu service = new ChiDinhDichVu();
        service.setId(8);
        ChiDinhDichVuRepository services = new ChiDinhDichVuRepository(new JdbcConnectionProvider(transactions));
        assertTrue(transactions.inTransaction(() -> {
            services.xoa(service);
            return KetQua.success(null);
        }).isFailure());
        assertFalse(service.isDeleted());
        assertEquals(0L, service.getVersion());
    }

    private static <T> ITieuChiLoc<T> criterion(Predicate<T> predicate) {
        return new ITieuChiLoc<>() {
            public boolean isSatisfiedBy(T value) { return predicate.test(value); }
            public Predicate<T> toPredicate() { return predicate; }
        };
    }

    private static final class JdbcFixture {
        final Map<String, List<Map<String, Object>>> rows = new LinkedHashMap<>();
        final List<String> sql = new ArrayList<>();
        boolean failBatch;
        boolean stale;
        int rollbacks;

        Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "prepareStatement" -> statement((String) args[0]);
                        case "rollback" -> { rollbacks++; yield null; }
                        default -> defaultValue(method.getReturnType());
                    });
        }

        PreparedStatement statement(String query) {
            sql.add(query);
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "executeQuery" -> {
                            if (query.contains("OUTPUT INSERTED.id")) {
                                yield result(stale ? List.of() : List.of(Map.of("1", 41)));
                            }
                            yield result(rows.entrySet().stream().sorted(Comparator.comparingInt(
                                            (Map.Entry<String, List<Map<String, Object>>> e) -> e.getKey().length()).reversed())
                                    .filter(e -> query.startsWith(e.getKey()))
                                    .findFirst().map(Map.Entry::getValue).orElse(List.of()));
                        }
                        case "executeUpdate" -> stale ? 0 : 1;
                        case "executeBatch" -> {
                            if (failBatch) throw new SQLException("Detail insert failed");
                            yield new int[]{1};
                        }
                        default -> defaultValue(method.getReturnType());
                    });
        }

        ResultSet result(List<Map<String, Object>> values) {
            int[] position = {-1};
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ResultSet.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("next")) return ++position[0] < values.size();
                        Object value = args == null || args.length == 0 || position[0] < 0
                                ? null : values.get(position[0]).get(String.valueOf(args[0]));
                        return switch (method.getName()) {
                            case "getInt" -> value == null ? 0 : ((Number) value).intValue();
                            case "getLong" -> value == null ? 0L : ((Number) value).longValue();
                            case "getBoolean" -> value != null && (Boolean) value;
                            case "getString" -> value == null ? null : value.toString();
                            case "getObject", "getTimestamp", "getDate", "getBigDecimal" -> value;
                            default -> defaultValue(method.getReturnType());
                        };
                    });
        }

        Object defaultValue(Class<?> type) {
            if (type == boolean.class) return false;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            return null;
        }
    }
}
