package vn.clinicmanagement.application.billing.get;

import vn.clinicmanagement.application.billing.dto.HoaDonDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

public record GetHoaDonTheoLuotKhamQuery(
        int idLuotKham,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements IQuery<HoaDonDTO> {}
