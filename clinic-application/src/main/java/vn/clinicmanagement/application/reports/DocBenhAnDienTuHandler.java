package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenYeuCau;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import java.time.Instant;

public final class DocBenhAnDienTuHandler {
    public enum Action { VIEW, PRINT }

    public record RecordData(PhieuInLamSangDuLieu.MedicalRecordData document, String visitStatus,
                             boolean locked, boolean outpatient, String facilityName) {}

    public record View(RecordData record, boolean canPrint, boolean canLock) {
        public View(RecordData record, boolean canPrint) {
            this(record, canPrint, false);
        }
    }

    @FunctionalInterface
    public interface ReadPort {
        RecordData read(int visit, int facility, int department);
    }

    @FunctionalInterface
    public interface LockPort {
        KetQua<KhoaEMRBienNhan> lock(KhoaEMRCommand command);
    }

    private final ReadPort readPort;
    private final PhanQuyenDichVu authorization;
    private final KiemToanWriteConnection audit;
    private final LockPort lockPort;

    public DocBenhAnDienTuHandler(ReadPort readPort, PhanQuyenDichVu authorization, KiemToanWriteConnection audit) {
        this(readPort, authorization, audit, null);
    }

    public DocBenhAnDienTuHandler(ReadPort readPort, PhanQuyenDichVu authorization,
                                  KiemToanWriteConnection audit, LockPort lockPort) {
        this.readPort = readPort;
        this.authorization = authorization;
        this.audit = audit;
        this.lockPort = lockPort;
    }

    public KetQua<View> handle(int visit, PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, Action action) {
        if (visit <= 0 || action == null) {
            return KetQua.failure("INVALID_EMR_VISIT", "Vui lòng chọn một lượt khám.");
        }
        if (!matches(context, actor) || !allowed(context, HanhDongQuyen.XEM)) {
            return denied();
        }
        boolean printGrant = allowed(context, HanhDongQuyen.IN);
        if (action == Action.PRINT && !printGrant) {
            return denied();
        }
        try {
            var record = readPort.read(visit, context.facilityId(), context.departmentId());
            if (record == null) {
                return KetQua.failure("EMR_NOT_FOUND", "Không tìm thấy bệnh án trong cơ sở và khoa của phiên.");
            }
            if (action == Action.PRINT && !record.outpatient()) {
                return KetQua.failure("EMR_PRINT_UNAVAILABLE", "Mẫu in hiện dùng cho bệnh án ngoại trú.");
            }
            if (!authorization.evaluateActiveAssignment(context).allowed()) {
                return denied();
            }
            audit.appendMedicalRecordIndependently(new YTeRecordKiemToanNhapLieu(
                    visit, actor.employeeId(), actor.roleId(), actor.roleCode(), actor.facilityId(), actor.departmentId(),
                    action == Action.PRINT ? KiemToanHanhDongMa.EMR_PRINT : KiemToanHanhDongMa.EMR_VIEW,
                    KiemToanKetQua.SUCCESS, null, Instant.now(), actor.workstationId(), actor.correlationId()));
            return KetQua.success(new View(record, printGrant && record.outpatient(), canLockRecord(record, context)));
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("EMR_DOCUMENT", "EMR_READ_FAILED", actor.correlationId().toString(), ex);
            return KetQua.failure("EMR_READ_FAILED", "Không thể tải bệnh án. Vui lòng thử lại.");
        }
    }

    public KetQua<KhoaEMRBienNhan> lock(int visit, PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (visit <= 0) {
            return KetQua.failure("INVALID_EMR_VISIT", "Vui lòng chọn một lượt khám.");
        }
        if (lockPort == null) {
            return KetQua.failure("EMR_LOCK_UNAVAILABLE", "Chức năng ký và khóa bệnh án chưa được cấu hình.");
        }
        if (!matches(context, actor) || !canSignRole(context)
                || !allowed(context, HanhDongQuyen.XEM)
                || !authorization.evaluateActiveAssignment(context).allowed()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Phiên hiện tại không có quyền ký và khóa bệnh án.");
        }
        try {
            var record = readPort.read(visit, context.facilityId(), context.departmentId());
            if (record == null) {
                return KetQua.failure("EMR_NOT_FOUND", "Không tìm thấy bệnh án trong cơ sở và khoa của phiên.");
            }
            if (record.locked()) {
                return KetQua.failure("EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa trước đó.");
            }
            if (!TrangThaiLuotKham.HOAN_THANH.name().equalsIgnoreCase(record.visitStatus())) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể ký và khóa bệnh án khi lượt khám đã hoàn thành.");
            }
            String signature = "SIGNED:" + context.roleCode() + "#" + context.employeeId() + "@" + Instant.now();
            return lockPort.lock(new KhoaEMRCommand(visit, context.employeeId(), signature, context, actor));
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("EMR_DOCUMENT", "EMR_LOCK_FAILED", actor.correlationId().toString(), ex);
            return KetQua.failure("EMR_LOCK_FAILED", "Không thể ký và khóa bệnh án. Vui lòng thử lại.");
        }
    }

    private boolean canLockRecord(RecordData record, PhanQuyenNguCanh context) {
        return lockPort != null
                && !record.locked()
                && TrangThaiLuotKham.HOAN_THANH.name().equalsIgnoreCase(record.visitStatus())
                && canSignRole(context);
    }

    private static boolean canSignRole(PhanQuyenNguCanh context) {
        return context != null && ("DOCTOR".equalsIgnoreCase(context.roleCode()) || "ADMIN".equalsIgnoreCase(context.roleCode()));
    }

    private boolean allowed(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return authorization.evaluate(new PhanQuyenYeuCau(
                context, "EMR", action, context.facilityId(), context.departmentId())).allowed();
    }

    private static boolean matches(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return context != null && context.isValid() && actor != null
                && context.employeeId() == actor.employeeId() && context.roleId() == actor.roleId()
                && context.roleCode().equalsIgnoreCase(actor.roleCode())
                && context.facilityId() == actor.facilityId() && context.departmentId() == actor.departmentId();
    }

    private static KetQua<View> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Phiên hiện tại không có quyền xem hoặc in bệnh án.");
    }
}
