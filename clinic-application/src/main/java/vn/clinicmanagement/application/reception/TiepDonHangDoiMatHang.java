package vn.clinicmanagement.application.reception;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TiepDonHangDoiMatHang(int visitId, int patientId, String patientCode, String patientName,
                                 int roomId, String roomName, int queueNumber,
                                 String queueNumberDisplay, String status, LocalDateTime registeredAt,
                                 LocalDate visitDate) {
    public TiepDonHangDoiMatHang(int visitId, int patientId, String patientCode, String patientName,
                                int roomId, String roomName, int queueNumber, String queueNumberDisplay,
                                String status, LocalDateTime registeredAt) {
        this(visitId, patientId, patientCode, patientName, roomId, roomName, queueNumber,
                queueNumberDisplay, status, registeredAt, null);
    }
}
