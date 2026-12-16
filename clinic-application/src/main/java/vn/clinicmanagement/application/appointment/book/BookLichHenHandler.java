package vn.clinicmanagement.application.appointment.book;

import vn.clinicmanagement.application.appointment.LichHenBienNhan;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;

public final class BookLichHenHandler implements CommandHandler<BookLichHenCommand, LichHenBienNhan> {
    private final ILichHenRepository appointments;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public BookLichHenHandler(ILichHenRepository appointments, TransactionBoundary transactions,
                                  KiemToanWriteConnection audit) {
        this.appointments = appointments;
        this.transactions = transactions;
        this.audit = audit;
    }

    @Override
    public KetQua<LichHenBienNhan> handle(BookLichHenCommand command) {
        if (command == null || command.patientId() <= 0 || command.doctorId() <= 0 || command.facilityId() <= 0
                || command.startTime() == null || command.endTime() == null) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin đặt lịch không hợp lệ.");
        }
        if (!command.startTime().isBefore(command.endTime())) {
            return KetQua.failure("VALIDATION_ERROR", "Khung giờ hẹn không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        KiemToanTacNhanNguCanh actor = command.auditActorContext();
        if (!isAuthorized(context, actor, command.facilityId())) {
            return deny(context, actor);
        }

        return transactions.inTransaction(() -> {
            if (appointments.countAppointmentsInSlot(command.doctorId(), command.startTime(), command.endTime()) > 0) {
                return KetQua.failure("SLOT_UNAVAILABLE",
                        "Bác sĩ đã có lịch hẹn trong khung giờ này. Không được phép đặt trùng.");
            }

            LichHen appointment = new LichHen(command.patientId(), command.doctorId(), command.facilityId(),
                    command.departmentId(), command.startTime(), command.endTime(), command.reason(),
                    command.bookingSource(), context.employeeId());
            appointment.setTrangThai(TrangThaiLichHen.CHO_XAC_NHAN);
            appointments.add(appointment);
            appendSuccessAudit(actor, context, command.patientId());
            return KetQua.success(new LichHenBienNhan(appointment.getId(), appointment.getTrangThai()));
        });
    }

    private static boolean isAuthorized(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int facilityId) {
        return HandlerQuyenHoTro.isSameActor(context, actor)
                && (context.roleCode().equals("RECEPTIONIST") || context.roleCode().equals("ADMIN"))
                && context.facilityId() == facilityId;
    }

    private KetQua<LichHenBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && context.isValid() && actor != null) {
            HandlerKiemToanHoTro.appendDenied(audit, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép đặt lịch trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int patientId) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.PATIENT, patientId);
    }
}
