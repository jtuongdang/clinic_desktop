package vn.clinicmanagement.application.audit.support;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import java.time.Instant;
import java.util.UUID;

/**
 * Tiện ích dùng chung để dựng và ghi bản ghi kiểm toán cho các handler tầng ứng dụng.
 */
public final class GhiNhatKyKiemToan {
    private GhiNhatKyKiemToan() {}

    public static HeThongKiemToanNhapLieu buildEntry(
            PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        boolean hopLeXacThuc = auth != null && auth.isValid();
        Integer maNhanVien = hopLeXacThuc ? Integer.valueOf(auth.idNhanVien())
                : (actor != null ? Integer.valueOf(actor.idNhanVien()) : null);
        Integer maVaiTro = hopLeXacThuc ? Integer.valueOf(auth.idVaiTro())
                : (actor != null ? Integer.valueOf(actor.idVaiTro()) : null);
        String vaiTroTho = hopLeXacThuc ? auth.maVaiTro() : (actor != null ? actor.maVaiTro() : null);
        String maVaiTro2 = vaiTroTho != null ? vaiTroTho.trim().toUpperCase(java.util.Locale.ROOT) : null;
        Integer maCoSo = hopLeXacThuc ? Integer.valueOf(auth.idCoSo())
                : (actor != null ? Integer.valueOf(actor.idCoSo()) : null);
        Integer maKhoa = hopLeXacThuc ? Integer.valueOf(auth.idKhoa())
                : (actor != null ? Integer.valueOf(actor.idKhoa()) : null);
        String maMayTram = actor != null ? actor.idMayTram() : null;
        UUID maLienKet = actor != null && actor.maTuongQuan() != null
                ? actor.maTuongQuan()
                : (auth != null && auth.idPhien() != null ? auth.idPhien() : UUID.randomUUID());
        return new HeThongKiemToanNhapLieu(
                maNhanVien, maVaiTro, maVaiTro2, maCoSo, maKhoa,
                action, resourceType, resourceId, outcome, reasonCode,
                Instant.now(), maMayTram, maLienKet);
    }

    public static void appendSuccess(
            IKiemToanWriteRepository audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId) {
        if (audit == null) return;
        audit.recordTrongGiaoDichHienTai(buildEntry(
                auth, actor, action, resourceType, resourceId, KiemToanKetQua.SUCCESS, null));
    }

    public static void appendSuccess(
            IKiemToanWriteRepository audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId) {
        if (audit == null || actor == null) return;
        appendSuccess(audit, null, actor, action, resourceType, resourceId);
    }

    public static void appendIndependent(
            IKiemToanWriteRepository audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null) return;
        try {
            audit.recordDocLap(buildEntry(
                    auth, actor, action, resourceType, resourceId, outcome, reasonCode));
        } catch (RuntimeException ignored) {
            // Lỗi kho kiểm toán độc lập không làm gián đoạn phản hồi từ chối/chỉ đọc an toàn.
        }
    }

    public static void appendIndependent(
            IKiemToanWriteRepository audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceType, Integer resourceId,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null || actor == null) return;
        appendIndependent(audit, null, actor, action, resourceType, resourceId, outcome, reasonCode);
    }

    public static void appendDenied(
            IKiemToanWriteRepository audit, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor,
            KiemToanTaiNguyenLoai resourceType, Integer resourceId, KiemToanLyDoMa reasonCode) {
        appendIndependent(audit, auth, actor, KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                resourceType, resourceId, KiemToanKetQua.DENIED,
                reasonCode != null ? reasonCode : KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    /** Ghi kiểm toán theo kết quả: SUCCESS ghi trong giao dịch hiện tại, DENIED ghi độc lập. */
    public static void appendByOutcome(
            IKiemToanWriteRepository audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceTypeIfPositive, int id,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null || actor == null) return;
        KiemToanTaiNguyenLoai loai = id > 0 ? resourceTypeIfPositive : null;
        Integer resId = id > 0 ? id : null;
        HeThongKiemToanNhapLieu banGhi = buildEntry(null, actor, action, loai, resId, outcome, reasonCode);
        if (outcome == KiemToanKetQua.SUCCESS) {
            audit.recordTrongGiaoDichHienTai(banGhi);
        } else {
            audit.recordDocLap(banGhi);
        }
    }

    /** Ghi kiểm toán độc lập cho truy vấn đọc có tài nguyên tùy chọn (id > 0). */
    public static void appendIndependentOptional(
            IKiemToanWriteRepository audit, KiemToanTacNhanNguCanh actor,
            KiemToanHanhDongMa action, KiemToanTaiNguyenLoai resourceTypeIfPositive, int id,
            KiemToanKetQua outcome, KiemToanLyDoMa reasonCode) {
        if (audit == null || actor == null) return;
        KiemToanTaiNguyenLoai loai = id > 0 ? resourceTypeIfPositive : null;
        Integer resId = id > 0 ? id : null;
        audit.recordDocLap(buildEntry(null, actor, action, loai, resId, outcome, reasonCode));
    }
}
