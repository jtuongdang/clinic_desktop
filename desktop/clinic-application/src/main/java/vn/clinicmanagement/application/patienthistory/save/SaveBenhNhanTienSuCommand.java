package vn.clinicmanagement.application.patienthistory.save;

import vn.clinicmanagement.application.patienthistory.BenhNhanTienSuBienNhan;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;

/** Tạo mới khi `historyId` là `null`; nếu không, cập nhật bằng phiên bản lạc quan được cung cấp. */
public record SaveBenhNhanTienSuCommand(
        int idBenhNhan,
        Integer idTienSu,
        Long phienBanDuKien,
        LoaiTienSu phanLoai,
        String moTa,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<BenhNhanTienSuBienNhan> {
}
