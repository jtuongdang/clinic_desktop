package vn.clinicmanagement.infrastructure.persistence.patient;

import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;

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
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** Lưu aggregate bệnh nhân trên SQL Server. */
public final class BenhNhanRepository implements IBenhNhanRepository {
    private static final String CHI_SO_HOAT_DONG_CCCD_DUY_NHAT = "UX_BenhNhan_Active_CCCD";
    private static final Pattern HOAT_DONG_CCCD_CHI_SO_IN_LOI =
            Pattern.compile("(?i)(?<![A-Z0-9_])" + Pattern.quote(CHI_SO_HOAT_DONG_CCCD_DUY_NHAT) + "(?![A-Z0-9_])");
    private static final String CAC_COT_CHON = "SELECT id, maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, "
            + "email, soCCCD, diaChi, soNhaThonPho, noiSinh, ngayCapCCCD, noiCapCCCD, noiLamViec, ngheNghiep, "
            + "danToc, quocTich, maTinh, maHuyen, maXa, nguoiLienHeTen, nguoiLienHeDienThoai, version, "
            + "createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM BenhNhan";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public BenhNhanRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    @Override
    public Optional<BenhNhan> getById(int id) {
        return queryOne(CAC_COT_CHON + " WHERE id=? AND isDeleted=0", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<BenhNhan> getByCCCD(String cccd) {
        if (cccd == null || cccd.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_CHON + " WHERE soCCCD=? AND isDeleted=0", ps -> ps.setString(1, cccd.trim()));
    }

    @Override
    public Optional<BenhNhan> getByCCCDInScope(String cccd, int facilityId, int departmentId) {
        if (cccd == null || cccd.isBlank() || facilityId <= 0 || departmentId <= 0) return Optional.empty();
        return queryOne(scopedCccdSql(), ps -> {
            ps.setString(1, cccd.trim());
            ps.setInt(2, facilityId);
            ps.setInt(3, departmentId);
        });
    }

    @Override
    public Optional<BenhNhan> getByIdInScope(int patientId, int facilityId, int departmentId) {
        if (patientId <= 0 || facilityId <= 0 || departmentId <= 0) return Optional.empty();
        return queryOne(scopedIdSql(), ps -> {
            ps.setInt(1, patientId);
            ps.setInt(2, facilityId);
            ps.setInt(3, departmentId);
        });
    }

    static String scopedIdSql() {
        return CAC_COT_CHON + " WHERE id=? AND isDeleted=0 AND EXISTS "
                + "(SELECT 1 FROM LuotKham lk WHERE lk.maBenhNhan=BenhNhan.id "
                + "AND lk.maCoSo=? AND lk.maKhoa=? AND lk.isDeleted=0)";
    }

    static String scopedCccdSql() {
        return CAC_COT_CHON + " WHERE soCCCD=? AND isDeleted=0 AND EXISTS "
                + "(SELECT 1 FROM LuotKham lk WHERE lk.maBenhNhan=BenhNhan.id "
                + "AND lk.maCoSo=? AND lk.maKhoa=? AND lk.isDeleted=0)";
    }

    @Override
    public Optional<BenhNhan> getByPhone(String phone) {
        if (phone == null || phone.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_CHON + " WHERE dienThoai=? AND isDeleted=0 ORDER BY id DESC", ps -> ps.setString(1, phone.trim()));
    }

    @Override
    public List<BenhNhan> search(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();
        String tuKhoa = "%" + escapeLike(keyword.trim()) + "%";
        String sql = CAC_COT_CHON + " WHERE isDeleted=0 AND (maBenhNhanFormat LIKE ? ESCAPE '\\' "
                + "OR ho LIKE ? ESCAPE '\\' OR ten LIKE ? ESCAPE '\\' OR soCCCD LIKE ? ESCAPE '\\' "
                + "OR dienThoai LIKE ? ESCAPE '\\' OR CONCAT(ho, N' ', ten) LIKE ? ESCAPE '\\') ORDER BY ho, ten";
        return queryMany(sql, ps -> {
            for (int i = 1; i <= 6; i++) ps.setString(i, tuKhoa);
        });
    }

    @Override
    public List<BenhNhan> searchInScope(String keyword, int facilityId, int departmentId, int limit) {
        if (facilityId <= 0 || departmentId <= 0 || limit <= 0 || keyword == null || keyword.isBlank()) return List.of();
        String tuKhoa = "%" + escapeLike(keyword.trim()) + "%";
        return queryMany(scopedSearchSql(Math.min(limit, 50)), ps -> {
            for (int i = 1; i <= 6; i++) ps.setString(i, tuKhoa);
            ps.setInt(7, facilityId);
            ps.setInt(8, departmentId);
        });
    }

    static String scopedSearchSql(int limit) {
        int hopLeGioiHan = Math.max(1, Math.min(limit, 50));
        return CAC_COT_CHON.replace("SELECT ", "SELECT TOP (" + hopLeGioiHan + ") ")
                + " WHERE isDeleted=0 AND (maBenhNhanFormat LIKE ? ESCAPE '\\' "
                + "OR ho LIKE ? ESCAPE '\\' OR ten LIKE ? ESCAPE '\\' OR soCCCD LIKE ? ESCAPE '\\' "
                + "OR dienThoai LIKE ? ESCAPE '\\' OR CONCAT(ho, N' ', ten) LIKE ? ESCAPE '\\') "
                + "AND EXISTS (SELECT 1 FROM LuotKham lk WHERE lk.maBenhNhan=BenhNhan.id "
                + "AND lk.maCoSo=? AND lk.maKhoa=? AND lk.isDeleted=0) ORDER BY ho, ten";
    }

    @Override
    public List<BenhNhan> getAll() {
        return queryMany(CAC_COT_CHON + " WHERE isDeleted=0 ORDER BY id DESC", ps -> {});
    }

    @Override
    public PhanTrangKetQua<BenhNhan> getPaged(int pageIndex, int pageSize, ITieuChuan<BenhNhan> specification) {
        int tuoiBenhNhan = Math.max(1, pageIndex);
        int kichThuoc = Math.max(1, Math.min(500, pageSize));
        List<BenhNhan> cacDong = find(specification);
        int tu = (int) Math.min((long) (tuoiBenhNhan - 1) * kichThuoc, cacDong.size());
        int to = Math.min(tu + kichThuoc, cacDong.size());
        return new PhanTrangKetQua<>(cacDong.subList(tu, to), cacDong.size(), tuoiBenhNhan, kichThuoc);
    }

    @Override
    public List<BenhNhan> find(ITieuChuan<BenhNhan> specification) {
        List<BenhNhan> cacDong = getAll();
        return specification == null ? cacDong : cacDong.stream().filter(specification.toPredicate()).toList();
    }

    @Override
    public boolean exists(ITieuChuan<BenhNhan> specification) { return !find(specification).isEmpty(); }

    @Override
    public int count(ITieuChuan<BenhNhan> specification) { return find(specification).size(); }

    @Override
    public void add(BenhNhan patient) {
        if (patient.getMaBenhNhanFormat() == null || patient.getMaBenhNhanFormat().isBlank()) {
            patient.setMaBenhNhanFormat("BN-" + LocalDate.now().toString().replace("-", "") + "-"
                    + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT));
        }
        String sql = "INSERT INTO BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, email, soCCCD, "
                + "diaChi, soNhaThonPho, noiSinh, ngayCapCCCD, noiCapCCCD, noiLamViec, ngheNghiep, danToc, quocTich, "
                + "maTinh, maHuyen, maXa, nguoiLienHeTen, nguoiLienHeDienThoai, username, passwordHash, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                bindPatient(lenhTruyVan, patient);
                lenhTruyVan.setString(1, patient.getMaBenhNhanFormat());
                lenhTruyVan.setObject(25, patient.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Không nhận được ID bệnh nhân sau khi lưu.");
                    patient.setId(ketQuaTruyVan.getInt(1));
                }
            }
            return null;
        });
    }

    @Override
    public void update(BenhNhan patient) {
        if (patient.getId() == null) throw new IllegalArgumentException("Không thể cập nhật bệnh nhân chưa có ID.");
        String sql = "UPDATE BenhNhan SET ho=?, ten=?, ngaySinh=?, gioiTinh=?, dienThoai=?, email=?, soCCCD=?, diaChi=?, "
                + "soNhaThonPho=?, noiSinh=?, ngayCapCCCD=?, noiCapCCCD=?, noiLamViec=?, ngheNghiep=?, danToc=?, "
                + "quocTich=?, maTinh=?, maHuyen=?, maXa=?, nguoiLienHeTen=?, nguoiLienHeDienThoai=?, "
                + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=? AND version=? AND isDeleted=0";
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                bindPatientUpdate(lenhTruyVan, patient);
                lenhTruyVan.setObject(22, patient.getUpdatedBy(), Types.INTEGER);
                lenhTruyVan.setInt(23, patient.getId());
                lenhTruyVan.setLong(24, patient.getVersion() == null ? 0L : patient.getVersion());
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Hồ sơ đã thay đổi hoặc không còn tồn tại.");
            }
            patient.setVersion((patient.getVersion() == null ? 0L : patient.getVersion()) + 1);
            patient.setUpdatedAt(LocalDateTime.now());
            return null;
        });
    }

    @Override
    public void delete(BenhNhan patient) {
        if (patient.getId() == null) return;
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(
                    "UPDATE BenhNhan SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=?, version=version+1 "
                            + "WHERE id=? AND version=? AND isDeleted=0")) {
                lenhTruyVan.setObject(1, patient.getDeletedBy(), Types.INTEGER);
                lenhTruyVan.setInt(2, patient.getId());
                lenhTruyVan.setLong(3, patient.getVersion() == null ? 0L : patient.getVersion());
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Hồ sơ đã thay đổi hoặc không còn tồn tại.");
            }
            patient.setVersion((patient.getVersion() == null ? 0L : patient.getVersion()) + 1);
            patient.setDeleted(true);
            patient.setDeletedAt(LocalDateTime.now());
            return null;
        });
    }

    private Optional<BenhNhan> queryOne(String sql, SqlBinder binder) {
        return JdbcTemplateHoTro.queryOne(nguonKetNoiThanhVien, sql, binder::bind, BenhNhanRepository::mapPatient, "Lỗi truy cập dữ liệu bệnh nhân.");
    }

    private List<BenhNhan> queryMany(String sql, SqlBinder binder) {
        return JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, binder::bind, BenhNhanRepository::mapPatient, "Lỗi truy cập dữ liệu bệnh nhân.");
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcTemplateHoTro.withConnection(nguonKetNoiThanhVien, work::execute, "Lỗi truy cập dữ liệu bệnh nhân.");
    }

    private static BenhNhan mapPatient(ResultSet rs) throws SQLException {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(rs.getInt("id"));
        benhNhan.setMaBenhNhanFormat(rs.getString("maBenhNhanFormat"));
        benhNhan.setHo(rs.getString("ho"));
        benhNhan.setTen(rs.getString("ten"));
        benhNhan.setNgaySinh(localDate(rs, "ngaySinh"));
        String gioiTinh2 = rs.getString("gioiTinh");
        if (gioiTinh2 != null) {
            try { benhNhan.setGioiTinh(GioiTinh.valueOf(gioiTinh2.trim().toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) { benhNhan.setGioiTinh(GioiTinh.O); }
        }
        benhNhan.setDienThoai(rs.getString("dienThoai"));
        benhNhan.setEmail(rs.getString("email"));
        benhNhan.setSoCCCD(rs.getString("soCCCD"));
        benhNhan.setDiaChi(rs.getString("diaChi"));
        benhNhan.setSoNhaThonPho(rs.getString("soNhaThonPho"));
        benhNhan.setNoiSinh(rs.getString("noiSinh"));
        benhNhan.setNgayCapCCCD(localDate(rs, "ngayCapCCCD"));
        benhNhan.setNoiCapCCCD(rs.getString("noiCapCCCD"));
        benhNhan.setNoiLamViec(rs.getString("noiLamViec"));
        benhNhan.setNgheNghiep(rs.getString("ngheNghiep"));
        benhNhan.setDanToc(rs.getString("danToc"));
        benhNhan.setQuocTich(rs.getString("quocTich"));
        benhNhan.setMaTinh(rs.getString("maTinh"));
        benhNhan.setMaHuyen(rs.getString("maHuyen"));
        benhNhan.setMaXa(rs.getString("maXa"));
        benhNhan.setNguoiLienHeTen(rs.getString("nguoiLienHeTen"));
        benhNhan.setNguoiLienHeDienThoai(rs.getString("nguoiLienHeDienThoai"));
        benhNhan.setVersion(rs.getLong("version"));
        benhNhan.setCreatedAt(localDateTime(rs, "createdAt"));
        benhNhan.setCreatedBy((Integer) rs.getObject("createdBy"));
        benhNhan.setUpdatedAt(localDateTime(rs, "updatedAt"));
        benhNhan.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        benhNhan.setDeleted(rs.getBoolean("isDeleted"));
        benhNhan.setDeletedAt(localDateTime(rs, "deletedAt"));
        benhNhan.setDeletedBy((Integer) rs.getObject("deletedBy"));
        return benhNhan;
    }

    private static void bindPatient(PreparedStatement ps, BenhNhan p) throws SQLException {
        ps.setString(2, p.getHo());
        ps.setString(3, p.getTen());
        ps.setObject(4, p.getNgaySinh());
        ps.setString(5, p.getGioiTinh() == null ? null : p.getGioiTinh().name());
        ps.setString(6, blankToNull(p.getDienThoai()));
        ps.setString(7, p.getEmail());
        ps.setString(8, blankToNull(p.getSoCCCD()));
        ps.setString(9, p.getDiaChi());
        ps.setString(10, p.getSoNhaThonPho());
        ps.setString(11, p.getNoiSinh());
        ps.setObject(12, p.getNgayCapCCCD());
        ps.setString(13, p.getNoiCapCCCD());
        ps.setString(14, p.getNoiLamViec());
        ps.setString(15, p.getNgheNghiep());
        ps.setString(16, p.getDanToc());
        ps.setString(17, p.getQuocTich());
        ps.setString(18, p.getMaTinh());
        ps.setString(19, p.getMaHuyen());
        ps.setString(20, p.getMaXa());
        ps.setString(21, p.getNguoiLienHeTen());
        ps.setString(22, p.getNguoiLienHeDienThoai());
        ps.setString(23, p.getUsername());
        ps.setString(24, p.getPasswordHash());
    }

    private static void bindPatientUpdate(PreparedStatement ps, BenhNhan p) throws SQLException {
        ps.setString(1, p.getHo()); ps.setString(2, p.getTen()); ps.setObject(3, p.getNgaySinh());
        ps.setString(4, p.getGioiTinh() == null ? null : p.getGioiTinh().name());
        ps.setString(5, blankToNull(p.getDienThoai())); ps.setString(6, p.getEmail()); ps.setString(7, blankToNull(p.getSoCCCD()));
        ps.setString(8, p.getDiaChi()); ps.setString(9, p.getSoNhaThonPho()); ps.setString(10, p.getNoiSinh());
        ps.setObject(11, p.getNgayCapCCCD()); ps.setString(12, p.getNoiCapCCCD()); ps.setString(13, p.getNoiLamViec());
        ps.setString(14, p.getNgheNghiep()); ps.setString(15, p.getDanToc()); ps.setString(16, p.getQuocTich());
        ps.setString(17, p.getMaTinh()); ps.setString(18, p.getMaHuyen()); ps.setString(19, p.getMaXa());
        ps.setString(20, p.getNguoiLienHeTen()); ps.setString(21, p.getNguoiLienHeDienThoai());
    }

    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date giaTri = rs.getDate(column); return giaTri == null ? null : giaTri.toLocalDate();
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp giaTri = rs.getTimestamp(column); return giaTri == null ? null : giaTri.toLocalDateTime();
    }

    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private static String escapeLike(String value) { return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_").replace("[", "\\["); }

    static RuntimeException persistenceFailure(SQLException ex) {
        if (isActiveCccdDuplicate(ex)) return new BenhNhanDinhDanhXungDotNgoaiLe();
        return new IllegalStateException("Lỗi truy cập dữ liệu bệnh nhân.", ex);
    }

    private static boolean isActiveCccdDuplicate(SQLException exception) {
        for (SQLException hienTai = exception; hienTai != null; hienTai = hienTai.getNextException()) {
            if (isActiveCccdUniqueViolation(hienTai)) return true;
            for (Throwable nguyenNhan = hienTai.getCause(); nguyenNhan != null; nguyenNhan = nguyenNhan.getCause()) {
                if (nguyenNhan instanceof SQLException sqlNguyenNhan && isActiveCccdUniqueViolation(sqlNguyenNhan)) return true;
            }
        }
        return false;
    }

    private static boolean isActiveCccdUniqueViolation(SQLException exception) {
        int maLoi = exception.getErrorCode();
        if (maLoi != 2601 && maLoi != 2627) return false;

        // SQL Server đưa tên chỉ mục/ràng buộc duy nhất vào lỗi khóa trùng.
        // Chỉ dùng thông báo để phân loại lỗi; không đưa nguyên văn vào ngoại lệ hiển thị cho ứng dụng,
        // vì thông báo có thể chứa CCCD bị trùng.
        String thongBao = exception.getMessage();
        return thongBao != null && HOAT_DONG_CCCD_CHI_SO_IN_LOI.matcher(thongBao).find();
    }

    @FunctionalInterface private interface SqlBinder { void bind(PreparedStatement statement) throws SQLException; }
    @FunctionalInterface private interface SqlWork<T> { T execute(Connection connection) throws SQLException; }
}
