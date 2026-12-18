package vn.clinicmanagement.application.hr.ports;

import java.util.List;

public interface NhanVienVaiTroPhanCong {
    void replaceRoleIds(int employeeId, List<Integer> roleIds);
}
