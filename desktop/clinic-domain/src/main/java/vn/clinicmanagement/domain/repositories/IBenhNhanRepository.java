package vn.clinicmanagement.domain.repositories;
import vn.clinicmanagement.domain.patient.BenhNhan;
import java.util.List;
import java.util.Optional;

public interface IBenhNhanRepository extends IRepository<BenhNhan> {
    default Optional<BenhNhan> findTheoIdTrongCoSo(int patientId, int facilityId) { return Optional.empty(); }
    /**
     * Mọi dị ứng đã biết của bệnh nhân, kể cả do khoa khác hoặc lượt khám trước ghi. Cố ý không giới hạn theo phạm vi
     * khoa: bỏ sót một dị ứng nguy hiểm hơn là cho bác sĩ kê đơn biết nó.
     */
    default List<String> getDiUngDaBiet(int patientId) { return List.of(); }
    default boolean isBenhNhanCuaBacSi(int patientId, int facilityId, int doctorId) { return false; }
    default List<BenhNhan> findBenhNhanTrongCoSo(String keyword, int facilityId, int limit) { return List.of(); }
    default List<BenhNhan> findBenhNhanTheoPhanCong(String keyword, int facilityId, int departmentId,
            int employeeId, String role, int limit) { return List.of(); }
    Optional<BenhNhan> findTheoCCCD(String cccd);
    default Optional<BenhNhan> findTheoIdTrongPhamVi(int patientId, int facilityId, int departmentId) {
        return Optional.empty();
    }
    default Optional<BenhNhan> findTheoCCCDTrongPhamVi(String cccd, int facilityId, int departmentId) {
        return Optional.empty();
    }
    Optional<BenhNhan> findTheoSoDienThoai(String phone);
    List<BenhNhan> findKiem(String keyword);
    List<BenhNhan> findBenhNhanTrongPhamVi(String keyword, int facilityId, int departmentId, int limit);
}
