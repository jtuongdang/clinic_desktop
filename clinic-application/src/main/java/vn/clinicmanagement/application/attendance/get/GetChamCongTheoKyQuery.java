package vn.clinicmanagement.application.attendance.get;

import vn.clinicmanagement.application.attendance.dto.ChamCongTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.time.LocalDate;

/**
 * Truy vấn chấm công của nhân viên theo kỳ hoặc khoảng thời gian.
 */
public record GetChamCongTheoKyQuery(
        int idNhanVien,
        LocalDate ngayBatDau,
        LocalDate ngayKetThuc,
        Integer idKyChamCong,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan
) implements IQuery<ChamCongTongHopDTO> {

    public GetChamCongTheoKyQuery(int employeeId, LocalDate fromDate, LocalDate toDate) {
        this(employeeId, fromDate, toDate, null, null, null);
    }

    public GetChamCongTheoKyQuery(int employeeId, LocalDate fromDate, LocalDate toDate,
                                     PhanQuyenNguCanh authorizationContext) {
        this(employeeId, fromDate, toDate, null, authorizationContext, null);
    }
}
