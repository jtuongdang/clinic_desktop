package vn.clinicmanagement.domain.repositories;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.Objects;

public interface INhanVienRepository extends IRepository<NhanVien> {
    Optional<NhanVien> findTheoTenDangNhap(String username);
    List<NhanVien> getDanhSachBacSiDangHoatDong(int maCoSo);
    List<String> getTenVaiTro(int employeeId);
    List<VaiTro> getVaiTroDaPhanCong(int employeeId);
    List<NhanVienWorkPhamVi> getPhamViLamViecDaPhanCong(int employeeId);
    void recordDangNhapThanhCong(int employeeId, LocalDateTime loginAt);

    default Optional<NhanVien> getByMaNhanVien(String maNhanVien) {
        if (maNhanVien == null) return Optional.empty();
        return getTatCa().stream()
                .filter(employee -> !employee.isDeleted())
                .filter(employee -> maNhanVien.equals(employee.getMaNhanVien()))
                .findFirst();
    }

    default List<NhanVien> getByStatus(Boolean active) {
        return getTatCa().stream()
                .filter(employee -> !employee.isDeleted())
                .filter(employee -> active == null || employee.isHoatDong() == active)
                .toList();
    }

    default boolean usernameExists(String username) {
        if (username == null || username.isBlank()) return false;
        return getTatCa().stream()
                .filter(employee -> !employee.isDeleted())
                .map(NhanVien::getUsername)
                .filter(Objects::nonNull)
                .anyMatch(existing -> existing.toLowerCase(java.util.Locale.ROOT)
                        .equals(username.toLowerCase(java.util.Locale.ROOT)));
    }
}
