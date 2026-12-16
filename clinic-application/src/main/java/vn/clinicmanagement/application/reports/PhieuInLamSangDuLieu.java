package vn.clinicmanagement.application.reports;

import java.util.List;

public final class PhieuInLamSangDuLieu {
    private PhieuInLamSangDuLieu() {}

    public record MedicalRecordData(
            String patientName,
            String patientCode,
            String birthYear,
            String gender,
            String bhyt,
            String address,
            String recordNumber,
            String reason,
            String illnessHistory,
            String personalHistory,
            String familyHistory,
            String examination,
            String diagnosis,
            String treatmentPlan,
            String summary) {

        public MedicalRecordData(String patientName, String patientCode, String birthYear, String gender,
                                 String bhyt, String address, String recordNumber, String reason, String illnessHistory,
                                 String personalHistory, String familyHistory, String examination,
                                 String diagnosis, String treatmentPlan) {
            this(patientName, patientCode, birthYear, gender, bhyt, address, recordNumber, reason, illnessHistory,
                    personalHistory, familyHistory, examination, diagnosis, treatmentPlan, "");
        }
    }

    public record OrderItem(String group, String name, String quantity, String unit, String notes,
            String department, String subgroup, String queueNumber, String barcode, String location, String performed) {
        public OrderItem(String group, String name, String quantity, String unit, String notes) {
            this(group,name,quantity,unit,notes,group,"","","","","");
        }
    }
    public record ClinicalOrderData(String patientCode, String patientName, String patientBirthYear,
            String patientAge, String patientGender, String patientBhyt, String patientExpiry,
            String patientAddress, String patientDepartment, String patientDiagnosis, String medicalRecordCode,
            String pidCode, String invoiceCode, String daysLeft, String orderDateTime, List<OrderItem> items) {
        public ClinicalOrderData { items = items == null ? List.of() : List.copyOf(items); }
    }
    public record PrescriptionItem(String name, String quantity, String unit, String instructions) {}

    public record PrescriptionData(
            String patientName,
            String patientCode,
            String birthYear,
            String gender,
            String bhyt,
            String diagnosis,
            List<PrescriptionItem> medicines,
            String doctorName) {
        public PrescriptionData {
            medicines = medicines == null ? List.of() : List.copyOf(medicines);
        }
    }

}
