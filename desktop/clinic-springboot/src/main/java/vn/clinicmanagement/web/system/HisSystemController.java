package vn.clinicmanagement.web.system;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;
import vn.clinicmanagement.web.security.QuyenWeb;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

@RestController
@RequestMapping("/api/his/system")
public class HisSystemController {

    public record ToggleStatusRequest(boolean active) {}
    public record UpdateSettingRequest(String value) {}

    private final HeThongRepository sysRepo;
    private final QuyenWeb quyen;

    public HisSystemController(HeThongRepository sysRepo, QuyenWeb quyen) {
        this.quyen = quyen;
        this.sysRepo = sysRepo;
    }

    @GetMapping("/employees")
    public Map<String, Object> listEmployees(
            HttpServletRequest req,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        quyen.yeuCauQuanTri();
        HisAuthFilter.requirePrincipal(req);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;

        String kw = keyword.trim();
        String where = "FROM dbo.NhanVien nv LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu WHERE nv.isDeleted = 0 "
                + (kw.isEmpty() ? "" : "AND (ISNULL(nv.maNhanVien,'') LIKE ? OR (ISNULL(nv.ho,N'') + N' ' + ISNULL(nv.ten,N'')) LIKE ? OR ISNULL(nv.username,'') LIKE ? OR ISNULL(nv.soDienThoai,'') LIKE ?) ");

        long total = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    for (int i = 1; i <= 4; i++) cnt.setString(i, like);
                }
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            String sql = "SELECT nv.id, ISNULL(nv.maNhanVien, '') AS maNV, "
                    + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS hoTen, "
                    + "ISNULL(nv.username, '') AS username, ISNULL(nv.soDienThoai, '') AS sdt, "
                    + "ISNULL(nv.email, '') AS email, ISNULL(cv.tenChucVu, N'') AS chucVu, "
                    + "nv.hoatDong, nv.dangNhapCuoi "
                    + where
                    + "ORDER BY nv.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    for (int i = 0; i < 4; i++) ps.setString(idx++, like);
                }
                ps.setInt(idx++, offset);
                ps.setInt(idx, safeSize);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var lastLogin = rs.getTimestamp("dangNhapCuoi");
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", rs.getInt("id"));
                        m.put("maNV", safe(rs.getString("maNV")));
                        m.put("hoTen", safe(rs.getString("hoTen")));
                        m.put("username", safe(rs.getString("username")));
                        m.put("sdt", safe(rs.getString("sdt")));
                        m.put("email", safe(rs.getString("email")));
                        m.put("chucVu", safe(rs.getString("chucVu")));
                        m.put("hoatDong", rs.getBoolean("hoatDong"));
                        m.put("dangNhapCuoi", lastLogin == null ? "" : lastLogin.toLocalDateTime().toString());
                        items.add(m);
                    }
                }
            }
        }
        return Map.of("items", items, "total", total, "page", safePage, "pageSize", safeSize);
    }

    @PatchMapping("/employees/{id}/status")
    public Map<String, Object> toggleEmployeeStatus(
            HttpServletRequest req,
            @PathVariable int id,
            @RequestBody ToggleStatusRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (!"ADMIN".equalsIgnoreCase(p.roleCode())) {
            throw new ApiException(403, "FORBIDDEN", "Chỉ quản trị viên mới có quyền khóa/mở tài khoản nhân sự.");
        }
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.NhanVien SET hoatDong = ?, updatedAt = GETDATE(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
            ps.setBoolean(1, body.active());
            ps.setInt(2, p.userId());
            ps.setInt(3, id);
            if (ps.executeUpdate() == 0) {
                throw new ApiException(404, "NOT_FOUND", "Không tìm thấy nhân viên #" + id);
            }
        }
        return Map.of("ok", true);
    }

    @GetMapping("/roles")
    public List<Map<String, Object>> listRoles(HttpServletRequest req) throws SQLException {
        quyen.yeuCauQuanTri();
        HisAuthFilter.requirePrincipal(req);
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id, tenVaiTro, ISNULL(moTa, N'') AS moTa FROM dbo.VaiTro WHERE isDeleted = 0 ORDER BY id")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ten = safe(rs.getString("tenVaiTro"));
                    list.add(Map.of(
                            "id", rs.getInt("id"),
                            "maVaiTro", ten,
                            "tenVaiTro", ten,
                            "moTa", safe(rs.getString("moTa"))
                    ));
                }
            }
        }
        return list;
    }

    @GetMapping("/roles/{roleId}/permissions")
    public List<Map<String, Object>> getRolePermissions(HttpServletRequest req, @PathVariable int roleId) {
        quyen.yeuCauQuanTri();
        HisAuthFilter.requirePrincipal(req);
        return sysRepo.getMaTranQuyenTheoVaiTro(roleId).stream().map(m -> Map.<String, Object>of(
                "id", m.getId(),
                "phanHe", safe(m.getPhanHe()),
                "hanhDong", m.getHanhDong() != null ? m.getHanhDong().name() : "",
                "phamViDuLieu", m.getPhamViDuLieu() != null ? m.getPhamViDuLieu().name() : "",
                "duocPhep", m.isDuocPhep()
        )).toList();
    }

    @GetMapping("/audit")
    public Map<String, Object> listAuditLogs(
            HttpServletRequest req,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        quyen.yeuCauQuanTri();
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;

        String kw = keyword.trim();
        String where = "FROM dbo.NhatKyHeThong n LEFT JOIN dbo.NhanVien nv ON nv.id = n.maNhanVien "
                + "WHERE n.isDeleted = 0 AND (n.maCoSo = ? OR n.maCoSo IS NULL) "
                + (kw.isEmpty() ? "" : "AND (ISNULL(n.hanhDong,'') LIKE ? OR ISNULL(n.loaiDoiTuong,'') LIKE ? OR ISNULL(n.maDoiTuong,'') LIKE ? OR (ISNULL(nv.ho,N'') + N' ' + ISNULL(nv.ten,N'')) LIKE ?) ");

        long total = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                cnt.setInt(1, p.facilityId());
                if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    for (int i = 2; i <= 5; i++) cnt.setString(i, like);
                }
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            String sql = "SELECT n.id, n.thoiGian, ISNULL(n.hanhDong, '') AS hanhDong, "
                    + "ISNULL(n.loaiDoiTuong, '') AS loaiDoiTuong, ISNULL(n.maDoiTuong, '') AS maDoiTuong, "
                    + "ISNULL(n.ketQua, '') AS ketQua, ISNULL(n.chiTiet, N'') AS chiTiet, "
                    + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS actor "
                    + where
                    + "ORDER BY n.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                int idx = 1;
                ps.setInt(idx++, p.facilityId());
                if (!kw.isEmpty()) {
                    String like = "%" + kw + "%";
                    for (int i = 0; i < 4; i++) ps.setString(idx++, like);
                }
                ps.setInt(idx++, offset);
                ps.setInt(idx, safeSize);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var ts = rs.getTimestamp("thoiGian");
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", rs.getLong("id"));
                        m.put("thoiGian", ts == null ? "" : ts.toLocalDateTime().toString());
                        m.put("hanhDong", safe(rs.getString("hanhDong")));
                        m.put("loaiDoiTuong", safe(rs.getString("loaiDoiTuong")));
                        m.put("maDoiTuong", safe(rs.getString("maDoiTuong")));
                        m.put("ketQua", safe(rs.getString("ketQua")));
                        m.put("chiTiet", safe(rs.getString("chiTiet")));
                        m.put("actor", safe(rs.getString("actor")));
                        items.add(m);
                    }
                }
            }
        }
        return Map.of("items", items, "total", total, "page", safePage, "pageSize", safeSize);
    }

    @GetMapping("/settings")
    public List<Map<String, Object>> listSettings(HttpServletRequest req) {
        quyen.yeuCauQuanTri();
        HisAuthFilter.requirePrincipal(req);
        return sysRepo.getTatCaThamSoHeThong().stream().map(s -> Map.<String, Object>of(
                "id", s.getId(),
                "maThamSo", safe(s.getMaThamSo()),
                "tenThamSo", safe(s.getTenThamSo()),
                "giaTri", safe(s.getGiaTri()),
                "moTa", safe(s.getMoTa())
        )).toList();
    }

    @PutMapping("/settings/{key}")
    public Map<String, Object> updateSetting(
            HttpServletRequest req,
            @PathVariable String key,
            @RequestBody UpdateSettingRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (!"ADMIN".equalsIgnoreCase(p.roleCode())) {
            throw new ApiException(403, "FORBIDDEN", "Chỉ quản trị viên mới có quyền sửa tham số hệ thống.");
        }
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.ThamSoHeThong SET giaTri = ?, updatedAt = GETDATE(), updatedBy = ? WHERE maThamSo = ? AND isDeleted = 0")) {
            ps.setString(1, body != null ? safe(body.value()) : "");
            ps.setInt(2, p.userId());
            ps.setString(3, key);
            if (ps.executeUpdate() == 0) {
                throw new ApiException(404, "NOT_FOUND", "Không tìm thấy tham số " + key);
            }
        }
        return Map.of("ok", true);
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}
