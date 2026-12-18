package vn.clinicmanagement.application.reports.emr;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import java.time.Instant;

public final class DocBenhAnDienTuHandler {
    public enum Action { VIEW, PRINT }

    public record RecordData(PhieuInLamSangDTO.MedicalRecordData chungTu, String trangThaiLuotKham,
                             boolean daKhoa, boolean ngoaiTru, String tenCoSo) {}

    public record View(RecordData hoSo, boolean duocIn, boolean canKhoa) {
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

    private final ReadPort congDoc;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;
    private final LockPort congKhoa;

    public DocBenhAnDienTuHandler(ReadPort readPort, PhanQuyenDichVu authorization, KiemToanWriteConnection audit) {
        this(readPort, authorization, audit, null);
    }

    public DocBenhAnDienTuHandler(ReadPort readPort, PhanQuyenDichVu authorization,
                                  KiemToanWriteConnection audit, LockPort lockPort) {
        this.congDoc = readPort;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
        this.congKhoa = lockPort;
    }

    public KetQua<View> handle(int visit, PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, Action action) {
        if (visit <= 0 || action == null) {
            return KetQua.failure("INVALID_EMR_VISIT", "Vui lòng chọn một lượt khám.");
        }
        if (!matches(context, actor) || !allowed(context, HanhDongQuyen.XEM)) {
            return denied();
        }
        boolean inCapQuyen = allowed(context, HanhDongQuyen.IN);
        if (action == Action.PRINT && !inCapQuyen) {
            return denied();
        }
        try {
            var banGhi = congDoc.read(visit, context.idCoSo(), context.idKhoa());
            if (banGhi == null) {
                return KetQua.failure("EMR_NOT_FOUND", "Không tìm thấy bệnh án trong cơ sở và khoa của phiên.");
            }
            if (action == Action.PRINT && !banGhi.ngoaiTru()) {
                return KetQua.failure("EMR_PRINT_UNAVAILABLE", "Mẫu in hiện dùng cho bệnh án ngoại trú.");
            }
            if (!phanQuyenThanhVien.evaluateActiveAssignment(context).duocPhep()) {
                return denied();
            }
            kiemToanThanhVien.ghiBenhAnDocLap(new YTeRecordKiemToanNhapLieu(
                    visit, actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(),
                    action == Action.PRINT ? KiemToanHanhDongMa.EMR_PRINT : KiemToanHanhDongMa.EMR_VIEW,
                    KiemToanKetQua.SUCCESS, null, Instant.now(), actor.idMayTram(), actor.maTuongQuan()));
            return KetQua.success(new View(banGhi, inCapQuyen && banGhi.ngoaiTru(), canLockRecord(banGhi, context)));
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("EMR_DOCUMENT", "EMR_READ_FAILED", actor.maTuongQuan().toString(), ex);
            return KetQua.failure("EMR_READ_FAILED", "Không thể tải bệnh án. Vui lòng thử lại.");
        }
    }

    public KetQua<KhoaEMRBienNhan> lock(int visit, PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (visit <= 0) {
            return KetQua.failure("INVALID_EMR_VISIT", "Vui lòng chọn một lượt khám.");
        }
        if (congKhoa == null) {
            return KetQua.failure("EMR_LOCK_UNAVAILABLE", "Chức năng ký và khóa bệnh án chưa được cấu hình.");
        }
        if (!matches(context, actor) || !canSignRole(context)
                || !allowed(context, HanhDongQuyen.XEM)
                || !phanQuyenThanhVien.evaluateActiveAssignment(context).duocPhep()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Phiên hiện tại không có quyền ký và khóa bệnh án.");
        }
        try {
            var banGhi = congDoc.read(visit, context.idCoSo(), context.idKhoa());
            if (banGhi == null) {
                return KetQua.failure("EMR_NOT_FOUND", "Không tìm thấy bệnh án trong cơ sở và khoa của phiên.");
            }
            if (banGhi.daKhoa()) {
                return KetQua.failure("EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa trước đó.");
            }
            if (!TrangThaiLuotKham.HOAN_THANH.name().equalsIgnoreCase(banGhi.trangThaiLuotKham())) {
                return KetQua.failure("INVALID_STATE", "Chỉ có thể ký và khóa bệnh án khi lượt khám đã hoàn thành.");
            }
            String chuKy = "SIGNED:" + context.maVaiTro() + "#" + context.idNhanVien() + "@" + Instant.now();
            return congKhoa.lock(new KhoaEMRCommand(visit, context.idNhanVien(), chuKy, context, actor));
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("EMR_DOCUMENT", "EMR_LOCK_FAILED", actor.maTuongQuan().toString(), ex);
            return KetQua.failure("EMR_LOCK_FAILED", "Không thể ký và khóa bệnh án. Vui lòng thử lại.");
        }
    }

    private boolean canLockRecord(RecordData record, PhanQuyenNguCanh context) {
        return congKhoa != null
                && !record.daKhoa()
                && TrangThaiLuotKham.HOAN_THANH.name().equalsIgnoreCase(record.trangThaiLuotKham())
                && canSignRole(context);
    }

    private static boolean canSignRole(PhanQuyenNguCanh context) {
        return context != null && ("DOCTOR".equalsIgnoreCase(context.maVaiTro()) || "ADMIN".equalsIgnoreCase(context.maVaiTro()));
    }

    private boolean allowed(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return phanQuyenThanhVien.evaluate(new PhanQuyenYeuCau(
                context, "EMR", action, context.idCoSo(), context.idKhoa())).duocPhep();
    }

    private static boolean matches(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return context != null && context.isValid() && actor != null
                && context.idNhanVien() == actor.idNhanVien() && context.idVaiTro() == actor.idVaiTro()
                && context.maVaiTro().equalsIgnoreCase(actor.maVaiTro())
                && context.idCoSo() == actor.idCoSo() && context.idKhoa() == actor.idKhoa();
    }

    private static KetQua<View> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Phiên hiện tại không có quyền xem hoặc in bệnh án.");
    }
}
