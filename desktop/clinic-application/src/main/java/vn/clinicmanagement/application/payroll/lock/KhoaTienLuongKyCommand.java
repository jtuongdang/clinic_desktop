package vn.clinicmanagement.application.payroll.lock;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

public record KhoaTienLuongKyCommand(
        int idKyLuong,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements ICommand<KhoaTienLuongKyBienNhan> {}
