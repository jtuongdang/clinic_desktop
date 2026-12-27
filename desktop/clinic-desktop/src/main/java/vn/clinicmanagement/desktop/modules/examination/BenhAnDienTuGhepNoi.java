package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.examination.lock.KhoaEMRHandler;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import java.time.Instant;
import java.util.Optional;

public final class BenhAnDienTuGhepNoi {
    private BenhAnDienTuGhepNoi() {}

    // Tạo hiện tại
    public static DocBenhAnDienTuHandler createCurrent() {
        return create(id -> {
            var phien = NguoiDungPhien.getInstance();
            synchronized (phien) {
                var hanDung = phien.getAbsoluteExpiresAt();
                return hanDung != null && Instant.now().isBefore(hanDung)
                        ? KhamBenhPhienNguCanh.findActiveSession(id) : Optional.empty();
            }
        });
    }

    // Tạo mới thành phần
    public static DocBenhAnDienTuHandler create(ITraCuuPhienHoatDong sessions) {
        var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        var kiemToan = new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
        var khoaEmr = PhanQuyenDesktop.gan(new KhoaEMRHandler(new LuotKhamRepository(nguonKetNoi), quanLyGiaoDich, kiemToan));
        return new DocBenhAnDienTuHandler(PhieuInLamSangRepository::getBenhAnTrongPhamVi,
                new PhanQuyenDichVu(sessions, new NhanVienRepository(nguonKetNoi),
                        new HeThongRepository(nguonKetNoi)),
                kiemToan, khoaEmr::handle);
    }
}
