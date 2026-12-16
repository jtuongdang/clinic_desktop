package vn.clinicmanagement.application.examination.record;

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
import vn.clinicmanagement.domain.examination.SinhHieu;
import vn.clinicmanagement.domain.examination.valueobjects.ChiSoSinhHieu;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class RecordSinhHieuDauHieuHandler
        implements CommandHandler<RecordSinhHieuDauHieuCommand, RecordSinhHieuDauHieuBienNhan> {
    private static final BigDecimal MIN_TEMPERATURE = new BigDecimal("30.0");
    private static final BigDecimal MAX_TEMPERATURE = new BigDecimal("45.0");
    private static final BigDecimal MIN_WEIGHT = new BigDecimal("0.5");
    private static final BigDecimal MAX_WEIGHT = new BigDecimal("500.0");
    private static final BigDecimal MIN_HEIGHT = new BigDecimal("20.0");
    private static final BigDecimal MAX_HEIGHT = new BigDecimal("300.0");
    private static final BigDecimal MIN_SPO2 = new BigDecimal("50.0");
    private static final BigDecimal MAX_SPO2 = new BigDecimal("100.0");
    private static final String VITALS_VALIDATION_ERROR =
            "Chỉ số sinh hiệu không nằm trong giới hạn sinh lý hợp lệ.";

    private final ILuotKhamRepository visitRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public RecordSinhHieuDauHieuHandler(ILuotKhamRepository visitRepository,
                                   TransactionBoundary transactions,
                                   KiemToanWriteConnection audit) {
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<RecordSinhHieuDauHieuBienNhan> handle(RecordSinhHieuDauHieuCommand command) {
        if (command == null || command.visitId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
        }
        if (!hasValidPhysiologicalValues(command)) {
            return KetQua.failure("VALIDATION_ERROR", VITALS_VALIDATION_ERROR);
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        if (context == null || !context.isValid()
                || !("DOCTOR".equals(context.roleCode()) || "RECEPTIONIST".equals(context.roleCode()) || "ADMIN".equals(context.roleCode()))) {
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
            if (visit.isEmrLocked()) {
                return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể ghi thêm sinh hiệu.");
            }
            if (visit.getTrangThai() == TrangThaiLuotKham.DA_HUY) {
                return KetQua.failure("INVALID_STATE", "Lượt khám đã bị hủy.");
            }

            SinhHieu vitalSigns = new SinhHieu();
            vitalSigns.setMaLuotKham(visit.getId());
            vitalSigns.setCreatedBy(context.employeeId());
            vitalSigns.capNhatChiSoSinhHieu(new ChiSoSinhHieu(
                    command.mach(), command.nhietDo(), command.huyetApTamThu(), command.huyetApTamTruong(),
                    command.nhipTho(), command.canNang(), command.chieuCao(), null, command.spo2()));
            vitalSigns.setLuotKham(visit);
            BigDecimal bmi = vitalSigns.getBmi();

            if (visit.getSinhHieus() == null) {
                visit.setSinhHieus(new ArrayList<>());
            }
            visit.getSinhHieus().add(vitalSigns);

            visitRepository.update(visit);
            appendSuccessAudit(command.auditActorContext(), context, visit.getId());
            return KetQua.success(new RecordSinhHieuDauHieuBienNhan(visit.getId(), bmi, LocalDateTime.now()));
        });
    }

    private static boolean hasValidPhysiologicalValues(RecordSinhHieuDauHieuCommand command) {
        return within(command.mach(), 20, 300)
                && within(command.huyetApTamThu(), 40, 300)
                && within(command.huyetApTamTruong(), 20, 200)
                && within(command.nhipTho(), 5, 100)
                && within(command.nhietDo(), MIN_TEMPERATURE, MAX_TEMPERATURE)
                && within(command.canNang(), MIN_WEIGHT, MAX_WEIGHT)
                && within(command.chieuCao(), MIN_HEIGHT, MAX_HEIGHT)
                && within(command.spo2(), MIN_SPO2, MAX_SPO2);
    }

    private static boolean within(Integer value, int minimum, int maximum) {
        return value == null || (value >= minimum && value <= maximum);
    }

    private static boolean within(BigDecimal value, BigDecimal minimum, BigDecimal maximum) {
        return value == null || (value.compareTo(minimum) >= 0 && value.compareTo(maximum) <= 0);
    }

    private KetQua<RecordSinhHieuDauHieuBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.deny(audit, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép ghi sinh hiệu trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.EMR_UPDATED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}
