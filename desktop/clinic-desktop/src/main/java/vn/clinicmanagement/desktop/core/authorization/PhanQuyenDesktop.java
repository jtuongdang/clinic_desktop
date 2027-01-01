package vn.clinicmanagement.desktop.core.authorization;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

/** Lắp dịch vụ phân quyền dùng chung cho các bộ xử lý desktop. */
public final class PhanQuyenDesktop {
    private PhanQuyenDesktop() {}

    private static final class DichVu {
        private static final JdbcConnectionProvider KET_NOI = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        private static final PhanQuyenDichVu PHAN_QUYEN = new PhanQuyenDichVu(
                PhienVongDoiDichVu::findCurrentActiveSession,
                new NhanVienRepository(KET_NOI), new HeThongRepository(KET_NOI));
    }

    private static volatile PhanQuyenDichVu dichVuDuocGan;
    private static vn.clinicmanagement.domain.repositories.IKhoRepository khoDuocGan;
    private static vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang phamViDuocGan;
    static synchronized AutoCloseable dungPhamViCanLamSang(vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang scope) {
        var previous = phamViDuocGan;
        phamViDuocGan = scope;
        return () -> { synchronized (PhanQuyenDesktop.class) { phamViDuocGan = previous; } };
    }
    static synchronized AutoCloseable dungKhoPhamVi(vn.clinicmanagement.domain.repositories.IKhoRepository repository) {
        var previous=khoDuocGan; khoDuocGan=repository;
        return () -> { synchronized(PhanQuyenDesktop.class) { khoDuocGan=previous; } };
    }

    static synchronized AutoCloseable dungDichVu(PhanQuyenDichVu service) {
        var truoc = dichVuDuocGan;
        dichVuDuocGan = java.util.Objects.requireNonNull(service);
        return () -> { synchronized (PhanQuyenDesktop.class) { dichVuDuocGan = truoc; } };
    }

    private static PhanQuyenDichVu dichVu() {
        var service = dichVuDuocGan;
        return service != null ? service : DichVu.PHAN_QUYEN;
    }

    public static <T extends BoXuLyCoPhanQuyen> T gan(T handler) {
        handler.ganPhanQuyen(dichVu());
        handler.ganPhamViCanLamSang(phamViDuocGan != null ? phamViDuocGan : new vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang(DichVu.KET_NOI,dichVu()));
        handler.ganKhoPhamVi(khoDuocGan != null ? khoDuocGan : new vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository(DichVu.KET_NOI));
        handler.ganNguCanhHienTai(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh::current);
        return handler;
    }

    public static boolean coQuyenTheoPhamVi(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return dichVu().getPhamViDuLieu(context, module, action).isPresent();
    }

    /** Cùng điều kiện với API web: được nhập kết quả cho đúng phiếu cận lâm sàng này. */
    public static boolean coQuyenGhiKetQua(PhanQuyenNguCanh context, int orderId) {
        return new vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang(DichVu.KET_NOI, dichVu())
                .hasQuyenGhiNhanKetQuaDichVu(context, orderId);
    }

    public static boolean coQuyenToanCoSo(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return dichVu().getPhamViDuLieu(context, module, action)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent();
    }

    public static boolean duocPhepDanhMuc(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return KiemTraQuyen.isAuthorized(dichVu(), context, "DANH_MUC", action);
    }

    public static boolean duocPhep(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return coQuyenTheoPhamVi(context, module, action);
    }
}
