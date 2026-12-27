package vn.clinicmanagement.application.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO tổng hợp kết quả chấm công của nhân viên theo kỳ hoặc khoảng thời gian.
 */
public record ChamCongTongHopDTO(
        int idNhanVien,
        LocalDate ngayBatDau,
        LocalDate ngayKetThuc,
        int tongSoCaTrucTheoLich,
        int soCaTrucDaLam,
        BigDecimal tongSoGioLam,
        BigDecimal tongSoGioDiMuon,
        BigDecimal tongSoGioVeSom,
        int soLanDiMuon,
        int soLanVeSom,
        List<ChamCongRecordDTO> cacBanGhi
) {
    public int getEmployeeId() { return idNhanVien; }
    public LocalDate getFromDate() { return ngayBatDau; }
    public LocalDate getToDate() { return ngayKetThuc; }
    public int getTotalScheduledShifts() { return tongSoCaTrucTheoLich; }
    public int getAttendedShifts() { return soCaTrucDaLam; }
    public BigDecimal getTotalWorkHours() { return tongSoGioLam; }
    public BigDecimal getTotalLateHours() { return tongSoGioDiMuon; }
    public BigDecimal getTotalEarlyLeaveHours() { return tongSoGioVeSom; }
    public int getLateCount() { return soLanDiMuon; }
    public int getEarlyLeaveCount() { return soLanVeSom; }
    public List<ChamCongRecordDTO> getRecords() { return cacBanGhi; }
}
