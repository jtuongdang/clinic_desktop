package vn.clinicmanagement.application.reports.emr;

import java.time.Instant;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.application.reports.interfaces.IDocBenhAnDienTu;
import vn.clinicmanagement.application.reports.interfaces.IDocBenhAnDienTu.RecordData;
import vn.clinicmanagement.application.reports.interfaces.IKhoaBenhAnDienTu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

public final class DocBenhAnDienTuHandler {
    public enum Action { VIEW, PRINT }

    public record View(RecordData hoSo, boolean duocIn, boolean canKhoa) {
        public View(RecordData record, boolean canPrint) {
            this(record, canPrint, false);
        }
    }

    private final IDocBenhAnDienTu congDoc;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final IKhoaBenhAnDienTu congKhoa;

    public DocBenhAnDienTuHandler(IDocBenhAnDienTu readPort, PhanQuyenDichVu authorization, IKiemToanWriteRepository audit) {
        this(readPort, authorization, audit, null);
    }

    public DocBenhAnDienTuHandler(IDocBenhAnDienTu readPort, PhanQuyenDichVu authorization,
                                  IKiemToanWriteRepository audit, IKhoaBenhAnDienTu lockPort) {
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
            var banGhi = congDoc.read(visit, context.idCoSo(), phanQuyenThanhVien.getPhamViDuLieu(context, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM)
                    .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent() ? 0 : context.idKhoa());
            if (banGhi == null) {
                return KetQua.failure("EMR_NOT_FOUND", "Không tìm thấy bệnh án trong cơ sở và khoa của phiên.");
            }
            if (!allowed(context, HanhDongQuyen.XEM, banGhi)) return denied();
            inCapQuyen = allowed(context, HanhDongQuyen.IN, banGhi);
            if (action == Action.PRINT && !inCapQuyen) return denied();
            if (action == Action.PRINT && !banGhi.ngoaiTru()) {
                return KetQua.failure("EMR_PRINT_UNAVAILABLE", "Mẫu in hiện dùng cho bệnh án ngoại trú.");
            }
            if (!phanQuyenThanhVien.evaluateActiveAssignment(context).duocPhep()) {
                return denied();
            }
            kiemToanThanhVien.recordBenhAnDocLap(new YTeRecordKiemToanNhapLieu(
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
        if (!matches(context, actor) || !allowed(context, HanhDongQuyen.KHOA_BENH_AN) || !allowed(context,HanhDongQuyen.KY)
                || !allowed(context, HanhDongQuyen.XEM)
                || !phanQuyenThanhVien.evaluateActiveAssignment(context).duocPhep()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Phiên hiện tại không có quyền ký và khóa bệnh án.");
        }
        try {
            var banGhi = congDoc.read(visit, context.idCoSo(), phanQuyenThanhVien.getPhamViDuLieu(context, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM)
                    .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent() ? 0 : context.idKhoa());
            if (banGhi == null) {
                return KetQua.failure("EMR_NOT_FOUND", "Không tìm thấy bệnh án trong cơ sở và khoa của phiên.");
            }
            if (!allowed(context, HanhDongQuyen.KHOA_BENH_AN, banGhi) || !allowed(context,HanhDongQuyen.KY,banGhi)
                    || !allowed(context, HanhDongQuyen.XEM, banGhi)) return denied();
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
                && allowed(context, HanhDongQuyen.KHOA_BENH_AN, record);
    }

    private boolean allowed(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return phanQuyenThanhVien.getPhamViDuLieu(context, "BENH_AN_DIEN_TU", action).isPresent();
    }

    private boolean allowed(PhanQuyenNguCanh context, HanhDongQuyen action, RecordData record) {
        return phanQuyenThanhVien.getPhamViDuLieu(context, "BENH_AN_DIEN_TU", action)
                .filter(scope -> scope != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG
                        || java.util.Objects.equals(record.maBacSi(), context.idNhanVien()))
                .isPresent();
    }

    private static boolean matches(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return context != null && context.isValid() && actor != null
                && context.idNhanVien() == actor.idNhanVien() && context.idVaiTro() == actor.idVaiTro()
                && context.maVaiTro().equalsIgnoreCase(actor.maVaiTro())
                && context.idCoSo() == actor.idCoSo() && context.idKhoa() == actor.idKhoa();
    }

    private static <T> KetQua<T> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Phiên hiện tại không có quyền xem hoặc in bệnh án.");
    }
}
