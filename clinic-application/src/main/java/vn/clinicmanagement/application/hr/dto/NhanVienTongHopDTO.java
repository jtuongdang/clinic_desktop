package vn.clinicmanagement.application.hr.dto;

public record NhanVienTongHopDTO(int idNhanVien, String maNhanVien, String hoTen,
                                 String soDienThoai, String thuDienTu, Integer maChucVu,
                                 String tenTaiKhoan, boolean dangHoatDong) {}
