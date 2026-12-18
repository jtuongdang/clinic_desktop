package vn.clinicmanagement.domain.common.events;

public class LuotKhamDaHoanTatSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maLuotKhamThanhVien;
    private final int maBenhNhanThanhVien2;
    private final int maBacSiThanhVien;

    public LuotKhamDaHoanTatSuKien(int visitId, int patientId, int doctorId) {
        super();
        this.maLuotKhamThanhVien = visitId;
        this.maBenhNhanThanhVien2 = patientId;
        this.maBacSiThanhVien = doctorId;
    }

    public int getVisitId() { return maLuotKhamThanhVien; }
    public int getPatientId() { return maBenhNhanThanhVien2; }
    public int getDoctorId() { return maBacSiThanhVien; }
}
