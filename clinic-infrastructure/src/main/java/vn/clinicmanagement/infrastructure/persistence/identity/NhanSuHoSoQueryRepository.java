package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.NhanSuHoSoPort.DepartmentOption;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeDetail;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.EmployeeRow;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.PositionOption;
import vn.clinicmanagement.application.hr.NhanSuHoSoPort.ProfileExtra;
import vn.clinicmanagement.application.hr.PBKDF2NhanVienMatKhauBoBam;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static vn.clinicmanagement.infrastructure.persistence.identity.NhanSuQueryRepository.*;

/** Truy vấn và cập nhật hồ sơ nhân viên, chức vụ, khoa phòng và mật khẩu. */
final class NhanSuHoSoQueryRepository {
    private final JdbcConnectionProvider connections;
    private final NhanSuPhanQuyenQueryRepository roles;

    NhanSuHoSoQueryRepository(JdbcConnectionProvider connections, NhanSuPhanQuyenQueryRepository roles) {
        this.connections = connections;
        this.roles = roles;
    }

    List<EmployeeRow> listEmployees(int facilityId) {
        String sql = """
                SELECT nv.id, ISNULL(nv.maNhanVien, N'') maNhanVien,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) fullName,
                       ISNULL(nv.username, N'') username,
                       ISNULL(nv.soDienThoai, N'') soDienThoai,
                       ISNULL(nv.email, N'') email,
                       ISNULL(cv.tenChucVu, N'') tenChucVu,
                       nv.hoatDong
                FROM dbo.NhanVien nv
                LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu AND cv.isDeleted = 0
                WHERE nv.isDeleted = 0
                ORDER BY nv.ten, nv.ho, nv.id
                """;
        List<EmployeeRow> baseRows = new ArrayList<>();
        Map<Integer, List<String>> rolesByEmp = new HashMap<>();
        Map<Integer, List<String>> deptsByEmp = new HashMap<>();
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            try (var ps = c.prepareStatement(
                    "SELECT nvt.maNhanVien, vt.tenVaiTro FROM dbo.NhanVienVaiTro nvt JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro WHERE nvt.isDeleted = 0 AND vt.isDeleted = 0");
                 var rs = ps.executeQuery()) {
                while (rs.next()) {
                    rolesByEmp.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(text(rs, "tenVaiTro"));
                }
            }
            try (var ps = c.prepareStatement(
                    "SELECT nvk.maNhanVien, k.tenKhoa FROM dbo.NhanVienKhoa nvk JOIN dbo.Khoa k ON k.id = nvk.maKhoa WHERE nvk.isDeleted = 0 AND k.isDeleted = 0 AND k.maCoSo = ?")) {
                ps.setInt(1, facilityId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        deptsByEmp.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>()).add(text(rs, "tenKhoa"));
                    }
                }
            }
            try (var ps = c.prepareStatement(sql); var rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    baseRows.add(new EmployeeRow(
                            id,
                            text(rs, "maNhanVien"),
                            text(rs, "fullName"),
                            text(rs, "username"),
                            text(rs, "soDienThoai"),
                            text(rs, "email"),
                            text(rs, "tenChucVu"),
                            String.join(", ", rolesByEmp.getOrDefault(id, List.of())),
                            String.join(", ", deptsByEmp.getOrDefault(id, List.of())),
                            rs.getBoolean("hoatDong")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách nhân viên.", ex);
        }
        return List.copyOf(baseRows);
    }

    List<PositionOption> listPositions() {
        String sql = "SELECT id, tenChucVu FROM dbo.ChucVu WHERE isDeleted = 0 ORDER BY id";
        List<PositionOption> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(new PositionOption(rs.getInt("id"), text(rs, "tenChucVu")));
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(list);
    }

    List<DepartmentOption> listDepartments(int facilityId) {
        String sql = "SELECT id, tenKhoa FROM dbo.Khoa WHERE maCoSo = ? AND isDeleted = 0 ORDER BY tenKhoa";
        List<DepartmentOption> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(new DepartmentOption(rs.getInt("id"), text(rs, "tenKhoa")));
            }
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(list);
    }

    EmployeeDetail getEmployeeDetail(int employeeId) {
        String sql = """
                SELECT id, maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh,
                       maChucVu, username, chungChiHanhNghe, ngayVaoLam, luongCoBan, heSoLuong, phuCap, hoatDong,
                       ngayNghiViec, lyDoNghiViec, dangNhapCuoi,
                       soCccd, ngayCapCccd, noiCapCccd, lienHeKhanCap,
                       trinhDoChuyenMon, chuyenKhoa, ngayCapCchn, ngayHetHanCchn,
                       loaiHopDong, ngayHetHanHopDong, soTaiKhoanNganHang, tenNganHang, maSoThueCaNhan, soSoBhxh
                FROM dbo.NhanVien
                WHERE id = ? AND isDeleted = 0
                """;
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            List<Integer> roleIds = new ArrayList<>();
            try (var ps = c.prepareStatement("SELECT maVaiTro FROM dbo.NhanVienVaiTro WHERE maNhanVien = ? AND isDeleted = 0")) {
                ps.setInt(1, employeeId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) roleIds.add(rs.getInt(1));
                }
            }
            List<Integer> deptIds = new ArrayList<>();
            try (var ps = c.prepareStatement("SELECT maKhoa FROM dbo.NhanVienKhoa WHERE maNhanVien = ? AND isDeleted = 0")) {
                ps.setInt(1, employeeId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) deptIds.add(rs.getInt(1));
                }
            }
            try (var ps = c.prepareStatement(sql)) {
                ps.setInt(1, employeeId);
                try (var rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    Date dob = rs.getDate("ngaySinh");
                    Date joinDate = rs.getDate("ngayVaoLam");
                    Date leaveDate = rs.getDate("ngayNghiViec");
                    Date cccdDate = rs.getDate("ngayCapCccd");
                    Date cchnIssue = rs.getDate("ngayCapCchn");
                    Date cchnExpiry = rs.getDate("ngayHetHanCchn");
                    Date contractExpiry = rs.getDate("ngayHetHanHopDong");
                    int mc = rs.getInt("maChucVu");
                    Integer maChucVu = rs.wasNull() ? null : mc;
                    ProfileExtra extra = new ProfileExtra(
                            text(rs, "soCccd"),
                            cccdDate != null ? cccdDate.toLocalDate() : null,
                            text(rs, "noiCapCccd"),
                            text(rs, "lienHeKhanCap"),
                            text(rs, "trinhDoChuyenMon"),
                            text(rs, "chuyenKhoa"),
                            cchnIssue != null ? cchnIssue.toLocalDate() : null,
                            cchnExpiry != null ? cchnExpiry.toLocalDate() : null,
                            text(rs, "loaiHopDong"),
                            contractExpiry != null ? contractExpiry.toLocalDate() : null,
                            text(rs, "soTaiKhoanNganHang"),
                            text(rs, "tenNganHang"),
                            text(rs, "maSoThueCaNhan"),
                            text(rs, "soSoBhxh")
                    );
                    return new EmployeeDetail(
                            rs.getInt("id"), text(rs, "maNhanVien"), text(rs, "ho"), text(rs, "ten"),
                            text(rs, "soDienThoai"), text(rs, "email"), text(rs, "diaChi"), text(rs, "gioiTinh"),
                            dob != null ? dob.toLocalDate() : null, maChucVu, text(rs, "username"),
                            text(rs, "chungChiHanhNghe"), joinDate != null ? joinDate.toLocalDate() : null,
                            money(rs, "luongCoBan"), money(rs, "heSoLuong"), money(rs, "phuCap"),
                            rs.getBoolean("hoatDong"), roleIds, deptIds,
                            leaveDate != null ? leaveDate.toLocalDate() : null,
                            text(rs, "lyDoNghiViec"), ts(rs, "dangNhapCuoi"), extra);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải chi tiết nhân viên.", ex);
        }
    }

    void saveEmployeeDetail(EmployeeDetail detail, char[] newPassword, int actorId) {
        saveEmployeeDetail(detail, newPassword, null, actorId);
    }

    void saveEmployeeDetail(EmployeeDetail detail, char[] newPassword, Integer facilityId, int actorId) {
        ProfileExtra ex = detail.extra() != null ? detail.extra() : ProfileExtra.EMPTY;
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            boolean previousAutoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
            String sql = """
                    UPDATE dbo.NhanVien
                    SET ho = ?, ten = ?, soDienThoai = ?, email = ?, diaChi = ?, gioiTinh = ?, ngaySinh = ?,
                        maChucVu = ?, chungChiHanhNghe = ?, ngayVaoLam = ?, luongCoBan = ?, heSoLuong = ?, phuCap = ?,
                        hoatDong = ?, ngayNghiViec = ?, lyDoNghiViec = ?,
                        soCccd = ?, ngayCapCccd = ?, noiCapCccd = ?, lienHeKhanCap = ?,
                        trinhDoChuyenMon = ?, chuyenKhoa = ?, ngayCapCchn = ?, ngayHetHanCchn = ?,
                        loaiHopDong = ?, ngayHetHanHopDong = ?, soTaiKhoanNganHang = ?, tenNganHang = ?,
                        maSoThueCaNhan = ?, soSoBhxh = ?,
                        updatedAt = SYSUTCDATETIME(), updatedBy = ?
                    WHERE id = ? AND isDeleted = 0
                    """;
            try (var ps = c.prepareStatement(sql)) {
                ps.setString(1, detail.ho());
                ps.setString(2, detail.ten());
                ps.setString(3, detail.soDienThoai());
                ps.setString(4, detail.email());
                ps.setString(5, detail.diaChi());
                ps.setString(6, detail.gioiTinh());
                ps.setObject(7, detail.ngaySinh() != null ? Date.valueOf(detail.ngaySinh()) : null);
                ps.setObject(8, detail.maChucVu(), java.sql.Types.INTEGER);
                ps.setString(9, detail.chungChiHanhNghe());
                ps.setObject(10, detail.ngayVaoLam() != null ? Date.valueOf(detail.ngayVaoLam()) : null);
                ps.setBigDecimal(11, detail.luongCoBan());
                ps.setBigDecimal(12, detail.heSoLuong());
                ps.setBigDecimal(13, detail.phuCap());
                ps.setBoolean(14, detail.hoatDong());
                ps.setObject(15, detail.ngayNghiViec() != null ? Date.valueOf(detail.ngayNghiViec()) : null);
                ps.setString(16, detail.lyDoNghiViec());
                ps.setString(17, emptyToNull(ex.soCccd()));
                ps.setObject(18, ex.ngayCapCccd() != null ? Date.valueOf(ex.ngayCapCccd()) : null);
                ps.setString(19, emptyToNull(ex.noiCapCccd()));
                ps.setString(20, emptyToNull(ex.lienHeKhanCap()));
                ps.setString(21, emptyToNull(ex.trinhDoChuyenMon()));
                ps.setString(22, emptyToNull(ex.chuyenKhoa()));
                ps.setObject(23, ex.ngayCapCchn() != null ? Date.valueOf(ex.ngayCapCchn()) : null);
                ps.setObject(24, ex.ngayHetHanCchn() != null ? Date.valueOf(ex.ngayHetHanCchn()) : null);
                ps.setString(25, emptyToNull(ex.loaiHopDong()));
                ps.setObject(26, ex.ngayHetHanHopDong() != null ? Date.valueOf(ex.ngayHetHanHopDong()) : null);
                ps.setString(27, emptyToNull(ex.soTaiKhoanNganHang()));
                ps.setString(28, emptyToNull(ex.tenNganHang()));
                ps.setString(29, emptyToNull(ex.maSoThueCaNhan()));
                ps.setString(30, emptyToNull(ex.soSoBhxh()));
                ps.setInt(31, actorId);
                ps.setInt(32, detail.id());
                ps.executeUpdate();
            }
            if (newPassword != null && newPassword.length > 0) {
                String hash = new PBKDF2NhanVienMatKhauBoBam().hash(newPassword);
                try (var ps = c.prepareStatement(
                        "UPDATE dbo.NhanVien SET passwordHash = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ?")) {
                    ps.setString(1, hash);
                    ps.setInt(2, actorId);
                    ps.setInt(3, detail.id());
                    ps.executeUpdate();
                }
            }
            NhanSuPhanQuyenQueryRepository.replaceRoleIds(c, detail.id(), detail.roleIds());
            replaceDepartmentIds(c, detail.id(), detail.departmentIds());
            if (facilityId != null && facilityId > 0) {
                ensureFacilityAssignment(c, detail.id(), facilityId, detail.departmentIds());
            }
            c.commit();
            } catch (SQLException | RuntimeException exSave) {
                try { c.rollback(); } catch (SQLException ignored) {}
                throw exSave;
            } finally {
                try { c.setAutoCommit(previousAutoCommit); } catch (SQLException ignored) {}
            }
        } catch (SQLException sqlEx) {
            throw new IllegalStateException("Không thể lưu thông tin nhân viên.", sqlEx);
        }
    }

    private static void ensureFacilityAssignment(
            Connection c, int employeeId, int facilityId, List<Integer> departmentIds) throws SQLException {
        if (departmentIds == null || departmentIds.isEmpty()) return;
        String sql = """
                IF EXISTS (
                    SELECT 1 FROM dbo.NhanVienKhoa nk
                    JOIN dbo.Khoa k ON k.id=nk.maKhoa AND k.maCoSo=? AND k.isDeleted=0
                    WHERE nk.maNhanVien=? AND nk.isDeleted=0 AND nk.maKhoa IN (%s)
                ) AND NOT EXISTS (
                    SELECT 1 FROM dbo.PhanQuyenCoSo WHERE maNhanVien=? AND maCoSo=? AND isDeleted=0
                )
                INSERT INTO dbo.PhanQuyenCoSo (maNhanVien, maCoSo, createdBy)
                VALUES (?, ?, ?)
                """.formatted(String.join(",", java.util.Collections.nCopies(departmentIds.size(), "?")));
        try (var check = c.prepareStatement(sql)) {
            int parameter = 1;
            check.setInt(parameter++, facilityId);
            check.setInt(parameter++, employeeId);
            for (Integer departmentId : departmentIds) check.setInt(parameter++, departmentId);
            check.setInt(parameter++, employeeId);
            check.setInt(parameter++, facilityId);
            check.setInt(parameter++, employeeId);
            check.setInt(parameter, facilityId);
            check.executeUpdate();
        }
    }

    int createEmployeeDetail(EmployeeDetail detail, char[] password, int facilityId, int actorId) {
        if (detail == null || detail.maNhanVien() == null || detail.maNhanVien().isBlank()
                || detail.ho() == null || detail.ho().isBlank()
                || detail.ten() == null || detail.ten().isBlank()
                || detail.username() == null || detail.username().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ Mã nhân viên, Họ, Tên và Tên đăng nhập.");
        }
        if (password == null || password.length < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        ProfileExtra ex = detail.extra() != null ? detail.extra() : ProfileExtra.EMPTY;
        String hash = new PBKDF2NhanVienMatKhauBoBam().hash(password);
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            boolean prevAuto = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (var chk = c.prepareStatement(
                        "SELECT TOP 1 maNhanVien, username FROM dbo.NhanVien WHERE isDeleted = 0 AND (maNhanVien = ? OR username = ?)")) {
                    chk.setString(1, detail.maNhanVien().trim());
                    chk.setString(2, detail.username().trim());
                    try (var rs = chk.executeQuery()) {
                        if (rs.next()) throw new IllegalArgumentException("Mã nhân viên hoặc tên đăng nhập đã tồn tại.");
                    }
                }
                String insertSql = """
                        INSERT INTO dbo.NhanVien (
                            maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh,
                            maChucVu, username, passwordHash, hoatDong, chungChiHanhNghe, ngayVaoLam,
                            luongCoBan, heSoLuong, phuCap, ngayNghiViec, lyDoNghiViec,
                            soCccd, ngayCapCccd, noiCapCccd, lienHeKhanCap,
                            trinhDoChuyenMon, chuyenKhoa, ngayCapCchn, ngayHetHanCchn,
                            loaiHopDong, ngayHetHanHopDong, soTaiKhoanNganHang, tenNganHang,
                            maSoThueCaNhan, soSoBhxh, createdAt, createdBy, isDeleted
                        )
                        OUTPUT INSERTED.id
                        VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,SYSUTCDATETIME(),?,0)
                        """;
                int newId;
                try (var ps = c.prepareStatement(insertSql)) {
                    ps.setString(1, detail.maNhanVien().trim());
                    ps.setString(2, detail.ho().trim());
                    ps.setString(3, detail.ten().trim());
                    ps.setString(4, detail.soDienThoai());
                    ps.setString(5, detail.email());
                    ps.setString(6, detail.diaChi());
                    ps.setString(7, detail.gioiTinh() != null && !detail.gioiTinh().isBlank() ? detail.gioiTinh() : "M");
                    ps.setObject(8, detail.ngaySinh() != null ? Date.valueOf(detail.ngaySinh()) : null);
                    ps.setObject(9, detail.maChucVu(), java.sql.Types.INTEGER);
                    ps.setString(10, detail.username().trim());
                    ps.setString(11, hash);
                    ps.setBoolean(12, detail.hoatDong());
                    ps.setString(13, emptyToNull(detail.chungChiHanhNghe()));
                    ps.setObject(14, detail.ngayVaoLam() != null ? Date.valueOf(detail.ngayVaoLam()) : null);
                    ps.setBigDecimal(15, detail.luongCoBan() != null ? detail.luongCoBan() : BigDecimal.ZERO);
                    ps.setBigDecimal(16, detail.heSoLuong() != null ? detail.heSoLuong() : BigDecimal.ONE);
                    ps.setBigDecimal(17, detail.phuCap() != null ? detail.phuCap() : BigDecimal.ZERO);
                    ps.setObject(18, detail.ngayNghiViec() != null ? Date.valueOf(detail.ngayNghiViec()) : null);
                    ps.setString(19, emptyToNull(detail.lyDoNghiViec()));
                    ps.setString(20, emptyToNull(ex.soCccd()));
                    ps.setObject(21, ex.ngayCapCccd() != null ? Date.valueOf(ex.ngayCapCccd()) : null);
                    ps.setString(22, emptyToNull(ex.noiCapCccd()));
                    ps.setString(23, emptyToNull(ex.lienHeKhanCap()));
                    ps.setString(24, emptyToNull(ex.trinhDoChuyenMon()));
                    ps.setString(25, emptyToNull(ex.chuyenKhoa()));
                    ps.setObject(26, ex.ngayCapCchn() != null ? Date.valueOf(ex.ngayCapCchn()) : null);
                    ps.setObject(27, ex.ngayHetHanCchn() != null ? Date.valueOf(ex.ngayHetHanCchn()) : null);
                    ps.setString(28, emptyToNull(ex.loaiHopDong()));
                    ps.setObject(29, ex.ngayHetHanHopDong() != null ? Date.valueOf(ex.ngayHetHanHopDong()) : null);
                    ps.setString(30, emptyToNull(ex.soTaiKhoanNganHang()));
                    ps.setString(31, emptyToNull(ex.tenNganHang()));
                    ps.setString(32, emptyToNull(ex.maSoThueCaNhan()));
                    ps.setString(33, emptyToNull(ex.soSoBhxh()));
                    ps.setInt(34, actorId);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("Không tạo được bản ghi nhân viên.");
                        newId = rs.getInt(1);
                    }
                }
                if (facilityId > 0) {
                    try (var ps = c.prepareStatement("INSERT INTO dbo.PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)")) {
                        ps.setInt(1, newId);
                        ps.setInt(2, facilityId);
                        ps.executeUpdate();
                    }
                }
                if (detail.roleIds() != null && !detail.roleIds().isEmpty()) {
                    try (var ps = c.prepareStatement("INSERT INTO dbo.NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (?, ?)")) {
                        for (Integer roleId : detail.roleIds()) {
                            if (roleId == null || roleId <= 0) continue;
                            ps.setInt(1, newId);
                            ps.setInt(2, roleId);
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                replaceDepartmentIds(c, newId, detail.departmentIds());
                c.commit();
                return newId;
            } catch (RuntimeException | SQLException err) {
                try { c.rollback(); } catch (SQLException ignored) {}
                if (err instanceof IllegalArgumentException iae) throw iae;
                throw new IllegalStateException("Không thể tạo hồ sơ nhân viên mới.", err);
            } finally {
                try { c.setAutoCommit(prevAuto); } catch (SQLException ignored) {}
            }
        } catch (SQLException sqlEx) {
            throw new IllegalStateException("Không thể kết nối CSDL khi tạo nhân viên.", sqlEx);
        }
    }

    void resetEmployeePassword(int employeeId, char[] newPassword, int actorId) {
        if (newPassword == null || newPassword.length < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        String hash = new PBKDF2NhanVienMatKhauBoBam().hash(newPassword);
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(
                     "UPDATE dbo.NhanVien SET passwordHash = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
            ps.setString(1, hash);
            ps.setInt(2, actorId);
            ps.setInt(3, employeeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đặt lại mật khẩu.", ex);
        }
    }

    private static void replaceDepartmentIds(Connection c, int employeeId, List<Integer> departmentIds) throws SQLException {
        try (var del = c.prepareStatement(
                "UPDATE dbo.NhanVienKhoa SET isDeleted = 1, deletedAt = SYSUTCDATETIME() WHERE maNhanVien = ? AND isDeleted = 0")) {
            del.setInt(1, employeeId);
            del.executeUpdate();
        }
        if (departmentIds != null && !departmentIds.isEmpty()) {
            try (var ins = c.prepareStatement("INSERT INTO dbo.NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)")) {
                for (Integer deptId : departmentIds) {
                    if (deptId == null || deptId <= 0) continue;
                    ins.setInt(1, employeeId);
                    ins.setInt(2, deptId);
                    ins.addBatch();
                }
                ins.executeBatch();
            }
        }
    }
}
