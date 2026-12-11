package vn.clinicmanagement.infrastructure.persistence.reports;

import vn.clinicmanagement.application.reports.BaoCaoMau;
import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BaoCaoXemTruocRepository {
    private BaoCaoXemTruocRepository() {}

    public record Bang(String[] columns, List<Object[]> rows) {}

    public static Bang load(BaoCaoMau report, LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = resolveQuery(report);
        String[] columns;
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(fromDate));
            ps.setDate(2, java.sql.Date.valueOf(toDate.plusDays(1)));
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                columns = new String[colCount];
                for (int i = 0; i < colCount; i++) {
                    columns[i] = meta.getColumnLabel(i + 1);
                }
                while (rs.next()) {
                    Object[] r = new Object[colCount];
                    for (int i = 0; i < colCount; i++) r[i] = rs.getObject(i + 1);
                    rows.add(r);
                }
            }
        }
        return new Bang(columns, rows);
    }

    private static String resolveQuery(BaoCaoMau r) {
        String keyText = (r.name() + " " + r.group() + " " + r.fileName()).toLowerCase(Locale.ROOT);
        if (keyText.contains("lịch hẹn") || keyText.contains("datlichhen")) {
            return "SELECT lh.id AS [Mã Hẹn], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Họ Tên], "
                    + "bn.dienThoai AS [SĐT], lh.ngayHen AS [Ngày Hẹn], lh.trangThai AS [Trạng Thái], lh.ghiChu AS [Ghi Chú] "
                    + "FROM dbo.LichHen lh JOIN dbo.BenhNhan bn ON lh.maBenhNhan = bn.id "
                    + "WHERE lh.isDeleted = 0 AND lh.ngayHen >= ? AND lh.ngayHen < ? ORDER BY lh.ngayHen DESC";
        }
        if (keyText.contains("thu chi") || keyText.contains("thu tiền") || keyText.contains("hoàn tiền")
                || keyText.contains("tạm ứng") || keyText.contains("hoàn ứng") || keyText.contains("miễn giảm")
                || keyText.contains("thanh toán")) {
            return "SELECT hd.id AS [Mã HĐ], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Bệnh Nhân], "
                    + "hd.tongTien AS [Tổng Tiền], hd.daThanhToan AS [Đã Thu], hd.trangThai AS [Trạng Thái], hd.createdAt AS [Ngày Lập] "
                    + "FROM dbo.HoaDon hd JOIN dbo.LuotKham lk ON hd.maLuotKham = lk.id "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "WHERE hd.isDeleted = 0 AND hd.createdAt >= ? AND hd.createdAt < ? ORDER BY hd.id DESC";
        }
        if (keyText.contains("đơn thuốc")) {
            return "SELECT dt.id AS [Mã Đơn], bn.maBenhNhanFormat AS [Mã BN], bn.ho + ' ' + bn.ten AS [Bệnh Nhân], "
                    + "mh.tenItem AS [Tên Thuốc], ct.soLuongKe AS [SL], ct.duongDung AS [Đường Dùng], dt.trangThai AS [Trạng Thái], dt.ngayKe AS [Ngày Kê] "
                    + "FROM dbo.DonThuoc dt JOIN dbo.ChiTietDonThuoc ct ON dt.id = ct.maDonThuoc AND ct.isDeleted = 0 "
                    + "JOIN dbo.MatHang mh ON ct.maItem = mh.id "
                    + "JOIN dbo.LuotKham lk ON dt.maLuotKham = lk.id "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "WHERE dt.isDeleted = 0 AND dt.ngayKe >= ? AND dt.ngayKe < ? ORDER BY dt.id DESC";
        }
        if (keyText.contains("xét nghiệm") || keyText.contains("cận lâm sàng") || keyText.contains("labo") || keyText.contains("chỉ định")) {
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
