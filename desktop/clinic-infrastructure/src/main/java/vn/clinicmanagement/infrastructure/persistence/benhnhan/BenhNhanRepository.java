package vn.clinicmanagement.infrastructure.persistence.benhnhan;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.map.BenhNhanMap;

import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;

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
    public Optional<BenhNhan> findTheoId(int id) {
        return queryOne(CAC_COT_CHON + " WHERE id=? AND isDeleted=0", ps -> ps.setInt(1, id));
    }

    @Override
    public List<String> getDiUngDaBiet(int patientId) {
        String sql = "SELECT moTa, 1 AS daPhanLoai FROM dbo.TienSuBenh WHERE maBenhNhan=? AND loaiTienSu='DI_UNG' AND isDeleted=0 "
                + "UNION ALL SELECT tienSuBanThan, 0 FROM dbo.LuotKham WHERE maBenhNhan=? AND isDeleted=0 AND tienSuBanThan LIKE N'%ứng%'";
        try (var lease = nguonKetNoiThanhVien.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, patientId);
            var ketQua = new java.util.LinkedHashSet<String>();
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    String moTa = rs.getString(1);
                    if (rs.getInt(2) == 0) ketQua.addAll(vn.clinicmanagement.domain.patient.GhiChuDiUng.tach(moTa));
                    else if (!vn.clinicmanagement.domain.patient.GhiChuDiUng.laKhongDiUng(moTa)) ketQua.add(moTa.trim());
                }
            }
            return List.copyOf(ketQua);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không đọc được tiền sử dị ứng.", ex);
        }
    }

    @Override
    public Optional<BenhNhan> findTheoCCCD(String cccd) {
        if (cccd == null || cccd.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_CHON + " WHERE soCCCD=? AND isDeleted=0", ps -> ps.setString(1, cccd.trim()));
    }

    @Override
    public Optional<BenhNhan> findTheoCCCDTrongPhamVi(String cccd, int facilityId, int departmentId) {
        if (cccd == null || cccd.isBlank() || facilityId <= 0 || departmentId <= 0) return Optional.empty();
        return queryOne(scopedCccdSql(), ps -> {
            ps.setString(1, cccd.trim());
            ps.setInt(2, facilityId);
            ps.setInt(3, departmentId);
        });
    }

    @Override
    public Optional<BenhNhan> findTheoIdTrongPhamVi(int patientId, int facilityId, int departmentId) {
        if (patientId <= 0 || facilityId <= 0 || departmentId <= 0) return Optional.empty();
        return queryOne(scopedIdSql(), ps -> {
            ps.setInt(1, patientId);
            ps.setInt(2, facilityId);
            ps.setInt(3, departmentId);
        });
    }

    @Override
    public Optional<BenhNhan> findTheoIdTrongCoSo(int patientId, int facilityId) {
        if (patientId <= 0 || facilityId <= 0) return Optional.empty();
        return queryOne(CAC_COT_CHON + " WHERE id=? AND isDeleted=0 AND EXISTS "
                + "(SELECT 1 FROM dbo.BenhNhanCoSo b WHERE b.maBenhNhan=BenhNhan.id AND b.maCoSo=? AND b.isDeleted=0)",
                ps -> { ps.setInt(1, patientId); ps.setInt(2, facilityId); });
    }
    @Override
    public boolean isBenhNhanCuaBacSi(int patientId, int facilityId, int doctorId) {
        if (patientId <= 0 || facilityId <= 0 || doctorId <= 0) return false;
        return queryOne(CAC_COT_CHON + " WHERE id=? AND isDeleted=0 AND EXISTS "
                + "(SELECT 1 FROM dbo.LuotKham l WHERE l.maBenhNhan=BenhNhan.id AND l.maCoSo=? AND l.maBacSi=? AND l.isDeleted=0)",
                ps -> { ps.setInt(1, patientId); ps.setInt(2, facilityId); ps.setInt(3, doctorId); }).isPresent();
    }
    @Override
    public List<BenhNhan> findBenhNhanTrongCoSo(String keyword, int facilityId, int limit) {
        return searchTheoPhanCong(keyword, facilityId, 0, 0, "CO_SO", limit);
    }
    @Override
    public List<BenhNhan> findBenhNhanTheoPhanCong(String keyword, int facilityId, int departmentId,
            int employeeId, String role, int limit) {
        if (departmentId <= 0 || employeeId <= 0) return List.of();
        return searchTheoPhanCong(keyword, facilityId, departmentId, employeeId, role, limit);
    }
    private List<BenhNhan> searchTheoPhanCong(String keyword, int facilityId, int departmentId,
            int employeeId, String role, int limit) {
        if (facilityId <= 0 || limit <= 0 || keyword == null || keyword.isBlank()) return List.of();
        String scope = switch (role) {
            case "CO_SO" -> "EXISTS (SELECT 1 FROM dbo.BenhNhanCoSo b WHERE b.maBenhNhan=BenhNhan.id AND b.maCoSo=? AND b.isDeleted=0)";
            case "DOCTOR" -> "EXISTS (SELECT 1 FROM dbo.LuotKham l WHERE l.maBenhNhan=BenhNhan.id AND l.maCoSo=? AND l.maBacSi=? AND l.isDeleted=0)";
            case "LAB_TECH" -> """
                    EXISTS (SELECT 1 FROM dbo.LuotKham l JOIN dbo.ChiDinhDichVu o ON o.maLuotKham=l.id
                    JOIN dbo.PhongKham p ON p.id=o.maPhongThucHien JOIN dbo.Khoa k ON k.id=p.maKhoa
                    WHERE l.maBenhNhan=BenhNhan.id AND l.maCoSo=? AND p.maKhoa=? AND k.maCoSo=l.maCoSo
                      AND l.isDeleted=0 AND o.isDeleted=0 AND p.isDeleted=0 AND k.isDeleted=0)
                    """;
            case "PHARMACIST" -> """
                    EXISTS (SELECT 1 FROM dbo.LuotKham l JOIN dbo.DonThuoc d ON d.maLuotKham=l.id
                    JOIN dbo.Kho k ON k.id=d.maKhoXuat AND k.maCoSo=l.maCoSo
                    WHERE l.maBenhNhan=BenhNhan.id AND l.maCoSo=? AND l.isDeleted=0 AND d.isDeleted=0
                      AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND (k.maNguoiPhuTrach=? OR EXISTS
                       (SELECT 1 FROM dbo.TuTrucKhoKhoa a WHERE a.maKho=k.id AND a.maCoSo=k.maCoSo AND a.maKhoa=?)))
                    """;
            default -> null;
        };
        if (scope == null) return List.of();
        String like = "%" + escapeLike(keyword.trim()) + "%";
        String sql = CAC_COT_CHON.replace("SELECT ", "SELECT TOP (" + Math.min(50, limit) + ") ")
                + " WHERE isDeleted=0 AND (maBenhNhanFormat LIKE ? ESCAPE '\\' OR CONCAT(ho,N' ',ten) LIKE ? ESCAPE '\\' "
                + "OR soCCCD LIKE ? ESCAPE '\\' OR dienThoai LIKE ? ESCAPE '\\') AND " + scope + " ORDER BY ho,ten";
        return queryMany(sql, ps -> {
            for (int i=1;i<=4;i++) ps.setString(i, like);
            ps.setInt(5, facilityId);
            if (!"CO_SO".equals(role)) ps.setInt(6, "LAB_TECH".equals(role) ? departmentId : employeeId);
            if ("PHARMACIST".equals(role)) ps.setInt(7, departmentId);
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
    public Optional<BenhNhan> findTheoSoDienThoai(String phone) {
        if (phone == null || phone.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_CHON + " WHERE dienThoai=? AND isDeleted=0 ORDER BY id DESC", ps -> ps.setString(1, phone.trim()));
    }

    @Override
    public List<BenhNhan> findKiem(String keyword) {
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
    public List<BenhNhan> findBenhNhanTrongPhamVi(String keyword, int facilityId, int departmentId, int limit) {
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
    public List<BenhNhan> getTatCa() {
        return queryMany(CAC_COT_CHON + " WHERE isDeleted=0 ORDER BY id DESC", ps -> {});
    }

    @Override
    public PhanTrangKetQua<BenhNhan> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<BenhNhan> specification) {
        int trang = Math.max(1, pageIndex);
        int kichThuoc = Math.max(1, Math.min(500, pageSize));
        if (specification == null) {
            int tong = countActive();
            int offset = (trang - 1) * kichThuoc;
            List<BenhNhan> rows = queryMany(
                    CAC_COT_CHON + " WHERE isDeleted=0 ORDER BY id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
                    ps -> {
                        ps.setInt(1, offset);
                        ps.setInt(2, kichThuoc);
                    });
            return new PhanTrangKetQua<>(rows, tong, trang, kichThuoc);
        }
        List<BenhNhan> cacDong = findTheoTieuChi(specification);
        int tu = (int) Math.min((long) (trang - 1) * kichThuoc, cacDong.size());
        int to = Math.min(tu + kichThuoc, cacDong.size());
        return new PhanTrangKetQua<>(cacDong.subList(tu, to), cacDong.size(), trang, kichThuoc);
    }

    private int countActive() {
        try (var phien = nguonKetNoiThanhVien.acquire();
             PreparedStatement ps = phien.connection().prepareStatement("SELECT COUNT(*) FROM BenhNhan WHERE isDeleted=0");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đếm danh sách bệnh nhân.", ex);
        }
    }

    @Override
    public List<BenhNhan> findTheoTieuChi(ITieuChiLoc<BenhNhan> specification) {
        List<BenhNhan> cacDong = getTatCa();
        return specification == null ? cacDong : cacDong.stream().filter(specification.toPredicate()).toList();
    }

    @Override
    public boolean tonTaiTheoTieuChi(ITieuChiLoc<BenhNhan> specification) { return !findTheoTieuChi(specification).isEmpty(); }

    @Override
    public int demTheoTieuChi(ITieuChiLoc<BenhNhan> specification) { return findTheoTieuChi(specification).size(); }

    @Override
    public void them(BenhNhan patient) {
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
    public void capNhat(BenhNhan patient) {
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
    public void xoa(BenhNhan patient) {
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
        return JdbcExecutor.queryOne(nguonKetNoiThanhVien, sql, binder::bind, BenhNhanMap::readDongBenhNhan, "Lỗi truy cập dữ liệu bệnh nhân.");
    }

    private List<BenhNhan> queryMany(String sql, SqlBinder binder) {
        return JdbcExecutor.queryList(nguonKetNoiThanhVien, sql, binder::bind, BenhNhanMap::readDongBenhNhan, "Lỗi truy cập dữ liệu bệnh nhân.");
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcExecutor.withConnection(nguonKetNoiThanhVien, work::execute, "Lỗi truy cập dữ liệu bệnh nhân.");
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
        if (hasTrungSoCanCuocDangHoatDong(ex)) return new BenhNhanDinhDanhXungDotNgoaiLe();
        return new IllegalStateException("Lỗi truy cập dữ liệu bệnh nhân.", ex);
    }

    private static boolean hasTrungSoCanCuocDangHoatDong(SQLException exception) {
        for (SQLException hienTai = exception; hienTai != null; hienTai = hienTai.getNextException()) {
            if (viPhamRangBuocSoCanCuocDangHoatDong(hienTai)) return true;
            for (Throwable nguyenNhan = hienTai.getCause(); nguyenNhan != null; nguyenNhan = nguyenNhan.getCause()) {
                if (nguyenNhan instanceof SQLException sqlNguyenNhan && viPhamRangBuocSoCanCuocDangHoatDong(sqlNguyenNhan)) return true;
            }
        }
        return false;
    }

    private static boolean viPhamRangBuocSoCanCuocDangHoatDong(SQLException exception) {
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
