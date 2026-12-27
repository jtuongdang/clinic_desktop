package vn.clinicmanagement.application.examination.queue;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Dữ liệu một bệnh nhân trong hàng đợi của màn hình Khám Bệnh (lấy từ bảng LuotKham & BenhNhan).
 */
public record KhamBenhHangDoiMatHang(
        int idBenhNhan,
        String maBenhNhan,
        String hoTen,
        String maGioiTinh,
        LocalDate ngaySinh,
        String diaChi,
        String soDienThoai,
        String danToc,
        String ngheNghiep,
        String quocTich,
        String cccd,
        int idLuotKham,
        String soThuTuHienThi,
        String trangThaiLuotKham,
        String loaiDangKy,
        String loaiBenTra,
        String tenKhoa,
        String tenPhongKham,
        String tenBacSi,
        LocalDateTime thoiGianNhapVien,
        LocalDateTime thoiGianXuatVien,
        String lyDo,
        String soTheBHYT,
        int tyLeBHYT,
        ThongTinXacThuc xacThuc,
        ThongTinHangCho hangCho) {

    public record ThongTinHangCho(int idPhong, int idBacSi, LocalDate ngayKham,
            vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach.UngVien ungVien) {}

    public KhamBenhHangDoiMatHang(int patientId, String patientCode, String fullName, String genderCode,
            LocalDate birthDate, String address, String phone, String ethnicity, String occupation,
            String nationality, String cccd, int visitId, String queueNumberDisplay, String visitStatus,
            String registrationType, String payerType, String departmentName, String clinicRoomName,
            String doctorName, LocalDateTime admissionTime, LocalDateTime dischargeTime, String reason,
            String bhytNumber, int bhytRate) {
        this(patientId, patientCode, fullName, genderCode, birthDate, address, phone, ethnicity, occupation,
                nationality, cccd, visitId, queueNumberDisplay, visitStatus, registrationType, payerType,
                departmentName, clinicRoomName, doctorName, admissionTime, dischargeTime, reason,
                bhytNumber, bhytRate, null);
    }

    public KhamBenhHangDoiMatHang(int patientId, String patientCode, String fullName, String genderCode,
            LocalDate birthDate, String address, String phone, String ethnicity, String occupation,
            String nationality, String cccd, int visitId, String queueNumberDisplay, String visitStatus,
            String registrationType, String payerType, String departmentName, String clinicRoomName,
            String doctorName, LocalDateTime admissionTime, LocalDateTime dischargeTime, String reason,
            String bhytNumber, int bhytRate, ThongTinXacThuc verification) {
        this(patientId,patientCode,fullName,genderCode,birthDate,address,phone,ethnicity,occupation,
                nationality,cccd,visitId,queueNumberDisplay,visitStatus,registrationType,payerType,
                departmentName,clinicRoomName,doctorName,admissionTime,dischargeTime,reason,bhytNumber,
                bhytRate,verification,null);
    }

    /** Thông tin giấy tờ và kết quả đối chiếu đã ghi nhận ở tiếp đón của lượt khám. */
    public record ThongTinXacThuc(String cccd, LocalDate ngayCap, String noiCap, String bhyt,
                                String trangThai, String ghiChu) { }
}
