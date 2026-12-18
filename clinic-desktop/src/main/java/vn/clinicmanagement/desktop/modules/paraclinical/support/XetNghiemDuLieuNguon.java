package vn.clinicmanagement.desktop.modules.paraclinical.support;

import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.service.PhamViGhiClsRepository;
import vn.clinicmanagement.infrastructure.persistence.service.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

import java.awt.GraphicsEnvironment;

public final class XetNghiemDuLieuNguon {
    private XetNghiemDuLieuNguon() {}

    // Xử lý kho dữ liệu
    public static XetNghiemRepository repository() {
        return create(!GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null,
                KhamBenhPhienNguCanh::findActiveSession);
    }

    // Tạo mới thành phần
    public static XetNghiemRepository create(boolean databaseBacked, HoatDongPhienConnection activeSessions) {
        var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        var phanQuyen = new PhanQuyenDichVu(activeSessions, new NhanVienRepository(nguonKetNoi),
                new HeThongRepository(nguonKetNoi));
        return new XetNghiemRepository(databaseBacked, nguonKetNoi, quanLyGiaoDich,
                new PhamViGhiClsRepository(nguonKetNoi, phanQuyen));
    }
}
