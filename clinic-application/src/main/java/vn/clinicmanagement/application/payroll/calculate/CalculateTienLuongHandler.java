package vn.clinicmanagement.application.payroll.calculate;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.payroll.TienLuongRepository;

import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.math.BigDecimal;
import java.util.Objects;

public final class CalculateTienLuongHandler
        implements CommandHandler<CalculateTienLuongCommand, CalculateTienLuongBienNhan> {

    private final TienLuongRepository payrollRepository;
    private final KiemToanWriteConnection auditWritePort;

    public CalculateTienLuongHandler(TienLuongRepository payrollRepository) {
        this(payrollRepository, null);
    }

    public CalculateTienLuongHandler(TienLuongRepository payrollRepository, KiemToanWriteConnection auditWritePort) {
        this.payrollRepository = Objects.requireNonNull(payrollRepository, "payrollRepository");
        this.auditWritePort = auditWritePort;
    }

    @Override
    public KetQua<CalculateTienLuongBienNhan> handle(CalculateTienLuongCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh tính lương không được để trống.");
        }
        if (command.periodId() <= 0 || command.employeeId() <= 0) {
            return KetQua.failure("INVALID_PAYROLL_ID", "Mã kỳ lương và mã nhân viên phải lớn hơn 0.");
        }
        if (!isNonNegative(command.baseSalary())
                || !isNonNegative(command.salaryCoefficient())
                || !isNonNegative(command.totalAllowances())
                || !isNonNegative(command.totalExaminationFees())
                || !isNonNegative(command.totalDeductions())) {
            return KetQua.failure("INVALID_PAYROLL_AMOUNT", "Các thành phần lương phải được cung cấp và không âm.");
        }

        KyLuong period = payrollRepository.findPeriodById(command.periodId()).orElse(null);
        if (period == null) {
            return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
        }
        if (period.isDaChot()) {
            return KetQua.failure("PAYROLL_PERIOD_LOCKED", "Không thể tính lương cho kỳ đã chốt.");
        }

        BigDecimal netSalary = command.baseSalary()
                .multiply(command.salaryCoefficient())
                .add(command.totalAllowances())
                .add(command.totalExaminationFees())
                .subtract(command.totalDeductions());

        BangLuong payroll = new BangLuong();
        payroll.setMaKyLuong(command.periodId());
        payroll.setMaNhanVien(command.employeeId());
        payroll.setLuongCoBan(command.baseSalary());
        payroll.setHeSoLuong(command.salaryCoefficient());
        payroll.setTongPhuCap(command.totalAllowances());
        payroll.setTongThuLaoKham(command.totalExaminationFees());
        payroll.setTongKhauTru(command.totalDeductions());
        payroll.setThucLinh(netSalary);

        BangLuong saved = payrollRepository.savePayroll(payroll);
        if (saved == null) {
            return KetQua.failure("PAYROLL_SAVE_FAILED", "Không thể lưu bảng lương.");
        }
        if (auditWritePort != null) {
            HeThongKiemToanNhapLieu entry = new HeThongKiemToanNhapLieu(
                    command.employeeId(), 1, "HR", 1, 1,
                    KiemToanHanhDongMa.USER_UPDATED, KiemToanTaiNguyenLoai.EMPLOYEE,
                    saved.getId(), KiemToanKetQua.SUCCESS, null,
                    java.time.Instant.now(), "DESKTOP", java.util.UUID.randomUUID());
            auditWritePort.appendIndependently(entry);
        }
        return KetQua.success(new CalculateTienLuongBienNhan(
                saved.getId() != null ? saved.getId() : 0,
                saved.getMaKyLuong(),
                saved.getMaNhanVien(),
                saved.getLuongCoBan(),
                saved.getHeSoLuong(),
                saved.getTongPhuCap(),
                saved.getTongThuLaoKham(),
                saved.getTongKhauTru(),
                saved.getThucLinh()));
    }

    private boolean isNonNegative(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) >= 0;
    }
}
