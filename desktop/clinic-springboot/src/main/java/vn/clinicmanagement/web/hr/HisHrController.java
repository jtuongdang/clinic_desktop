package vn.clinicmanagement.web.hr;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@RestController
@RequestMapping("/api/his/hr")
public class HisHrController {

    public record CreateScheduleRequest(
            int employeeId,
            int shiftId,
            Integer roomId,
            Integer departmentId,
            String date,
            String note) {}

    public record ToggleActiveRequest(boolean active) {}

    @GetMapping("/init")
    public Map<String, Object> init(HttpServletRequest req) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        boolean isAdmin = isAdmin(p);

        List<Map<String, Object>> shifts = new ArrayList<>();
        List<Map<String, Object>> rooms = new ArrayList<>();
        List<Map<String, Object>> departments = new ArrayList<>();
        List<Map<String, Object>> employees = new ArrayList<>();

        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, tenCa, CONVERT(VARCHAR(5), gioBatDau, 108) AS startStr, CONVERT(VARCHAR(5), gioKetThuc, 108) AS endStr "
                            + "FROM dbo.CaTruc WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY gioBatDau, id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    shifts.add(Map.of(
                            "id", rs.getInt("id"),
                            "tenCa", safe(rs.getString("tenCa")),
                            "gioBatDau", safe(rs.getString("startStr")),
                            "gioKetThuc", safe(rs.getString("endStr"))
                    ));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT pk.id, pk.tenPhong, pk.maKhoa, ISNULL(k.tenKhoa, N'') AS tenKhoa, "
                            + "(SELECT COUNT(*) FROM dbo.LichLamViec l WHERE l.maPhongKham = pk.id AND l.isDeleted = 0) AS shiftCnt "
                            + "FROM dbo.PhongKham pk JOIN dbo.Khoa k ON k.id = pk.maKhoa "
                            + "WHERE pk.isDeleted = 0 AND pk.hoatDong = 1 AND k.maCoSo = ? "
                            + "AND pk.tenPhong NOT LIKE N'%VIP 88%' "
                            + "ORDER BY shiftCnt DESC, pk.tenPhong ASC")) {
                ps.setInt(1, p.facilityId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        rooms.add(Map.of(
                                "id", rs.getInt("id"),
                                "tenPhong", safe(rs.getString("tenPhong")),
                                "maKhoa", rs.getInt("maKhoa"),
                                "tenKhoa", safe(rs.getString("tenKhoa")),
                                "shiftCount", rs.getInt("shiftCnt")
                        ));
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, tenKhoa FROM dbo.Khoa WHERE isDeleted = 0 AND hoatDong = 1 AND maCoSo = ? ORDER BY tenKhoa")) {
                ps.setInt(1, p.facilityId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        departments.add(Map.of("id", rs.getInt(1), "tenKhoa", safe(rs.getString(2))));
                    }
                }
            }

            String empSql = isAdmin
                    ? "SELECT nv.id, ISNULL(nv.maNhanVien,'') AS maNV, LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) AS hoTen, ISNULL(cv.tenChucVu,N'') AS chucVu "
                    + "FROM dbo.NhanVien nv LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu WHERE nv.isDeleted = 0 ORDER BY nv.ho, nv.ten"
                    : "SELECT nv.id, ISNULL(nv.maNhanVien,'') AS maNV, LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) AS hoTen, ISNULL(cv.tenChucVu,N'') AS chucVu "
                    + "FROM dbo.NhanVien nv LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu WHERE nv.isDeleted = 0 AND nv.id = ?";
            try (PreparedStatement ps = conn.prepareStatement(empSql)) {
                if (!isAdmin) ps.setInt(1, p.userId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        employees.add(Map.of(
                                "id", rs.getInt("id"),
                                "maNV", safe(rs.getString("maNV")),
                                "hoTen", safe(rs.getString("hoTen")),
                                "chucVu", safe(rs.getString("chucVu"))
                        ));
                    }
                }
            }
        }

        return Map.of(
                "isAdmin", isAdmin,
                "currentUserId", p.userId(),
                "shifts", shifts,
                "rooms", rooms,
                "departments", departments,
                "employees", employees
        );
    }

    @GetMapping("/staff")
    public Map<String, Object> listStaff(
            HttpServletRequest req,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        boolean isAdmin = isAdmin(p);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;

        String kw = keyword.trim();
        StringBuilder where = new StringBuilder(
                "FROM dbo.NhanVien nv LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu WHERE nv.isDeleted = 0 ");
        if (!isAdmin) {
            where.append("AND nv.id = ? ");
        } else if (!kw.isEmpty()) {
            where.append("AND (ISNULL(nv.maNhanVien,'') LIKE ? OR (ISNULL(nv.ho,N'') + N' ' + ISNULL(nv.ten,N'')) LIKE ? OR ISNULL(nv.username,'') LIKE ? OR ISNULL(nv.soDienThoai,'') LIKE ?) ");
        }

        long total = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                if (!isAdmin) {
                    cnt.setInt(1, p.userId());
                } else if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    for (int i = 1; i <= 4; i++) cnt.setString(i, like);
                }
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            String sql = "SELECT nv.id, ISNULL(nv.maNhanVien,'') AS maNV, "
                    + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) AS hoTen, "
                    + "ISNULL(nv.username,'') AS username, ISNULL(nv.soDienThoai,'') AS sdt, "
                    + "ISNULL(nv.email,'') AS email, ISNULL(nv.diaChi,N'') AS diaChi, "
                    + "ISNULL(nv.gioiTinh,'') AS gioiTinh, nv.ngaySinh, nv.ngayVaoLam, "
                    + "ISNULL(nv.chungChiHanhNghe,'') AS cchn, ISNULL(nv.luongCoBan, 0) AS luongCoBan, "
                    + "ISNULL(nv.heSoLuong, 1) AS heSoLuong, ISNULL(nv.phuCap, 0) AS phuCap, "
                    + "nv.hoatDong, ISNULL(cv.tenChucVu,N'') AS chucVu "
                    + where
                    + "ORDER BY nv.id ASC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                if (!isAdmin) {
                    ps.setInt(idx++, p.userId());
                } else if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    for (int i = 0; i < 4; i++) ps.setString(idx++, like);
                }
                ps.setInt(idx++, offset);
                ps.setInt(idx, safeSize);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var dob = rs.getDate("ngaySinh");
                        var joinDate = rs.getDate("ngayVaoLam");
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", rs.getInt("id"));
                        m.put("maNV", safe(rs.getString("maNV")));
                        m.put("hoTen", safe(rs.getString("hoTen")));
                        m.put("username", safe(rs.getString("username")));
                        m.put("sdt", safe(rs.getString("sdt")));
                        m.put("email", safe(rs.getString("email")));
                        m.put("diaChi", safe(rs.getString("diaChi")));
                        m.put("gioiTinh", safe(rs.getString("gioiTinh")));
                        m.put("ngaySinh", dob == null ? "" : dob.toString());
                        m.put("ngayVaoLam", joinDate == null ? "" : joinDate.toString());
                        m.put("cchn", safe(rs.getString("cchn")));
                        m.put("luongCoBan", rs.getBigDecimal("luongCoBan"));
                        m.put("heSoLuong", rs.getBigDecimal("heSoLuong"));
                        m.put("phuCap", rs.getBigDecimal("phuCap"));
                        m.put("hoatDong", rs.getBoolean("hoatDong"));
                        m.put("chucVu", safe(rs.getString("chucVu")));
                        items.add(m);
                    }
                }
            }
        }
        return Map.of("isAdmin", isAdmin, "items", items, "total", total, "page", safePage, "pageSize", safeSize);
    }

    @PatchMapping("/staff/{id}/status")
    public Map<String, Object> toggleStaffStatus(
            HttpServletRequest req,
            @PathVariable int id,
            @RequestBody ToggleActiveRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        requireAdmin(p);
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.NhanVien SET hoatDong = ?, updatedAt = GETDATE(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
            ps.setBoolean(1, body.active());
            ps.setInt(2, p.userId());
            ps.setInt(3, id);
            if (ps.executeUpdate() == 0) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy nhân viên #" + id);
        }
        return Map.of("ok", true);
    }

    @GetMapping("/schedules")
    public Map<String, Object> listSchedules(
            HttpServletRequest req,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) Integer roomId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        boolean isAdmin = isAdmin(p);

        YearMonth ym;
        try {
            ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month.trim());
        } catch (Exception e) {
            ym = YearMonth.now();
        }
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        Integer effectiveEmpId = isAdmin ? employeeId : Integer.valueOf(p.userId());

        StringBuilder sql = new StringBuilder(
                "SELECT l.id, l.maNhanVien, l.maCaTruc, l.maKhoa, l.maPhongKham, l.ngayLamViec, "
                        + "ISNULL(l.trangThai, 'DA_XEP_LICH') AS trangThai, ISNULL(l.ghiChu, N'') AS ghiChu, "
                        + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) AS tenNhanVien, "
                        + "ISNULL(nv.maNhanVien,'') AS maNV, ISNULL(cv.tenChucVu,N'') AS chucVu, "
                        + "ISNULL(ca.tenCa, N'Ca trực') AS tenCa, "
                        + "CONVERT(VARCHAR(5), ca.gioBatDau, 108) AS gioBatDau, "
                        + "CONVERT(VARCHAR(5), ca.gioKetThuc, 108) AS gioKetThuc, "
                        + "ISNULL(pk.tenPhong, N'') AS tenPhong, ISNULL(k.tenKhoa, N'') AS tenKhoa "
                        + "FROM dbo.LichLamViec l "
                        + "JOIN dbo.NhanVien nv ON nv.id = l.maNhanVien "
                        + "LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu "
                        + "LEFT JOIN dbo.CaTruc ca ON ca.id = l.maCaTruc "
                        + "LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham "
                        + "LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa "
                        + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.ngayLamViec >= ? AND l.ngayLamViec <= ? ");

        List<Object> params = new ArrayList<>();
        params.add(p.facilityId());
        params.add(java.sql.Date.valueOf(start));
        params.add(java.sql.Date.valueOf(end));

        if (effectiveEmpId != null && effectiveEmpId > 0) {
            sql.append("AND l.maNhanVien = ? ");
            params.add(effectiveEmpId);
        }
        if (roomId != null && roomId > 0) {
            sql.append("AND l.maPhongKham = ? ");
            params.add(roomId);
        }
        sql.append("ORDER BY l.ngayLamViec ASC, ca.gioBatDau ASC, l.id ASC");

        List<Map<String, Object>> items = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof Integer iv) ps.setInt(i + 1, iv);
                else if (val instanceof java.sql.Date dv) ps.setDate(i + 1, dv);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("employeeId", rs.getInt("maNhanVien"));
                    m.put("maNV", safe(rs.getString("maNV")));
                    m.put("tenNhanVien", safe(rs.getString("tenNhanVien")));
                    m.put("chucVu", safe(rs.getString("chucVu")));
                    m.put("shiftId", rs.getInt("maCaTruc"));
                    m.put("tenCa", safe(rs.getString("tenCa")));
                    m.put("gioBatDau", safe(rs.getString("gioBatDau")));
                    m.put("gioKetThuc", safe(rs.getString("gioKetThuc")));
                    m.put("roomId", rs.getObject("maPhongKham"));
                    m.put("tenPhong", safe(rs.getString("tenPhong")));
                    m.put("tenKhoa", safe(rs.getString("tenKhoa")));
                    m.put("date", rs.getDate("ngayLamViec").toString());
                    m.put("trangThai", safe(rs.getString("trangThai")));
                    m.put("ghiChu", safe(rs.getString("ghiChu")));
                    items.add(m);
                }
            }
        }
        return Map.of("isAdmin", isAdmin, "month", ym.toString(), "items", items, "total", items.size());
    }

    @PostMapping("/schedules")
    public Map<String, Object> createSchedule(HttpServletRequest req, @RequestBody CreateScheduleRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        requireAdmin(p);
        if (body == null || body.employeeId() <= 0 || body.shiftId() <= 0 || body.date() == null || body.date().isBlank()) {
            throw new ApiException(400, "INVALID_SCHEDULE", "Vui lòng chọn nhân viên, ca trực và ngày trực.");
        }
        LocalDate workDate = LocalDate.parse(body.date().trim());
        try (Connection conn = SqlConnection.getConnection()) {
            if (vn.clinicmanagement.infrastructure.persistence.nhansu.NghiPhepRepository.dangNghi(conn, body.employeeId(), workDate)) {
                throw new ApiException(409, "ON_LEAVE", "Nhân viên đã được duyệt nghỉ phép ngày này.");
            }
            int deptId = body.departmentId() != null && body.departmentId() > 0 ? body.departmentId() : p.departmentId();
            if (body.roomId() != null && body.roomId() > 0) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT maKhoa FROM dbo.PhongKham WHERE id = ?")) {
                    ps.setInt(1, body.roomId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) deptId = rs.getInt(1);
                    }
                }
            }

            String sql = "INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, 'LAM_VIEC', 'PHAT_SINH_THU_CONG', ?, ?)";
            int newId;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, body.employeeId());
                ps.setInt(2, body.shiftId());
                ps.setInt(3, p.facilityId());
                ps.setInt(4, deptId);
                if (body.roomId() != null && body.roomId() > 0) ps.setInt(5, body.roomId());
                else ps.setNull(5, Types.INTEGER);
                ps.setDate(6, java.sql.Date.valueOf(workDate));
                ps.setString(7, safe(body.note()));
                ps.setInt(8, p.userId());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    newId = rs.getInt(1);
                }
            }
            return Map.of("ok", true, "id", newId);
        }
    }

    @DeleteMapping("/schedules/{id}")
    public Map<String, Object> deleteSchedule(HttpServletRequest req, @PathVariable int id) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        requireAdmin(p);
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.LichLamViec SET isDeleted = 1, deletedAt = GETDATE(), deletedBy = ? WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
            ps.setInt(1, p.userId());
            ps.setInt(2, id);
            ps.setInt(3, p.facilityId());
            if (ps.executeUpdate() == 0) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy lịch trực #" + id);
        }
        return Map.of("ok", true);
    }

    @GetMapping("/attendance")
    public Map<String, Object> listAttendance(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        boolean isAdmin = isAdmin(p);
        LocalDate fDate = (from == null || from.isBlank()) ? LocalDate.now().withDayOfMonth(1) : LocalDate.parse(from);
        LocalDate tDate = (to == null || to.isBlank()) ? LocalDate.now() : LocalDate.parse(to);
        Integer effectiveEmpId = isAdmin ? employeeId : Integer.valueOf(p.userId());
        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;

        StringBuilder where = new StringBuilder(
                "FROM dbo.ChamCong cc "
                        + "JOIN dbo.LichLamViec l ON l.id = cc.maLichLamViec "
                        + "JOIN dbo.NhanVien nv ON nv.id = l.maNhanVien "
                        + "LEFT JOIN dbo.CaTruc ca ON ca.id = l.maCaTruc "
                        + "WHERE cc.isDeleted = 0 AND l.isDeleted = 0 AND l.maCoSo = ? AND l.ngayLamViec >= ? AND l.ngayLamViec <= ? ");
        if (effectiveEmpId != null && effectiveEmpId > 0) where.append("AND l.maNhanVien = ? ");

        long total = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                cnt.setInt(1, p.facilityId());
                cnt.setDate(2, java.sql.Date.valueOf(fDate));
                cnt.setDate(3, java.sql.Date.valueOf(tDate));
                if (effectiveEmpId != null && effectiveEmpId > 0) cnt.setInt(4, effectiveEmpId);
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            String sql = "SELECT cc.id, l.ngayLamViec, LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) AS hoTen, "
                    + "ISNULL(nv.maNhanVien,'') AS maNV, ISNULL(ca.tenCa,N'') AS tenCa, "
                    + "cc.thoiGianCheckIn, cc.thoiGianCheckOut, ISNULL(cc.trangThai,'') AS trangThai, "
                    + "ISNULL(cc.soGioLam,0) AS soGioLam, ISNULL(cc.soGioDiMuon,0) AS soGioDiMuon, ISNULL(cc.soGioVeSom,0) AS soGioVeSom "
                    + where
                    + "ORDER BY l.ngayLamViec DESC, cc.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                ps.setInt(idx++, p.facilityId());
                ps.setDate(idx++, java.sql.Date.valueOf(fDate));
                ps.setDate(idx++, java.sql.Date.valueOf(tDate));
                if (effectiveEmpId != null && effectiveEmpId > 0) ps.setInt(idx++, effectiveEmpId);
                ps.setInt(idx++, offset);
                ps.setInt(idx, safeSize);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var ci = rs.getTimestamp("thoiGianCheckIn");
                        var co = rs.getTimestamp("thoiGianCheckOut");
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", rs.getInt("id"));
                        m.put("ngay", rs.getDate("ngayLamViec").toString());
                        m.put("maNV", safe(rs.getString("maNV")));
                        m.put("hoTen", safe(rs.getString("hoTen")));
                        m.put("tenCa", safe(rs.getString("tenCa")));
                        m.put("checkIn", ci == null ? "" : ci.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                        m.put("checkOut", co == null ? "" : co.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                        m.put("trangThai", safe(rs.getString("trangThai")));
                        m.put("soGioLam", rs.getBigDecimal("soGioLam"));
                        m.put("soGioDiMuon", rs.getBigDecimal("soGioDiMuon"));
                        m.put("soGioVeSom", rs.getBigDecimal("soGioVeSom"));
                        items.add(m);
                    }
                }
            }
        }
        return Map.of("isAdmin", isAdmin, "items", items, "total", total, "page", safePage, "pageSize", safeSize);
    }

    @GetMapping("/payroll")
    public Map<String, Object> listPayroll(
            HttpServletRequest req,
            @RequestParam(required = false) Integer periodId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        boolean isAdmin = isAdmin(p);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;

        List<Map<String, Object>> periods = new ArrayList<>();
        List<Map<String, Object>> slips = new ArrayList<>();
        long total = 0;

        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, tenKy, thang, nam, daChot FROM dbo.KyLuong WHERE isDeleted = 0 ORDER BY nam DESC, thang DESC, id DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    periods.add(Map.of(
                            "id", rs.getInt("id"),
                            "tenKy", safe(rs.getString("tenKy")),
                            "thang", rs.getInt("thang"),
                            "nam", rs.getInt("nam"),
                            "daChot", rs.getBoolean("daChot")
                    ));
                }
            }

            Integer activePeriodId = periodId;
            if ((activePeriodId == null || activePeriodId <= 0) && !periods.isEmpty()) {
                activePeriodId = (Integer) periods.get(0).get("id");
            }

            if (activePeriodId != null && activePeriodId > 0) {
                String where = "FROM dbo.BangLuong bl JOIN dbo.NhanVien nv ON nv.id = bl.maNhanVien "
                        + "LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu "
                        + "WHERE bl.isDeleted = 0 AND bl.maKyLuong = ? "
                        + (isAdmin ? "" : "AND bl.maNhanVien = ? ");

                try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                    cnt.setInt(1, activePeriodId);
                    if (!isAdmin) cnt.setInt(2, p.userId());
                    try (ResultSet rs = cnt.executeQuery()) {
                        if (rs.next()) total = rs.getLong(1);
                    }
                }

                String sql = "SELECT bl.id, bl.maNhanVien, ISNULL(nv.maNhanVien,'') AS maNV, "
                        + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho,N''),N' ',ISNULL(nv.ten,N'')))) AS hoTen, "
                        + "ISNULL(cv.tenChucVu,N'') AS chucVu, "
                        + "ISNULL(bl.luongCoBan,0) AS luongCoBan, ISNULL(bl.heSoLuong,1) AS heSoLuong, "
                        + "ISNULL(bl.tongPhuCap,0) AS tongPhuCap, ISNULL(bl.tongThuLaoKham,0) AS tongThuLaoKham, "
                        + "ISNULL(bl.tongKhauTru,0) AS tongKhauTru, ISNULL(bl.thucLinh,0) AS thucLinh "
                        + where
                        + "ORDER BY nv.id ASC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    int idx = 1;
                    ps.setInt(idx++, activePeriodId);
                    if (!isAdmin) ps.setInt(idx++, p.userId());
                    ps.setInt(idx++, offset);
                    ps.setInt(idx, safeSize);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("id", rs.getInt("id"));
                            m.put("employeeId", rs.getInt("maNhanVien"));
                            m.put("maNV", safe(rs.getString("maNV")));
                            m.put("hoTen", safe(rs.getString("hoTen")));
                            m.put("chucVu", safe(rs.getString("chucVu")));
                            m.put("luongCoBan", rs.getBigDecimal("luongCoBan"));
                            m.put("heSoLuong", rs.getBigDecimal("heSoLuong"));
                            m.put("tongPhuCap", rs.getBigDecimal("tongPhuCap"));
                            m.put("tongThuLaoKham", rs.getBigDecimal("tongThuLaoKham"));
                            m.put("tongKhauTru", rs.getBigDecimal("tongKhauTru"));
                            m.put("thucLinh", rs.getBigDecimal("thucLinh"));
                            slips.add(m);
                        }
                    }
                }
            }
        }

        return Map.of("isAdmin", isAdmin, "periods", periods, "slips", slips, "total", total, "page", safePage, "pageSize", safeSize);
    }

    private static boolean isAdmin(HisSessionPrincipal p) {
        return p != null && "ADMIN".equalsIgnoreCase(p.roleCode());
    }

    private static void requireAdmin(HisSessionPrincipal p) {
        if (!isAdmin(p)) {
            throw new ApiException(403, "FORBIDDEN", "Chỉ Quản trị viên (ADMIN) mới có quyền quản lý & thao tác dữ liệu nhân sự.");
        }
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}
