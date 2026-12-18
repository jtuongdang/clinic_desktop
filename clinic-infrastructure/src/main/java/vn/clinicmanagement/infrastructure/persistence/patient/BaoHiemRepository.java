package vn.clinicmanagement.infrastructure.persistence.patient;

import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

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

/** Bộ ánh xạ JDBC cho toàn bộ mô hình thẻ bảo hiểm, gồm mười trường tiếp đón/BHYT. */
public final class BaoHiemRepository implements IBaoHiemRepository {
    private static final String CAC_COT_CHON = "SELECT id, maBenhNhan, loaiBaoHiem, soBaoHiem, ngayBatDau, ngayHetHan, "
            + "mucHuong, maNoiSong, maNoiDangKyKCB, noiDangKyKCB, diaChiThe, dungTuyen, coGiayKhaiSinh, khongGiuThe, "
            + "mienCungChiTra, ngayMienCungChiTra, ngayDu5NamLienTuc, version, createdAt, createdBy, updatedAt, updatedBy, "
            + "isDeleted, deletedAt, deletedBy FROM BaoHiem";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public BaoHiemRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    @Override
    public Optional<BaoHiem> getById(int id) {
        return queryOne(CAC_COT_CHON + " WHERE id=? AND isDeleted=0", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<BaoHiem> getLatestByPatientId(int patientId) {
        return queryOne(CAC_COT_CHON + " WHERE maBenhNhan=? AND isDeleted=0 ORDER BY ngayHetHan DESC, id DESC",
                ps -> ps.setInt(1, patientId));
    }

    @Override
    public List<BaoHiem> getByPatientId(int patientId) {
        return queryMany(CAC_COT_CHON + " WHERE maBenhNhan=? AND isDeleted=0 ORDER BY ngayHetHan DESC, id DESC",
                ps -> ps.setInt(1, patientId));
    }

    @Override
    public void add(BaoHiem card) {
        String sql = "INSERT INTO BaoHiem (maBenhNhan, loaiBaoHiem, soBaoHiem, ngayBatDau, ngayHetHan, mucHuong, "
                + "maNoiSong, maNoiDangKyKCB, noiDangKyKCB, diaChiThe, dungTuyen, coGiayKhaiSinh, khongGiuThe, "
                + "mienCungChiTra, ngayMienCungChiTra, ngayDu5NamLienTuc, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                bindCard(lenhTruyVan, card);
                lenhTruyVan.setObject(17, card.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Không nhận được ID thẻ BHYT sau khi lưu.");
                    card.setId(ketQuaTruyVan.getInt(1));
                }
            }
            return null;
        });
    }

    @Override
    public void update(BaoHiem card) {
        if (card.getId() == null) throw new IllegalArgumentException("Không thể cập nhật thẻ BHYT chưa có ID.");
        String sql = "UPDATE BaoHiem SET maBenhNhan=?, loaiBaoHiem=?, soBaoHiem=?, ngayBatDau=?, ngayHetHan=?, mucHuong=?, "
                + "maNoiSong=?, maNoiDangKyKCB=?, noiDangKyKCB=?, diaChiThe=?, dungTuyen=?, coGiayKhaiSinh=?, khongGiuThe=?, "
                + "mienCungChiTra=?, ngayMienCungChiTra=?, ngayDu5NamLienTuc=?, updatedAt=SYSDATETIME(), updatedBy=?, "
                + "version=version+1 WHERE id=? AND version=? AND isDeleted=0";
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                bindCard(lenhTruyVan, card);
                lenhTruyVan.setObject(17, card.getUpdatedBy(), Types.INTEGER);
                lenhTruyVan.setInt(18, card.getId());
                lenhTruyVan.setLong(19, card.getVersion() == null ? 0L : card.getVersion());
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Thẻ BHYT đã thay đổi hoặc không còn tồn tại.");
            }
            card.setVersion((card.getVersion() == null ? 0L : card.getVersion()) + 1);
            card.setUpdatedAt(LocalDateTime.now());
            return null;
        });
    }

    private Optional<BaoHiem> queryOne(String sql, SqlBinder binder) {
        return JdbcTemplateHoTro.queryOne(nguonKetNoiThanhVien, sql, binder::bind, BaoHiemRepository::mapCard, "Lỗi truy cập dữ liệu thẻ BHYT.");
    }

    private List<BaoHiem> queryMany(String sql, SqlBinder binder) {
        return JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, binder::bind, BaoHiemRepository::mapCard, "Lỗi truy cập dữ liệu thẻ BHYT.");
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcTemplateHoTro.withConnection(nguonKetNoiThanhVien, work::execute, "Lỗi truy cập dữ liệu thẻ BHYT.");
    }

    private static BaoHiem mapCard(ResultSet rs) throws SQLException {
        BaoHiem the = new BaoHiem();
        the.setId(rs.getInt("id"));
        the.setMaBenhNhan(rs.getInt("maBenhNhan"));
        String loai = rs.getString("loaiBaoHiem");
        if (loai != null) {
            try { the.setLoaiBaoHiem(LoaiBaoHiem.valueOf(loai.trim().toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) { the.setLoaiBaoHiem(LoaiBaoHiem.KHAC); }
        }
        the.setSoBaoHiem(rs.getString("soBaoHiem"));
        the.setNgayBatDau(localDate(rs, "ngayBatDau"));
        the.setNgayHetHan(localDate(rs, "ngayHetHan"));
        the.setMucHuong(rs.getInt("mucHuong"));
        the.setMaNoiSong(rs.getString("maNoiSong"));
        the.setMaNoiDangKyKCB(rs.getString("maNoiDangKyKCB"));
        the.setNoiDangKyKCB(rs.getString("noiDangKyKCB"));
        the.setDiaChiThe(rs.getString("diaChiThe"));
        the.setDungTuyen(rs.getBoolean("dungTuyen"));
        the.setCoGiayKhaiSinh(rs.getBoolean("coGiayKhaiSinh"));
        the.setKhongGiuThe(rs.getBoolean("khongGiuThe"));
        the.setMienCungChiTra(rs.getBoolean("mienCungChiTra"));
        the.setNgayMienCungChiTra(localDate(rs, "ngayMienCungChiTra"));
        the.setNgayDu5NamLienTuc(localDate(rs, "ngayDu5NamLienTuc"));
        the.setVersion(rs.getLong("version"));
        the.setCreatedAt(localDateTime(rs, "createdAt"));
        the.setCreatedBy((Integer) rs.getObject("createdBy"));
        the.setUpdatedAt(localDateTime(rs, "updatedAt"));
        the.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        the.setDeleted(rs.getBoolean("isDeleted"));
        the.setDeletedAt(localDateTime(rs, "deletedAt"));
        the.setDeletedBy((Integer) rs.getObject("deletedBy"));
        return the;
    }

    private static void bindCard(PreparedStatement ps, BaoHiem card) throws SQLException {
        ps.setInt(1, card.getMaBenhNhan());
        ps.setString(2, card.getLoaiBaoHiem() == null ? LoaiBaoHiem.BHYT.name() : card.getLoaiBaoHiem().name());
        ps.setString(3, card.getSoBaoHiem());
        ps.setObject(4, card.getNgayBatDau());
        ps.setObject(5, card.getNgayHetHan());
        ps.setInt(6, card.getMucHuong());
        ps.setString(7, card.getMaNoiSong());
        ps.setString(8, card.getMaNoiDangKyKCB());
        ps.setString(9, card.getNoiDangKyKCB());
        ps.setString(10, card.getDiaChiThe());
        ps.setBoolean(11, card.isDungTuyen());
        ps.setBoolean(12, card.isCoGiayKhaiSinh());
        ps.setBoolean(13, card.isKhongGiuThe());
        ps.setBoolean(14, card.isMienCungChiTra());
        ps.setObject(15, card.getNgayMienCungChiTra());
        ps.setObject(16, card.getNgayDu5NamLienTuc());
    }

    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date giaTri = rs.getDate(column); return giaTri == null ? null : giaTri.toLocalDate();
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp giaTri = rs.getTimestamp(column); return giaTri == null ? null : giaTri.toLocalDateTime();
    }

    @FunctionalInterface private interface SqlBinder { void bind(PreparedStatement statement) throws SQLException; }
    @FunctionalInterface private interface SqlWork<T> { T execute(Connection connection) throws SQLException; }
}
