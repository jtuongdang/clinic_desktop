package vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class XetNghiemHangDoiTruyVanTest {
    private static final LocalDate NGAY = LocalDate.of(2026, 12, 20);
    private static final PhanQuyenNguCanh NGU_CANH = new PhanQuyenNguCanh(6, 6, "LAB_TECH", 1, 4, UUID.randomUUID());

    @Test void adminReadsAllDepartmentsWithOneQueryAndKeepsHistoryInTheFacility() {
        var admin = new PhanQuyenNguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var jdbc = new DuLieuJdbc(); var scope = new PhamVi(); scope.toanCoSo = true;
        assertEquals(2, tai(jdbc, scope, admin, 0).size());
        assertEquals(0, scope.lanKiemTraDong);
        assertEquals(3, jdbc.thamSo.size());
        assertEquals(1, jdbc.thamSo.get(1));
        assertEquals(Timestamp.valueOf(NGAY.atStartOfDay()), jdbc.thamSo.get(2));
        assertFalse(jdbc.cacSql.get(0).contains("lk.maKhoa=?"));
        assertTrue(jdbc.cacSql.get(0).contains("rk.maCoSo=lk.maCoSo"));
        var transactions = giaoDich(jdbc.connection());
        var repository = new XetNghiemRepository(true, new JdbcConnectionProvider(transactions), transactions, scope);
        jdbc.thamSo.clear();
        transactions.inTransaction(() -> KetQua.success(repository.getLichSuXetNghiemBenhNhan(admin, 1, "BN1"))).valueOrThrow();
        assertEquals(2, jdbc.thamSo.size());
        assertFalse(jdbc.cacSql.get(1).contains("COALESCE(rp.maKhoa,lk.maKhoa)=?"));
        assertTrue(repository.getLichSuXetNghiemBenhNhan(admin, 2, "BN1").isEmpty());
    }

    @Test void checksScopeOnceAndGroupsCompleteOrdersWithOneReadQuery() {
        var jdbc = new DuLieuJdbc(); var scope = new PhamVi();
        var rows = tai(jdbc, scope, NGU_CANH, 0);
        assertEquals(1, scope.lanLayPhamVi);
        assertEquals(0, scope.lanKiemTraDong);
        assertEquals(1, jdbc.cacSql.size());
        assertEquals(2, rows.size()); assertEquals(2, rows.get(0).xetNghiem().size());
        assertEquals(TrangThaiChiDinhDichVu.DA_LAY_MAU, rows.get(0).statusEnum());
        assertEquals("Kết quả 2", rows.get(0).xetNghiem().get(1).ketQuaDangChu());
        assertFalse(rows.get(0).daThanhToan());
        assertTrue(jdbc.cacSql.get(0).contains("rk.maCoSo=lk.maCoSo"));
        assertTrue(jdbc.cacSql.get(0).contains("rp.isDeleted=0 AND rk.isDeleted=0"));
        assertFalse(jdbc.cacSql.get(0).contains("UPDLOCK"));
        assertEquals(1, jdbc.thamSo.get(1)); assertEquals(4, jdbc.thamSo.get(2));
        assertEquals(4, jdbc.thamSo.get(3));
        assertEquals(Timestamp.valueOf(NGAY.atStartOfDay()), jdbc.thamSo.get(4));
        assertEquals(Timestamp.valueOf(NGAY.plusDays(1).atStartOfDay()), jdbc.thamSo.get(5));
    }

    @Test void customScopesKeepPerOrderPermissionChecks() {
        var jdbc = new DuLieuJdbc(); var scope = new PhamVi(); scope.toiUu = false;
        var rows = tai(jdbc, scope, NGU_CANH, 0);
        assertEquals(3, scope.lanKiemTraDong);
        assertEquals(1, rows.get(0).xetNghiem().size());
        assertEquals(1, rows.get(0).idChiDinh());
        assertEquals(TrangThaiChiDinhDichVu.CHO_THUC_HIEN, rows.get(0).statusEnum());
    }

    @Test void deniedOrMismatchedScopesDoNotReadPatientData() {
        var jdbc = new DuLieuJdbc(); var scope = new PhamVi();
        scope.duocPhep = false;
        assertTrue(tai(jdbc, scope, NGU_CANH, 0).isEmpty());
        assertTrue(jdbc.cacSql.isEmpty());
        scope.duocPhep = true; scope.saiCoSo = true;
        assertTrue(tai(jdbc, scope, NGU_CANH, 0).isEmpty());
        assertTrue(jdbc.cacSql.isEmpty());
    }

    @Test void doctorScopeUsesAssignedDoctorAndDoesNotReuseThePreviousScope() {
        var jdbc = new DuLieuJdbc(); var scope = new PhamVi();
        var doctor = new PhanQuyenNguCanh(8, 2, "DOCTOR", 1, 2, UUID.randomUUID());
        tai(jdbc, scope, doctor, 0);
        assertTrue(jdbc.cacSql.get(0).contains("lk.maBacSi=?"));
        assertEquals(8, jdbc.thamSo.get(2));
        scope.duocPhep = false;
        assertTrue(tai(jdbc, scope, doctor, 0).isEmpty());
        assertEquals(1, jdbc.cacSql.size()); assertEquals(2, scope.lanLayPhamVi);
    }

    @Test void allDateModesKeepTheirOriginalFallbackTimes() {
        for (int mode : List.of(0, 1, 2)) {
            var jdbc = new DuLieuJdbc(); tai(jdbc, new PhamVi(), NGU_CANH, mode);
            String expression = switch (mode) {
                case 1 -> "COALESCE(cd.thoiGianBatDauLayMau, cd.thoiGianThucHien, cd.thoiGianChiDinh)";
                case 2 -> "COALESCE(cd.thoiGianTraKetQua, cd.thoiGianChiDinh)";
                default -> "cd.thoiGianChiDinh";
            };
            assertTrue(jdbc.cacSql.get(0).contains("AND " + expression + " >= ? AND " + expression + " < ?"));
        }
    }

    @Test void productionScopeResolutionRechecksPermissionAndSessionWithoutReadingIndividualOrders() {
        var allowed = new java.util.concurrent.atomic.AtomicBoolean(true);
        var checks = new java.util.concurrent.atomic.AtomicInteger();
        var c = NGU_CANH;
        var employees = (vn.clinicmanagement.domain.repositories.INhanVienRepository) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class[]{vn.clinicmanagement.domain.repositories.INhanVienRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findTheoId" -> {
                        var employee = new vn.clinicmanagement.domain.identity.NhanVien();
                        employee.setId(c.idNhanVien()); employee.setHoatDong(true); yield Optional.of(employee);
                    }
                    case "getVaiTroDaPhanCong" -> {
                        var role = new vn.clinicmanagement.domain.identity.VaiTro();
                        role.setId(c.idVaiTro()); role.setTenVaiTro(c.maVaiTro()); yield List.of(role);
                    }
                    case "getPhamViLamViecDaPhanCong" -> List.of(new vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi(
                            c.idCoSo(), "Cơ sở giả lập", c.idKhoa(), "Khoa giả lập"));
                    default -> throw new AssertionError(m.getName());
                });
        var system = new vn.clinicmanagement.domain.repositories.IHeThongRepository() {
            public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
            public List<vn.clinicmanagement.domain.system.MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id) {
                checks.incrementAndGet();
                var rule = new vn.clinicmanagement.domain.system.MaTranPhanQuyen();
                rule.setMaVaiTro(c.idVaiTro()); rule.setPhanHe("CAN_LAM_SANG");
                rule.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
                rule.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG);
                rule.setDuocPhep(allowed.get()); return List.of(rule);
            }
        };
        var authorization = new vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu(
                session -> c.idPhien().equals(session) ? Optional.of(
                        new vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession(
                                c.idPhien(), c.idNhanVien(), c.idVaiTro(), c.maVaiTro(), c.idCoSo(), c.idKhoa(), true, true, true))
                        : Optional.empty(), employees, system);
        var scope = new vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang(
                new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()), authorization);
        assertEquals(new IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach(1, 4, null),
                scope.getPhamViXemDanhSach(c).orElseThrow());
        assertEquals(1, checks.get());
        allowed.set(false); assertTrue(scope.getPhamViXemDanhSach(c).isEmpty());
        assertEquals(2, checks.get());
        assertTrue(scope.getPhamViXemDanhSach(new PhanQuyenNguCanh(6, 6, "LAB_TECH", 1, 4, UUID.randomUUID())).isEmpty());
        assertEquals(2, checks.get());
    }

    @Test void historyAppliesScopeOnceAndRetainsPerOrderFallbackForCustomScopes() {
        for (boolean optimized : List.of(true, false)) {
            var jdbc = new DuLieuJdbc(); var scope = new PhamVi(); scope.toiUu = optimized;
            var transactions = giaoDich(jdbc.connection());
            var repository = new XetNghiemRepository(true, new JdbcConnectionProvider(transactions), transactions, scope);
            var rows = transactions.inTransaction(() -> KetQua.success(
                    repository.getLichSuXetNghiemBenhNhan(NGU_CANH, 1, "BN-GIA-LAP"))).valueOrThrow();
            assertEquals(optimized ? 3 : 2, rows.size());
            assertEquals(optimized ? 0 : 3, scope.lanKiemTraDong);
            assertEquals(1, scope.lanLayPhamVi); assertEquals(1, jdbc.cacSql.size());
            assertEquals("BN-GIA-LAP", jdbc.thamSo.get(2));
            if (optimized) {
                assertEquals(4, jdbc.thamSo.get(3));
                assertTrue(jdbc.cacSql.get(0).contains("COALESCE(rp.maKhoa,lk.maKhoa)=?"));
                assertTrue(jdbc.cacSql.get(0).contains("rk.maCoSo=lk.maCoSo"));
            }
        }
    }

    @Test void historyRejectsAnotherFacilityBeforeReadingData() {
        var jdbc = new DuLieuJdbc(); var scope = new PhamVi(); var transactions = giaoDich(jdbc.connection());
        var repository = new XetNghiemRepository(true, new JdbcConnectionProvider(transactions), transactions, scope);
        assertTrue(repository.getLichSuXetNghiemBenhNhan(NGU_CANH, 2, "BN-GIA-LAP").isEmpty());
        assertTrue(jdbc.cacSql.isEmpty()); assertEquals(0, scope.lanLayPhamVi);
    }

    private static List<PhieuXetNghiem> tai(DuLieuJdbc jdbc, PhamVi scope, PhanQuyenNguCanh context, int mode) {
        var transactions = giaoDich(jdbc.connection());
        var repository = new XetNghiemRepository(true, new JdbcConnectionProvider(transactions), transactions, scope);
        return transactions.inTransaction(() -> KetQua.success(repository.getDanhSachPhieuXetNghiem(context, NGAY, NGAY, mode))).valueOrThrow();
    }

    private static JdbcGiaoDichQuanLy giaoDich(Connection connection) {
        try {
            var type = Class.forName(JdbcGiaoDichQuanLy.class.getName() + "$ConnectionSupplier");
            var supplier = Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type}, (p, m, args) -> connection);
            var constructor = JdbcGiaoDichQuanLy.class.getDeclaredConstructor(type);
            constructor.setAccessible(true); return constructor.newInstance(supplier);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static class PhamVi implements IKiemTraPhamViGhiCanLamSang {
        boolean toiUu = true, duocPhep = true, saiCoSo, toanCoSo;
        int lanLayPhamVi, lanKiemTraDong;
        public Optional<PhamViXemDanhSach> getPhamViXemDanhSach(PhanQuyenNguCanh c) {
            lanLayPhamVi++;
            return !toiUu || !duocPhep ? Optional.empty() : Optional.of(new PhamViXemDanhSach(
                    saiCoSo ? 2 : c.idCoSo(), c.idKhoa(), "DOCTOR".equals(c.maVaiTro()) ? c.idNhanVien() : null, toanCoSo));
        }
        public boolean coQuyenXem(PhanQuyenNguCanh c) { return duocPhep; }
        public boolean hasQuyenXem(PhanQuyenNguCanh c, int id) { lanKiemTraDong++; return id != 2; }
        public boolean hasQuyenChiDinhDichVu(PhanQuyenNguCanh c, int id, Integer room) { return false; }
        public boolean hasQuyenHuyChiDinhDichVu(PhanQuyenNguCanh c, int id) { return false; }
        public boolean hasQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh c, int id) { return false; }
    }

    private static class DuLieuJdbc {
        final List<String> cacSql = new ArrayList<>();
        final Map<Integer, Object> thamSo = new HashMap<>();
        Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Connection.class}, (p, m, a) -> switch (m.getName()) {
                case "prepareStatement" -> { cacSql.add((String) a[0]); yield statement(); }
                case "setAutoCommit", "commit", "rollback", "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        PreparedStatement statement() {
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{PreparedStatement.class}, (p, m, a) -> switch (m.getName()) {
                case "setInt", "setTimestamp", "setString" -> { thamSo.put((Integer) a[0], a[1]); yield null; }
                case "executeQuery" -> rows();
                case "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
        ResultSet rows() {
            int[] row = {0};
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ResultSet.class}, (p, m, a) -> switch (m.getName()) {
                case "next" -> ++row[0] <= 3;
                case "getInt" -> switch ((String) a[0]) { case "id" -> row[0]; case "maLuotKham" -> row[0] < 3 ? 10 : 11; default -> 0; };
                case "getBigDecimal" -> BigDecimal.ONE;
                case "getString" -> switch ((String) a[0]) {
                    case "trangThai" -> row[0] == 1 ? "CHO_THUC_HIEN" : row[0] == 2 ? "DA_LAY_MAU" : "DA_HUY";
                    case "soBarcode" -> row[0] < 3 ? "H1" : "H3";
                    case "ketQua" -> "Kết quả " + row[0];
                    default -> "Tổng hợp";
                };
                case "getTimestamp" -> Timestamp.valueOf(NGAY.atTime(8, 0));
                case "getDate" -> null;
                case "close" -> null;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }
    }
}
