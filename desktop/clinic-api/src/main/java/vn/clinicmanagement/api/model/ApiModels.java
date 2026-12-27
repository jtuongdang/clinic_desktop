package vn.clinicmanagement.api.model;

import java.util.List;
import java.util.Map;

/** Các DTO JSON khớp trực tiếp với frontend/src/types.ts. */
public final class ApiModels {
    private ApiModels() {}

    public record DepartmentDto(String id, String name) {}

    public record DoctorDto(
            String id,
            String departmentId,
            String name,
            String title,
            int years,
            String certificate,
            String focus,
            List<Integer> days) {}

    public record PackageDto(
            String id,
            String departmentId,
            String name,
            List<String> items,
            int minutes,
            long price) {}

    public record EquipmentDto(
            String id,
            String name,
            Integer photo,
            String zone,
            String purpose,
            String safety,
            Map<String, String> specs,
            List<List<String>> points) {}

    public record SlotDto(String time, boolean available) {}

    public record AppointmentRequest(
            String departmentId,
            String doctorId,
            String date,
            String packageId,
            String time,
            String payment,
            String email,
            Boolean international,
            String fullName,
            String phone,
            String birthDate,
            String gender,
            String insuranceNumber,
            String reason) {}

    public record AppointmentDto(
            String code,
            String status,
            String cancelReason,
            String departmentId,
            String doctorId,
            String date,
            String packageId,
            String time,
            String payment,
            String email,
            Boolean international,
            String fullName,
            String phone,
            String birthDate,
            String gender,
            String insuranceNumber,
            String reason,
            String departmentName,
            String doctorName) {}

    public record VisitSummaryDto(
            int id,
            String code,
            String date,
            String department,
            String doctor,
            String visitType,
            String status,
            boolean appointmentLinked,
            String diagnosis) {}

    public record DiagnosisDto(String text, boolean primary) {}

    public record PrescriptionItemDto(
            String prescriptionDate,
            String instruction,
            String medicine,
            String strength,
            String dosage,
            String frequency,
            Integer days,
            String route) {}

    public record LabIndicatorDto(
            String name,
            String value,
            String unit,
            String referenceRange,
            String evaluation) {}

    public record ServiceResultDto(
            String service,
            String status,
            String conclusion,
            List<LabIndicatorDto> indicators) {}

    public record VisitDetailDto(
            VisitSummaryDto visit,
            String reason,
            String clinicalSummary,
            String treatmentAdvice,
            String doctorInstructions,
            String followUpDate,
            boolean clinicalReleased,
            List<DiagnosisDto> diagnoses,
            List<PrescriptionItemDto> prescriptions,
            List<ServiceResultDto> serviceResults) {}

    public record CancelRequest(String reason) {}

    public record PatientProfileDto(
            int id,
            String patientCode,
            String fullName,
            String phone,
            String email,
            String birthDate,
            String gender) {}

    public record RegisterRequest(
            String fullName,
            String phone,
            String password,
            String birthDate,
            String gender,
            String email) {}

    /** Patient can update contact/profile fields; phone and identity code stay immutable here. */
    public record ProfileUpdateRequest(
            String fullName,
            String email,
            String birthDate,
            String gender) {}

    public record LoginRequest(String phone, String password) {}

    public record AuthResponse(String token, PatientProfileDto patient) {}

    public record ErrorResponse(String error, String message) {}
}
