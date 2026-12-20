package vn.clinicmanagement.domain.repositories;

import vn.clinicmanagement.domain.patient.TienSuBenh;

import java.util.List;
import java.util.Optional;

/**
 * Cổng lưu tiền sử bệnh nhân, thuộc đúng cơ sở và khoa.
 */
public interface ITienSuBenhRepository {
    default List<TienSuBenh> getTienSuTheoBenhNhanDuocPhanCong(int patientId, int facilityId, int doctorId) {
        return List.of();
    }
    List<TienSuBenh> getTienSuTheoBenhNhanTrongPhamVi(int patientId, int facilityId, int departmentId);

    Optional<TienSuBenh> findTienSuHieuLucTheoIdTrongPhamVi(int historyId, int patientId, int facilityId, int departmentId);

    TienSuBenh them(TienSuBenh history);

    /**
     * Chỉ cập nhật dòng đang hoạt động trong đúng phạm vi hiện tại và đúng phiên bản kỳ vọng.
     */
    boolean capNhat(TienSuBenh history, long expectedVersion);
}
