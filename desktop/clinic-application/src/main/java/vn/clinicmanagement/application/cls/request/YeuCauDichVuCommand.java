package vn.clinicmanagement.application.cls.request;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.math.BigDecimal;

public record YeuCauDichVuCommand(
        int idLuotKham,
        int idDichVu,
        BigDecimal soLuong,
        Integer idPhong,
        String ghiChuBacSi,
        PhanQuyenNguCanh nguCanhPhien,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<YeuCauDichVuBienNhan> {}
