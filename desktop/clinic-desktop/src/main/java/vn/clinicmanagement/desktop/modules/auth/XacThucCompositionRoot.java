package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.security.PBKDF2XacMinhMatKhau;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import java.time.Clock;

/**
 * Lắp ráp nghiệp vụ xác thực và các adapter JDBC cho ứng dụng desktop.
 */
public final class XacThucCompositionRoot {
    private XacThucCompositionRoot() {}

    // Tạo bộ xử lý
    public static AuthenticateNguoiDungHandler createHandler() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        KiemToanWriteRepository congGhiKiemToan = new KiemToanWriteRepository(
                nguonKetNoi, SqlConnection::getConnection);
        return new AuthenticateNguoiDungHandler(
                cacNhanVien, cacNhanVien, new PBKDF2XacMinhMatKhau(), quanLyGiaoDich, congGhiKiemToan, Clock.systemUTC());
    }

    // Tạo hoàn tất đăng nhập phiên làm việc bộ xử lý
    public static CompleteDangNhapPhienHandler createCompleteLoginSessionHandler() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        KiemToanWriteRepository congGhiKiemToan = new KiemToanWriteRepository(
                nguonKetNoi, SqlConnection::getConnection);
        return new CompleteDangNhapPhienHandler(cacNhanVien, quanLyGiaoDich, congGhiKiemToan, Clock.systemUTC());
    }

    // Tạo navigation permissions bộ xử lý
    public static DieuHuongQuyenHandler createNavigationPermissionsHandler() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        return new DieuHuongQuyenHandler(new HeThongRepository(nguonKetNoi));
    }

    // Tạo kiểm toán write cổng kết nối
    public static IKiemToanWriteRepository createAuditWritePort() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        return new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
    }

    // Tạo phiên làm việc timeout chính sách
    public static PhienHetGioChinhSach createSessionTimeoutPolicy() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        PhienHetGioChinhSach configured = PhienHetGioChinhSach.from(new HeThongRepository(nguonKetNoi));
        return new PhienHetGioChinhSach(
                configured.thoiGianChoKhongHoatDong().compareTo(java.time.Duration.ofMinutes(15)) > 0
                        ? java.time.Duration.ofMinutes(15) : configured.thoiGianChoKhongHoatDong(),
                configured.thoiGianPhienToiDa().compareTo(java.time.Duration.ofHours(12)) > 0
                        ? java.time.Duration.ofHours(12) : configured.thoiGianPhienToiDa());
    }

    // Tạo phiên làm việc lifecycle dịch vụ
    public static PhienVongDoiDichVu createSessionLifecycleService(NguoiDungPhien session) {
        return createSessionLifecycleService(session, createSessionTimeoutPolicy());
    }

    // Tạo phiên làm việc lifecycle dịch vụ
    public static PhienVongDoiDichVu createSessionLifecycleService(
            NguoiDungPhien session,
            PhienHetGioChinhSach policy) {
        return new PhienVongDoiDichVu(session, policy, Clock.systemUTC(), createAuditWritePort());
    }
}
