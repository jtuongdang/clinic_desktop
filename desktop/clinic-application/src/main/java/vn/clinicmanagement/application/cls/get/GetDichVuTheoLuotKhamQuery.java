package vn.clinicmanagement.application.cls.get;

import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.util.List;

public record GetDichVuTheoLuotKhamQuery(
        int idLuotKham,
        PhanQuyenNguCanh nguCanhPhien,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements IQuery<List<DichVuYeuCauDTO>> {}
