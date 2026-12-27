package vn.clinicmanagement.application.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Dữ liệu đọc mới từ CSDL để người quản lý kiểm tra và xác nhận chốt kỳ. */
public record KyLuongChotKiemTra(int idKyLuong, String ten, LocalDate ngayBatDau, LocalDate ngayKetThuc,
        int soNhanVien, int soNhanVienDangHoatDong, List<MissingEmployee> nhanVienConThieu,
        BigDecimal tongLuongThucLanh, String maXacNhan) {
    public KyLuongChotKiemTra { nhanVienConThieu = List.copyOf(nhanVienConThieu); }
    public record MissingEmployee(int id, String ma, String hoTen) {}
    public boolean canClose() { return soNhanVien > 0 && nhanVienConThieu.isEmpty(); }
    public boolean closesEarly(LocalDate today) { return today.isBefore(ngayKetThuc); }
}
