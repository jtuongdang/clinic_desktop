package vn.clinicmanagement.application.reports;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.Action;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.RecordData;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

final class DocBenhAnDienTuHandlerTest {
    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final PhanQuyenNguCanh DOCTOR = new PhanQuyenNguCanh(10, 2, "DOCTOR", 1, 5, SESSION_ID);
    private static final PhanQuyenNguCanh CASHIER = new PhanQuyenNguCanh(11, 3, "CASHIER", 1, 5, SESSION_ID);

    @Test
    void viewExposesCanLockForCompletedUnlockedVisitAndLockDelegatesWithSignature() {
        var captured = new AtomicReference<KhoaEMRCommand>();
        var handler = new DocBenhAnDienTuHandler(
                (v, f, d) -> v == 42 && f == 1 && d == 5 ? record("HOAN_THANH", false) : null,
                allowAllAuth(DOCTOR), noopAudit(),
                cmd -> {
                    captured.set(cmd);
                    return KetQua.success(new KhoaEMRBienNhan(cmd.visitId(), true, LocalDateTime.now(), cmd.doctorId(), cmd.signature()));
                });

        var view = handler.handle(42, DOCTOR, actor(DOCTOR), Action.VIEW).valueOrThrow();
        assertTrue(view.canLock());

        var locked = handler.lock(42, DOCTOR, actor(DOCTOR));
        assertTrue(locked.isSuccess());
        assertNotNull(captured.get());
        assertEquals(42, captured.get().visitId());
        assertEquals(10, captured.get().doctorId());
        assertTrue(captured.get().signature().startsWith("SIGNED:DOCTOR#10@"));
    }

    @Test
    void lockRejectsNonCompletedAlreadyLockedOutOfScopeAndNonDoctorRole() {
        var handler = new DocBenhAnDienTuHandler(
                (v, f, d) -> switch (v) {
                    case 1 -> record("DANG_KHAM", false);
                    case 2 -> record("HOAN_THANH", true);
                    case 3 -> f == 1 && d == 5 ? record("HOAN_THANH", false) : null;
                    default -> null;
                },
                allowAllAuth(DOCTOR), noopAudit(),
                cmd -> KetQua.success(new KhoaEMRBienNhan(cmd.visitId(), true, LocalDateTime.now(), cmd.doctorId(), cmd.signature())));

        assertEquals("INVALID_STATE", handler.lock(1, DOCTOR, actor(DOCTOR)).getErrorCode().orElseThrow());
        assertEquals("EMR_ALREADY_LOCKED", handler.lock(2, DOCTOR, actor(DOCTOR)).getErrorCode().orElseThrow());
        assertEquals("EMR_NOT_FOUND", handler.lock(99, DOCTOR, actor(DOCTOR)).getErrorCode().orElseThrow());
        assertEquals("AUTHORIZATION_DENIED", handler.lock(3, CASHIER, actor(CASHIER)).getErrorCode().orElseThrow());
    }

    private static RecordData record(String status, boolean locked) {
        var doc = new PhieuInLamSangDuLieu.MedicalRecordData(
                "BN", "BN-1", "1990", "Nam", "", "", "BA-1", "", "", "", "", "", "", "", "Tóm tắt");
        return new RecordData(doc, status, locked, true, "Cơ sở A");
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh ctx) {
        return new KiemToanTacNhanNguCanh(ctx.employeeId(), ctx.roleId(), ctx.roleCode(),
                ctx.facilityId(), ctx.departmentId(), "DESKTOP", UUID.randomUUID());
    }

    private static PhanQuyenDichVu allowAllAuth(PhanQuyenNguCanh ctx) {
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
                (proxy, method, args) -> switch (method.getName()) {
                    case "getById" -> Optional.of(nv);
                    case "getAssignedRoles" -> List.of(role);
                    case "getAssignedWorkScopes" -> List.of(new NhanVienWorkPhamVi(ctx.facilityId(), "A", ctx.departmentId(), "K1"));
                    default -> null;
                });
        var sysRepo = new IHeThongRepository() {
            @Override
            public List<MaTranPhanQuyen> getMatrixByRoleId(int id) {
                MaTranPhanQuyen view = new MaTranPhanQuyen();
                view.setMaVaiTro(ctx.roleId());
                view.setPhanHe("EMR");
                view.setHanhDong(HanhDongQuyen.XEM);
                view.setDuocPhep(true);
                view.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                MaTranPhanQuyen print = new MaTranPhanQuyen();
                print.setMaVaiTro(ctx.roleId());
                print.setPhanHe("EMR");
                print.setHanhDong(HanhDongQuyen.IN);
                print.setDuocPhep(true);
                print.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                return List.of(view, print);
            }

            @Override
            public Optional<String> getSystemParameterValue(String key) {
                return Optional.empty();
            }
        };
        return new PhanQuyenDichVu(id -> Optional.of(session), empRepo, sysRepo);
    }

    private static KiemToanWriteConnection noopAudit() {
        return (KiemToanWriteConnection) Proxy.newProxyInstance(
                KiemToanWriteConnection.class.getClassLoader(), new Class<?>[]{KiemToanWriteConnection.class},
                (proxy, method, args) -> null);
    }
}
