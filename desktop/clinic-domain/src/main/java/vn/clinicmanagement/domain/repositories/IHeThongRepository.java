package vn.clinicmanagement.domain.repositories;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.system.ThamSoHeThong;
import java.util.List;
import java.util.Optional;

public interface IHeThongRepository {
    List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId);
    Optional<String> getGiaTriThamSoHeThong(String key);

    default List<ThamSoHeThong> getTatCaThamSoHeThong() {
        return List.of();
    }

    default void updateThamSoHeThong(String key, String value, Integer updatedBy) {
    }

    default Optional<String> getTenCoSo(int facilityId) {
        return getGiaTriThamSoHeThong("CLINIC_NAME");
    }

    default void updateTenCoSo(int facilityId, String name, Integer updatedBy) {
        updateThamSoHeThong("CLINIC_NAME", name, updatedBy);
    }
}
