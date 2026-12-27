package vn.clinicmanagement.application.hr.get;

import vn.clinicmanagement.application.hr.dto.NhanVienTongHopDTO;

import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.util.List;

public final class GetNhanVienHandler implements IQueryHandler<GetNhanVienQuery, List<NhanVienTongHopDTO>> {

    private final INhanVienRepository cacNhanVienThanhVien;

    public GetNhanVienHandler(INhanVienRepository employees) {
        this.cacNhanVienThanhVien = employees;
    }

    @Override
    public KetQua<List<NhanVienTongHopDTO>> handle(GetNhanVienQuery query) {
        if (query == null) return KetQua.failure("HR_INVALID", "Bộ lọc nhân viên không hợp lệ.");
        List<NhanVienTongHopDTO> cacTongHop = cacNhanVienThanhVien.getByStatus(query.dangHoatDong()).stream()
                .map(employee -> new NhanVienTongHopDTO(
                        employee.getId(), employee.getMaNhanVien(), employee.getHoTen(),
                        employee.getSoDienThoai(), employee.getEmail(), employee.getMaChucVu(),
                        employee.getUsername(), employee.isHoatDong()))
                .toList();
        return KetQua.success(cacTongHop);
    }
}
