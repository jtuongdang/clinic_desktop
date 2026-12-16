package vn.clinicmanagement.application.hr;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Cổng đọc kỳ lương và bảng lương trong phân hệ Nhân sự. */
public interface NhanSuLuongPort {

    record PayrollPeriodOption(int id, String name, int month, int year, boolean closed) {
        @Override
        public String toString() {
            return name + (closed ? " (Đã chốt)" : "");
        }
    }

    record PayrollPeriodSummary(
            int id,
            String name,
            int month,
            int year,
            LocalDate fromDate,
            LocalDate toDate,
            boolean closed,
            int employeeCount,
            BigDecimal totalNetSalary
    ) {}

    record PayrollRow(
            int id,
            String maNhanVien,
            String fullName,
            String positionName,
            BigDecimal baseSalary,
            BigDecimal factor,
            BigDecimal allowance,
            BigDecimal examCommission,
            BigDecimal deduction,
            BigDecimal netSalary,
            boolean manualAllowance,
            boolean manualCommission
    ) {}

    List<PayrollPeriodOption> listPayrollPeriods();

    List<PayrollRow> listPayroll(int periodId);

    default List<PayrollPeriodSummary> listPayrollPeriodSummaries() {
        return listPayrollPeriods().stream()
                .map(p -> new PayrollPeriodSummary(
                        p.id(), p.name(), p.month(), p.year(),
                        LocalDate.of(p.year(), p.month(), 1),
                        LocalDate.of(p.year(), p.month(), 1).withDayOfMonth(LocalDate.of(p.year(), p.month(), 1).lengthOfMonth()),
                        p.closed(), 0, BigDecimal.ZERO))
                .toList();
    }
}
