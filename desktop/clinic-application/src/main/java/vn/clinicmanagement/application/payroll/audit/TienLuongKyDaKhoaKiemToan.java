package vn.clinicmanagement.application.payroll.audit;

import java.time.Instant;

public record TienLuongKyDaKhoaKiemToan(
        int idKyLuong,
        int idNhanVienTacDong,
        int idVaiTroTacNhan,
        String maVaiTroTacNhan,
        Instant thoiDiemPhatSinh,
        String maHanhDong) {}
