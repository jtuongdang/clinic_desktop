package vn.clinicmanagement.application.reception.queue;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Dòng dữ liệu lịch sử khám và điều trị của người bệnh tại phân hệ Tiếp Đón.
 */
public record TiepDonLichSuKhamMatHang(
        int idLuotKham,
        int idBenhNhan,
        String tenPhong,
        int soThuTu,
        String soThuTuHienThi,
        String trangThai,
        LocalDateTime thoiDiemDangKy,
        LocalDate ngayTaiKham,
        LocalDate ngayKham,
        String tenBacSi,
        LocalDateTime thoiDiemHoanThanh,
        String lyDo
) {}
