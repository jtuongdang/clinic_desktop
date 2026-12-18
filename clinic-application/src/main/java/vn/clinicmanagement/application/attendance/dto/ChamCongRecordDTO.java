package vn.clinicmanagement.application.attendance.dto;

import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO chi tiết một lượt chấm công của nhân viên.
 */
public record ChamCongRecordDTO(
        int idChamCong,
        int maLichLamViec,
        int maCaTruc,
        String tenCa,
        LocalDate ngayLamViec,
        LocalDateTime gioVao,
        LocalDateTime gioRa,
        BigDecimal soGioLam,
        BigDecimal soGioDiMuon,
        BigDecimal soGioVeSom,
        TrangThaiChamCong trangThai
) {
    public int getAttendanceId() { return idChamCong; }
    public int getMaLichLamViec() { return maLichLamViec; }
    public int getMaCaTruc() { return maCaTruc; }
    public String getTenCa() { return tenCa; }
    public LocalDate getNgayLamViec() { return ngayLamViec; }
    public LocalDateTime getCheckInTime() { return gioVao; }
    public LocalDateTime getCheckOutTime() { return gioRa; }
    public BigDecimal getSoGioLam() { return soGioLam; }
    public BigDecimal getSoGioDiMuon() { return soGioDiMuon; }
    public BigDecimal getSoGioVeSom() { return soGioVeSom; }
    public TrangThaiChamCong getTrangThai() { return trangThai; }
}
