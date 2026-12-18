package vn.clinicmanagement.application.hr.get;

import vn.clinicmanagement.application.hr.dto.NhanVienTongHopDTO;

import vn.clinicmanagement.application.common.Query;

public record GetNhanVienQuery(Boolean dangHoatDong) implements Query<java.util.List<NhanVienTongHopDTO>> {}
