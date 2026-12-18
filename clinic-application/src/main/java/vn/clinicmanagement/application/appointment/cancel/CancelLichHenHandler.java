package vn.clinicmanagement.application.appointment.cancel;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;

public final class CancelLichHenHandler
        implements CommandHandler<CancelLichHenCommand, CancelLichHenBienNhan> {
    private final ILichHenRepository cacLichHenThanhVien;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public CancelLichHenHandler(ILichHenRepository appointments, TransactionBoundary transactions,
                                    KiemToanWriteConnection audit) {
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
        if (!isAuthorized(nguCanh)) {
            return deny(nguCanh, nguoiThucHien);
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            var ketQuaLichHen = cacLichHenThanhVien.getById(command.idLichHen());
            if (ketQuaLichHen.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lịch hẹn.");
            }

            LichHen lichHen = ketQuaLichHen.get();
            try {
                lichHen.huyLichHen(command.lyDoHuy());
            } catch (IllegalStateException ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }

            cacLichHenThanhVien.update(lichHen);
            appendSuccessAudit(nguoiThucHien, nguCanh, lichHen);
            return KetQua.success(new CancelLichHenBienNhan(lichHen.getId()));
        });
    }

    private static boolean isAuthorized(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                && ("RECEPTIONIST".equals(context.maVaiTro()) || "ADMIN".equals(context.maVaiTro()));
    }

    private KetQua<CancelLichHenBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if ((context != null && context.isValid()) || actor != null) {
            HandlerKiemToanHoTro.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép hủy lịch hẹn trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, LichHen appointment) {
        HandlerKiemToanHoTro.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.PATIENT, appointment.getMaBenhNhan());
    }
}
