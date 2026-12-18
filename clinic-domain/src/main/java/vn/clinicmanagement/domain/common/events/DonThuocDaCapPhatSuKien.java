package vn.clinicmanagement.domain.common.events;

public class DonThuocDaCapPhatSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maDonThuocThanhVien;
    private final int maNguoiCapPhat;

    public DonThuocDaCapPhatSuKien(int prescriptionId, int dispenserId) {
        super();
        this.maDonThuocThanhVien = prescriptionId;
        this.maNguoiCapPhat = dispenserId;
    }

    public int getPrescriptionId() { return maDonThuocThanhVien; }
    public int getDispenserId() { return maNguoiCapPhat; }
}
