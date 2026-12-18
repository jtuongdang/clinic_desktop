package vn.clinicmanagement.application.audit.write;

/** Cong ghi nhat ky kiem toan */
public interface KiemToanWriteConnection {
    // Ghi nhat ky trong giao dich hien tai
    void ghiTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry);

    // Ghi nhat ky bang giao dich rieng
    void ghiDocLap(HeThongKiemToanNhapLieu entry);

    // Ghi kiem toan benh an trong giao dich hien tai
    void ghiBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry);

    // Ghi kiem toan benh an bang giao dich rieng
    void ghiBenhAnDocLap(YTeRecordKiemToanNhapLieu entry);
}
