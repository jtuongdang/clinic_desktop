package vn.clinicmanagement.application.examination.update;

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
import vn.clinicmanagement.domain.examination.valueobjects.BenhAnLamSang;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class UpdateEMRLamSangRecordHandler implements CommandHandler<UpdateEMRLamSangRecordCommand, UpdateEMRLamSangRecordBienNhan> {
    private final ILuotKhamRepository visitRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public UpdateEMRLamSangRecordHandler(ILuotKhamRepository visitRepository,
                                         TransactionBoundary transactions,
                                         KiemToanWriteConnection audit) {
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<UpdateEMRLamSangRecordBienNhan> handle(UpdateEMRLamSangRecordCommand command) {
        if (command == null || command.visitId() <= 0 || command.doctorId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin cập nhật bệnh án không hợp lệ.");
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
            if ("DOCTOR".equals(context.roleCode())
                    && visit.getMaBacSi() != null
                    && visit.getMaBacSi() != command.doctorId()) {
                return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền cập nhật bệnh án.");
            }

            if (visit.isEmrLocked()) {
                return KetQua.failure("EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể chỉnh sửa.");
            }

            if (!visit.isActiveExamination() && visit.getTrangThai() != TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể cập nhật bệnh án khi đang khám.");
            }

            BenhAnLamSang current = visit.getBenhAnLamSang();
            visit.capNhatBenhAnLamSang(new BenhAnLamSang(
                    current.lyDoKham(),
                    command.quaTrinhBenhLy() != null ? command.quaTrinhBenhLy() : current.quaTrinhBenhLy(),
                    command.tienSuBanThan() != null ? command.tienSuBanThan() : current.tienSuBanThan(),
                    command.tienSuGiaDinh() != null ? command.tienSuGiaDinh() : current.tienSuGiaDinh(),
                    command.khamToanThan() != null ? command.khamToanThan() : current.khamToanThan(),
                    command.khamBoPhan() != null ? command.khamBoPhan() : current.khamBoPhan(),
                    command.tomTatBenhAn() != null ? command.tomTatBenhAn() : current.tomTatBenhAn(),
                    command.huongDieuTri() != null ? command.huongDieuTri() : current.huongDieuTri(),
                    command.loiDanBacSi() != null ? command.loiDanBacSi() : current.loiDanBacSi()));

            visitRepository.update(visit);
            appendSuccessAudit(command.auditActorContext(), context, command.visitId());
            return KetQua.success(new UpdateEMRLamSangRecordBienNhan(
                    visit.getId(), visit.isEmrLocked(), LocalDateTime.now()));
        });
    }

    private KetQua<UpdateEMRLamSangRecordBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.deny(audit, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép cập nhật bệnh án trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.EMR_UPDATED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
