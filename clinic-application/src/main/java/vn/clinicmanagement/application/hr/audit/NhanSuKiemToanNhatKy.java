package vn.clinicmanagement.application.hr.audit;

@FunctionalInterface
public interface NhanSuKiemToanNhatKy {
    void ghiNhatKyNhanSu(NhanSuKiemToanHanhDong action, int actorId, int employeeId);
}
