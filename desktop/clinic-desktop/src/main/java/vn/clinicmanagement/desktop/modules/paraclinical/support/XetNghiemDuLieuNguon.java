package vn.clinicmanagement.desktop.modules.paraclinical.support;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import java.awt.GraphicsEnvironment;

public final class XetNghiemDuLieuNguon {
    private XetNghiemDuLieuNguon() {}

    // Xử lý kho dữ liệu
    public static XetNghiemRepository repository() {
        return create(!GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null,
                KhamBenhPhienNguCanh::findActiveSession);
    }

    // Tạo mới thành phần
    public static XetNghiemRepository create(boolean databaseBacked, ITraCuuPhienHoatDong activeSessions) {
        var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        var phanQuyen = new PhanQuyenDichVu(activeSessions, new NhanVienRepository(nguonKetNoi),
                new HeThongRepository(nguonKetNoi));
        return new XetNghiemRepository(databaseBacked, nguonKetNoi, quanLyGiaoDich,
                new KiemTraPhamViGhiCanLamSang(nguonKetNoi, phanQuyen));
    }
}
