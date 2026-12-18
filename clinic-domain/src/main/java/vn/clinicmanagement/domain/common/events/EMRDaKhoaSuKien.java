package vn.clinicmanagement.domain.common.events;

public class EMRDaKhoaSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maLuotKhamThanhVien;
    private final int maBacSiThanhVien;
    private final String chuKyThanhVien;

    public EMRDaKhoaSuKien(int visitId, int doctorId, String signature) {
        super();
        this.maLuotKhamThanhVien = visitId;
        this.maBacSiThanhVien = doctorId;
        this.chuKyThanhVien = signature;
    }

    public int getVisitId() { return maLuotKhamThanhVien; }
    public int getDoctorId() { return maBacSiThanhVien; }
    public String getSignature() { return chuKyThanhVien; }
}
