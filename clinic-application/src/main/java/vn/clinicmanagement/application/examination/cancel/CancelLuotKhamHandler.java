package vn.clinicmanagement.application.examination.cancel;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;

public final class CancelLuotKhamHandler implements CommandHandler<CancelLuotKhamCommand, CancelLuotKhamBienNhan> {
    private final ILuotKhamRepository visits;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public CancelLuotKhamHandler(ILuotKhamRepository visits, TransactionBoundary transactions, KiemToanWriteConnection audit) {
        this.visits = visits;
        this.transactions = transactions;
        this.audit = audit;
    }

    @Override
    public KetQua<CancelLuotKhamBienNhan> handle(CancelLuotKhamCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin hủy lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        if (context == null || !("RECEPTIONIST".equals(context.roleCode())
                || "DOCTOR".equals(context.roleCode())
                || "ADMIN".equals(context.roleCode()))) {
            return deny(context, command.auditActorContext());
        }
        if (command.cancellationReason() == null || command.cancellationReason().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Lý do hủy không được để trống.");
        }
        if (command.visitId() <= 0) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        return transactions.inTransaction(() -> {
            var visitResult = visits.getById(command.visitId());
            if (visitResult.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham visit = visitResult.get();
            if (!HandlerQuyenHoTro.isVisitInScope(context, visit)) {
                return deny(context, command.auditActorContext());
            }
            TrangThaiLuotKham currentStatus = visit.getTrangThai();
            if (currentStatus == TrangThaiLuotKham.DA_HUY) {
                return KetQua.failure("INVALID_STATE", "Lượt khám này đã được hủy trước đó.");
            }
            if (currentStatus == TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Không thể hủy lượt khám đã hoàn thành.");
            }

            visit.setTrangThai(TrangThaiLuotKham.DA_HUY);
            visit.markAsUpdated(context.employeeId());
            visits.update(visit);
            appendSuccessAudit(command.auditActorContext(), context, command.visitId());
            return KetQua.success(new CancelLuotKhamBienNhan(command.visitId()));
        });
    }

    private KetQua<CancelLuotKhamBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && actor != null) {
            HandlerKiemToanHoTro.appendDenied(audit, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép hủy lượt khám trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.VISIT_TRANSFERRED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
