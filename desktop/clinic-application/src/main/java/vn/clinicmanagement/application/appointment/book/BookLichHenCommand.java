package vn.clinicmanagement.application.appointment.book;

import vn.clinicmanagement.application.appointment.LichHenBienNhan;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.time.LocalDateTime;

public record BookLichHenCommand(
        int idBenhNhan,
        int idBacSi,
        int idCoSo,
        int idKhoa,
        LocalDateTime gioBatDau,
        LocalDateTime gioKetThuc,
        String lyDo,
        String nguonDatLich,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<LichHenBienNhan> {
}
