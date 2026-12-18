package vn.clinicmanagement.domain.common.events;

public class DonThuocDaHuySuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maDonThuocThanhVien;
    private final String lyDoThanhVien;

    public DonThuocDaHuySuKien(int prescriptionId, String reason) {
        super();
        this.maDonThuocThanhVien = prescriptionId;
        this.lyDoThanhVien = reason;
    }

    public int getPrescriptionId() { return maDonThuocThanhVien; }
    public String getReason() { return lyDoThanhVien; }
}
