package vn.clinicmanagement.application.billing.get;

import vn.clinicmanagement.application.billing.dto.BenhNhanCongNoDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.util.List;

public record GetBenhNhanCongNoQuery(
        int idBenhNhan,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements IQuery<List<BenhNhanCongNoDTO>> {}
