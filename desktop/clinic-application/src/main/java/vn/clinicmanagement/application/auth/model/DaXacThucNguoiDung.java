package vn.clinicmanagement.application.auth.model;

import java.util.List;
import java.util.Objects;

/** Danh tính đã xác thực cùng các lựa chọn phân công bất biến; không tự suy diễn lựa chọn nào. */
public record DaXacThucNguoiDung(int idNguoiDung, String tenTaiKhoan, String hoTen,
                                List<RoleChoice> cacVaiTro, List<WorkScopeChoice> cacPhamViLamViec) {
    public DaXacThucNguoiDung {
        cacVaiTro = List.copyOf(Objects.requireNonNull(cacVaiTro, "roles"));
        cacPhamViLamViec = List.copyOf(Objects.requireNonNull(cacPhamViLamViec, "workScopes"));
        if (cacVaiTro.isEmpty() || cacPhamViLamViec.isEmpty()) {
            throw new IllegalArgumentException("At least one assigned role and work scope are required.");
        }
    }

    public record RoleChoice(int id, String ma, String ten) {
        public RoleChoice {
            if (id <= 0) throw new IllegalArgumentException("Role ID must be positive.");
            Objects.requireNonNull(ma, "code");
            Objects.requireNonNull(ten, "name");
        }

        @Override public String toString() { return ten + " (" + ma + ")"; }
    }

    public record WorkScopeChoice(int idCoSo, String tenCoSo, int idKhoa, String tenKhoa) {
        public WorkScopeChoice {
            if (idCoSo <= 0 || idKhoa <= 0) throw new IllegalArgumentException("Scope IDs must be positive.");
            Objects.requireNonNull(tenCoSo, "facilityName");
            Objects.requireNonNull(tenKhoa, "departmentName");
        }

        @Override public String toString() {
            return tenCoSo + " — " + tenKhoa;
        }
    }
}
