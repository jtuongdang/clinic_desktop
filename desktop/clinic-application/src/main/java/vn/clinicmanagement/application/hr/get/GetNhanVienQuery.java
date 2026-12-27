package vn.clinicmanagement.application.hr.get;

import vn.clinicmanagement.application.hr.dto.NhanVienTongHopDTO;

import vn.clinicmanagement.application.common.interfaces.IQuery;

public record GetNhanVienQuery(Boolean dangHoatDong) implements IQuery<java.util.List<NhanVienTongHopDTO>> {}
