package vn.clinicmanagement.domain.common.events;

public class BenhNhanDaDangKySuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maBenhNhanThanhVien2;
    private final String cccd;
    private final String hoTenThanhVien;

    public BenhNhanDaDangKySuKien(int patientId, String cccd, String fullName) {
        super();
        this.maBenhNhanThanhVien2 = patientId;
        this.cccd = cccd;
        this.hoTenThanhVien = fullName;
    }

    public int getPatientId() { return maBenhNhanThanhVien2; }
    public String getCccd() { return cccd; }
    public String getFullName() { return hoTenThanhVien; }
}
