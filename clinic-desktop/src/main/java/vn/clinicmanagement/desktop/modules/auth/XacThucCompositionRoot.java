package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.PBKDF2MatKhauBoBam;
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
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
        NhanVienRepository employees = new NhanVienRepository(connections);
        JdbcKiemToanRepository auditWritePort = new JdbcKiemToanRepository(
                connections, SqlConnection::getConnection);
        return new AuthenticateNguoiDungHandler(
                employees, employees, new PBKDF2MatKhauBoBam(), transactions, auditWritePort, Clock.systemUTC());
    }

    // Tạo hoàn tất đăng nhập phiên làm việc bộ xử lý
    public static CompleteDangNhapPhienHandler createCompleteLoginSessionHandler() {
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
        NhanVienRepository employees = new NhanVienRepository(connections);
        JdbcKiemToanRepository auditWritePort = new JdbcKiemToanRepository(
                connections, SqlConnection::getConnection);
        return new CompleteDangNhapPhienHandler(employees, transactions, auditWritePort, Clock.systemUTC());
    }

    // Tạo navigation permissions bộ xử lý
    public static DieuHuongQuyenHandler createNavigationPermissionsHandler() {
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
        return new DieuHuongQuyenHandler(new HeThongRepository(connections));
    }

    // Tạo kiểm toán write cổng kết nối
    public static KiemToanWriteConnection createAuditWritePort() {
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
        return new JdbcKiemToanRepository(connections, SqlConnection::getConnection);
    }

    // Tạo phiên làm việc timeout chính sách
    public static PhienHetGioChinhSach createSessionTimeoutPolicy() {
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
        PhienHetGioChinhSach configured = PhienHetGioChinhSach.from(new HeThongRepository(connections));
        return new PhienHetGioChinhSach(
                configured.idleTimeout().compareTo(java.time.Duration.ofMinutes(15)) > 0
                        ? java.time.Duration.ofMinutes(15) : configured.idleTimeout(),
                configured.absoluteTimeout().compareTo(java.time.Duration.ofHours(12)) > 0
                        ? java.time.Duration.ofHours(12) : configured.absoluteTimeout());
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
