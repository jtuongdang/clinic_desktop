package vn.clinicmanagement.infrastructure.persistence.nhansu;

import vn.clinicmanagement.domain.attendance.QuyTacNghiPhep;
import vn.clinicmanagement.domain.common.enums.LoaiNghiPhep;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.DongBoLuongTheoChamCong;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Đơn nghỉ phép: tạo, duyệt, hủy và ảnh hưởng của đơn đã duyệt tới lịch trực, chấm công. */
public final class NghiPhepRepository {
    private static final ZoneId MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private NghiPhepRepository() {}

    public record Don(int id, int maNhanVien, String maNV, String hoTen, String loai, LocalDate tuNgay, LocalDate denNgay,
                      String lyDo, String trangThai, String nguoiDuyet, String ghiChuDuyet, int soCaTruc, int soLichHen) {}
    public record DonIn(int id, String coSo, String hoTen, String maNV, LocalDate ngaySinh, String chucVu, String khoa, String dienThoai,
                        String loai, LocalDate tuNgay, LocalDate denNgay, String lyDo, String trangThai, LocalDateTime lapLuc,
                        String nguoiDuyet, LocalDateTime duyetLuc, String ghiChuDuyet) {}
    /** Việc còn phải xử lý bằng tay sau khi duyệt: lịch hẹn của bệnh nhân rơi vào ngày nghỉ. */
    public record KetQuaDuyet(int soCaDaChamPhep, int soLichHenCanDoi) {}

    /**
     * Người này có đơn nghỉ đã duyệt phủ ngày đó không. Cổng bệnh nhân có thể chạy trước khi database được nâng cấp,
     * nên chưa có bảng thì coi như chưa ai nghỉ thay vì làm hỏng việc đặt lịch.
     */
    public static boolean dangNghi(Connection c, int nhanVien, LocalDate ngay) throws SQLException {
        try (var q = c.prepareStatement("""
                IF OBJECT_ID(N'dbo.NghiPhep', N'U') IS NULL SELECT 0
                ELSE SELECT COUNT(*) FROM dbo.NghiPhep
                     WHERE maNhanVien = ? AND isDeleted = 0 AND trangThai = 'DA_DUYET' AND ? BETWEEN tuNgay AND denNgay
                """)) {
            q.setInt(1, nhanVien);
            q.setDate(2, java.sql.Date.valueOf(ngay));
            try (var r = q.executeQuery()) { r.next(); return r.getInt(1) > 0; }
        }
    }

    /** Các ngày trong khoảng mà nhân viên có đơn nghỉ đã duyệt, theo thứ tự tăng dần. */
    public static List<LocalDate> ngayNghi(Connection c, int nhanVien, LocalDate tu, LocalDate den) throws SQLException {
        var ngay = new TreeSet<LocalDate>();
        try (var q = c.prepareStatement("""
                IF OBJECT_ID(N'dbo.NghiPhep', N'U') IS NULL SELECT CAST(NULL AS DATE), CAST(NULL AS DATE) WHERE 1 = 0
                ELSE SELECT tuNgay, denNgay FROM dbo.NghiPhep
                     WHERE maNhanVien = ? AND isDeleted = 0 AND trangThai = 'DA_DUYET' AND tuNgay <= ? AND denNgay >= ?
                """)) {
            q.setInt(1, nhanVien);
            q.setDate(2, java.sql.Date.valueOf(den));
            q.setDate(3, java.sql.Date.valueOf(tu));
            try (var r = q.executeQuery()) {
                while (r.next()) r.getDate(1).toLocalDate().datesUntil(r.getDate(2).toLocalDate().plusDays(1))
                        .filter(d -> !d.isBefore(tu) && !d.isAfter(den)).forEach(ngay::add);
            }
        }
        return List.copyOf(ngay);
    }

    public static int tao(int nhanVien, int coSo, LoaiNghiPhep loai, LocalDate tu, LocalDate den, String lyDo, int actor, boolean quanLy) throws SQLException {
        QuyTacNghiPhep.kiemTra(loai, tu, den, lyDo, LocalDate.now(MUI_GIO), quanLy);
        try (var c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            try (var q = c.prepareStatement("SELECT 1 FROM dbo.NhanVien nv WITH (UPDLOCK, HOLDLOCK) JOIN dbo.PhanQuyenCoSo pq "
                    + "ON pq.maNhanVien = nv.id AND pq.isDeleted = 0 AND pq.maCoSo = ? WHERE nv.id = ? AND nv.isDeleted = 0 AND nv.hoatDong = 1")) {
                q.setInt(1, coSo); q.setInt(2, nhanVien);
                try (var r = q.executeQuery()) { if (!r.next()) throw new IllegalArgumentException("Nhân viên không làm việc tại cơ sở này."); }
            }
            try (var q = c.prepareStatement("SELECT 1 FROM dbo.NghiPhep WITH (UPDLOCK, HOLDLOCK) WHERE maNhanVien = ? AND isDeleted = 0 "
                    + "AND trangThai IN ('CHO_DUYET', 'DA_DUYET') AND tuNgay <= ? AND denNgay >= ?")) {
                q.setInt(1, nhanVien); q.setDate(2, java.sql.Date.valueOf(den)); q.setDate(3, java.sql.Date.valueOf(tu));
                try (var r = q.executeQuery()) { if (r.next()) throw new IllegalArgumentException("Đã có đơn nghỉ trùng khoảng ngày này."); }
            }
            int id;
            try (var q = c.prepareStatement("INSERT dbo.NghiPhep(maNhanVien, maCoSo, loaiNghiPhep, tuNgay, denNgay, lyDo, createdBy, createdAt) "
                    + "OUTPUT INSERTED.id VALUES(?, ?, ?, ?, ?, ?, ?, ?)")) {
                q.setInt(1, nhanVien); q.setInt(2, coSo); q.setString(3, loai.name());
                q.setDate(4, java.sql.Date.valueOf(tu)); q.setDate(5, java.sql.Date.valueOf(den));
                q.setString(6, lyDo.trim()); q.setInt(7, actor);
                // Ngày làm đơn theo giờ phòng khám; máy chủ SQL có thể chạy giờ UTC.
                q.setTimestamp(8, Timestamp.valueOf(LocalDateTime.now(MUI_GIO)));
                try (var r = q.executeQuery()) { r.next(); id = r.getInt(1); }
            }
            c.commit();
            return id;
        }
    }

    /** Mọi thông tin cần in trên một đơn. {@code nhanVien} khác null thì chỉ trả đơn của chính người đó. */
    public static Optional<DonIn> chiTiet(int id, int coSo, Integer nhanVien) throws SQLException {
        try (var c = SqlConnection.getConnection(); var q = c.prepareStatement("""
                SELECT n.*, LTRIM(RTRIM(CONCAT(nv.ho, N' ', nv.ten))) hoTen, nv.maNhanVien maNV, nv.ngaySinh, nv.soDienThoai,
                       cv.tenChucVu, cs.tenCoSo, LTRIM(RTRIM(CONCAT(nd.ho, N' ', nd.ten))) tenNguoiDuyet,
                       (SELECT STRING_AGG(k.tenKhoa, N', ') WITHIN GROUP (ORDER BY k.id) FROM dbo.NhanVienKhoa nk JOIN dbo.Khoa k ON k.id = nk.maKhoa
                         WHERE nk.maNhanVien = n.maNhanVien AND nk.isDeleted = 0 AND k.isDeleted = 0 AND k.maCoSo = n.maCoSo) tenKhoa
                FROM dbo.NghiPhep n JOIN dbo.NhanVien nv ON nv.id = n.maNhanVien JOIN dbo.CoSo cs ON cs.id = n.maCoSo
                LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu LEFT JOIN dbo.NhanVien nd ON nd.id = n.nguoiDuyet
                WHERE n.id = ? AND n.maCoSo = ? AND n.isDeleted = 0 AND (? IS NULL OR n.maNhanVien = ?)
                """)) {
            q.setInt(1, id); q.setInt(2, coSo);
            q.setObject(3, nhanVien, Types.INTEGER); q.setObject(4, nhanVien, Types.INTEGER);
            try (var r = q.executeQuery()) {
                if (!r.next()) return Optional.empty();
                var ngaySinh = r.getDate("ngaySinh"); var duyetLuc = r.getTimestamp("duyetLuc");
                return Optional.of(new DonIn(id, r.getString("tenCoSo"), chu(r, "hoTen"), chu(r, "maNV"), ngaySinh == null ? null : ngaySinh.toLocalDate(),
                        chu(r, "tenChucVu"), chu(r, "tenKhoa"), chu(r, "soDienThoai"), r.getString("loaiNghiPhep"),
                        r.getDate("tuNgay").toLocalDate(), r.getDate("denNgay").toLocalDate(), r.getString("lyDo"), r.getString("trangThai"),
                        r.getTimestamp("createdAt").toLocalDateTime(), chu(r, "tenNguoiDuyet"),
                        duyetLuc == null ? null : duyetLuc.toLocalDateTime(), chu(r, "ghiChuDuyet")));
            }
        }
    }

    private static String chu(ResultSet r, String cot) throws SQLException { return Objects.toString(r.getString(cot), ""); }

    public static List<Don> danhSach(int coSo, Integer nhanVien, String trangThai) throws SQLException {
        var ds = new ArrayList<Don>();
        try (var c = SqlConnection.getConnection(); var q = c.prepareStatement("""
                SELECT TOP 500 n.*, ISNULL(nv.maNhanVien, '') maNV, LTRIM(RTRIM(CONCAT(nv.ho, N' ', nv.ten))) hoTen,
                       LTRIM(RTRIM(CONCAT(nd.ho, N' ', nd.ten))) tenNguoiDuyet,
                       (SELECT COUNT(*) FROM dbo.LichLamViec l WHERE l.maNhanVien = n.maNhanVien AND l.maCoSo = n.maCoSo AND l.isDeleted = 0
                          AND l.ngayLamViec BETWEEN n.tuNgay AND n.denNgay) soCaTruc,
                       (SELECT COUNT(*) FROM dbo.LichHen h WHERE h.maBacSi = n.maNhanVien AND h.maCoSo = n.maCoSo AND h.isDeleted = 0
                          AND h.trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN') AND h.thoiGianBatDau >= n.tuNgay
                          AND h.thoiGianBatDau < DATEADD(DAY, 1, n.denNgay)) soLichHen
                FROM dbo.NghiPhep n JOIN dbo.NhanVien nv ON nv.id = n.maNhanVien LEFT JOIN dbo.NhanVien nd ON nd.id = n.nguoiDuyet
                WHERE n.isDeleted = 0 AND n.maCoSo = ? AND (? IS NULL OR n.maNhanVien = ?) AND (? IS NULL OR n.trangThai = ?)
                ORDER BY CASE n.trangThai WHEN 'CHO_DUYET' THEN 0 ELSE 1 END, n.tuNgay DESC, n.id DESC
                """)) {
            q.setInt(1, coSo);
            q.setObject(2, nhanVien, Types.INTEGER); q.setObject(3, nhanVien, Types.INTEGER);
            q.setString(4, trangThai); q.setString(5, trangThai);
            try (var r = q.executeQuery()) {
                while (r.next()) ds.add(new Don(r.getInt("id"), r.getInt("maNhanVien"), r.getString("maNV"), r.getString("hoTen"),
                        r.getString("loaiNghiPhep"), r.getDate("tuNgay").toLocalDate(), r.getDate("denNgay").toLocalDate(),
                        r.getString("lyDo"), r.getString("trangThai"), r.getString("tenNguoiDuyet"),
                        Objects.toString(r.getString("ghiChuDuyet"), ""), r.getInt("soCaTruc"), r.getInt("soLichHen")));
            }
        }
        return ds;
    }

    /** Duyệt hoặc từ chối đơn đang chờ. Nghỉ có lương thì chấm phép cho các ca đã xếp và tính lại lương kỳ đang mở. */
    public static KetQuaDuyet duyet(int id, int coSo, boolean dongY, String ghiChu, int actor) throws SQLException {
        if (!dongY && (ghiChu == null || ghiChu.isBlank())) throw new IllegalArgumentException("Cần nhập lý do từ chối.");
        try (var c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            var don = khoaDon(c, id, coSo);
            if (!"CHO_DUYET".equals(don.trangThai)) throw new IllegalArgumentException("Đơn đã được xử lý trước đó.");
            doiTrangThai(c, id, dongY ? "DA_DUYET" : "TU_CHOI", ghiChu, actor, true);
            int soCa = 0, soLich = 0;
            if (dongY) {
                if (don.loai != LoaiNghiPhep.KHONG_LUONG) soCa = chamPhep(c, don, coSo, actor);
                try (var q = c.prepareStatement("SELECT COUNT(*) FROM dbo.LichHen WHERE maBacSi = ? AND maCoSo = ? AND isDeleted = 0 "
                        + "AND trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN') AND thoiGianBatDau >= ? AND thoiGianBatDau < DATEADD(DAY, 1, ?)")) {
                    q.setInt(1, don.nhanVien); q.setInt(2, coSo);
                    q.setDate(3, java.sql.Date.valueOf(don.tu)); q.setDate(4, java.sql.Date.valueOf(don.den));
                    try (var r = q.executeQuery()) { r.next(); soLich = r.getInt(1); }
                }
            }
            c.commit();
            return new KetQuaDuyet(soCa, soLich);
        }
    }

    /** Người làm đơn rút được đơn chưa tới ngày nghỉ; quản lý hủy được đơn bất kỳ còn hiệu lực. */
    public static void huy(int id, int coSo, int actor, boolean quanLy) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            var don = khoaDon(c, id, coSo);
            if (!quanLy && don.nhanVien != actor) throw new SecurityException("Chỉ được hủy đơn của mình.");
            boolean daDuyet = "DA_DUYET".equals(don.trangThai);
            if (!daDuyet && !"CHO_DUYET".equals(don.trangThai)) throw new IllegalArgumentException("Đơn không còn hiệu lực để hủy.");
            if (daDuyet && !quanLy && !don.tu.isAfter(LocalDate.now(MUI_GIO))) throw new IllegalArgumentException("Đơn đã tới ngày nghỉ, cần quản lý hủy.");
            doiTrangThai(c, id, "HUY", null, actor, false);
            if (daDuyet && don.loai != LoaiNghiPhep.KHONG_LUONG) boChamPhep(c, don, coSo, actor);
            c.commit();
        }
    }

    private record DonKhoa(int nhanVien, LoaiNghiPhep loai, LocalDate tu, LocalDate den, String trangThai) {}
    private record Ca(int id, LocalDate ngay, LocalTime batDau, LocalTime ketThuc) {}

    private static DonKhoa khoaDon(Connection c, int id, int coSo) throws SQLException {
        try (var q = c.prepareStatement("SELECT * FROM dbo.NghiPhep WITH (UPDLOCK, HOLDLOCK) WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
            q.setInt(1, id); q.setInt(2, coSo);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Không tìm thấy đơn nghỉ phép.");
                return new DonKhoa(r.getInt("maNhanVien"), LoaiNghiPhep.valueOf(r.getString("loaiNghiPhep")),
                        r.getDate("tuNgay").toLocalDate(), r.getDate("denNgay").toLocalDate(), r.getString("trangThai"));
            }
        }
    }

    private static void doiTrangThai(Connection c, int id, String moi, String ghiChu, int actor, boolean duyet) throws SQLException {
        try (var q = c.prepareStatement("UPDATE dbo.NghiPhep SET trangThai = ?, updatedAt = SYSDATETIME(), updatedBy = ?"
                + (duyet ? ", nguoiDuyet = ?, duyetLuc = ?, ghiChuDuyet = ?" : "") + " WHERE id = ?")) {
            q.setString(1, moi); q.setInt(2, actor);
            if (duyet) {
                q.setInt(3, actor);
                q.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now(MUI_GIO)));
                q.setString(5, ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim());
            }
            q.setInt(duyet ? 6 : 3, id);
            q.executeUpdate();
        }
    }

    private static int chamPhep(Connection c, DonKhoa don, int coSo, int actor) throws SQLException {
        // Ca đã có chấm công thật thì giữ nguyên, người quản lý tự điều chỉnh.
        var cacCa = cacCa(c, don, coSo, "NOT EXISTS (SELECT 1 FROM dbo.ChamCong cc WHERE cc.maLichLamViec = l.id AND cc.isDeleted = 0)");
        for (var ca : cacCa) {
            try (var q = c.prepareStatement("INSERT dbo.ChamCong(maLichLamViec, trangThai, createdBy) VALUES(?, 'NGHI_PHEP', ?)")) {
                q.setInt(1, ca.id); q.setInt(2, actor); q.executeUpdate();
            }
        }
        tinhLaiLuong(c, cacCa, don.nhanVien, actor);
        return cacCa.size();
    }

    private static void boChamPhep(Connection c, DonKhoa don, int coSo, int actor) throws SQLException {
        var cacCa = cacCa(c, don, coSo, "EXISTS (SELECT 1 FROM dbo.ChamCong cc WHERE cc.maLichLamViec = l.id AND cc.isDeleted = 0 "
                + "AND cc.trangThai = 'NGHI_PHEP' AND cc.thoiGianCheckIn IS NULL)");
        for (var ca : cacCa) {
            try (var q = c.prepareStatement("UPDATE dbo.ChamCong SET isDeleted = 1, deletedAt = SYSDATETIME(), deletedBy = ? "
                    + "WHERE maLichLamViec = ? AND isDeleted = 0 AND trangThai = 'NGHI_PHEP' AND thoiGianCheckIn IS NULL")) {
                q.setInt(1, actor); q.setInt(2, ca.id); q.executeUpdate();
            }
        }
        tinhLaiLuong(c, cacCa, don.nhanVien, actor);
    }

    private static List<Ca> cacCa(Connection c, DonKhoa don, int coSo, String dieuKien) throws SQLException {
        var ds = new ArrayList<Ca>();
        try (var q = c.prepareStatement("SELECT l.id, l.ngayLamViec, t.gioBatDau, t.gioKetThuc FROM dbo.LichLamViec l WITH (UPDLOCK) "
                + "JOIN dbo.CaTruc t ON t.id = l.maCaTruc WHERE l.maNhanVien = ? AND l.maCoSo = ? AND l.isDeleted = 0 "
                + "AND l.ngayLamViec BETWEEN ? AND ? AND " + dieuKien + " ORDER BY l.ngayLamViec, l.id")) {
            q.setInt(1, don.nhanVien); q.setInt(2, coSo);
            q.setDate(3, java.sql.Date.valueOf(don.tu)); q.setDate(4, java.sql.Date.valueOf(don.den));
            try (var r = q.executeQuery()) {
                while (r.next()) ds.add(new Ca(r.getInt(1), r.getDate(2).toLocalDate(), r.getTime(3).toLocalTime(), r.getTime(4).toLocalTime()));
            }
        }
        return ds;
    }

    private static void tinhLaiLuong(Connection c, List<Ca> cacCa, int nhanVien, int actor) throws SQLException {
        var cacKy = new LinkedHashSet<DongBoLuongTheoChamCong.KyMo>();
        for (var ca : cacCa) cacKy.addAll(DongBoLuongTheoChamCong.khoaKyLuongDangMo(c, ca.ngay,
                ca.ketThuc.isAfter(ca.batDau) ? ca.ngay.atTime(ca.ketThuc) : ca.ngay.plusDays(1).atTime(ca.ketThuc)));
        DongBoLuongTheoChamCong.tinhLaiDongLuong(c, List.copyOf(cacKy), nhanVien, actor, LocalDateTime.now(MUI_GIO));
    }
}
