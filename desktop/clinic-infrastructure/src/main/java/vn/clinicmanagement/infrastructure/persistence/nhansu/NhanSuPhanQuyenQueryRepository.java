package vn.clinicmanagement.infrastructure.persistence.nhansu;

import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.RoleOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.MatrixChange;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionHistory;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PendingPermission;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Objects;
import java.util.List;
import java.util.Set;

/** Truy vấn vai trò và ma trận phân quyền cho phân hệ Nhân sự. */
final class NhanSuPhanQuyenQueryRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    NhanSuPhanQuyenQueryRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    static List<Integer> readIds(Connection c, String sql, int id) throws SQLException {
        List<Integer> result = new ArrayList<>();
        try (var ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) result.add(rs.getInt(1));
            }
        }
        return result;
    }

    static void validateRoles(Connection c, List<Integer> ids) throws SQLException {
        if (ids == null || ids.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Danh sách vai trò không hợp lệ.");
        }
        try (var ps = c.prepareStatement("SELECT 1 FROM dbo.VaiTro WHERE id=? AND isDeleted=0")) {
            for (int id : ids) {
                ps.setInt(1, id);
                try (var rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Vai trò không còn hoạt động.");
                }
            }
        }
    }

    static List<Integer> departmentsInFacility(Connection c, int employeeId, int facilityId) throws SQLException {
        List<Integer> result = new ArrayList<>();
        try (var ps = c.prepareStatement("""
                SELECT nk.maKhoa FROM dbo.NhanVienKhoa nk JOIN dbo.Khoa k ON k.id=nk.maKhoa
                WHERE nk.maNhanVien=? AND k.maCoSo=? AND nk.isDeleted=0 AND k.isDeleted=0
                """)) {
            ps.setInt(1, employeeId);
            ps.setInt(2, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) result.add(rs.getInt(1));
            }
        }
        return result;
    }

    static void replaceDepartmentsInFacility(Connection c, int employeeId, int facilityId,
            List<Integer> ids, boolean allowExistingOtherFacilities) throws SQLException {
        if (facilityId <= 0 || ids == null || ids.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Danh sách khoa phòng không hợp lệ.");
        }
        Set<Integer> allowed = new HashSet<>();
        try (var ps = c.prepareStatement("SELECT id FROM dbo.Khoa WHERE maCoSo=? AND isDeleted=0")) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) allowed.add(rs.getInt(1));
            }
        }
        Set<Integer> existing = new HashSet<>(readIds(c,
                "SELECT maKhoa FROM dbo.NhanVienKhoa WHERE maNhanVien=? AND isDeleted=0", employeeId));
        for (int id : ids) {
            if (!allowed.contains(id) && !(allowExistingOtherFacilities && existing.contains(id))) {
                throw new SecurityException("Khoa phòng ngoài cơ sở hoặc không còn hoạt động.");
            }
        }
        if (new HashSet<>(departmentsInFacility(c, employeeId, facilityId))
                .equals(ids.stream().filter(allowed::contains).collect(java.util.stream.Collectors.toSet()))) return;
        try (var ps = c.prepareStatement("""
                UPDATE nk SET isDeleted=1, deletedAt=SYSUTCDATETIME()
                FROM dbo.NhanVienKhoa nk JOIN dbo.Khoa k ON k.id=nk.maKhoa
                WHERE nk.maNhanVien=? AND k.maCoSo=? AND nk.isDeleted=0 AND k.isDeleted=0
                """)) {
            ps.setInt(1, employeeId);
            ps.setInt(2, facilityId);
            ps.executeUpdate();
        }
        try (var ps = c.prepareStatement("INSERT INTO dbo.NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)")) {
            for (int id : ids) {
                if (!allowed.contains(id)) continue;
                ps.setInt(1, employeeId);
                ps.setInt(2, id);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    int countNhanVienTheoVaiTro(int roleId) {
        if (roleId <= 0) throw new IllegalArgumentException("Vai trò không hợp lệ.");
        return JdbcExecutor.queryOne(nguonKetNoiThanhVien, """
                SELECT COUNT(DISTINCT nv.id) FROM dbo.NhanVienVaiTro nvt
                JOIN dbo.NhanVien nv ON nv.id=nvt.maNhanVien
                WHERE nvt.maVaiTro=? AND nvt.isDeleted=0 AND nv.isDeleted=0
                """, ps -> ps.setInt(1, roleId), rs -> rs.getInt(1),
                "Không thể đếm nhân viên theo vai trò.").orElse(0);
    }

    void savePhanCong(int employeeId, int facilityId, int actorId, List<Integer> oldRoles,
            List<Integer> oldDepartments, List<Integer> roles, List<Integer> departments, String reason) {
        if (employeeId <= 0 || facilityId <= 0 || actorId <= 0) throw new IllegalArgumentException("Phân công không hợp lệ.");
        JdbcExecutor.withConnection(nguonKetNoiThanhVien, c -> {
            boolean own = !nguonKetNoiThanhVien.isTransactionActive();
            if (own) c.setAutoCommit(false);
            try {
                try (var ps = c.prepareStatement("""
                        SELECT nv.id FROM dbo.NhanVien nv WITH (UPDLOCK, HOLDLOCK)
                        WHERE nv.id=? AND nv.isDeleted=0 AND EXISTS (
                            SELECT 1 FROM dbo.PhanQuyenCoSo pq WHERE pq.maNhanVien=nv.id
                            AND pq.maCoSo=? AND pq.isDeleted=0)
                        """)) {
                    ps.setInt(1, employeeId);
                    ps.setInt(2, facilityId);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SecurityException("Nhân viên ngoài cơ sở hiện tại.");
                    }
                }
                var currentRoles = readIds(c, "SELECT maVaiTro FROM dbo.NhanVienVaiTro WHERE maNhanVien=? AND isDeleted=0", employeeId);
                var currentDepartments = departmentsInFacility(c, employeeId, facilityId);
                if (oldRoles == null || oldDepartments == null
                        || !new HashSet<>(currentRoles).equals(new HashSet<>(oldRoles))
                        || !new HashSet<>(currentDepartments).equals(new HashSet<>(oldDepartments))) {
                    throw new IllegalStateException("Phân công đã thay đổi. Hãy tải lại trước khi lưu.");
                }
                validateRoles(c, roles);
                if (!new HashSet<>(currentRoles).equals(new HashSet<>(roles))) {
                    thayDanhSachIdVaiTro(c, employeeId, roles);
                }
                replaceDepartmentsInFacility(c, employeeId, facilityId, departments, false);
                LichSuPhanQuyenRepository.write(c, facilityId, actorId, "PHAN_CONG", employeeId, reason,
                        LichSuPhanQuyenRepository.assignment(currentRoles, currentDepartments),
                        LichSuPhanQuyenRepository.assignment(roles, departments));
                if (own) c.commit();
            } catch (SQLException | RuntimeException ex) {
                if (own) try { c.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                throw ex;
            } finally {
                if (own) c.setAutoCommit(true);
            }
            return null;
        }, "Không thể lưu phân công.");
    }

    List<PermissionHistory> getLichSuPhanQuyen(int facility, String type, int page, int size) {
        if (facility <= 0 || page < 0 || size < 1 || size > 100
                || !Set.of("MA_TRAN", "PHAN_CONG").contains(type))
            throw new IllegalArgumentException("Bộ lọc lịch sử không hợp lệ.");
        return JdbcExecutor.queryList(nguonKetNoiThanhVien, """
                SELECT h.id, h.maNguoiThucHien, COALESCE(nv.ho + N' ' + nv.ten, N'') ten,
                       h.loai, h.maDoiTuong, h.lyDo, h.truocThayDoi, h.sauThayDoi, h.thoiGian
                FROM dbo.LichSuQuanLyPhanQuyen h LEFT JOIN dbo.NhanVien nv ON nv.id=h.maNguoiThucHien
                WHERE h.maCoSo=? AND h.loai=? ORDER BY h.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                """, ps -> {
            ps.setInt(1, facility); ps.setString(2, type); ps.setLong(3, (long) page * size); ps.setInt(4, size);
        }, rs -> new PermissionHistory(rs.getLong("id"), rs.getInt("maNguoiThucHien"), rs.getString("ten"),
                rs.getString("loai"), rs.getInt("maDoiTuong"), rs.getString("lyDo"),
                rs.getString("truocThayDoi"), rs.getString("sauThayDoi"),
                rs.getTimestamp("thoiGian").toLocalDateTime()), "Không thể đọc lịch sử phân quyền.");
    }

    void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, int facility, int actor, String reason) {
        saveMaTranCoLichSu(roleId, changes, List.of(), facility, actor, reason);
    }

    void saveMaTranCoLichSu(int roleId, List<MatrixChange> changes, List<String> resolved,
            int facility, int actor, String reason) {
        if (changes == null || changes.isEmpty() || facility <= 0 || actor <= 0)
            throw new IllegalArgumentException("Thay đổi ma trận không hợp lệ.");
        List<PermissionRow> after = changes.stream().map(MatrixChange::after).toList();
        Set<String> decisions = Set.copyOf(resolved);
        if (!after.stream().map(NhanSuPhanQuyenQueryRepository::permissionKey).collect(
                java.util.stream.Collectors.toSet()).containsAll(decisions)) {
            throw new IllegalArgumentException("Quyết định chốt quyền không thuộc thay đổi hiện tại.");
        }
        saveQuyenTheoVaiTro(roleId, after, actor, changes, decisions, facility, reason);
    }

    List<PendingPermission> getChoChotPhanQuyen(int roleId) {
        return JdbcExecutor.queryList(nguonKetNoiThanhVien, """
                SELECT phanHe, hanhDong, ghiChu FROM dbo.ChoChotPhanQuyen
                WHERE maVaiTro=? AND daChot=0 ORDER BY phanHe, hanhDong
                """, ps -> ps.setInt(1, roleId),
                rs -> new PendingPermission(rs.getString(1), rs.getString(2), rs.getNString(3)),
                "Không thể tải danh sách quyền cần chốt.");
    }

    private static String permissionKey(PermissionRow row) {
        return row.phanHe() + "::" + row.hanhDong();
    }

    private static void applyPendingDecision(Connection connection, PermissionRow row, boolean resolved,
            int actorId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE dbo.ChoChotPhanQuyen WITH (UPDLOCK, HOLDLOCK)
                SET daChot=1, maNguoiChot=?, thoiGianChot=SYSUTCDATETIME()
                WHERE maVaiTro=? AND phanHe=? AND hanhDong=? AND daChot=0
                """)) {
            if (resolved) {
                statement.setInt(1, actorId);
                statement.setInt(2, row.idVaiTro());
                statement.setString(3, row.phanHe());
                statement.setString(4, row.hanhDong());
                if (statement.executeUpdate() != 1)
                    throw new IllegalStateException("Quyền đã được chốt. Hãy tải lại ma trận.");
                return;
            }
        }
        try (var statement = connection.prepareStatement("""
                SELECT 1 FROM dbo.ChoChotPhanQuyen WITH (UPDLOCK, HOLDLOCK)
                WHERE maVaiTro=? AND phanHe=? AND hanhDong=? AND daChot=0
                """)) {
            statement.setInt(1, row.idVaiTro());
            statement.setString(2, row.phanHe());
            statement.setString(3, row.hanhDong());
            try (var rows = statement.executeQuery()) {
                if (rows.next()) throw new IllegalStateException("Hãy chốt quyết định cho quyền đang chờ.");
            }
        }
    }

    List<RoleOption> getVaiTroCauHinh() {
        String sql = "SELECT id, tenVaiTro FROM dbo.VaiTro WHERE isDeleted = 0 ORDER BY id";
        return List.copyOf(JdbcExecutor.queryList(nguonKetNoiThanhVien, sql, null, rs -> {
            String ten = ResultSetReader.text(rs, "tenVaiTro");
            return new RoleOption(rs.getInt("id"), ten, ten);
        }, "Không thể tải danh sách vai trò."));
    }

    void thayDanhSachIdVaiTro(int employeeId, List<Integer> roleIds) {
        JdbcExecutor.withConnection(nguonKetNoiThanhVien, c -> {
            thayDanhSachIdVaiTro(c, employeeId, roleIds);
            return null;
        }, "Không thể cập nhật vai trò nhân viên.");
    }

    static void thayDanhSachIdVaiTro(Connection c, int employeeId, List<Integer> roleIds) throws SQLException {
        JdbcExecutor.executeUpdate(c,
                "UPDATE dbo.NhanVienVaiTro SET isDeleted = 1, deletedAt = SYSUTCDATETIME() WHERE maNhanVien = ? AND isDeleted = 0",
                ps -> ps.setInt(1, employeeId));
        if (roleIds != null) {
            try (var baoHiem = c.prepareStatement("INSERT INTO dbo.NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (?, ?)")) {
                for (Integer maVaiTro2 : roleIds) {
                    if (maVaiTro2 == null || maVaiTro2 <= 0) continue;
                    baoHiem.setInt(1, employeeId);
                    baoHiem.setInt(2, maVaiTro2);
                    baoHiem.addBatch();
                }
                baoHiem.executeBatch();
            }
        }
    }

    List<PermissionRow> getQuyenTheoVaiTro(int roleId) {
        String sql = "SELECT id, maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep "
                + "FROM dbo.MaTranPhanQuyen WHERE maVaiTro = ? AND isDeleted = 0 ORDER BY phanHe, hanhDong";
        return List.copyOf(JdbcExecutor.queryList(nguonKetNoiThanhVien, sql, ps -> ps.setInt(1, roleId),
                rs -> new PermissionRow(
                        rs.getInt("id"), rs.getInt("maVaiTro"),
                        ResultSetReader.text(rs, "phanHe"), ResultSetReader.text(rs, "hanhDong"),
                        ResultSetReader.text(rs, "phamViDuLieu"), rs.getBoolean("duocPhep")),
                "Không thể tải ma trận phân quyền."));
    }

    void saveQuyenTheoVaiTro(int roleId, List<PermissionRow> permissions, int actorId) {
        saveQuyenTheoVaiTro(roleId, permissions, actorId, null, Set.of(), 0, null);
    }

    private void saveQuyenTheoVaiTro(int roleId, List<PermissionRow> permissions, int actorId,
            List<MatrixChange> changes, Set<String> decisions, int facility, String reason) {
        checkDanhSachQuyen(roleId, permissions);
        JdbcExecutor.withConnection(nguonKetNoiThanhVien, c -> {
            boolean tuQuanLyGiaoDich = !nguonKetNoiThanhVien.isTransactionActive();
            if (tuQuanLyGiaoDich) c.setAutoCommit(false);
            try {
                if (changes != null) {
                    for (MatrixChange change : changes) {
                        PermissionRow after = change.after();
                        PermissionRow current = null;
                        try (var ps = c.prepareStatement("""
                                SELECT id, maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep
                                FROM dbo.MaTranPhanQuyen WITH (UPDLOCK, HOLDLOCK)
                                WHERE maVaiTro=? AND phanHe=? AND hanhDong=? AND isDeleted=0
                                """)) {
                            ps.setInt(1, roleId); ps.setString(2, after.phanHe()); ps.setString(3, after.hanhDong());
                            try (var rs = ps.executeQuery()) {
                                if (rs.next()) current = new PermissionRow(rs.getInt(1), rs.getInt(2),
                                        rs.getString(3), rs.getString(4), rs.getString(5), rs.getBoolean(6));
                                if (rs.next()) throw new IllegalStateException("Ma trận có quyền trùng.");
                            }
                        }
                        if (!java.util.Objects.equals(current, change.before())
                                || (current == null ? after.id() != 0 : after.id() != current.id()))
                            throw new IllegalStateException("Ma trận đã thay đổi. Hãy tải lại trước khi lưu.");
                        applyPendingDecision(c, after, decisions.contains(permissionKey(after)), actorId);
                    }
                }
                String sqlSua = """
                        UPDATE dbo.MaTranPhanQuyen
                        SET duocPhep = ?, phamViDuLieu = ?, updatedBy = ?,
                            updatedAt = SYSUTCDATETIME(), version = version + 1
                        WHERE id = ? AND maVaiTro = ? AND phanHe = ? AND hanhDong = ? AND isDeleted = 0
                        """;
                String sqlTao = """
                        INSERT INTO dbo.MaTranPhanQuyen
                            (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, createdBy)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                try (var lenhSua = c.prepareStatement(sqlSua); var lenhTao = c.prepareStatement(sqlTao)) {
                    for (PermissionRow quyen : permissions) {
                        if (quyen.id() > 0) {
                            lenhSua.setBoolean(1, quyen.duocPhep());
                            lenhSua.setString(2, quyen.phamViDuLieu());
                            lenhSua.setInt(3, actorId);
                            lenhSua.setInt(4, quyen.id());
                            lenhSua.setInt(5, roleId);
                            lenhSua.setString(6, quyen.phanHe());
                            lenhSua.setString(7, quyen.hanhDong());
                            if (lenhSua.executeUpdate() != 1) {
                                throw new IllegalStateException("Quyen da thay doi. Hay tai lai ma tran.");
                            }
                        } else {
                            lenhTao.setInt(1, roleId);
                            lenhTao.setString(2, quyen.phanHe());
                            lenhTao.setString(3, quyen.hanhDong());
                            lenhTao.setString(4, quyen.phamViDuLieu());
                            lenhTao.setBoolean(5, quyen.duocPhep());
                            lenhTao.setInt(6, actorId);
                            lenhTao.executeUpdate();
                        }
                    }
                }
                if (changes != null) {
                    String before = changes.stream().map(x -> LichSuPhanQuyenRepository.permission(x.before())
                                    + (decisions.contains(permissionKey(x.after())) ? " (Cần chốt)" : ""))
                            .collect(java.util.stream.Collectors.joining("\n"));
                    String after = changes.stream().map(x -> LichSuPhanQuyenRepository.permission(x.after()))
                            .collect(java.util.stream.Collectors.joining("\n"));
                    LichSuPhanQuyenRepository.write(c, facility, actorId, "MA_TRAN", roleId, reason, before, after);
                }
                if (tuQuanLyGiaoDich) c.commit();
            } catch (SQLException | RuntimeException ex) {
                if (tuQuanLyGiaoDich) {
                    try {
                        c.rollback();
                    } catch (SQLException loiHoanTac) {
                        ex.addSuppressed(loiHoanTac);
                    }
                }
                throw ex;
            }
            return null;
        }, "Không thể lưu ma trận phân quyền.");
    }

    private static void checkDanhSachQuyen(int roleId, List<PermissionRow> permissions) {
        if (roleId <= 0 || permissions == null || permissions.isEmpty()) {
            throw new IllegalArgumentException("Danh sach quyen vai tro khong hop le.");
        }
        Set<String> cacKhoaQuyen = new HashSet<>();
        for (PermissionRow quyen : permissions) {
            if (quyen == null || quyen.idVaiTro() != roleId
                    || !MaPhanHeQuyen.isMaChuan(quyen.phanHe())) {
                throw new IllegalArgumentException("Dong quyen co phan he, vai tro hoac pham vi khong hop le.");
            }
            HanhDongQuyen hanhDong;
            try {
                hanhDong = HanhDongQuyen.tuMa(quyen.hanhDong());
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException("Ma hanh dong quyen khong hop le.", ex);
            }
            if (!hanhDong.hoTroPhamVi(quyen.phanHe(), PhamViDuLieu.valueOf(quyen.phamViDuLieu()))
                    || !hanhDong.ma().equals(quyen.hanhDong())) {
                throw new IllegalArgumentException("Ma hanh dong quyen khong duoc ho tro tren ma tran.");
            }
            String khoa = quyen.phanHe() + "::" + quyen.hanhDong();
            if (!cacKhoaQuyen.add(khoa)) {
                throw new IllegalArgumentException("Danh sach quyen bi trung phan he va hanh dong.");
            }
        }
    }

    boolean hasQuyen(String roleName, String phanHe, String hanhDong) {
        if (roleName == null || roleName.isBlank() || phanHe == null || hanhDong == null) {
            return false;
        }
        String sql = """
                SELECT TOP 1 m.duocPhep
                FROM dbo.MaTranPhanQuyen m
                JOIN dbo.VaiTro vt ON vt.id = m.maVaiTro
                WHERE vt.tenVaiTro = ? AND m.phanHe = ? AND m.hanhDong = ?
                  AND m.phamViDuLieu = 'KHOA_PHONG' AND m.isDeleted = 0 AND vt.isDeleted = 0
                """;
        try {
            return JdbcExecutor.queryOne(nguonKetNoiThanhVien, sql, ps -> {
                ps.setString(1, roleName);
                ps.setString(2, MaPhanHeQuyen.chuanHoa(phanHe));
                ps.setString(3, HanhDongQuyen.tuMa(hanhDong).ma());
            }, rs -> rs.getBoolean("duocPhep"), "Không thể kiểm tra phân quyền.").orElse(false);
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
