package vn.clinicmanagement.application.reception.search;

import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;

public record BenhNhanSearchMatHang(BenhNhan benhNhan, BaoHiem baoHiemMoiNhat) {
    @Override public String toString() {
        return benhNhan.getHoTen() + " · " + benhNhan.getMaBenhNhanFormat()
                + (benhNhan.getDienThoai() == null || benhNhan.getDienThoai().isBlank() ? "" : " · " + benhNhan.getDienThoai());
    }
}
