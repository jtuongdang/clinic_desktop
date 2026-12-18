package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.security.PBKDF2MatKhauBoBam;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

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
        JdbcKiemToanRepository congGhiKiemToan = new JdbcKiemToanRepository(
                nguonKetNoi, SqlConnection::getConnection);
        return new AuthenticateNguoiDungHandler(
                cacNhanVien, cacNhanVien, new PBKDF2MatKhauBoBam(), quanLyGiaoDich, congGhiKiemToan, Clock.systemUTC());
    }

    // Tạo hoàn tất đăng nhập phiên làm việc bộ xử lý
    public static CompleteDangNhapPhienHandler createCompleteLoginSessionHandler() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        JdbcKiemToanRepository congGhiKiemToan = new JdbcKiemToanRepository(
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
    public static KiemToanWriteConnection createAuditWritePort() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        return new JdbcKiemToanRepository(nguonKetNoi, SqlConnection::getConnection);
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
