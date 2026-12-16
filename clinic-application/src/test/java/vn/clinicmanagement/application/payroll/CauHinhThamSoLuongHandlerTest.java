package vn.clinicmanagement.application.payroll;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

final class CauHinhThamSoLuongHandlerTest {
    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final PhanQuyenNguCanh ADMIN = new PhanQuyenNguCanh(1, 1, "ADMIN", 1, 1, SESSION_ID);
    private static final PhanQuyenNguCanh DOCTOR = new PhanQuyenNguCanh(2, 2, "DOCTOR", 1, 1, SESSION_ID);

    @Test
    void adminSavesValidPolicyWithBhxhAndOtAndAudits() {
        var savedCount = new AtomicInteger();
        var auditCount = new AtomicInteger();
        var handler = new CauHinhThamSoLuongHandler(
                repo(savedCount), auth(ADMIN), audit(auditCount), directTx());

        var policy = new CauHinhThamSoLuongDuLieu(
                0, 2, "DOCTOR", 5, "Nội tổng hợp",
                new BigDecimal("45000"), new BigDecimal("26"), new BigDecimal("208"),
                new BigDecimal("1.50"), new BigDecimal("250000"), new BigDecimal("500000"),
                CauHinhThamSoLuongDuLieu.DEFAULT_SOCIAL_INSURANCE_RATE, true);

        var res = handler.save(policy, ADMIN);
        assertTrue(res.isSuccess());
        assertEquals(1, savedCount.get());
        assertEquals(1, auditCount.get());
    }

    @Test
    void rejectsInvalidValuesAndNonAdminRole() {
        var savedCount = new AtomicInteger();
        var handler = new CauHinhThamSoLuongHandler(
                repo(savedCount), auth(ADMIN), audit(new AtomicInteger()), directTx());

        var invalidBhxh = new CauHinhThamSoLuongDuLieu(
                0, null, "", null, "",
                new BigDecimal("30000"), new BigDecimal("26"), new BigDecimal("208"),
                new BigDecimal("1.50"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1.20"), true);
        assertEquals("INVALID_PAYROLL_POLICY", handler.save(invalidBhxh, ADMIN).getErrorCode().orElseThrow());

        var valid = new CauHinhThamSoLuongDuLieu(
                0, null, "", null, "",
                new BigDecimal("30000"), new BigDecimal("26"), new BigDecimal("208"),
                new BigDecimal("1.50"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("0.1050"), true);
        assertEquals("AUTHORIZATION_DENIED", handler.save(valid, DOCTOR).getErrorCode().orElseThrow());
        assertEquals("AUTHORIZATION_DENIED", handler.delete(2, DOCTOR).getErrorCode().orElseThrow());
        assertEquals(0, savedCount.get());
    }

    private static CauHinhThamSoLuongRepository repo(AtomicInteger savedCount) {
        return new CauHinhThamSoLuongRepository() {
            @Override public List<CauHinhThamSoLuongDuLieu> listAll() { return List.of(); }
            @Override public KetQua<Integer> save(CauHinhThamSoLuongDuLieu policy, int actorId) {
                savedCount.incrementAndGet();
                return KetQua.success(policy.id() > 0 ? policy.id() : 9);
            }
            @Override public KetQua<Integer> delete(int id, int actorId) { return KetQua.success(id); }
        };
    }

    private static TransactionBoundary directTx() {
        return new TransactionBoundary() {
            @Override public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> op) { return op.get(); }
        };
    }

    private static KiemToanWriteConnection audit(AtomicInteger counter) {
        return (KiemToanWriteConnection) Proxy.newProxyInstance(
                KiemToanWriteConnection.class.getClassLoader(), new Class<?>[]{KiemToanWriteConnection.class},
                (proxy, method, args) -> {
                    counter.incrementAndGet();
                    return null;
                });
    }

    private static PhanQuyenDichVu auth(PhanQuyenNguCanh ctx) {
        var session = new ActiveSession(ctx.sessionId(), ctx.employeeId(), ctx.roleId(), ctx.roleCode(),
                ctx.facilityId(), ctx.departmentId(), true, true, true);
        var nv = new NhanVien();
        nv.setId(ctx.employeeId());
        nv.setHoatDong(true);
        var role = new VaiTro();
        role.setId(ctx.roleId());
        role.setTenVaiTro(ctx.roleCode());
        var empRepo = (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getById" -> Optional.of(nv);
                    case "getAssignedRoles" -> List.of(role);
                    case "getAssignedWorkScopes" -> List.of(new NhanVienWorkPhamVi(ctx.facilityId(), "A", ctx.departmentId(), "K1"));
                    default -> null;
                });
        var sysRepo = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMatrixByRoleId(int id) { return List.of(); }
            @Override public Optional<String> getSystemParameterValue(String key) { return Optional.empty(); }
        };
        return new PhanQuyenDichVu(id -> Optional.of(session), empRepo, sysRepo);
    }
}
