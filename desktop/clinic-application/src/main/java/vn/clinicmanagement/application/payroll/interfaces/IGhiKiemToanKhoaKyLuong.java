package vn.clinicmanagement.application.payroll.interfaces;

import vn.clinicmanagement.application.payroll.audit.TienLuongKyDaKhoaKiemToan;

public interface IGhiKiemToanKhoaKyLuong {
    void recordNhatKyKhoaKyLuongDocLap(TienLuongKyDaKhoaKiemToan entry);
}
