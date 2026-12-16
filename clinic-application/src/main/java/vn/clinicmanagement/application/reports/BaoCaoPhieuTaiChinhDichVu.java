package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.PhanQuyenYeuCau;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.PhieuTaiChinhIn;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Function;

/** Danh sách thu và hoàn theo cơ sở, khoa của phiên đã được cấp quyền. */
public final class BaoCaoPhieuTaiChinhDichVu {
    private final PhieuBaoCaoReadConnection reports;
    private final Function<PhanQuyenYeuCau, PhanQuyenQuyetDinh> authorize;

    public BaoCaoPhieuTaiChinhDichVu(PhieuBaoCaoReadConnection reports,
                                   Function<PhanQuyenYeuCau, PhanQuyenQuyetDinh> authorize) {
        this.reports = Objects.requireNonNull(reports);
        this.authorize = Objects.requireNonNull(authorize);
    }

    public static boolean hoTro(Loai type) {
        return type == Loai.PHIEU_THU || type == Loai.PHIEU_HOAN_TRA;
    }

    public List<Phieu> xem(PhanQuyenNguCanh actor, LocalDateTime from, LocalDateTime toExclusive, Loai type) {
        if (!hoTro(type)) throw new IllegalArgumentException("Loại phiếu tài chính không hợp lệ.");
        require(actor, HanhDongQuyen.XEM);
        return reports.load(new TruyVan(from, toExclusive, actor.facilityId(), reportDepartment(actor)), type);
    }

    public PhieuTaiChinhIn xemPhieu(PhanQuyenNguCanh actor, Loai type, int id) {
        require(actor, HanhDongQuyen.XEM);
        return findVoucher(actor, type, id);
    }

    public PhieuTaiChinhIn chuanBiInPhieu(PhanQuyenNguCanh actor, Loai type, int id) {
        kiemTraIn(actor);
        return findVoucher(actor, type, id);
    }

    private PhieuTaiChinhIn findVoucher(PhanQuyenNguCanh actor, Loai type, int id) {
        if (!hoTro(type) || id <= 0) throw new IllegalArgumentException("Mã phiếu tài chính không hợp lệ.");
        return reports.findFinancialVoucher(type, id, actor.facilityId(), reportDepartment(actor))
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu trong cơ sở và khoa làm việc."));
    }

    public void kiemTraIn(PhanQuyenNguCanh actor) {
        require(actor, HanhDongQuyen.XEM);
        require(actor, HanhDongQuyen.IN);
    }

    private static Integer reportDepartment(PhanQuyenNguCanh actor) {
        return "ADMIN".equalsIgnoreCase(actor.roleCode()) ? null : actor.departmentId();
    }

    public void kiemTraXuat(PhanQuyenNguCanh actor) {
        require(actor, HanhDongQuyen.XEM);
        require(actor, HanhDongQuyen.XUAT_FILE);
    }

    private void require(PhanQuyenNguCanh actor, HanhDongQuyen action) {
        if (actor == null || !actor.isValid()) {
            throw new SecurityException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        }
        var decision = authorize.apply(new PhanQuyenYeuCau(
                actor, "REPORT", action, actor.facilityId(), actor.departmentId()));
        if (decision.allowed()) return;
        if (decision.reasonCode() == PhanQuyenQuyetDinh.ReasonCode.DEPENDENCY_FAILURE) {
            throw new IllegalStateException("Không kiểm tra được quyền báo cáo. Kiểm tra kết nối và thử lại.");
        }
        if (decision.reasonCode() == PhanQuyenQuyetDinh.ReasonCode.SESSION_INVALID) {
            throw new SecurityException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        }
        throw new SecurityException(switch (action) {
            case IN -> "Tài khoản không có quyền in phiếu tại cơ sở và khoa làm việc.";
            case XUAT_FILE -> "Tài khoản không có quyền xuất phiếu tại cơ sở và khoa làm việc.";
            default -> "Tài khoản không có quyền xem phiếu tại cơ sở và khoa làm việc.";
        });
    }
}
