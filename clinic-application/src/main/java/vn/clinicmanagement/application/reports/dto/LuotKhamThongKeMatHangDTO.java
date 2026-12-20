package vn.clinicmanagement.application.reports.dto;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * DTO chi tiết thống kê lượt khám theo khoa/phòng hoặc chỉ tiêu (RPT-01).
 * Hỗ trợ hiển thị trên bảng phân tích và ánh xạ 7 cột chuẩn của ClinicReportPanel.
 */
public class LuotKhamThongKeMatHangDTO {

    private final int stt;
    private final int maKhoaThanhVien;
    private final String tenKhoaThanhVien;
    private final Integer maPhongThanhVien;
    private final String tenPhongThanhVien;
    private final long tongCacLuotKhamThanhVien;
    private final long daHoanTatCacLuotKham;
    private final long dangChoCacLuotKham;
    private final long inTienDoCacLuotKham;
    private final long daHuyCacLuotKham;
    private final double tyLeHoanTatThanhVien;
    private final long truocCacLuotKham;
    private final Double tyLeTangTruong;
    private final String ghiChuThanhVien;

    public LuotKhamThongKeMatHangDTO(int stt, int departmentId, String departmentName,
                                  Integer roomId, String roomName,
                                  long totalVisits, long completedVisits, long waitingVisits,
                                  long inProgressVisits, long cancelledVisits,
                                  double completionRate, long previousVisits,
                                  Double growthRate, String note) {
        this.stt = stt;
        this.maKhoaThanhVien = departmentId;
        this.tenKhoaThanhVien = departmentName != null ? departmentName : "";
        this.maPhongThanhVien = roomId;
        this.tenPhongThanhVien = roomName != null ? roomName : "";
        this.tongCacLuotKhamThanhVien = totalVisits;
        this.daHoanTatCacLuotKham = completedVisits;
        this.dangChoCacLuotKham = waitingVisits;
        this.inTienDoCacLuotKham = inProgressVisits;
        this.daHuyCacLuotKham = cancelledVisits;
        this.tyLeHoanTatThanhVien = completionRate;
        this.truocCacLuotKham = previousVisits;
        this.tyLeTangTruong = growthRate;
        this.ghiChuThanhVien = note != null ? note : "";
    }

    public LuotKhamThongKeMatHangDTO(int stt, int departmentId, String departmentName,
                                  long totalVisits, long completedVisits, long waitingVisits,
                                  long inProgressVisits, long cancelledVisits,
                                  double completionRate, String note) {
        this(stt, departmentId, departmentName, null, null, totalVisits, completedVisits,
                waitingVisits, inProgressVisits, cancelledVisits, completionRate, 0L, null, note);
    }

    public int getStt() { return stt; }
    public int stt() { return stt; }

    public int getDepartmentId() { return maKhoaThanhVien; }
    public int departmentId() { return maKhoaThanhVien; }

    public String getDepartmentName() { return tenKhoaThanhVien; }
    public String departmentName() { return tenKhoaThanhVien; }

    public Integer getRoomId() { return maPhongThanhVien; }
    public Integer roomId() { return maPhongThanhVien; }

    public String getRoomName() { return tenPhongThanhVien; }
    public String roomName() { return tenPhongThanhVien; }

    public long getTotalVisits() { return tongCacLuotKhamThanhVien; }
    public long totalVisits() { return tongCacLuotKhamThanhVien; }

    public long getCompletedVisits() { return daHoanTatCacLuotKham; }
    public long completedVisits() { return daHoanTatCacLuotKham; }

    public long getWaitingVisits() { return dangChoCacLuotKham; }
    public long waitingVisits() { return dangChoCacLuotKham; }

    public long getInProgressVisits() { return inTienDoCacLuotKham; }
    public long printProgressVisits() { return inTienDoCacLuotKham; }

    public long getCancelledVisits() { return daHuyCacLuotKham; }
    public long cancelledVisits() { return daHuyCacLuotKham; }

    public double getCompletionRate() { return tyLeHoanTatThanhVien; }
    public double completionRate() { return tyLeHoanTatThanhVien; }

    public long getPreviousVisits() { return truocCacLuotKham; }
    public long previousVisits() { return truocCacLuotKham; }

    public Double getGrowthRate() { return tyLeTangTruong; }
    public Double growthRate() { return tyLeTangTruong; }

    public String getNote() { return ghiChuThanhVien; }
    public String note() { return ghiChuThanhVien; }

    /**
     * Chuyển đổi thành hàng 7 cột tương thích với ClinicReportPanel:
     * {"STT", "Chỉ Tiêu / Hạng Mục", "Đơn Vị Tính", "Kỳ Trước", "Kỳ Này", "Tăng/Giảm (%)", "Ghi Chú"}
     */
    public Object[] toTableRow(int rowIndex) {
        NumberFormat fmt = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        String tenDich = tenKhoaThanhVien;
        if (tenPhongThanhVien != null && !tenPhongThanhVien.isBlank()) {
            tenDich += " - " + tenPhongThanhVien;
        }
        String tangTruongChuoi = tyLeTangTruong != null ? String.format(Locale.ROOT, "%+.1f%%", tyLeTangTruong) : "-";
        String ghiChuChuoi = String.format(Locale.ROOT, "Hoàn tất: %d (%.1f%%) | Chờ: %d | Hủy: %d",
                daHoanTatCacLuotKham, tyLeHoanTatThanhVien, dangChoCacLuotKham, daHuyCacLuotKham);
        if (ghiChuThanhVien != null && !ghiChuThanhVien.isBlank()) {
            ghiChuChuoi = ghiChuThanhVien + " (" + ghiChuChuoi + ")";
        }

        return new Object[] {
                String.valueOf(rowIndex),
                tenDich,
                "Lượt",
                truocCacLuotKham > 0 ? fmt.format(truocCacLuotKham) : "-",
                fmt.format(tongCacLuotKhamThanhVien),
                tangTruongChuoi,
                ghiChuChuoi
        };
    }
}
