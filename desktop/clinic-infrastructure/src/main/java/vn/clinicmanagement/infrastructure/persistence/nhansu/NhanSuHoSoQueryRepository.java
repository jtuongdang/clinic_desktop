package vn.clinicmanagement.infrastructure.persistence.nhansu;

import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.DepartmentOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.PositionOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.ProfileExtra;
import vn.clinicmanagement.application.hr.security.PBKDF2BamMatKhauNhanVien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuRepository.*;

/** Truy vấn và cập nhật hồ sơ nhân viên, chức vụ, khoa phòng và mật khẩu. */
final class NhanSuHoSoQueryRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final NhanSuPhanQuyenQueryRepository cacVaiTroThanhVien;

    NhanSuHoSoQueryRepository(JdbcConnectionProvider connections, NhanSuPhanQuyenQueryRepository roles) {
        this.nguonKetNoiThanhVien = connections;
        this.cacVaiTroThanhVien = roles;
    }

    List<EmployeeRow> getDanhSachNhanVien(int facilityId) {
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
                WHERE nv.isDeleted = 0 AND EXISTS (
                    SELECT 1 FROM dbo.PhanQuyenCoSo pq WHERE pq.maNhanVien=nv.id AND pq.maCoSo=? AND pq.isDeleted=0)
                ORDER BY nv.ten, nv.ho, nv.id
                """;
        List<EmployeeRow> cacDongCoSo = new ArrayList<>();
        Map<Integer, List<String>> cacVaiTroTheoNhanVien = new HashMap<>();
        Map<Integer, List<String>> deptsByEmp = new HashMap<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            try (var lenhTruyVan = c.prepareStatement(
                    "SELECT nvt.maNhanVien, vt.tenVaiTro FROM dbo.NhanVienVaiTro nvt JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro WHERE nvt.isDeleted = 0 AND vt.isDeleted = 0");
                 var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacVaiTroTheoNhanVien.computeIfAbsent(ketQuaTruyVan.getInt(1), k -> new ArrayList<>()).add(text(ketQuaTruyVan, "tenVaiTro"));
                }
            }
            try (var lenhTruyVan = c.prepareStatement(
                    "SELECT nvk.maNhanVien, k.tenKhoa FROM dbo.NhanVienKhoa nvk JOIN dbo.Khoa k ON k.id = nvk.maKhoa WHERE nvk.isDeleted = 0 AND k.isDeleted = 0 AND k.maCoSo = ?")) {
                lenhTruyVan.setInt(1, facilityId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        deptsByEmp.computeIfAbsent(ketQuaTruyVan.getInt(1), k -> new ArrayList<>()).add(text(ketQuaTruyVan, "tenKhoa"));
                    }
                }
            }
            try (var lenhTruyVan = c.prepareStatement(sql)) {
                lenhTruyVan.setInt(1, facilityId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    int id = ketQuaTruyVan.getInt("id");
                    cacDongCoSo.add(new EmployeeRow(
                            id,
                            text(ketQuaTruyVan, "maNhanVien"),
                            text(ketQuaTruyVan, "fullName"),
                            text(ketQuaTruyVan, "username"),
                            text(ketQuaTruyVan, "soDienThoai"),
                            text(ketQuaTruyVan, "email"),
                            text(ketQuaTruyVan, "tenChucVu"),
                            String.join(", ", cacVaiTroTheoNhanVien.getOrDefault(id, List.of())),
                            String.join(", ", deptsByEmp.getOrDefault(id, List.of())),
                            ketQuaTruyVan.getBoolean("hoatDong")));
                }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách nhân viên.", ex);
        }
        return List.copyOf(cacDongCoSo);
    }

    List<PositionOption> getDanhSachChucVu() {
        String sql = "SELECT id, tenChucVu FROM dbo.ChucVu WHERE isDeleted = 0 ORDER BY id";
        List<PositionOption> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) danhSach.add(new PositionOption(ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "tenChucVu")));
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(danhSach);
    }

    List<DepartmentOption> getDanhSachKhoa(int facilityId) {
        String sql = "SELECT id, tenKhoa FROM dbo.Khoa WHERE maCoSo = ? AND isDeleted = 0 ORDER BY tenKhoa";
        List<DepartmentOption> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) danhSach.add(new DepartmentOption(ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "tenKhoa")));
            }
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(danhSach);
    }

    EmployeeDetail getHoSoNhanVien(int employeeId) {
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
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            List<Integer> vaiTroCacMa = new ArrayList<>();
            try (var lenhTruyVan = c.prepareStatement("SELECT maVaiTro FROM dbo.NhanVienVaiTro WHERE maNhanVien = ? AND isDeleted = 0")) {
                lenhTruyVan.setInt(1, employeeId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) vaiTroCacMa.add(ketQuaTruyVan.getInt(1));
                }
            }
            List<Integer> deptIds = new ArrayList<>();
            try (var lenhTruyVan = c.prepareStatement("SELECT maKhoa FROM dbo.NhanVienKhoa WHERE maNhanVien = ? AND isDeleted = 0")) {
                lenhTruyVan.setInt(1, employeeId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) deptIds.add(ketQuaTruyVan.getInt(1));
                }
            }
            try (var lenhTruyVan = c.prepareStatement(sql)) {
                lenhTruyVan.setInt(1, employeeId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) return null;
                    Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                    Date ngayKetHop = ketQuaTruyVan.getDate("ngayVaoLam");
                    Date ngayRoi = ketQuaTruyVan.getDate("ngayNghiViec");
                    Date ngayCccd = ketQuaTruyVan.getDate("ngayCapCccd");
                    Date ngayCapCchn2 = ketQuaTruyVan.getDate("ngayCapCchn");
                    Date ngayHetHanCchn2 = ketQuaTruyVan.getDate("ngayHetHanCchn");
                    Date hopDongHanDung = ketQuaTruyVan.getDate("ngayHetHanHopDong");
                    int mc = ketQuaTruyVan.getInt("maChucVu");
                    Integer maChucVu = ketQuaTruyVan.wasNull() ? null : mc;
                    ProfileExtra boSung = new ProfileExtra(
                            text(ketQuaTruyVan, "soCccd"),
                            ngayCccd != null ? ngayCccd.toLocalDate() : null,
                            text(ketQuaTruyVan, "noiCapCccd"),
                            text(ketQuaTruyVan, "lienHeKhanCap"),
                            text(ketQuaTruyVan, "trinhDoChuyenMon"),
                            text(ketQuaTruyVan, "chuyenKhoa"),
                            ngayCapCchn2 != null ? ngayCapCchn2.toLocalDate() : null,
                            ngayHetHanCchn2 != null ? ngayHetHanCchn2.toLocalDate() : null,
                            text(ketQuaTruyVan, "loaiHopDong"),
                            hopDongHanDung != null ? hopDongHanDung.toLocalDate() : null,
                            text(ketQuaTruyVan, "soTaiKhoanNganHang"),
                            text(ketQuaTruyVan, "tenNganHang"),
                            text(ketQuaTruyVan, "maSoThueCaNhan"),
                            text(ketQuaTruyVan, "soSoBhxh")
                    );
                    return new EmployeeDetail(
                            ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "maNhanVien"), text(ketQuaTruyVan, "ho"), text(ketQuaTruyVan, "ten"),
                            text(ketQuaTruyVan, "soDienThoai"), text(ketQuaTruyVan, "email"), text(ketQuaTruyVan, "diaChi"), text(ketQuaTruyVan, "gioiTinh"),
                            ngaySinh2 != null ? ngaySinh2.toLocalDate() : null, maChucVu, text(ketQuaTruyVan, "username"),
                            text(ketQuaTruyVan, "chungChiHanhNghe"), ngayKetHop != null ? ngayKetHop.toLocalDate() : null,
                            money(ketQuaTruyVan, "luongCoBan"), money(ketQuaTruyVan, "heSoLuong"), money(ketQuaTruyVan, "phuCap"),
                            ketQuaTruyVan.getBoolean("hoatDong"), vaiTroCacMa, deptIds,
                            ngayRoi != null ? ngayRoi.toLocalDate() : null,
                            text(ketQuaTruyVan, "lyDoNghiViec"), ts(ketQuaTruyVan, "dangNhapCuoi"), boSung);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải chi tiết nhân viên.", ex);
        }
    }

    void saveHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int actorId) {
        saveHoSoNhanVien(detail, newPassword, null, actorId);
    }

    void saveHoSoNhanVien(EmployeeDetail detail, char[] newPassword, Integer facilityId, int actorId) {
        saveHoSoNhanVien(detail, newPassword, facilityId, actorId, false);
    }

    void saveHoSoNhanVien(EmployeeDetail detail, char[] newPassword, Integer facilityId, int actorId, boolean allowRoleChanges) {
        ProfileExtra ex = detail.boSung() != null ? detail.boSung() : ProfileExtra.RONG;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            boolean truocTuDongXacNhanGiaoDich = c.getAutoCommit();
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
            try (var lenhTruyVan = c.prepareStatement(sql)) {
                lenhTruyVan.setString(1, detail.ho());
                lenhTruyVan.setString(2, detail.ten());
                lenhTruyVan.setString(3, detail.soDienThoai());
                lenhTruyVan.setString(4, detail.thuDienTu());
                lenhTruyVan.setString(5, detail.diaChi());
                lenhTruyVan.setString(6, detail.gioiTinh());
                lenhTruyVan.setObject(7, detail.ngaySinh() != null ? Date.valueOf(detail.ngaySinh()) : null);
                lenhTruyVan.setObject(8, detail.maChucVu(), java.sql.Types.INTEGER);
                lenhTruyVan.setString(9, detail.chungChiHanhNghe());
                lenhTruyVan.setObject(10, detail.ngayVaoLam() != null ? Date.valueOf(detail.ngayVaoLam()) : null);
                lenhTruyVan.setBigDecimal(11, detail.luongCoBan());
                lenhTruyVan.setBigDecimal(12, detail.heSoLuong());
                lenhTruyVan.setBigDecimal(13, detail.phuCap());
                lenhTruyVan.setBoolean(14, detail.hoatDong());
                lenhTruyVan.setObject(15, detail.ngayNghiViec() != null ? Date.valueOf(detail.ngayNghiViec()) : null);
                lenhTruyVan.setString(16, detail.lyDoNghiViec());
                lenhTruyVan.setString(17, emptyToNull(ex.soCccd()));
                lenhTruyVan.setObject(18, ex.ngayCapCccd() != null ? Date.valueOf(ex.ngayCapCccd()) : null);
                lenhTruyVan.setString(19, emptyToNull(ex.noiCapCccd()));
                lenhTruyVan.setString(20, emptyToNull(ex.lienHeKhanCap()));
                lenhTruyVan.setString(21, emptyToNull(ex.trinhDoChuyenMon()));
                lenhTruyVan.setString(22, emptyToNull(ex.chuyenKhoa()));
                lenhTruyVan.setObject(23, ex.ngayCapCchn() != null ? Date.valueOf(ex.ngayCapCchn()) : null);
                lenhTruyVan.setObject(24, ex.ngayHetHanCchn() != null ? Date.valueOf(ex.ngayHetHanCchn()) : null);
                lenhTruyVan.setString(25, emptyToNull(ex.loaiHopDong()));
                lenhTruyVan.setObject(26, ex.ngayHetHanHopDong() != null ? Date.valueOf(ex.ngayHetHanHopDong()) : null);
                lenhTruyVan.setString(27, emptyToNull(ex.soTaiKhoanNganHang()));
                lenhTruyVan.setString(28, emptyToNull(ex.tenNganHang()));
                lenhTruyVan.setString(29, emptyToNull(ex.maSoThueCaNhan()));
                lenhTruyVan.setString(30, emptyToNull(ex.soSoBhxh()));
                lenhTruyVan.setInt(31, actorId);
                lenhTruyVan.setInt(32, detail.id());
                lenhTruyVan.executeUpdate();
            }
            if (newPassword != null && newPassword.length > 0) {
                String maBam = new PBKDF2BamMatKhauNhanVien().bamMatKhauNhanVien(newPassword);
                try (var lenhTruyVan = c.prepareStatement(
                        "UPDATE dbo.NhanVien SET passwordHash = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ?")) {
                    lenhTruyVan.setString(1, maBam);
                    lenhTruyVan.setInt(2, actorId);
                    lenhTruyVan.setInt(3, detail.id());
                    lenhTruyVan.executeUpdate();
                }
            }
            var currentRoles = NhanSuPhanQuyenQueryRepository.readIds(c,
                    "SELECT maVaiTro FROM dbo.NhanVienVaiTro WHERE maNhanVien=? AND isDeleted=0", detail.id());
            var currentDepartments = facilityId != null && facilityId > 0
                    ? NhanSuPhanQuyenQueryRepository.departmentsInFacility(c, detail.id(), facilityId)
                    : List.<Integer>of();
            if (!new java.util.HashSet<>(currentRoles).equals(new java.util.HashSet<>(detail.dsIdVaiTro()))) {
                if (!allowRoleChanges) throw new SecurityException("Vai trò đã thay đổi hoặc bạn không có quyền sửa vai trò.");
                NhanSuPhanQuyenQueryRepository.validateRoles(c, detail.dsIdVaiTro());
                NhanSuPhanQuyenQueryRepository.thayDanhSachIdVaiTro(c, detail.id(), detail.dsIdVaiTro());
            }
            if (facilityId != null && facilityId > 0) {
                NhanSuPhanQuyenQueryRepository.replaceDepartmentsInFacility(c, detail.id(), facilityId, detail.dsIdKhoa(), true);
                var newDepartments = NhanSuPhanQuyenQueryRepository.departmentsInFacility(c, detail.id(), facilityId);
                if (!new java.util.HashSet<>(currentRoles).equals(new java.util.HashSet<>(detail.dsIdVaiTro()))
                        || !new java.util.HashSet<>(currentDepartments).equals(new java.util.HashSet<>(newDepartments))) {
                    LichSuPhanQuyenRepository.write(c, facilityId, actorId, "PHAN_CONG", detail.id(),
                            "Cập nhật hồ sơ nhân viên",
                            LichSuPhanQuyenRepository.assignment(currentRoles, currentDepartments),
                            LichSuPhanQuyenRepository.assignment(detail.dsIdVaiTro(), newDepartments));
                }
            } else {
                thayDanhSachIdKhoa(c, detail.id(), detail.dsIdKhoa());
            }
            if (facilityId != null && facilityId > 0) {
                ensureNhanVienDuocPhanCongTaiCoSo(c, detail.id(), facilityId, detail.dsIdKhoa());
            }
            c.commit();
            } catch (SQLException | RuntimeException exSave) {
                try { c.rollback(); } catch (SQLException ignored) {}
                throw exSave;
            } finally {
                try { c.setAutoCommit(truocTuDongXacNhanGiaoDich); } catch (SQLException ignored) {}
            }
        } catch (SQLException sqlEx) {
            throw new IllegalStateException("Không thể lưu thông tin nhân viên.", sqlEx);
        }
    }

    private static void ensureNhanVienDuocPhanCongTaiCoSo(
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
        try (var kiemTra = c.prepareStatement(sql)) {
            int thamSo = 1;
            kiemTra.setInt(thamSo++, facilityId);
            kiemTra.setInt(thamSo++, employeeId);
            for (Integer maKhoa2 : departmentIds) kiemTra.setInt(thamSo++, maKhoa2);
            kiemTra.setInt(thamSo++, employeeId);
            kiemTra.setInt(thamSo++, facilityId);
            kiemTra.setInt(thamSo++, employeeId);
            kiemTra.setInt(thamSo, facilityId);
            kiemTra.executeUpdate();
        }
    }

    int createHoSoNhanVien(EmployeeDetail detail, char[] password, int facilityId, int actorId) {
        if (detail == null || detail.maNhanVien() == null || detail.maNhanVien().isBlank()
                || detail.ho() == null || detail.ho().isBlank()
                || detail.ten() == null || detail.ten().isBlank()
                || detail.tenTaiKhoan() == null || detail.tenTaiKhoan().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ Mã nhân viên, Họ, Tên và Tên đăng nhập.");
        }
        if (password == null || password.length < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        ProfileExtra ex = detail.boSung() != null ? detail.boSung() : ProfileExtra.RONG;
        String maBam = new PBKDF2BamMatKhauNhanVien().bamMatKhauNhanVien(password);
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            boolean truocTuDong = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (var chk = c.prepareStatement(
                        "SELECT TOP 1 maNhanVien, username FROM dbo.NhanVien WHERE isDeleted = 0 AND (maNhanVien = ? OR username = ?)")) {
                    chk.setString(1, detail.maNhanVien().trim());
                    chk.setString(2, detail.tenTaiKhoan().trim());
                    try (var ketQuaTruyVan = chk.executeQuery()) {
                        if (ketQuaTruyVan.next()) throw new IllegalArgumentException("Mã nhân viên hoặc tên đăng nhập đã tồn tại.");
                    }
                }
                String sqlChen = """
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
                int maMoi;
                try (var lenhTruyVan = c.prepareStatement(sqlChen)) {
                    lenhTruyVan.setString(1, detail.maNhanVien().trim());
                    lenhTruyVan.setString(2, detail.ho().trim());
                    lenhTruyVan.setString(3, detail.ten().trim());
                    lenhTruyVan.setString(4, detail.soDienThoai());
                    lenhTruyVan.setString(5, detail.thuDienTu());
                    lenhTruyVan.setString(6, detail.diaChi());
                    lenhTruyVan.setString(7, detail.gioiTinh() != null && !detail.gioiTinh().isBlank() ? detail.gioiTinh() : "M");
                    lenhTruyVan.setObject(8, detail.ngaySinh() != null ? Date.valueOf(detail.ngaySinh()) : null);
                    lenhTruyVan.setObject(9, detail.maChucVu(), java.sql.Types.INTEGER);
                    lenhTruyVan.setString(10, detail.tenTaiKhoan().trim());
                    lenhTruyVan.setString(11, maBam);
                    lenhTruyVan.setBoolean(12, detail.hoatDong());
                    lenhTruyVan.setString(13, emptyToNull(detail.chungChiHanhNghe()));
                    lenhTruyVan.setObject(14, detail.ngayVaoLam() != null ? Date.valueOf(detail.ngayVaoLam()) : null);
                    lenhTruyVan.setBigDecimal(15, detail.luongCoBan() != null ? detail.luongCoBan() : BigDecimal.ZERO);
                    lenhTruyVan.setBigDecimal(16, detail.heSoLuong() != null ? detail.heSoLuong() : BigDecimal.ONE);
                    lenhTruyVan.setBigDecimal(17, detail.phuCap() != null ? detail.phuCap() : BigDecimal.ZERO);
                    lenhTruyVan.setObject(18, detail.ngayNghiViec() != null ? Date.valueOf(detail.ngayNghiViec()) : null);
                    lenhTruyVan.setString(19, emptyToNull(detail.lyDoNghiViec()));
                    lenhTruyVan.setString(20, emptyToNull(ex.soCccd()));
                    lenhTruyVan.setObject(21, ex.ngayCapCccd() != null ? Date.valueOf(ex.ngayCapCccd()) : null);
                    lenhTruyVan.setString(22, emptyToNull(ex.noiCapCccd()));
                    lenhTruyVan.setString(23, emptyToNull(ex.lienHeKhanCap()));
                    lenhTruyVan.setString(24, emptyToNull(ex.trinhDoChuyenMon()));
                    lenhTruyVan.setString(25, emptyToNull(ex.chuyenKhoa()));
                    lenhTruyVan.setObject(26, ex.ngayCapCchn() != null ? Date.valueOf(ex.ngayCapCchn()) : null);
                    lenhTruyVan.setObject(27, ex.ngayHetHanCchn() != null ? Date.valueOf(ex.ngayHetHanCchn()) : null);
                    lenhTruyVan.setString(28, emptyToNull(ex.loaiHopDong()));
                    lenhTruyVan.setObject(29, ex.ngayHetHanHopDong() != null ? Date.valueOf(ex.ngayHetHanHopDong()) : null);
                    lenhTruyVan.setString(30, emptyToNull(ex.soTaiKhoanNganHang()));
                    lenhTruyVan.setString(31, emptyToNull(ex.tenNganHang()));
                    lenhTruyVan.setString(32, emptyToNull(ex.maSoThueCaNhan()));
                    lenhTruyVan.setString(33, emptyToNull(ex.soSoBhxh()));
                    lenhTruyVan.setInt(34, actorId);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (!ketQuaTruyVan.next()) throw new IllegalStateException("Không tạo được bản ghi nhân viên.");
                        maMoi = ketQuaTruyVan.getInt(1);
                    }
                }
                if (facilityId > 0) {
                    try (var lenhTruyVan = c.prepareStatement("INSERT INTO dbo.PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)")) {
                        lenhTruyVan.setInt(1, maMoi);
                        lenhTruyVan.setInt(2, facilityId);
                        lenhTruyVan.executeUpdate();
                    }
                }
                if (detail.dsIdVaiTro() != null && !detail.dsIdVaiTro().isEmpty()) {
                    try (var lenhTruyVan = c.prepareStatement("INSERT INTO dbo.NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (?, ?)")) {
                        for (Integer maVaiTro2 : detail.dsIdVaiTro()) {
                            if (maVaiTro2 == null || maVaiTro2 <= 0) continue;
                            lenhTruyVan.setInt(1, maMoi);
                            lenhTruyVan.setInt(2, maVaiTro2);
                            lenhTruyVan.addBatch();
                        }
                        lenhTruyVan.executeBatch();
                    }
                }
                NhanSuPhanQuyenQueryRepository.validateRoles(c, detail.dsIdVaiTro());
                NhanSuPhanQuyenQueryRepository.replaceDepartmentsInFacility(c, maMoi, facilityId, detail.dsIdKhoa(), false);
                if (!detail.dsIdVaiTro().isEmpty() || !detail.dsIdKhoa().isEmpty()) {
                    LichSuPhanQuyenRepository.write(c, facilityId, actorId, "PHAN_CONG", maMoi,
                            "Tạo hồ sơ nhân viên", "Chưa có",
                            LichSuPhanQuyenRepository.assignment(detail.dsIdVaiTro(), detail.dsIdKhoa()));
                }
                c.commit();
                return maMoi;
            } catch (RuntimeException | SQLException err) {
                try { c.rollback(); } catch (SQLException ignored) {}
                if (err instanceof IllegalArgumentException iae) throw iae;
                throw new IllegalStateException("Không thể tạo hồ sơ nhân viên mới.", err);
            } finally {
                try { c.setAutoCommit(truocTuDong); } catch (SQLException ignored) {}
            }
        } catch (SQLException sqlEx) {
            throw new IllegalStateException("Không thể kết nối CSDL khi tạo nhân viên.", sqlEx);
        }
    }

    void resetMatKhau(int employeeId, char[] newPassword, int actorId) {
        if (newPassword == null || newPassword.length < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        String maBam = new PBKDF2BamMatKhauNhanVien().bamMatKhauNhanVien(newPassword);
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                     "UPDATE dbo.NhanVien SET passwordHash = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
            lenhTruyVan.setString(1, maBam);
            lenhTruyVan.setInt(2, actorId);
            lenhTruyVan.setInt(3, employeeId);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đặt lại mật khẩu.", ex);
        }
    }

    private static void thayDanhSachIdKhoa(Connection c, int employeeId, List<Integer> departmentIds) throws SQLException {
        try (var xoa = c.prepareStatement(
                "UPDATE dbo.NhanVienKhoa SET isDeleted = 1, deletedAt = SYSUTCDATETIME() WHERE maNhanVien = ? AND isDeleted = 0")) {
            xoa.setInt(1, employeeId);
            xoa.executeUpdate();
        }
        if (departmentIds != null && !departmentIds.isEmpty()) {
            try (var baoHiem = c.prepareStatement("INSERT INTO dbo.NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)")) {
                for (Integer deptId : departmentIds) {
                    if (deptId == null || deptId <= 0) continue;
                    baoHiem.setInt(1, employeeId);
                    baoHiem.setInt(2, deptId);
                    baoHiem.addBatch();
                }
                baoHiem.executeBatch();
            }
        }
    }
}
