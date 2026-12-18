package vn.clinicmanagement.application.payroll.get;

import vn.clinicmanagement.application.payroll.dto.TienLuongTongHopDTO;

import vn.clinicmanagement.application.common.Query;

public record GetTienLuongTheoKyQuery(Integer idKyLuong, Integer thang, Integer nam)
        implements Query<TienLuongTongHopDTO> {}
