package vn.clinicmanagement.application.hr.interfaces;

import java.util.List;

public interface IPhanCongVaiTroNhanVienRepository {
    void thayDanhSachIdVaiTro(int employeeId, List<Integer> roleIds);
}
