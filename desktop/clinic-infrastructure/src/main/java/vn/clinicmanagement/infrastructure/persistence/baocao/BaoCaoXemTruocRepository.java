package vn.clinicmanagement.infrastructure.persistence.baocao;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BaoCaoXemTruocRepository {
    private BaoCaoXemTruocRepository() {}

    public record Bang(String[] columns, List<Object[]> rows) {}

    public static Bang getDuLieuXemTruoc(BaoCaoMau report, LocalDate fromDate, LocalDate toDate) throws SQLException {
        throw new SecurityException("Cần xác định phạm vi báo cáo.");
    }

    public static Bang getDuLieuXemTruoc(BaoCaoMau report, LocalDate fromDate, LocalDate toDate,
                                           int facilityId, int departmentId) throws SQLException {
        if (facilityId <= 0 || departmentId < 0) throw new SecurityException("Phạm vi không hợp lệ.");
        String sql = prepareTruyVanXemTruoc(report);
        String alias = sql.contains("FROM dbo.LichHen lh") ? "lh" : "lk";
        int order = sql.lastIndexOf(" ORDER BY ");
        sql = sql.substring(0, order) + " AND " + alias + ".maCoSo=?"
                + (departmentId == 0 ? "" : " AND " + alias + ".maKhoa=?") + sql.substring(order);
        String[] cacCot;
        List<Object[]> cacDong = new ArrayList<>();
        try (Connection c = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setDate(1, java.sql.Date.valueOf(fromDate));
            lenhTruyVan.setDate(2, java.sql.Date.valueOf(toDate.plusDays(1)));
            lenhTruyVan.setInt(3, facilityId);
            if (departmentId != 0) lenhTruyVan.setInt(4, departmentId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                ResultSetMetaData sieuDuLieu = ketQuaTruyVan.getMetaData();
                int soLuongCot = sieuDuLieu.getColumnCount();
                cacCot = new String[soLuongCot];
                for (int i = 0; i < soLuongCot; i++) {
                    cacCot[i] = sieuDuLieu.getColumnLabel(i + 1);
                }
                while (ketQuaTruyVan.next()) {
                    Object[] r = new Object[soLuongCot];
                    for (int i = 0; i < soLuongCot; i++) r[i] = ketQuaTruyVan.getObject(i + 1);
                    cacDong.add(r);
                }
            }
        }
        return new Bang(cacCot, cacDong);
    }

    private static String prepareTruyVanXemTruoc(BaoCaoMau r) {
        var nguon = r.nguonDuLieu();
        if (nguon == BaoCaoMau.NguonDuLieu.LICH_HEN) {
            return "SELECT lh.id AS [Mã Hẹn], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Họ Tên], "
                    + "bn.dienThoai AS [SĐT], lh.thoiGianBatDau AS [Ngày Hẹn], lh.trangThai AS [Trạng Thái], lh.lyDo AS [Ghi Chú] "
                    + "FROM dbo.LichHen lh JOIN dbo.BenhNhan bn ON lh.maBenhNhan = bn.id "
                    + "WHERE lh.isDeleted = 0 AND lh.thoiGianBatDau >= ? AND lh.thoiGianBatDau < ? ORDER BY lh.thoiGianBatDau DESC";
        }
        if (nguon == BaoCaoMau.NguonDuLieu.VIEN_PHI) {
            return "SELECT hd.id AS [Mã HĐ], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Bệnh Nhân], "
                    + "hd.tongTien AS [Tổng Tiền], hd.daThanhToan AS [Đã Thu], hd.trangThai AS [Trạng Thái], hd.createdAt AS [Ngày Lập] "
                    + "FROM dbo.HoaDon hd JOIN dbo.LuotKham lk ON hd.maLuotKham = lk.id "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "WHERE hd.isDeleted = 0 AND hd.createdAt >= ? AND hd.createdAt < ? ORDER BY hd.id DESC";
        }
        if (nguon == BaoCaoMau.NguonDuLieu.DON_THUOC) {
            return "SELECT dt.id AS [Mã Đơn], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Bệnh Nhân], "
                    + "mh.tenItem AS [Tên Thuốc], ct.soLuongKe AS [SL], ct.duongDung AS [Đường Dùng], dt.trangThai AS [Trạng Thái], dt.ngayKe AS [Ngày Kê] "
                    + "FROM dbo.DonThuoc dt JOIN dbo.ChiTietDonThuoc ct ON dt.id = ct.maDonThuoc AND ct.isDeleted = 0 "
                    + "JOIN dbo.MatHang mh ON ct.maItem = mh.id "
                    + "JOIN dbo.LuotKham lk ON dt.maLuotKham = lk.id "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "WHERE dt.isDeleted = 0 AND dt.ngayKe >= ? AND dt.ngayKe < ? ORDER BY dt.id DESC";
        }
        if (nguon == BaoCaoMau.NguonDuLieu.CAN_LAM_SANG) {
            return "SELECT cd.id AS [Mã CĐ], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Bệnh Nhân], "
                    + "dv.tenDichVu AS [Dịch Vụ], cd.trangThai AS [Trạng Thái], cd.ketQua AS [Kết Quả], cd.ketLuan AS [Kết Luận], cd.createdAt AS [Ngày CĐ] "
                    + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON cd.maDichVu = dv.id "
                    + "JOIN dbo.LuotKham lk ON cd.maLuotKham = lk.id "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "WHERE cd.isDeleted = 0 AND cd.createdAt >= ? AND cd.createdAt < ? ORDER BY cd.id DESC";
        }
        // Mặc định: Sổ khám bệnh / Phiếu khám / Bệnh án
        return "SELECT lk.id AS [Mã Lượt], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Họ Tên], "
                + "bn.dienThoai AS [SĐT], lk.thoiGianTiepNhan AS [Tiếp Nhận], lk.trangThai AS [Trạng Thái], "
                + "lk.huongXuTri AS [Xử Trí], lk.emrLocked AS [Đã Khóa EMR] "
                + "FROM dbo.LuotKham lk JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                + "WHERE lk.isDeleted = 0 AND lk.thoiGianTiepNhan >= ? AND lk.thoiGianTiepNhan < ? ORDER BY lk.id DESC";
    }

}
