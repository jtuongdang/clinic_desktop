package vn.clinicmanagement.application.hr.assign;

import java.util.List;

public record AssignNhanVienVaiTroBienNhan(int idNhanVien, List<Integer> dsIdVaiTro) {
    public AssignNhanVienVaiTroBienNhan {
        dsIdVaiTro = List.copyOf(dsIdVaiTro);
    }
}
