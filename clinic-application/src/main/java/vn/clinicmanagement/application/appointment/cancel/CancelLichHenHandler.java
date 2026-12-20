package vn.clinicmanagement.application.appointment.cancel;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;

public final class CancelLichHenHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<CancelLichHenCommand, CancelLichHenBienNhan> {
    private final ILichHenRepository cacLichHenThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public CancelLichHenHandler(ILichHenRepository appointments,
                                ITransactionBoundary transactions,
                                IKiemToanWriteRepository audit) {
        this.cacLichHenThanhVien = appointments;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<CancelLichHenBienNhan> handle(CancelLichHenCommand command) {
        if (command == null || command.idLichHen() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin hủy lịch hẹn không hợp lệ.");
        }
        if (command.lyDoHuy() == null || command.lyDoHuy().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Lý do hủy không được để trống.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        KiemToanTacNhanNguCanh nguoiThucHien = command.nguCanhTacNhanKiemToan();
        var phamVi = phamViDuLieu(nguCanh, "LICH_HEN", HanhDongQuyen.HUY);
        if (phamVi.isEmpty() || (nguoiThucHien != null
                && !vn.clinicmanagement.application.authorization.KiemTraQuyen.isSameActor(nguCanh, nguoiThucHien))) {
            return deny(nguCanh, nguoiThucHien);
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            var ketQuaLichHen = cacLichHenThanhVien.findTheoId(command.idLichHen());
            if (ketQuaLichHen.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lịch hẹn.");
            }

            LichHen lichHen = ketQuaLichHen.get();
            if (lichHen.getMaCoSo() != nguCanh.idCoSo()
                    || (phamVi.get() != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO
                            && !java.util.Objects.equals(lichHen.getMaKhoa(), nguCanh.idKhoa()))) return deny(nguCanh, nguoiThucHien);
            try {
                lichHen.cancelLichHen(command.lyDoHuy());
            } catch (IllegalStateException ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }

            cacLichHenThanhVien.capNhat(lichHen);
            appendSuccessAudit(nguoiThucHien, nguCanh, lichHen);
            return KetQua.success(new CancelLichHenBienNhan(lichHen.getId()));
        });
    }

    private KetQua<CancelLichHenBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if ((context != null && context.isValid()) || actor != null) {
            GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép hủy lịch hẹn trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, LichHen appointment) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.PATIENT, appointment.getMaBenhNhan());
    }
}
