package vn.clinicmanagement.application.reception.print;
import java.util.Optional;
/** Cổng đọc phiếu trong phạm vi cơ sở và khoa đã xác thực. */
public interface IPhieuDangKyKhamRepository {
    Optional<PhieuDangKyKhamDTO> layPhieuDangKyKhamTheoLuotKham(int visitId, int facilityId, int departmentId);
    default Optional<PhieuDangKyKhamDTO> layPhieuDangKyKhamTheoLuotKhamTaiCoSo(int visitId, int facilityId) {
        return Optional.empty();
    }
}
