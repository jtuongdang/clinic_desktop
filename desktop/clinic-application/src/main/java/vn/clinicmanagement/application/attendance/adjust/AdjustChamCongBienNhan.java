package vn.clinicmanagement.application.attendance.adjust;

import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Biên lai xác nhận kết quả điều chỉnh chấm công.
 */
public record AdjustChamCongBienNhan(
        int idChamCong,
        int maLichLamViec,
        LocalDateTime gioVao,
        LocalDateTime gioRa,
        BigDecimal soGioLam,
        BigDecimal soGioDiMuon,
        BigDecimal soGioVeSom,
        TrangThaiChamCong trangThai,
        String lyDo,
        LocalDateTime thoiDiemDieuChinh
) {
    public int getAttendanceId() { return idChamCong; }
    public int getMaLichLamViec() { return maLichLamViec; }
    public LocalDateTime getCheckInTime() { return gioVao; }
    public LocalDateTime getCheckOutTime() { return gioRa; }
    public BigDecimal getSoGioLam() { return soGioLam; }
    public BigDecimal getSoGioDiMuon() { return soGioDiMuon; }
    public BigDecimal getSoGioVeSom() { return soGioVeSom; }
    public TrangThaiChamCong getTrangThai() { return trangThai; }
    public String getReason() { return lyDo; }
    public LocalDateTime getAdjustedAt() { return thoiDiemDieuChinh; }
}
