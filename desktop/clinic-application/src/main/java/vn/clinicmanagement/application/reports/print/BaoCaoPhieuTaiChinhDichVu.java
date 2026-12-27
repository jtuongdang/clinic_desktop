package vn.clinicmanagement.application.reports.print;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.PhieuTaiChinhIn;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;

/** Danh sách thu và hoàn theo cơ sở, khoa của phiên đã được cấp quyền. */
public final class BaoCaoPhieuTaiChinhDichVu {
    private vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu phanQuyen;
    private final IPhieuBaoCaoRepository cacBaoCaoThanhVien;
    private final Function<PhanQuyenYeuCau, PhanQuyenQuyetDinh> kiemTraQuyen;

    public BaoCaoPhieuTaiChinhDichVu(IPhieuBaoCaoRepository reports,
                                   Function<PhanQuyenYeuCau, PhanQuyenQuyetDinh> authorize) {
        this.cacBaoCaoThanhVien = Objects.requireNonNull(reports);
        this.kiemTraQuyen = Objects.requireNonNull(authorize);
    }

    public BaoCaoPhieuTaiChinhDichVu(IPhieuBaoCaoRepository reports,
            vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu authorization) {
        this(reports,authorization::evaluate); this.phanQuyen=Objects.requireNonNull(authorization);
    }

    public static boolean hoTro(Loai type) {
        return type == Loai.PHIEU_THU || type == Loai.PHIEU_HOAN_TRA;
    }

    public List<Phieu> xem(PhanQuyenNguCanh actor, LocalDateTime from, LocalDateTime toExclusive, Loai type) {
        if (!hoTro(type)) throw new IllegalArgumentException("Loại phiếu tài chính không hợp lệ.");
        checkQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        return cacBaoCaoThanhVien.loadDuLieuBaoCao(new TruyVan(from, toExclusive, actor.idCoSo(), reportDepartment(actor)), type);
    }

    public PhieuTaiChinhIn xemPhieu(PhanQuyenNguCanh actor, Loai type, int id) {
        checkQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        return findPhieuBaoCaoTaiChinh(actor, type, id);
    }

    public PhieuTaiChinhIn prepareInPhieu(PhanQuyenNguCanh actor, Loai type, int id) {
        checkIn(actor);
        return findPhieuBaoCaoTaiChinh(actor, type, id);
    }

    private PhieuTaiChinhIn findPhieuBaoCaoTaiChinh(PhanQuyenNguCanh actor, Loai type, int id) {
        if (!hoTro(type) || id <= 0) throw new IllegalArgumentException("Mã phiếu tài chính không hợp lệ.");
        return cacBaoCaoThanhVien.findPhieuTaiChinhTheoLoai(type, id, actor.idCoSo(), reportDepartment(actor))
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu trong cơ sở và khoa làm việc."));
    }

    public void checkIn(PhanQuyenNguCanh actor) {
        checkQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        checkQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.IN);
    }

    private Integer reportDepartment(PhanQuyenNguCanh actor) {
        if (phanQuyen!=null) return phanQuyen.getPhamViDuLieu(actor,"BAO_CAO",HanhDongQuyen.XEM_BAO_CAO_DOANH_THU)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent() ? null : actor.idKhoa();
        var decision = kiemTraQuyen.apply(new PhanQuyenYeuCau(actor, "BAO_CAO",
                HanhDongQuyen.XEM_BAO_CAO_TOAN_CO_SO, actor.idCoSo(), actor.idKhoa()));
        return decision.duocPhep() ? null : actor.idKhoa();
    }

    public void checkXuat(PhanQuyenNguCanh actor) {
        checkQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XEM);
        checkQuyenXemPhieuTaiChinh(actor, HanhDongQuyen.XUAT_FILE);
    }

    private void checkQuyenXemPhieuTaiChinh(PhanQuyenNguCanh actor, HanhDongQuyen action) {
        if (actor == null || !actor.isValid()) {
            throw new SecurityException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        }
        if (phanQuyen!=null) {
            var key=action==HanhDongQuyen.XEM ? HanhDongQuyen.XEM_BAO_CAO_DOANH_THU : action;
            if (phanQuyen.getPhamViDuLieu(actor,"BAO_CAO",key).isEmpty()) throw new SecurityException("Tài khoản không có quyền thực hiện thao tác báo cáo tài chính.");
            return;
        }
        var quyetDinh = kiemTraQuyen.apply(new PhanQuyenYeuCau(
                actor, "BAO_CAO", action, actor.idCoSo(), actor.idKhoa()));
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
