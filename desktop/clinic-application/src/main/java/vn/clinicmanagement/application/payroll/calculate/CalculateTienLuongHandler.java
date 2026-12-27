package vn.clinicmanagement.application.payroll.calculate;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.domain.payroll.repository.ITienLuongRepository;

import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.math.BigDecimal;
import java.util.Objects;

public final class CalculateTienLuongHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<CalculateTienLuongCommand, CalculateTienLuongBienNhan> {

    // Cong truy cap va luu du lieu bang luong.
    private final ITienLuongRepository bangLuongKhoLuuTru;

    // Cong ghi nhat ky kiem toan sau khi luu bang luong.
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    // Tao handler khong bat buoc ghi nhat ky kiem toan.
    public CalculateTienLuongHandler(ITienLuongRepository payrollRepository) {
        this(payrollRepository, null);
    }

    // Tao handler voi cong luu bang luong va cong kiem toan tuy chon.
    public CalculateTienLuongHandler(ITienLuongRepository payrollRepository, IKiemToanWriteRepository auditWritePort) {
        this.bangLuongKhoLuuTru = Objects.requireNonNull(payrollRepository, "payrollRepository");
        this.congGhiKiemToanThanhVien = auditWritePort;
    }

    // Kiem tra du lieu, tinh thuc linh, luu bang luong va ghi kiem toan neu co.
    @Override
    public KetQua<CalculateTienLuongBienNhan> handle(CalculateTienLuongCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh tính lương không được để trống.");
        }
        if (!duocPhep(command.nguCanhPhanQuyen(), "NHAN_SU", HanhDongQuyen.QUAN_LY_LUONG)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền tính lương.");
        }
        if (command.idKyLuong() <= 0 || command.idNhanVien() <= 0) {
            return KetQua.failure("INVALID_PAYROLL_ID", "Mã kỳ lương và mã nhân viên phải lớn hơn 0.");
        }
        if (!isNonNegative(command.luongCoBan())
                || !isNonNegative(command.heSoLuong())
                || !isNonNegative(command.tongPhuCap())
                || !isNonNegative(command.tongPhiKham())
                || !isNonNegative(command.tongKhoanTru())) {
            return KetQua.failure("INVALID_PAYROLL_AMOUNT", "Các thành phần lương phải được cung cấp và không âm.");
        }

        KyLuong ky2 = bangLuongKhoLuuTru.getKyLuongTheoMa(command.idKyLuong()).orElse(null);
        if (ky2 == null) {
            return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
        }
        if (ky2.isDaChot()) {
            return KetQua.failure("PAYROLL_PERIOD_LOCKED", "Không thể tính lương cho kỳ đã chốt.");
        }

        BigDecimal thucLinhLuong = command.luongCoBan()
                .multiply(command.heSoLuong())
                .add(command.tongPhuCap())
                .add(command.tongPhiKham())
                .subtract(command.tongKhoanTru());

        BangLuong bangLuong = new BangLuong();
        bangLuong.setMaKyLuong(command.idKyLuong());
        bangLuong.setMaNhanVien(command.idNhanVien());
        bangLuong.setLuongCoBan(command.luongCoBan());
        bangLuong.setHeSoLuong(command.heSoLuong());
        bangLuong.setTongPhuCap(command.tongPhuCap());
        bangLuong.setTongThuLaoKham(command.tongPhiKham());
        bangLuong.setTongKhauTru(command.tongKhoanTru());
        bangLuong.setThucLinh(thucLinhLuong);

        BangLuong daLuu = bangLuongKhoLuuTru.saveBangLuong(bangLuong);
        if (daLuu == null) {
            return KetQua.failure("PAYROLL_SAVE_FAILED", "Không thể lưu bảng lương.");
        }
        if (congGhiKiemToanThanhVien != null) {
            HeThongKiemToanNhapLieu banGhi = new HeThongKiemToanNhapLieu(
                    command.idNhanVien(), 1, "HR", 1, 1,
                    KiemToanHanhDongMa.USER_UPDATED, KiemToanTaiNguyenLoai.EMPLOYEE,
                    daLuu.getId(), KiemToanKetQua.SUCCESS, null,
                    java.time.Instant.now(), "DESKTOP", java.util.UUID.randomUUID());
            congGhiKiemToanThanhVien.recordDocLap(banGhi);
        }
        return KetQua.success(new CalculateTienLuongBienNhan(
                daLuu.getId() != null ? daLuu.getId() : 0,
                daLuu.getMaKyLuong(),
                daLuu.getMaNhanVien(),
                daLuu.getLuongCoBan(),
                daLuu.getHeSoLuong(),
                daLuu.getTongPhuCap(),
                daLuu.getTongThuLaoKham(),
                daLuu.getTongKhauTru(),
                daLuu.getThucLinh()));
    }

    // Kiem tra so tien co gia tri va khong nho hon khong.
    private boolean isNonNegative(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) >= 0;
    }
}
