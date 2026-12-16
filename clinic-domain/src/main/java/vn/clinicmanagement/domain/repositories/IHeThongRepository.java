package vn.clinicmanagement.domain.repositories;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.system.ThamSoHeThong;
import java.util.List;
import java.util.Optional;

public interface IHeThongRepository {
    List<MaTranPhanQuyen> getMatrixByRoleId(int roleId);
    Optional<String> getSystemParameterValue(String key);

    default List<ThamSoHeThong> getAllSystemParameters() {
        return List.of();
    }

    default void updateSystemParameter(String key, String value, Integer updatedBy) {
    }

    default Optional<String> getFacilityName(int facilityId) {
        return getSystemParameterValue("CLINIC_NAME");
    }

    default void updateFacilityName(int facilityId, String name, Integer updatedBy) {
        updateSystemParameter("CLINIC_NAME", name, updatedBy);
    }
}
