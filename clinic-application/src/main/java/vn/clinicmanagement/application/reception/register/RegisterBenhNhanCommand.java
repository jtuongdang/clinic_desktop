package vn.clinicmanagement.application.reception.register;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;

import java.util.Objects;

/** Nghiệp vụ tiếp đón: tạo/cập nhật thông tin nhân khẩu học, lưu thẻ bảo hiểm và mở lượt khám hôm nay. */
public record RegisterBenhNhanCommand(
        BenhNhan benhNhan, BaoHiem baoHiem, int idPhong,
        Integer idDichVu,
        String loaiDangKy, String lyDo,
        DoiTuongKham loaiBenTra, boolean uuTien, int nguoiTao,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<DangKyBienNhan> {
    public RegisterBenhNhanCommand(BenhNhan patient, BaoHiem insurance, int roomId,
                                   String registrationType, String reason,
                                   DoiTuongKham payerType, boolean priority, int createdBy,
                                   PhanQuyenNguCanh authorizationContext,
                                   KiemToanTacNhanNguCanh auditActorContext) {
        this(patient, insurance, roomId, null, registrationType, reason, payerType, priority,
                createdBy, authorizationContext, auditActorContext);
    }

    public RegisterBenhNhanCommand {
        Objects.requireNonNull(nguCanhPhanQuyen, "authorizationContext");
        Objects.requireNonNull(nguCanhTacNhanKiemToan, "auditActorContext");
        if (!nguCanhPhanQuyen.isValid()) {
            throw new IllegalArgumentException("A valid authorization context is required.");
        }
        if (nguoiTao != nguCanhPhanQuyen.idNhanVien()) {
            throw new IllegalArgumentException("createdBy must match the authenticated actor.");
        }
        if (nguCanhTacNhanKiemToan.idNhanVien() != nguCanhPhanQuyen.idNhanVien()
                || nguCanhTacNhanKiemToan.idVaiTro() != nguCanhPhanQuyen.idVaiTro()
                || !nguCanhTacNhanKiemToan.maVaiTro().equals(nguCanhPhanQuyen.maVaiTro())
                || nguCanhTacNhanKiemToan.idCoSo() != nguCanhPhanQuyen.idCoSo()
                || nguCanhTacNhanKiemToan.idKhoa() != nguCanhPhanQuyen.idKhoa()) {
            throw new IllegalArgumentException("Audit actor must match the authorization context.");
        }
    }
}
