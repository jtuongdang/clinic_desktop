package vn.clinicmanagement.application.payroll.get;

import vn.clinicmanagement.application.payroll.dto.TienLuongTongHopDTO;

import vn.clinicmanagement.application.common.interfaces.IQuery;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

public record GetTienLuongTheoKyQuery(Integer idKyLuong, Integer thang, Integer nam,
        PhanQuyenNguCanh nguCanhPhanQuyen) implements IQuery<TienLuongTongHopDTO> {
    public GetTienLuongTheoKyQuery(Integer idKyLuong, Integer thang, Integer nam) {
        this(idKyLuong, thang, nam, null);
    }
}
