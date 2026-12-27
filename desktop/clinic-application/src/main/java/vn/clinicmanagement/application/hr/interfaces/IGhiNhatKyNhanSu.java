package vn.clinicmanagement.application.hr.interfaces;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;

@FunctionalInterface
public interface IGhiNhatKyNhanSu {
    void recordNhatKyNhanSu(NhanSuKiemToanHanhDong action, int actorId, int employeeId);
}
