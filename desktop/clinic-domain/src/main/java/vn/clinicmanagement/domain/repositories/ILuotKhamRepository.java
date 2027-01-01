package vn.clinicmanagement.domain.repositories;
import vn.clinicmanagement.domain.examination.LuotKham;
import java.time.LocalDate;
import java.util.List;

public interface ILuotKhamRepository extends IRepository<LuotKham> {
    /** Lượt khám đã có ít nhất một chẩn đoán. */
    default boolean daCoChanDoan(int visitId) { return true; }
    List<LuotKham> getLuotKhamTheoBacSi(int maBacSi, LocalDate date);
    /** Hủy nguyên tử khi lượt chờ chưa phát sinh khám, chỉ định, đơn thuốc hoặc thu tiền. */
    default boolean huyLuotChuaPhatSinh(int visitId, int facilityId, long expectedVersion, int actorId, String reason) {
        return false;
    }
    int getSoThuTuKeTiep(int maCoSo, int maKhoa, LocalDate date);
}
