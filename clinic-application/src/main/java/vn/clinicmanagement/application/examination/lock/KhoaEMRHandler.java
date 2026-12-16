package vn.clinicmanagement.application.examination.lock;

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
import vn.clinicmanagement.domain.common.exceptions.EMRDaKhoaNgoaiLe;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class KhoaEMRHandler implements CommandHandler<KhoaEMRCommand, KhoaEMRBienNhan> {
    private final ILuotKhamRepository visitRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public KhoaEMRHandler(ILuotKhamRepository visitRepository,
                          TransactionBoundary transactions,
                          KiemToanWriteConnection audit) {
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<KhoaEMRBienNhan> handle(KhoaEMRCommand command) {
        if (command == null || command.visitId() <= 0 || command.doctorId() <= 0
                || command.signature() == null || command.signature().trim().isEmpty()) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin khóa bệnh án không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        if (context == null || !context.isValid()
                || !("DOCTOR".equals(context.roleCode()) || "ADMIN".equals(context.roleCode()))) {
            return deny(context, command.auditActorContext());
        }

        return transactions.inTransaction(() -> {
            Optional<LuotKham> visitResult = visitRepository.getById(command.visitId());
            if (visitResult.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham visit = visitResult.get();
            if (!HandlerQuyenHoTro.isVisitInScope(context, visit)) {
                return deny(context, command.auditActorContext());
            }
            if (visit.getTrangThai() != TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể khóa bệnh án khi lượt khám đã hoàn thành.");
            }

            try {
                visit.lockEmr(command.signature(), command.doctorId());
            } catch (EMRDaKhoaNgoaiLe ex) {
                return KetQua.failure("EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa trước đó.");
            } catch (IllegalStateException ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                return KetQua.failure("VALIDATION_ERROR", ex.getMessage());
            }

            visitRepository.update(visit);
            appendSuccessAudit(command.auditActorContext(), context, command.visitId());
            return KetQua.success(new KhoaEMRBienNhan(
                    visit.getId(), visit.isEmrLocked(), visit.getEmrLockedAt(),
                    visit.getEmrLockedBy(), visit.getEmrSignature()));
        });
    }

    private KetQua<KhoaEMRBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.deny(audit, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép khóa bệnh án trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.EMR_LOCKED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
