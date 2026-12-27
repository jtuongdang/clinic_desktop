package vn.clinicmanagement.application.examination.queue;

import java.time.LocalDateTime;

/**
 * Dữ liệu một dòng lịch sử lượt khám và điều trị của người bệnh trên màn hình Khám Bệnh.
 */
public record KhamBenhLichSuMatHang(
        int idLuotKham,
        String trangThaiLuotKham,
        LocalDateTime thoiGianNhapVien,
        LocalDateTime thoiGianXuatVien,
        String loaiDangKy,
        String loaiBenTra,
        String tenKhoa,
        String tenPhongKham,
        String soTheBHYT) {
}
