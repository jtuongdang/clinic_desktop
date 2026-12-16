package vn.clinicmanagement.application.audit;

/** Cong ghi nhat ky kiem toan */
public interface KiemToanWriteConnection {
    // Ghi nhat ky trong giao dich hien tai
    void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry);

    // Ghi nhat ky bang giao dich rieng
    void appendIndependently(HeThongKiemToanNhapLieu entry);

    // Ghi kiem toan benh an trong giao dich hien tai
    void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry);

    // Ghi kiem toan benh an bang giao dich rieng
    void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry);
}
