package vn.clinicmanagement.application.reports.print;

import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.PhieuTaiChinhIn;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;

/** Danh sách thu và hoàn theo cơ sở, khoa của phiên đã được cấp quyền. */
public final class BaoCaoPhieuTaiChinhDichVu {
    private final PhieuBaoCaoReadConnection cacBaoCaoThanhVien;
    private final Function<PhanQuyenYeuCau, PhanQuyenQuyetDinh> kiemTraQuyen;

    public BaoCaoPhieuTaiChinhDichVu(PhieuBaoCaoReadConnection reports,
                                   Function<PhanQuyenYeuCau, PhanQuyenQuyetDinh> authorize) {
        this.cacBaoCaoThanhVien = Objects.requireNonNull(reports);
        this.kiemTraQuyen = Objects.requireNonNull(authorize);
    }

    public static boolean hoTro(Loai type) {
        return type == Loai.PHIEU_THU || type == Loai.PHIEU_HOAN_TRA;
    }

    public List<Phieu> xem(PhanQuyenNguCanh actor, LocalDateTime from, LocalDateTime toExclusive, Loai type) {
        if (!hoTro(type)) throw new IllegalArgumentException("Loại phiếu tài chính không hợp lệ.");
        kiemTraQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        return cacBaoCaoThanhVien.taiDuLieuBaoCao(new TruyVan(from, toExclusive, actor.idCoSo(), reportDepartment(actor)), type);
    }

    public PhieuTaiChinhIn xemPhieu(PhanQuyenNguCanh actor, Loai type, int id) {
        kiemTraQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        return timPhieuBaoCaoTaiChinh(actor, type, id);
    }

    public PhieuTaiChinhIn chuanBiInPhieu(PhanQuyenNguCanh actor, Loai type, int id) {
        kiemTraIn(actor);
        return timPhieuBaoCaoTaiChinh(actor, type, id);
    }

    private PhieuTaiChinhIn timPhieuBaoCaoTaiChinh(PhanQuyenNguCanh actor, Loai type, int id) {
        if (!hoTro(type) || id <= 0) throw new IllegalArgumentException("Mã phiếu tài chính không hợp lệ.");
        return cacBaoCaoThanhVien.timPhieuTaiChinhTheoLoai(type, id, actor.idCoSo(), reportDepartment(actor))
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu trong cơ sở và khoa làm việc."));
    }

    public void kiemTraIn(PhanQuyenNguCanh actor) {
        kiemTraQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        kiemTraQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.IN);
    }

    private static Integer reportDepartment(PhanQuyenNguCanh actor) {
        return "ADMIN".equalsIgnoreCase(actor.maVaiTro()) ? null : actor.idKhoa();
    }

    public void kiemTraXuat(PhanQuyenNguCanh actor) {
        kiemTraQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        kiemTraQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XUAT_FILE);
    }

    private void kiemTraQuyenXemPhieuTaiChinh(PhanQuyenNguCanh actor, HanhDongQuyen action) {
        if (actor == null || !actor.isValid()) {
            throw new SecurityException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        }
        var quyetDinh = kiemTraQuyen.apply(new PhanQuyenYeuCau(
                actor, "REPORT", action, actor.idCoSo(), actor.idKhoa()));
        if (quyetDinh.duocPhep()) return;
        if (quyetDinh.maLyDo() == PhanQuyenQuyetDinh.ReasonCode.DEPENDENCY_FAILURE) {
            throw new IllegalStateException("Không kiểm tra được quyền báo cáo. Kiểm tra kết nối và thử lại.");
        }
        if (quyetDinh.maLyDo() == PhanQuyenQuyetDinh.ReasonCode.SESSION_INVALID) {
            throw new SecurityException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        }
        throw new SecurityException(switch (action) {
            case IN -> "Tài khoản không có quyền in phiếu tại cơ sở và khoa làm việc.";
            case XUAT_FILE -> "Tài khoản không có quyền xuất phiếu tại cơ sở và khoa làm việc.";
            default -> "Tài khoản không có quyền xem phiếu tại cơ sở và khoa làm việc.";
        });
    }
}
