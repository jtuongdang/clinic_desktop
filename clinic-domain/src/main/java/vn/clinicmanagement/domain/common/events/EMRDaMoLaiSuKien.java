package vn.clinicmanagement.domain.common.events;

public class EMRDaMoLaiSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maLuotKhamThanhVien;
    private final int maNguoiDuyet;
    private final String lyDoThanhVien;

    public EMRDaMoLaiSuKien(int visitId, int approverId, String reason) {
        super();
        this.maLuotKhamThanhVien = visitId;
        this.maNguoiDuyet = approverId;
        this.lyDoThanhVien = reason;
    }

    public int getVisitId() { return maLuotKhamThanhVien; }
    public int getApproverId() { return maNguoiDuyet; }
    public String getReason() { return lyDoThanhVien; }
}
