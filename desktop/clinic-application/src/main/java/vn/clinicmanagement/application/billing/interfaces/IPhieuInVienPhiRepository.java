package vn.clinicmanagement.application.billing.interfaces;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;

public interface IPhieuInVienPhiRepository {
    BillingSlipData getDuLieuInPhieuVienPhi(int maLuotKham);
    BillingSlipData getDuLieuInPhieuVienPhi(int maLuotKham, Integer maCoSo, Integer maKhoa);
}
