package vn.clinicmanagement.application.billing.handler;

import java.util.Objects;

import vn.clinicmanagement.application.billing.interfaces.IPhieuInVienPhiRepository;
import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;

public final class PhieuInVienPhiHandler {
    private final IPhieuInVienPhiRepository duLieu;

    public PhieuInVienPhiHandler(IPhieuInVienPhiRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay du lieu in phieu vien phi
    public BillingSlipData getDuLieuInPhieuVienPhi(int maLuotKham) {
        return duLieu.getDuLieuInPhieuVienPhi(maLuotKham);
    }

    // Lay du lieu in phieu vien phi
    public BillingSlipData getDuLieuInPhieuVienPhi(int maLuotKham, Integer maCoSo, Integer maKhoa) {
        return duLieu.getDuLieuInPhieuVienPhi(maLuotKham, maCoSo, maKhoa);
    }

}
