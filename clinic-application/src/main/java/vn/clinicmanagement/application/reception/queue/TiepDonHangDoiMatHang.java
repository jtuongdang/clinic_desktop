package vn.clinicmanagement.application.reception.queue;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TiepDonHangDoiMatHang(int idLuotKham, int idBenhNhan, String maBenhNhan, String tenBenhNhan,
                                 int idPhong, String tenPhong, int soThuTu,
                                 String soThuTuHienThi, String trangThai, LocalDateTime thoiDiemDangKy,
                                 LocalDate ngayKham) {
    public TiepDonHangDoiMatHang(int visitId, int patientId, String patientCode, String patientName,
                                int roomId, String roomName, int queueNumber, String queueNumberDisplay,
                                String status, LocalDateTime registeredAt) {
        this(visitId, patientId, patientCode, patientName, roomId, roomName, queueNumber,
                queueNumberDisplay, status, registeredAt, null);
    }
}
