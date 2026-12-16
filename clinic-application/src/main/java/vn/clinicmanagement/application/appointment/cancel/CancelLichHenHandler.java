package vn.clinicmanagement.application.appointment.cancel;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;

public final class CancelLichHenHandler
        implements CommandHandler<CancelLichHenCommand, CancelLichHenBienNhan> {
    private final ILichHenRepository appointments;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public CancelLichHenHandler(ILichHenRepository appointments, TransactionBoundary transactions,
                                    KiemToanWriteConnection audit) {
        this.appointments = appointments;
        this.transactions = transactions;
        this.audit = audit;
    }

    @Override
    public KetQua<CancelLichHenBienNhan> handle(CancelLichHenCommand command) {
        if (command == null || command.appointmentId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin hủy lịch hẹn không hợp lệ.");
        }
        if (command.cancellationReason() == null || command.cancellationReason().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Lý do hủy không được để trống.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        KiemToanTacNhanNguCanh actor = command.auditActorContext();
        if (!isAuthorized(context)) {
            return deny(context, actor);
        }

        return transactions.inTransaction(() -> {
            var appointmentResult = appointments.getById(command.appointmentId());
            if (appointmentResult.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lịch hẹn.");
            }

            LichHen appointment = appointmentResult.get();
            try {
                appointment.huyLichHen(command.cancellationReason());
            } catch (IllegalStateException ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }

            appointments.update(appointment);
            appendSuccessAudit(actor, context, appointment);
            return KetQua.success(new CancelLichHenBienNhan(appointment.getId()));
        });
    }

    private static boolean isAuthorized(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                && ("RECEPTIONIST".equals(context.roleCode()) || "ADMIN".equals(context.roleCode()));
    }

    private KetQua<CancelLichHenBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if ((context != null && context.isValid()) || actor != null) {
            HandlerKiemToanHoTro.appendDenied(audit, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép hủy lịch hẹn trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, LichHen appointment) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.PATIENT, appointment.getMaBenhNhan());
    }
}
