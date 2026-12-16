package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Quản lý bảng cấu hình tham số lương theo vai trò/khoa (chỉ ADMIN được ghi). */
public final class CauHinhThamSoLuongHandler {
    private final CauHinhThamSoLuongRepository repository;
    private final PhanQuyenDichVu authorization;
    private final KiemToanWriteConnection audit;
    private final TransactionBoundary transactions;

    public CauHinhThamSoLuongHandler(CauHinhThamSoLuongRepository repository,
                                     PhanQuyenDichVu authorization,
                                     KiemToanWriteConnection audit,
                                     TransactionBoundary transactions) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    public List<CauHinhThamSoLuongDuLieu> listAll() {
        return repository.listAll();
    }

    public KetQua<Integer> save(CauHinhThamSoLuongDuLieu policy, PhanQuyenNguCanh actor) {
        if (policy == null) {
            return KetQua.failure("INVALID_PAYROLL_POLICY", "Dữ liệu cấu hình tham số lương không hợp lệ.");
        }
        String error = validate(policy);
        if (error != null) {
            return KetQua.failure("INVALID_PAYROLL_POLICY", error);
        }
        if (!canManage(actor)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ quản trị viên mới được chỉnh cấu hình tham số lương.");
        }
        return transactions.inTransaction(() -> {
            if (!canManage(actor)) {
                return KetQua.failure("AUTHORIZATION_DENIED", "Phiên quản trị không còn hợp lệ.");
            }
            var result = repository.save(policy, actor.employeeId());
            if (result.isSuccess()) {
                audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(
                        actor.employeeId(), actor.roleId(), actor.roleCode(), actor.facilityId(), actor.departmentId(),
                        KiemToanHanhDongMa.USER_UPDATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                        result.valueOrThrow(), KiemToanKetQua.SUCCESS, null,
                        Instant.now(), "DESKTOP", UUID.randomUUID()));
            }
            return result;
        });
    }

    public KetQua<Integer> delete(int id, PhanQuyenNguCanh actor) {
        if (id <= 0) {
            return KetQua.failure("INVALID_PAYROLL_POLICY", "Mã cấu hình tham số lương không hợp lệ.");
        }
        if (!canManage(actor)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ quản trị viên mới được xóa cấu hình tham số lương.");
        }
        return transactions.inTransaction(() -> {
            if (!canManage(actor)) {
                return KetQua.failure("AUTHORIZATION_DENIED", "Phiên quản trị không còn hợp lệ.");
            }
            var result = repository.delete(id, actor.employeeId());
            if (result.isSuccess()) {
                audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(
                        actor.employeeId(), actor.roleId(), actor.roleCode(), actor.facilityId(), actor.departmentId(),
                        KiemToanHanhDongMa.USER_UPDATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                        result.valueOrThrow(), KiemToanKetQua.SUCCESS, null,
                        Instant.now(), "DESKTOP", UUID.randomUUID()));
            }
            return result;
        });
    }

    public boolean canManage(PhanQuyenNguCanh actor) {
        return GhiKyLuongHandler.isAdministrator(actor) && authorization.evaluateActiveAssignment(actor).allowed();
    }

    private static String validate(CauHinhThamSoLuongDuLieu p) {
        if (!positive(p.standardWorkDays()) || !positive(p.standardWorkHours())) {
            return "Số ngày công chuẩn và số giờ công chuẩn phải lớn hơn 0.";
        }
        if (!nonNegative(p.examVisitRate()) || !nonNegative(p.overtimeMultiplier())
                || !nonNegative(p.onCallShiftAllowance()) || !nonNegative(p.perfectAttendanceBonus())) {
            return "Đơn giá, hệ số OT, phụ cấp ca trực và thưởng chuyên cần không được âm.";
        }
        if (p.socialInsuranceRate() == null
                || p.socialInsuranceRate().signum() < 0
                || p.socialInsuranceRate().compareTo(BigDecimal.ONE) > 0) {
            return "Tỷ lệ BHXH/BHYT/BHTN phải nằm trong khoảng từ 0% đến 100%.";
        }
        return null;
    }

    private static boolean positive(BigDecimal v) {
        return v != null && v.signum() > 0;
    }

    private static boolean nonNegative(BigDecimal v) {
        return v != null && v.signum() >= 0;
    }
}
