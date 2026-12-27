package vn.clinicmanagement.application.attendance.adjust;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Lệnh điều chỉnh thông tin chấm công (check-in, check-out hoặc số giờ công kèm lý do).
 * Chỉ dành cho người có thẩm quyền ADMIN hoặc HR_ADMIN.
 */
public record AdjustChamCongCommand(
        int idChamCong,
        LocalDateTime gioVaoMoi,
        LocalDateTime gioRaMoi,
        BigDecimal soGioLamDaDieuChinh,
        String lyDo,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<AdjustChamCongBienNhan> {

    public AdjustChamCongCommand(int attendanceId,
                                  LocalDateTime newCheckInTime,
                                  LocalDateTime newCheckOutTime,
                                  BigDecimal adjustedWorkHours,
                                  String reason,
                                  PhanQuyenNguCanh authorizationContext) {
        this(attendanceId, newCheckInTime, newCheckOutTime, adjustedWorkHours, reason, authorizationContext, null);
    }
}
