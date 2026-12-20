package vn.clinicmanagement.application.audit.interfaces;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

/** Cong ghi nhat ky kiem toan */
public interface IKiemToanWriteRepository {
    // Ghi nhat ky trong giao dich hien tai
    void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry);

    // Ghi nhat ky bang giao dich rieng
    void recordDocLap(HeThongKiemToanNhapLieu entry);

    /** Giu du tung ban ghi khi tai danh sach, cho phep dung chung ket noi doc lap. */
    default void recordNhieuDocLap(java.util.List<HeThongKiemToanNhapLieu> entries) {
        entries.forEach(this::recordDocLap);
    }

    // Ghi kiem toan benh an trong giao dich hien tai
    void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry);

    // Ghi kiem toan benh an bang giao dich rieng
    void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry);
}
