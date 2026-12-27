package vn.clinicmanagement.application.reception.interfaces;

import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import java.util.Optional;
/** Cổng đọc phiếu trong phạm vi cơ sở và khoa đã xác thực. */
public interface IPhieuDangKyKhamRepository {
    Optional<PhieuDangKyKhamDTO> getPhieuDangKyKhamTheoLuotKham(int visitId, int facilityId, int departmentId);
    default Optional<PhieuDangKyKhamDTO> getPhieuDangKyKhamTheoLuotKhamTaiCoSo(int visitId, int facilityId) {
        return Optional.empty();
    }
}
