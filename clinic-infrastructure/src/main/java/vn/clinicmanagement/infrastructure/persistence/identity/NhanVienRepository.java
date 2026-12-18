package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.auth.ports.TaiKhoanDangNhapGioiHanTanSuatLuuTru;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Locale;

/** Cài đặt repository nhân viên trên SQL Server. */
public final class NhanVienRepository implements INhanVienRepository, TaiKhoanDangNhapGioiHanTanSuatLuuTru {
    private static final String CAC_COT_CHON = "SELECT id, maNhanVien, ho, ten, soDienThoai, email, diaChi, "
            + "gioiTinh, ngaySinh, maChucVu, username, passwordHash, hoatDong, dangNhapCuoi, "
            + "chungChiHanhNghe, ngayVaoLam, ngayNghiViec, lyDoNghiViec, luongCoBan, heSoLuong, phuCap, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM NhanVien";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public NhanVienRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    @Override
    public Optional<NhanVien> getById(int id) {
        return queryOne(CAC_COT_CHON + " WHERE id = ? AND isDeleted = 0", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<NhanVien> getByUsername(String username) {
        if (username == null || username.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_CHON + " WHERE LOWER(username) = LOWER(?) AND isDeleted = 0",
                ps -> ps.setString(1, username.trim()));
    }

    @Override
    public List<NhanVien> getAll() {
        return queryMany(CAC_COT_CHON + " WHERE isDeleted = 0 ORDER BY id", ps -> {});
    }

    @Override
    public PhanTrangKetQua<NhanVien> getPaged(int pageIndex, int pageSize, ITieuChuan<NhanVien> specification) {
        int hopLeTuoiBenhNhan = Math.max(1, pageIndex);
        int kichThuocHopLe = Math.max(1, Math.min(pageSize, 500));
        List<NhanVien> filtered = find(specification);
        int tu = Math.min((hopLeTuoiBenhNhan - 1) * kichThuocHopLe, filtered.size());
        int to = Math.min(tu + kichThuocHopLe, filtered.size());
        return new PhanTrangKetQua<>(filtered.subList(tu, to), filtered.size(), hopLeTuoiBenhNhan, kichThuocHopLe);
    }

    @Override
    public List<NhanVien> find(ITieuChuan<NhanVien> specification) {
        List<NhanVien> cacNhanVien = getAll();
        return specification == null ? cacNhanVien
                : cacNhanVien.stream().filter(specification.toPredicate()).toList();
    }

    @Override
    public boolean exists(ITieuChuan<NhanVien> specification) {
        return !find(specification).isEmpty();
    }

    @Override
    public int count(ITieuChuan<NhanVien> specification) {
        return find(specification).size();
    }

    @Override
    public void add(NhanVien employee) {
        String sql = "INSERT INTO NhanVien (maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh, "
                + "maChucVu, username, passwordHash, hoatDong, dangNhapCuoi, chungChiHanhNghe, ngayVaoLam, "
                + "ngayNghiViec, lyDoNghiViec, luongCoBan, heSoLuong, phuCap, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                bindEmployee(lenhTruyVan, employee);
                lenhTruyVan.setObject(21, employee.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new IllegalStateException("Không nhận được ID nhân viên sau khi lưu.");
                    employee.setId(ketQuaTruyVan.getInt(1));
                }
            }
            return null;
        });
    }

    @Override
    public void update(NhanVien employee) {
        if (employee.getId() == null) throw new IllegalArgumentException("Không thể cập nhật nhân viên chưa có ID.");
        String sql = "UPDATE NhanVien SET maNhanVien=?, ho=?, ten=?, soDienThoai=?, email=?, diaChi=?, gioiTinh=?, "
                + "ngaySinh=?, maChucVu=?, username=?, passwordHash=?, hoatDong=?, dangNhapCuoi=?, "
                + "chungChiHanhNghe=?, ngayVaoLam=?, ngayNghiViec=?, lyDoNghiViec=?, luongCoBan=?, heSoLuong=?, "
                + "phuCap=?, updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 "
                + "WHERE id=? AND version=? AND isDeleted=0";
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                bindEmployee(lenhTruyVan, employee);
                lenhTruyVan.setObject(21, employee.getUpdatedBy(), Types.INTEGER);
                lenhTruyVan.setInt(22, employee.getId());
                lenhTruyVan.setLong(23, employee.getVersion() == null ? 0L : employee.getVersion());
                int changed = lenhTruyVan.executeUpdate();
                if (changed == 0) throw new IllegalStateException("Nhân viên không tồn tại hoặc dữ liệu đã được cập nhật bởi người khác.");
                employee.setVersion((employee.getVersion() == null ? 0L : employee.getVersion()) + 1);
                employee.setUpdatedAt(LocalDateTime.now());
            }
            return null;
        });
    }

    @Override
    public void delete(NhanVien employee) {
        if (employee.getId() == null) return;
        withConnection(connection -> {
            String sql = "UPDATE NhanVien SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=?, "
                    + "version=version+1 WHERE id=? AND version=? AND isDeleted=0";
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                lenhTruyVan.setObject(1, employee.getDeletedBy(), Types.INTEGER);
                lenhTruyVan.setInt(2, employee.getId());
                lenhTruyVan.setLong(3, employee.getVersion() == null ? 0L : employee.getVersion());
                int changed = lenhTruyVan.executeUpdate();
                if (changed == 0) throw new IllegalStateException("Nhân viên không tồn tại hoặc dữ liệu đã được cập nhật bởi người khác.");
            }
            employee.setVersion((employee.getVersion() == null ? 0L : employee.getVersion()) + 1);
            employee.setDeleted(true);
            employee.setDeletedAt(LocalDateTime.now());
            return null;
        });
    }

    @Override
    public List<NhanVien> getActiveDoctors(int maCoSo) {
        String sql = "SELECT DISTINCT nv.id, nv.maNhanVien, nv.ho, nv.ten, nv.soDienThoai, nv.email, nv.diaChi, "
                + "nv.gioiTinh, nv.ngaySinh, nv.maChucVu, nv.username, nv.passwordHash, nv.hoatDong, nv.dangNhapCuoi, "
                + "nv.chungChiHanhNghe, nv.ngayVaoLam, nv.ngayNghiViec, nv.lyDoNghiViec, nv.luongCoBan, nv.heSoLuong, nv.phuCap, "
                + "nv.version, nv.createdAt, nv.createdBy, nv.updatedAt, nv.updatedBy, nv.isDeleted, nv.deletedAt, nv.deletedBy "
                + " FROM NhanVien nv INNER JOIN NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id "
                + "INNER JOIN VaiTro vt ON vt.id=nvt.maVaiTro "
                + "INNER JOIN PhanQuyenCoSo pq ON pq.maNhanVien=nv.id "
                + "WHERE nv.hoatDong=1 AND nv.isDeleted=0 AND nvt.isDeleted=0 AND vt.isDeleted=0 "
                + "AND UPPER(vt.tenVaiTro)='DOCTOR' AND pq.maCoSo=? AND pq.isDeleted=0 ORDER BY nv.ho, nv.ten";
        return queryMany(sql, ps -> ps.setInt(1, maCoSo));
    }

    @Override
    public List<String> getRoleNames(int employeeId) {
        String sql = "SELECT vt.tenVaiTro FROM NhanVienVaiTro nvt "
                + "INNER JOIN VaiTro vt ON vt.id=nvt.maVaiTro "
                + "WHERE nvt.maNhanVien=? AND nvt.isDeleted=0 AND vt.isDeleted=0 ORDER BY vt.id";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                List<String> cacVaiTro = new ArrayList<>();
                while (ketQuaTruyVan.next()) cacVaiTro.add(ketQuaTruyVan.getString(1));
                return cacVaiTro;
            }
        } catch (SQLException ex) {
            throw persistenceFailure(ex);
        }
    }

    @Override
    public List<VaiTro> getAssignedRoles(int employeeId) {
        String sql = "SELECT vt.id, vt.tenVaiTro, vt.version, vt.createdAt, vt.createdBy, "
                + "vt.updatedAt, vt.updatedBy, vt.isDeleted, vt.deletedAt, vt.deletedBy FROM NhanVien nv "
                + "INNER JOIN NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id "
                + "INNER JOIN VaiTro vt ON vt.id=nvt.maVaiTro "
                + "WHERE nv.id=? AND nv.hoatDong=1 AND nv.isDeleted=0 "
                + "AND nvt.isDeleted=0 AND vt.isDeleted=0 ORDER BY vt.id";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                List<VaiTro> cacVaiTro = new ArrayList<>();
                while (ketQuaTruyVan.next()) {
                    VaiTro vaiTro = new VaiTro();
                    vaiTro.setId(ketQuaTruyVan.getInt("id"));
                    vaiTro.setTenVaiTro(ketQuaTruyVan.getString("tenVaiTro"));
                    vaiTro.setVersion(ketQuaTruyVan.getLong("version"));
                    vaiTro.setCreatedAt(localDateTime(ketQuaTruyVan, "createdAt"));
                    vaiTro.setCreatedBy((Integer) ketQuaTruyVan.getObject("createdBy"));
                    vaiTro.setUpdatedAt(localDateTime(ketQuaTruyVan, "updatedAt"));
                    vaiTro.setUpdatedBy((Integer) ketQuaTruyVan.getObject("updatedBy"));
                    vaiTro.setDeleted(ketQuaTruyVan.getBoolean("isDeleted"));
                    vaiTro.setDeletedAt(localDateTime(ketQuaTruyVan, "deletedAt"));
                    vaiTro.setDeletedBy((Integer) ketQuaTruyVan.getObject("deletedBy"));
                    cacVaiTro.add(vaiTro);
                }
                return cacVaiTro;
            }
        } catch (SQLException ex) {
            throw persistenceFailure(ex);
        }
    }

    @Override
    public List<NhanVienWorkPhamVi> getAssignedWorkScopes(int employeeId) {
        String sql = "SELECT DISTINCT cs.id AS maCoSo, cs.tenCoSo AS tenCoSo, "
                + "k.id AS maKhoa, k.tenKhoa AS tenKhoa "
                + "FROM NhanVien nv "
                + "INNER JOIN PhanQuyenCoSo pq ON pq.maNhanVien=nv.id "
                + "INNER JOIN CoSo cs ON cs.id=pq.maCoSo "
                + "INNER JOIN NhanVienKhoa nk ON nk.maNhanVien=nv.id "
                + "INNER JOIN Khoa k ON k.id=nk.maKhoa AND k.maCoSo=cs.id AND k.maCoSo=pq.maCoSo "
                + "WHERE nv.id=? AND nv.hoatDong=1 AND nv.isDeleted=0 "
                + "AND pq.isDeleted=0 AND cs.hoatDong=1 AND cs.isDeleted=0 "
                + "AND nk.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "ORDER BY maCoSo, maKhoa";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                List<NhanVienWorkPhamVi> cacPhamVi = new ArrayList<>();
                while (ketQuaTruyVan.next()) {
                    cacPhamVi.add(new NhanVienWorkPhamVi(ketQuaTruyVan.getInt("maCoSo"), ketQuaTruyVan.getString("tenCoSo"),
                            ketQuaTruyVan.getInt("maKhoa"), ketQuaTruyVan.getString("tenKhoa")));
                }
                return cacPhamVi;
            }
        } catch (SQLException ex) {
            throw persistenceFailure(ex);
        }
    }

    @Override
    public void recordSuccessfulLogin(int employeeId, LocalDateTime loginAt) {
        if (employeeId <= 0) throw new IllegalArgumentException("Mã nhân viên không hợp lệ.");
        if (loginAt == null) throw new IllegalArgumentException("Thời điểm đăng nhập không được để trống.");
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("Cập nhật thời điểm đăng nhập yêu cầu giao dịch đang hoạt động.");
        }
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(
                    "UPDATE NhanVien SET dangNhapCuoi=? WHERE id=? AND hoatDong=1 AND isDeleted=0")) {
                lenhTruyVan.setTimestamp(1, Timestamp.valueOf(loginAt));
                lenhTruyVan.setInt(2, employeeId);
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Tài khoản không còn hoạt động.");
            }
            return null;
        });
    }

    @Override
    public Optional<TaiKhoanDangNhapGioiHanTanSuatLuuTru.Snapshot> khoaTaiKhoanDeCapNhat(int employeeId) {
        requireActiveTransaction();
        String sql = "SELECT SYSUTCDATETIME() AS databaseNow, loginFailureWindowStartedAt, "
                + "loginFailureCount, loginLastFailureAt, loginDelaySeconds, loginNextAllowedAt "
                + "FROM dbo.NhanVien WITH (UPDLOCK, HOLDLOCK) WHERE id=?";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, employeeId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) return Optional.empty();
                return Optional.of(new TaiKhoanDangNhapGioiHanTanSuatLuuTru.Snapshot(
                        localDateTime(ketQua, "databaseNow"),
                        localDateTime(ketQua, "loginFailureWindowStartedAt"),
                        ketQua.getInt("loginFailureCount"),
                        localDateTime(ketQua, "loginLastFailureAt"),
                        ketQua.getInt("loginDelaySeconds"),
                        localDateTime(ketQua, "loginNextAllowedAt")));
            }
        } catch (SQLException ex) {
            throw persistenceFailure(ex);
        }
    }

    @Override
    public void ghiNhanDangNhapThatBai(
            int employeeId, LocalDateTime windowStartedAt, int failureCount, int delaySeconds) {
        requireActiveTransaction();
        if (employeeId <= 0 || windowStartedAt == null || failureCount < 1
                || !isAllowedDelay(delaySeconds)) {
            throw new IllegalArgumentException("Invalid account login throttle state.");
        }
        String sql = "UPDATE dbo.NhanVien SET loginFailureWindowStartedAt=?, loginFailureCount=?, "
                + "loginLastFailureAt=SYSUTCDATETIME(), loginDelaySeconds=?, "
                + "loginNextAllowedAt=CASE WHEN ?=0 THEN NULL "
                + "ELSE DATEADD(SECOND, ?, SYSUTCDATETIME()) END "
                + "WHERE id=? AND hoatDong=1 AND isDeleted=0";
        withConnection(connection -> {
            try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
                cauLenh.setObject(1, windowStartedAt);
                cauLenh.setInt(2, failureCount);
                cauLenh.setInt(3, delaySeconds);
                cauLenh.setInt(4, delaySeconds);
                cauLenh.setInt(5, delaySeconds);
                cauLenh.setInt(6, employeeId);
                requireSingleThrottleUpdate(cauLenh.executeUpdate());
            }
            return null;
        });
    }

    @Override
    public void datLaiTrangThaiDangNhap(int employeeId) {
        requireActiveTransaction();
        if (employeeId <= 0) throw new IllegalArgumentException("Employee ID must be positive.");
        String sql = "UPDATE dbo.NhanVien SET loginFailureWindowStartedAt=NULL, loginFailureCount=0, "
                + "loginLastFailureAt=NULL, loginDelaySeconds=0, loginNextAllowedAt=NULL "
                + "WHERE id=? AND hoatDong=1 AND isDeleted=0";
        withConnection(connection -> {
            try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
                cauLenh.setInt(1, employeeId);
                requireSingleThrottleUpdate(cauLenh.executeUpdate());
            }
            return null;
        });
    }

    private Optional<NhanVien> queryOne(String sql, SqlBinder binder) {
        return JdbcTemplateHoTro.queryOne(nguonKetNoiThanhVien, sql, binder::bind, NhanVienRepository::mapEmployee, "Lỗi truy cập dữ liệu nhân viên.");
    }

    private List<NhanVien> queryMany(String sql, SqlBinder binder) {
        return JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, binder::bind, NhanVienRepository::mapEmployee, "Lỗi truy cập dữ liệu nhân viên.");
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcTemplateHoTro.withConnection(nguonKetNoiThanhVien, work::execute, "Lỗi truy cập dữ liệu nhân viên.");
    }

    private void requireActiveTransaction() {
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("Account login throttle changes require an active transaction.");
        }
    }

    private static boolean isAllowedDelay(int delaySeconds) {
        return delaySeconds == 0 || delaySeconds == 30 || delaySeconds == 60 || delaySeconds == 120
                || delaySeconds == 240 || delaySeconds == 480 || delaySeconds == 900;
    }

    private static void requireSingleThrottleUpdate(int updatedRows) {
        if (updatedRows != 1) {
            throw new IllegalStateException("Active account login throttle state could not be updated.");
        }
    }

    private static NhanVien mapEmployee(ResultSet rs) throws SQLException {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(rs.getInt("id"));
        nhanVien.setMaNhanVien(rs.getString("maNhanVien"));
        nhanVien.setHo(rs.getString("ho"));
        nhanVien.setTen(rs.getString("ten"));
        nhanVien.setSoDienThoai(rs.getString("soDienThoai"));
        nhanVien.setEmail(rs.getString("email"));
        nhanVien.setDiaChi(rs.getString("diaChi"));
        String gioiTinh2 = rs.getString("gioiTinh");
        if (gioiTinh2 != null) {
            try { nhanVien.setGioiTinh(GioiTinh.valueOf(gioiTinh2.trim().toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) { nhanVien.setGioiTinh(GioiTinh.O); }
        }
        nhanVien.setNgaySinh(localDate(rs, "ngaySinh"));
        nhanVien.setMaChucVu((Integer) rs.getObject("maChucVu"));
        nhanVien.setUsername(rs.getString("username"));
        nhanVien.setPasswordHash(rs.getString("passwordHash"));
        nhanVien.setHoatDong(rs.getBoolean("hoatDong"));
        nhanVien.setDangNhapCuoi(localDateTime(rs, "dangNhapCuoi"));
        nhanVien.setChungChiHanhNghe(rs.getString("chungChiHanhNghe"));
        nhanVien.setNgayVaoLam(localDate(rs, "ngayVaoLam"));
        nhanVien.setNgayNghiViec(localDate(rs, "ngayNghiViec"));
        nhanVien.setLyDoNghiViec(rs.getString("lyDoNghiViec"));
        nhanVien.setLuongCoBan(zeroIfNull(rs.getBigDecimal("luongCoBan")));
        nhanVien.setHeSoLuong(zeroIfNull(rs.getBigDecimal("heSoLuong")));
        nhanVien.setPhuCap(zeroIfNull(rs.getBigDecimal("phuCap")));
        nhanVien.setVersion(rs.getLong("version"));
        nhanVien.setCreatedAt(localDateTime(rs, "createdAt"));
        nhanVien.setCreatedBy((Integer) rs.getObject("createdBy"));
        nhanVien.setUpdatedAt(localDateTime(rs, "updatedAt"));
        nhanVien.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        nhanVien.setDeleted(rs.getBoolean("isDeleted"));
        nhanVien.setDeletedAt(localDateTime(rs, "deletedAt"));
        nhanVien.setDeletedBy((Integer) rs.getObject("deletedBy"));
        return nhanVien;
    }

    private static void bindEmployee(PreparedStatement ps, NhanVien e) throws SQLException {
        int i = 1;
        ps.setString(i++, e.getMaNhanVien());
        ps.setString(i++, e.getHo());
        ps.setString(i++, e.getTen());
        ps.setString(i++, e.getSoDienThoai());
        ps.setString(i++, e.getEmail());
        ps.setString(i++, e.getDiaChi());
        ps.setString(i++, e.getGioiTinh() == null ? null : e.getGioiTinh().name());
        ps.setObject(i++, e.getNgaySinh());
        ps.setObject(i++, e.getMaChucVu(), Types.INTEGER);
        ps.setString(i++, e.getUsername());
        ps.setString(i++, e.getPasswordHash());
        ps.setBoolean(i++, e.isHoatDong());
        setDateTime(ps, i++, e.getDangNhapCuoi());
        ps.setString(i++, e.getChungChiHanhNghe());
        ps.setObject(i++, e.getNgayVaoLam());
        ps.setObject(i++, e.getNgayNghiViec());
        ps.setString(i++, e.getLyDoNghiViec());
        ps.setBigDecimal(i++, valueOrZero(e.getLuongCoBan()));
        ps.setBigDecimal(i++, valueOrZero(e.getHeSoLuong()));
        ps.setBigDecimal(i++, valueOrZero(e.getPhuCap()));
    }

    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date giaTri = rs.getDate(column);
        return giaTri == null ? null : giaTri.toLocalDate();
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp giaTri = rs.getTimestamp(column);
        return giaTri == null ? null : giaTri.toLocalDateTime();
    }

    private static void setDateTime(PreparedStatement ps, int index, LocalDateTime value) throws SQLException {
        if (value == null) ps.setNull(index, Types.TIMESTAMP);
        else ps.setTimestamp(index, Timestamp.valueOf(value));
    }

    private static BigDecimal valueOrZero(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
    private static BigDecimal zeroIfNull(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }

    private static IllegalStateException persistenceFailure(SQLException ex) {
        return new IllegalStateException("Lỗi truy cập dữ liệu nhân viên.", ex);
    }

    @FunctionalInterface private interface SqlBinder { void bind(PreparedStatement statement) throws SQLException; }
    @FunctionalInterface private interface SqlWork<T> { T execute(Connection connection) throws SQLException; }
}
