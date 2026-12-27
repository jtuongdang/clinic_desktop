package vn.clinicmanagement.application.hr.handler;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.DepartmentOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.RoleOption;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

/** Quản lý phân công với phạm vi cơ sở của phiên hiện tại. */
public final class PhanCongNhanVienHandler extends BoXuLyCoPhanQuyen {
    private final INhanSuRepository data;

    public record PhanCong(int employeeId, List<Integer> roles, List<Integer> departments, boolean active) {
        public PhanCong(int employeeId, List<Integer> roles, List<Integer> departments) {
            this(employeeId, roles, departments, true);
        }
        public PhanCong {
            roles = List.copyOf(roles);
            departments = List.copyOf(departments);
        }
    }

    public PhanCongNhanVienHandler(INhanSuRepository data) {
        this.data = Objects.requireNonNull(data);
    }

    private int facility() {
        var context = yeuCauQuyen("HE_THONG", HanhDongQuyen.QUAN_LY_PHAN_QUYEN);
        yeuCauQuyen("NHAN_SU", HanhDongQuyen.XEM);
        return context.idCoSo();
    }

    public List<EmployeeRow> employees() { return data.getDanhSachNhanVien(facility()); }
    public List<RoleOption> roles() { facility(); return data.getDanhSachVaiTro(); }
    public List<DepartmentOption> departments() { return data.getDanhSachKhoaPhong(facility()); }

    public PhanCong load(int employeeId) {
        int facility = facility();
        if (!data.isNhanVienTrongCoSo(employeeId, facility)) throw new SecurityException("Nhân viên ngoài cơ sở.");
        var employee = data.getChiTietHoSoNhanVien(employeeId);
        if (employee == null) throw new IllegalArgumentException("Không tìm thấy nhân viên.");
        Set<Integer> local = data.getDanhSachKhoaPhong(facility).stream()
                .map(DepartmentOption::id).collect(Collectors.toSet());
        return new PhanCong(employeeId, employee.dsIdVaiTro(),
                employee.dsIdKhoa().stream().filter(local::contains).toList(), employee.hoatDong());
    }

    public List<String> warehouses(int employeeId, int departmentId) {
        var assignment = load(employeeId);
        if (!assignment.departments().contains(departmentId))
            throw new SecurityException("Khoa này chưa được phân công cho nhân viên.");
        return data.getTenKhoDuocGiao(employeeId, facility(), departmentId);
    }

    public void save(PhanCong before, List<Integer> roles, List<Integer> departments, String reason) {
        Objects.requireNonNull(before);
        int facility = facility();
        var context = yeuCauQuyen("NHAN_SU", HanhDongQuyen.SUA);
        data.savePhanCong(before.employeeId(), facility, context.idNhanVien(),
                before.roles(), before.departments(), roles, departments, LyDoPhanQuyen.kiemTra(reason));
    }
}
