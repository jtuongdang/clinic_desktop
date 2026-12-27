package vn.clinicmanagement.application.inventory.interfaces;

import java.util.List;

public interface INhaThuocPhieuRepository {
    List<Phieu> getDanhSachPhieuKhoNhaThuoc();

    public record Phieu(int id, String type, String status, String created, String orderDate, String code,
                            String visitCode, String description, String patientOrSource, String department, String warehouse,
                            int warehouseId, Integer prescriptionId, boolean dispensable) {}
}
