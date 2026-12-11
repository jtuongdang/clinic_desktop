package vn.clinicmanagement.application.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class LichHenTiepDonDuLieu {
    private LichHenTiepDonDuLieu() {}

    public record DatHen(
            Integer editingAppointmentId, Integer patientId, String patientCode, String fullName,
            String genderCode, LocalDate dob, String phone, String cccd, String address,
            String reason, LocalDateTime startAt, int doctorId, String source) { }

    public record LichHen(
            int id, int patientId, String patientCode, String fullName, LocalDate dob, String genderCode,
            String phone, String cccd, String address, int doctorId, int facilityId, int deptId,
            LocalDateTime startAt, String source, String status, String reason,
            String doctorName, String cancellationNote) { }

    public record TiepDon(int visitId, int queueNumber) { }
}
