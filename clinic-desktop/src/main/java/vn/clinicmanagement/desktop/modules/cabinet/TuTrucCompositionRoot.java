package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.cabinet.TuTrucRepository;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

/** Lắp ráp các dependency dùng cho màn hình quản lý tủ trực. */
public final class TuTrucCompositionRoot {
    private TuTrucCompositionRoot() {}

    /** Tạo kết nối quản lý tủ trực với cấu hình mặc định. */
    public static TuTrucConnection createProduction() {
        return createProduction(null);
    }

    /** Tạo các thành phần quản lý tủ trực theo phiên làm việc nếu có. */
    public static TuTrucConnection createProduction(PhienVongDoiDichVu lifecycle) {
        // Quản lý giao dịch và cung cấp kết nối dùng chung.
        var giaoDich = new JdbcGiaoDichQuanLy();
        var nhaCungCap = new JdbcConnectionProvider(giaoDich);

        // Tạo nguồn dữ liệu nhân viên và cấu hình hệ thống cho kiểm tra quyền.
        var cacNhanVien = new NhanVienRepository(nhaCungCap);
        var heThong = new HeThongRepository(nhaCungCap);

        // Dùng phiên được truyền vào; nếu không có thì không tìm thấy phiên hoạt động.
        HoatDongPhienConnection hoatDong = lifecycle != null
                ? lifecycle
                : id -> java.util.Optional.empty();
        var phanQuyen = new PhanQuyenDichVu(hoatDong, cacNhanVien, heThong);

        // Kết nối lưu nhật ký kiểm toán và tạo repository nghiệp vụ tủ trực.
        var kiemToan = new JdbcKiemToanRepository(nhaCungCap, SqlConnection::getConnection);
        return new TuTrucRepository(nhaCungCap, giaoDich, kiemToan, phanQuyen);
    }
}
