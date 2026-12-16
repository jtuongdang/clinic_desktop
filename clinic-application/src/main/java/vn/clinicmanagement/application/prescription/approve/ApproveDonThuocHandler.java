package vn.clinicmanagement.application.prescription.approve;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ApproveDonThuocHandler
        implements CommandHandler<ApproveDonThuocCommand, ApproveDonThuocBienNhan> {
    private final IDonThuocRepository prescriptionRepository;
    private final ILuotKhamRepository visitRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;
    private final DonThuocVienPhiDongBo billingSync;

    public ApproveDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit) {
        this(prescriptionRepository, visitRepository, transactions, audit, null);
    }

    public ApproveDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit,
            DonThuocVienPhiDongBo billingSync) {
        this.prescriptionRepository = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.billingSync = billingSync;
    }

    @Override
    public KetQua<ApproveDonThuocBienNhan> handle(ApproveDonThuocCommand command) {
        if (command == null || command.prescriptionId() <= 0 || command.doctorId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin duyệt đơn thuốc không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        if (context == null || !context.isValid()
                || !("DOCTOR".equals(context.roleCode()) || "ADMIN".equals(context.roleCode()))) {
            return deny(context, command.auditActorContext());
        }

        Optional<DonThuoc> prescriptionResult = prescriptionRepository.getById(command.prescriptionId());
        if (prescriptionResult.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy đơn thuốc.");
        }

        DonThuoc prescription = prescriptionResult.get();
        if ("DOCTOR".equals(context.roleCode())
                && prescription.getMaBacSi() > 0
                && prescription.getMaBacSi() != command.doctorId()) {
            return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ kê đơn hoặc quản trị viên mới có quyền duyệt đơn.");
        }
        if (prescription.getTrangThai() != TrangThaiDonThuoc.TAM) {
            return KetQua.failure("INVALID_STATE", "Chỉ có thể duyệt đơn thuốc đang ở trạng thái lưu tạm.");
        }

        Optional<LuotKham> visitResult = visitRepository.getById(prescription.getMaLuotKham());
        if (visitResult.isPresent() && visitResult.get().isEmrLocked()) {
            return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể duyệt đơn thuốc.");
        }

        return transactions.inTransaction(() -> {
            prescription.approve();
            prescriptionRepository.update(prescription);
            if (billingSync != null) {
                var synced = billingSync.syncPrescriptionCharges(prescription, context.employeeId(), context.facilityId());
                if (synced.isFailure()) {
                    var err = synced.getError().orElseThrow();
                    return KetQua.failure(err.code(), err.message());
                }
            }
            HandlerKiemToanHoTro.appendSuccess(audit, context, command.auditActorContext(),
                    KiemToanHanhDongMa.RX_APPROVED, KiemToanTaiNguyenLoai.PRESCRIPTION, prescription.getId());
            return KetQua.success(new ApproveDonThuocBienNhan(
                    prescription.getId(),
                    prescription.getMaLuotKham(),
                    prescription.getTrangThai(),
                    LocalDateTime.now()));
        });
    }

    private KetQua<ApproveDonThuocBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.deny(audit, context, actor,
                "AUTH_ACCESS_DENIED", "Không được phép duyệt đơn thuốc trong phiên hiện tại.");
    }
}
