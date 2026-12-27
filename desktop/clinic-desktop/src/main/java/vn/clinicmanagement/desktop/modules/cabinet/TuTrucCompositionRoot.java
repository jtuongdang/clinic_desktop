package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.tutruc.TuTrucRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

/** Lắp ráp các dependency dùng cho màn hình quản lý tủ trực. */
public final class TuTrucCompositionRoot {
    private TuTrucCompositionRoot() {}

    /** Tạo kết nối quản lý tủ trực với cấu hình mặc định. */
    public static ITuTrucRepository createProduction() {
        return createProduction(null);
    }

    /** Tạo các thành phần quản lý tủ trực theo phiên làm việc nếu có. */
    public static ITuTrucRepository createProduction(PhienVongDoiDichVu lifecycle) {
        // Quản lý giao dịch và cung cấp kết nối dùng chung.
        var giaoDich = new JdbcGiaoDichQuanLy();
        var nhaCungCap = new JdbcConnectionProvider(giaoDich);

        // Tạo nguồn dữ liệu nhân viên và cấu hình hệ thống cho kiểm tra quyền.
        var cacNhanVien = new NhanVienRepository(nhaCungCap);
        var heThong = new HeThongRepository(nhaCungCap);

        // Dùng phiên được truyền vào; nếu không có thì không tìm thấy phiên hoạt động.
        ITraCuuPhienHoatDong hoatDong = lifecycle != null
                ? lifecycle
                : id -> java.util.Optional.empty();
        var phanQuyen = new PhanQuyenDichVu(hoatDong, cacNhanVien, heThong);

        // Kết nối lưu nhật ký kiểm toán và tạo repository nghiệp vụ tủ trực.
        var kiemToan = new KiemToanWriteRepository(nhaCungCap, SqlConnection::getConnection);
        return new TuTrucRepository(nhaCungCap, giaoDich, kiemToan, phanQuyen);
    }
}
