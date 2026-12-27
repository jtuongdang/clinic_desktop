package vn.clinicmanagement.application.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class LichHenTiepDonDTO {
    private LichHenTiepDonDTO() {}

    public record DatHen(
            Integer idLichHenDangSua, // Mã lịch hẹn đang sửa
            Integer idBenhNhan, // Mã bệnh nhân
            String maBenhNhan, // Mã bệnh nhân hiển thị
            String hoTen, // Họ tên bệnh nhân
            String maGioiTinh, // Mã giới tính
            LocalDate ngaySinh, // Ngày sinh
            String soDienThoai, // Số điện thoại
            String cccd, // Số căn cước công dân
            String diaChi, // Địa chỉ
            String lyDo, // Lý do đặt hẹn
            LocalDateTime thoiDiemBatDau, // Thời gian hẹn
            int idBacSi, // Mã bác sĩ
            String nguon) { } // Nguồn đặt hẹn

    public record LichHen(
            int id, // Mã lịch hẹn
            int idBenhNhan, // Mã bệnh nhân
            String maBenhNhan, // Mã bệnh nhân hiển thị
            String hoTen, // Họ tên bệnh nhân
            LocalDate ngaySinh, // Ngày sinh
            String maGioiTinh, // Mã giới tính
            String soDienThoai, // Số điện thoại
            String cccd, // Số căn cước công dân
            String diaChi, // Địa chỉ
            int idBacSi, // Mã bác sĩ
            int idCoSo, // Mã cơ sở khám
            int idKhoa, // Mã khoa phòng
            LocalDateTime thoiDiemBatDau, // Thời gian hẹn
            String nguon, // Nguồn đặt hẹn
            String trangThai, // Trạng thái lịch hẹn
            String lyDo, // Lý do đặt hẹn
            String tenBacSi, // Tên bác sĩ
            String ghiChuHuy) { } // Ghi chú hủy lịch

    public record TiepDon(
            int idLuotKham, // Mã lượt khám
            int soThuTu) { } // Số thứ tự khám
}
