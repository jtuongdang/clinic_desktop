package vn.clinicmanagement.domain.common.events;

public class DonThuocDaDuyetSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maDonThuocThanhVien;
    private final int maLuotKhamThanhVien;
    private final int maBacSiThanhVien;

    public DonThuocDaDuyetSuKien(int prescriptionId, int visitId, int doctorId) {
        super();
        this.maDonThuocThanhVien = prescriptionId;
        this.maLuotKhamThanhVien = visitId;
        this.maBacSiThanhVien = doctorId;
    }

    public int getPrescriptionId() { return maDonThuocThanhVien; }
    public int getVisitId() { return maLuotKhamThanhVien; }
    public int getDoctorId() { return maBacSiThanhVien; }
}
