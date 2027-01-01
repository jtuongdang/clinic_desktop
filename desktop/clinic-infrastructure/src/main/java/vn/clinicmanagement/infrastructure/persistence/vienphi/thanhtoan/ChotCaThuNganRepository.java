package vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan;

import vn.clinicmanagement.application.billing.shift.IChotCaThuNganRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public final class ChotCaThuNganRepository implements IChotCaThuNganRepository {
    private static final String CAC_PHIEU = """
            SELECT CAST(p.ngayThu AS DATE) ngay, 1 thu, p.soTien, p.phuongThuc FROM dbo.PhieuThu p JOIN dbo.HoaDon h ON h.id = p.maHoaDon
            WHERE p.isDeleted = 0 AND h.maCoSo = ? AND p.nguoiThu = ? AND NOT EXISTS (SELECT 1 FROM dbo.ChotCaPhieuThu k WHERE k.maPhieuThu = p.id)
            UNION ALL
            SELECT CAST(p.ngayHoan AS DATE), 0, p.soTien, p.phuongThuc FROM dbo.PhieuHoanTra p JOIN dbo.HoaDon h ON h.id = p.maHoaDon
            WHERE p.isDeleted = 0 AND h.maCoSo = ? AND p.nguoiHoan = ? AND NOT EXISTS (SELECT 1 FROM dbo.ChotCaPhieuHoan k WHERE k.maPhieuHoan = p.id)
            """;
    private static final String TONG = """
            SUM(x.thu) soThu, SUM(1 - x.thu) soHoan,
            SUM(CASE WHEN x.thu = 1 AND x.phuongThuc = 'TIEN_MAT' THEN x.soTien ELSE 0 END) tmThu,
            SUM(CASE WHEN x.thu = 1 AND ISNULL(x.phuongThuc, '') <> 'TIEN_MAT' THEN x.soTien ELSE 0 END) ktmThu,
            SUM(CASE WHEN x.thu = 0 AND x.phuongThuc = 'TIEN_MAT' THEN x.soTien ELSE 0 END) tmHoan,
            SUM(CASE WHEN x.thu = 0 AND ISNULL(x.phuongThuc, '') <> 'TIEN_MAT' THEN x.soTien ELSE 0 END) ktmHoan
            """;

    @Override public List<NgayChuaChot> getNgayChuaChot(int coSo, int nhanVien) {
        try (var c = SqlConnection.getConnection()) { return tong(c, coSo, nhanVien, null); }
        catch (SQLException ex) { throw new IllegalStateException("Không tải được các phiếu chưa chốt.", ex); }
    }

    private static List<NgayChuaChot> tong(Connection c, int coSo, int nhanVien, LocalDate ngay) throws SQLException {
        var ds = new ArrayList<NgayChuaChot>();
        try (var q = c.prepareStatement("SELECT TOP 366 x.ngay, " + TONG + " FROM (" + CAC_PHIEU + ") x WHERE (? IS NULL OR x.ngay = ?) GROUP BY x.ngay ORDER BY x.ngay DESC")) {
            q.setInt(1, coSo); q.setInt(2, nhanVien); q.setInt(3, coSo); q.setInt(4, nhanVien);
            q.setObject(5, ngay == null ? null : java.sql.Date.valueOf(ngay), Types.DATE);
            q.setObject(6, ngay == null ? null : java.sql.Date.valueOf(ngay), Types.DATE);
            try (var r = q.executeQuery()) {
                while (r.next()) ds.add(new NgayChuaChot(r.getDate("ngay").toLocalDate(), r.getInt("soThu"), r.getInt("soHoan"),
                        r.getBigDecimal("tmThu"), r.getBigDecimal("ktmThu"), r.getBigDecimal("tmHoan"), r.getBigDecimal("ktmHoan")));
            }
        }
        return ds;
    }

    @Override public BienBan chot(int coSo, int nhanVien, LocalDate ngay, int soPhieuDaXem, BigDecimal tienMatThucDem, String ghiChu) {
        try (var c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            // Mỗi thu ngân chốt tuần tự, để hai lần bấm không cùng cộng một phiếu.
            try (var q = c.prepareStatement("SELECT 1 FROM dbo.NhanVien WITH (UPDLOCK, HOLDLOCK) WHERE id = ?")) {
                q.setInt(1, nhanVien);
                q.executeQuery().close();
            }
            var tong = tong(c, coSo, nhanVien, ngay);
            if (tong.isEmpty()) throw new IllegalStateException("Ngày này không còn phiếu nào chưa chốt.");
            var t = tong.get(0);
            if (t.soPhieuThu() + t.soPhieuHoan() != soPhieuDaXem) throw new IllegalStateException("Có phiếu mới phát sinh, vui lòng tải lại rồi đếm lại tiền.");
            if (tienMatThucDem.compareTo(t.tienMatPhaiNop()) != 0 && ghiChu.isBlank()) throw new IllegalArgumentException("Tiền đếm lệch so với hệ thống, cần ghi lý do.");
            int id;
            try (var q = c.prepareStatement("INSERT dbo.ChotCaThuNgan(maCoSo, maNhanVien, ngayThu, soPhieuThu, soPhieuHoan, tienMatThu, khongTienMatThu, "
                    + "tienMatHoan, khongTienMatHoan, tienMatThucDem, ghiChu) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                q.setInt(1, coSo); q.setInt(2, nhanVien); q.setDate(3, java.sql.Date.valueOf(ngay));
                q.setInt(4, t.soPhieuThu()); q.setInt(5, t.soPhieuHoan());
                q.setBigDecimal(6, t.tienMatThu()); q.setBigDecimal(7, t.khongTienMatThu());
                q.setBigDecimal(8, t.tienMatHoan()); q.setBigDecimal(9, t.khongTienMatHoan());
                q.setBigDecimal(10, tienMatThucDem); q.setString(11, ghiChu.isBlank() ? null : ghiChu);
                q.executeUpdate();
                try (var r = q.getGeneratedKeys()) { r.next(); id = r.getInt(1); }
            }
            int daGan = gan(c, "ChotCaPhieuThu", "maPhieuThu", "PhieuThu", "nguoiThu", "ngayThu", id, coSo, nhanVien, ngay)
                    + gan(c, "ChotCaPhieuHoan", "maPhieuHoan", "PhieuHoanTra", "nguoiHoan", "ngayHoan", id, coSo, nhanVien, ngay);
            if (daGan != soPhieuDaXem) throw new IllegalStateException("Có phiếu mới phát sinh, vui lòng tải lại rồi đếm lại tiền.");
            c.commit();
            return bienBan(c, "b.id = ?", List.of(id)).get(0);
        } catch (SQLException ex) { throw new IllegalStateException("Không chốt được ca.", ex); }
    }

    private static int gan(Connection c, String bang, String khoa, String phieu, String nguoi, String luc,
                           int id, int coSo, int nhanVien, LocalDate ngay) throws SQLException {
        try (var q = c.prepareStatement("INSERT dbo." + bang + "(" + khoa + ", maChotCa) SELECT p.id, ? FROM dbo." + phieu + " p JOIN dbo.HoaDon h ON h.id = p.maHoaDon "
                + "WHERE p.isDeleted = 0 AND h.maCoSo = ? AND p." + nguoi + " = ? AND CAST(p." + luc + " AS DATE) = ? "
                + "AND NOT EXISTS (SELECT 1 FROM dbo." + bang + " k WHERE k." + khoa + " = p.id)")) {
            q.setInt(1, id); q.setInt(2, coSo); q.setInt(3, nhanVien); q.setDate(4, java.sql.Date.valueOf(ngay));
            return q.executeUpdate();
        }
    }

    @Override public List<BienBan> getBienBan(int coSo, Integer nhanVien, LocalDate tu, LocalDate den) {
        var thamSo = new ArrayList<Object>(List.of(coSo, java.sql.Date.valueOf(tu), java.sql.Date.valueOf(den)));
        if (nhanVien != null) thamSo.add(nhanVien);
        try (var c = SqlConnection.getConnection()) {
            return bienBan(c, "b.maCoSo = ? AND b.ngayThu BETWEEN ? AND ?" + (nhanVien != null ? " AND b.maNhanVien = ?" : ""), thamSo);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được biên bản chốt ca.", ex); }
    }

    private static List<BienBan> bienBan(Connection c, String dieuKien, List<?> thamSo) throws SQLException {
        var ds = new ArrayList<BienBan>();
        try (var q = c.prepareStatement("SELECT TOP 500 b.*, LTRIM(RTRIM(CONCAT(n.ho, N' ', n.ten))) thuNgan FROM dbo.ChotCaThuNgan b "
                + "JOIN dbo.NhanVien n ON n.id = b.maNhanVien WHERE " + dieuKien + " ORDER BY b.ngayThu DESC, b.id DESC")) {
            for (int i = 0; i < thamSo.size(); i++) q.setObject(i + 1, thamSo.get(i));
            try (var r = q.executeQuery()) {
                while (r.next()) ds.add(new BienBan(r.getInt("id"), r.getDate("ngayThu").toLocalDate(), r.getInt("maNhanVien"), r.getString("thuNgan"),
                        r.getInt("soPhieuThu"), r.getInt("soPhieuHoan"), r.getBigDecimal("tienMatThu"), r.getBigDecimal("khongTienMatThu"),
                        r.getBigDecimal("tienMatHoan"), r.getBigDecimal("khongTienMatHoan"), r.getBigDecimal("tienMatThucDem"),
                        r.getBigDecimal("chenhLech"), Objects.toString(r.getString("ghiChu"), ""), r.getTimestamp("createdAt").toLocalDateTime()));
            }
        }
        return ds;
    }
}
