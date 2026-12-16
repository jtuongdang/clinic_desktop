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
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import java.util.function.Supplier;

/** Đường ghi của màn hình Nhân sự. Kỳ lương hiện dùng chung cho toàn hệ thống. */
public final class GhiKyLuongHandler {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999999999.99");

    private final GhiKyLuongRepository repository;
    private final PhanQuyenDichVu authorization;
    private final KiemToanWriteConnection audit;
    private final TransactionBoundary transactions;

    public GhiKyLuongHandler(GhiKyLuongRepository repository, PhanQuyenDichVu authorization,
                            KiemToanWriteConnection audit, TransactionBoundary transactions) {
        this.repository = repository;
        this.authorization = authorization;
        this.audit = audit;
        this.transactions = transactions;
    }

    public KetQua<Integer> calculate(int month, int year, PhanQuyenNguCanh actor) {
        if (month < 1 || month > 12 || year < 1 || year > 9998) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Tháng hoặc năm của kỳ lương không hợp lệ.");
        }
        return execute(actor, KiemToanHanhDongMa.PAYROLL_CALCULATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                () -> repository.calculate(YearMonth.of(year, month), actor.employeeId()));
    }

    public KetQua<Integer> setClosed(int periodId, boolean closed, PhanQuyenNguCanh actor) {
        if (periodId <= 0) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        }
        var action = closed ? KiemToanHanhDongMa.PAYROLL_PERIOD_LOCKED : KiemToanHanhDongMa.PAYROLL_PERIOD_REOPENED;
        return execute(actor, action, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                () -> repository.setClosed(periodId, closed, actor.employeeId()));
    }

    /** Phụ cấp và thù lao để trống sẽ lấy giá trị tự động theo dữ liệu nguồn. */
    public KetQua<Integer> adjust(int lineId, BigDecimal allowance, BigDecimal commission,
                                  BigDecimal deduction, PhanQuyenNguCanh actor) {
        if (lineId <= 0 || !validOptionalAmount(allowance) || !validOptionalAmount(commission)
                || deduction == null || !validOptionalAmount(deduction)) {
            return KetQua.failure("INVALID_PAYROLL_AMOUNT", "Số tiền phải không âm và có tối đa hai chữ số thập phân.");
        }
        return execute(actor, KiemToanHanhDongMa.PAYROLL_LINE_ADJUSTED, KiemToanTaiNguyenLoai.PAYROLL_LINE,
                () -> repository.adjust(lineId, allowance, commission, deduction, actor.employeeId()));
    }

    public boolean canAccess(PhanQuyenNguCanh actor) {
        return isAdministrator(actor) && authorization.evaluateActiveAssignment(actor).allowed();
    }

    public static boolean isAdministrator(PhanQuyenNguCanh actor) {
        return actor != null && "ADMIN".equalsIgnoreCase(actor.roleCode());
    }

    private KetQua<Integer> execute(PhanQuyenNguCanh actor, KiemToanHanhDongMa action,
                                    KiemToanTaiNguyenLoai resource, Supplier<KetQua<Integer>> operation) {
        if (!isAdministrator(actor)) {
            return denied();
        }
        return transactions.inTransaction(() -> {
            if (!canAccess(actor)) {
                return denied();
            }
            UUID correlation = UUID.randomUUID();
            try {
                var result = operation.get();
                if (result.isSuccess()) {
                    audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(
                            actor.employeeId(), actor.roleId(), actor.roleCode(), actor.facilityId(), actor.departmentId(),
                            action, resource, result.valueOrThrow(), KiemToanKetQua.SUCCESS, null,
                            Instant.now(), "DESKTOP", correlation));
                }
                return result;
            } catch (RuntimeException ex) {
                UngDungThatBaiChanDoanLoi.logUnexpectedFailure(action.name(), "TRANSACTION_FAILED", correlation.toString(), ex);
                throw ex;
            }
        });
    }

    private static KetQua<Integer> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ quản trị viên có phiên và phân công hợp lệ được ghi kỳ lương.");
    }

    private static boolean validOptionalAmount(BigDecimal value) {
        return value == null || value.signum() >= 0 && value.stripTrailingZeros().scale() <= 2
                && value.compareTo(MAX_AMOUNT) <= 0;
    }
}
