package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** Lưu hóa đơn và các bản ghi viện phí trên SQL Server. */
public final class HoaDonRepository implements IHoaDonRepository {
    private static final String CAC_COT_HOA_DON = "SELECT id, soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, "
            + "tongTien, soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan, soTienTamUng, soTienGiamGia, "
            + "chietKhauPhanTram, lyDoGiamGia, soTienHoanTra, soHoaDonDienTu, maTraCuuHddt, trangThai, ghiChu, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM HoaDon";
    private static final String CAC_COT_DONG_CHI_TIET = "SELECT id, maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, "
            + "doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy "
            + "FROM ChiTietHoaDon";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final SoThuHoanCongNoJdbc soCaiThanhVien;

    public HoaDonRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
        this.soCaiThanhVien = new SoThuHoanCongNoJdbc(this.nguonKetNoiThanhVien);
    }

    @Override
    public Optional<HoaDon> getById(int id) {
        return queryOne(CAC_COT_HOA_DON + " WHERE id=? AND isDeleted=0", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<HoaDon> getBySoHoaDon(String soHoaDon) {
        if (soHoaDon == null || soHoaDon.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_HOA_DON + " WHERE soHoaDon=? AND isDeleted=0",
                ps -> ps.setString(1, soHoaDon.trim()));
    }

    @Override
    public Optional<HoaDon> getByLuotKham(int maLuotKham) {
        if (maLuotKham <= 0) return Optional.empty();
        return queryOne(CAC_COT_HOA_DON + " WHERE maLuotKham=? AND isDeleted=0 ORDER BY id DESC",
                ps -> ps.setInt(1, maLuotKham));
    }

    @Override
    public List<HoaDon> getByBenhNhan(int maBenhNhan) {
        if (maBenhNhan <= 0) return List.of();
        return queryMany(CAC_COT_HOA_DON + " WHERE maBenhNhan=? AND isDeleted=0 ORDER BY ngayLap DESC, id DESC",
                ps -> ps.setInt(1, maBenhNhan));
    }

    @Override
    public HoaDon save(HoaDon invoice) {
        Objects.requireNonNull(invoice, "invoice");
        if (invoice.getSoHoaDon() == null || invoice.getSoHoaDon().isBlank()
                || invoice.getMaLuotKham() <= 0 || invoice.getMaBenhNhan() <= 0 || invoice.getMaCoSo() <= 0
                || invoice.getNgayLap() == null || invoice.getTongTien() == null
                || invoice.getSoTienBaoHiemChiTra() == null || invoice.getSoTienBenhNhanChiTra() == null
                || invoice.getDaThanhToan() == null || invoice.getSoTienTamUng() == null
                || invoice.getSoTienGiamGia() == null || invoice.getChietKhauPhanTram() == null
                || invoice.getSoTienHoanTra() == null || invoice.getTrangThai() == null
                || invoice.getChiTietHoaDons() == null) {
            throw new IllegalArgumentException("Invoice number, visit, patient, and facility are required.");
        }
        for (ChiTietHoaDon dongChiTiet : invoice.getChiTietHoaDons()) {
            if (dongChiTiet == null || dongChiTiet.getLoaiDoiTuong() == null || dongChiTiet.getMoTa() == null
                    || dongChiTiet.getSoLuong() == null || dongChiTiet.getDonGia() == null) {
                throw new IllegalArgumentException("Invoice lines require type, description, quantity, and price.");
            }
        }
        withConnection(connection -> {
            if (invoice.getId() == null) insertInvoice(connection, invoice);
            else updateInvoice(connection, invoice);
            saveLines(connection, invoice);
            return null;
        });
        return invoice;
    }

    @Override public void savePhieuThu(PhieuThu receipt) { soCaiThanhVien.savePhieuThu(receipt); }
    @Override public List<PhieuThu> getPhieuThuByHoaDon(int maHoaDon) { return soCaiThanhVien.getPhieuThuByHoaDon(maHoaDon); }
    @Override public void savePhieuHoanTra(PhieuHoanTra refund) { soCaiThanhVien.savePhieuHoanTra(refund); }
    @Override public List<PhieuHoanTra> getPhieuHoanTraByHoaDon(int maHoaDon) { return soCaiThanhVien.getPhieuHoanTraByHoaDon(maHoaDon); }
    @Override public void saveCongNo(CongNoBenhNhan debt) { soCaiThanhVien.saveCongNo(debt); }
    @Override public Optional<CongNoBenhNhan> getCongNoByHoaDon(int maHoaDon) { return soCaiThanhVien.getCongNoByHoaDon(maHoaDon); }
    @Override public List<CongNoBenhNhan> getCongNoByBenhNhan(int maBenhNhan) { return soCaiThanhVien.getCongNoByBenhNhan(maBenhNhan); }

    @Override
    public List<HoaDon> getAll() {
        return queryMany(CAC_COT_HOA_DON + " WHERE isDeleted=0 ORDER BY id DESC", ps -> {});
    }

    @Override
    public PhanTrangKetQua<HoaDon> getPaged(int pageIndex, int pageSize, ITieuChuan<HoaDon> specification) {
        int tuoiBenhNhan = Math.max(1, pageIndex);
        int kichThuoc = Math.max(1, Math.min(500, pageSize));
        List<HoaDon> cacHoaDon = find(specification);
        int tu = (int) Math.min((long) (tuoiBenhNhan - 1) * kichThuoc, cacHoaDon.size());
        int to = Math.min(tu + kichThuoc, cacHoaDon.size());
        return new PhanTrangKetQua<>(cacHoaDon.subList(tu, to), cacHoaDon.size(), tuoiBenhNhan, kichThuoc);
    }

    @Override
    public List<HoaDon> find(ITieuChuan<HoaDon> specification) {
        List<HoaDon> cacHoaDon = getAll();
        return specification == null ? cacHoaDon : cacHoaDon.stream().filter(specification.toPredicate()).toList();
    }

    @Override
    public boolean exists(ITieuChuan<HoaDon> specification) {
        return !find(specification).isEmpty();
    }

    @Override
    public int count(ITieuChuan<HoaDon> specification) {
        return find(specification).size();
    }

    @Override
    public void add(HoaDon invoice) {
        if (invoice.getId() != null) throw new IllegalArgumentException("Cannot add an invoice that already has an ID.");
        save(invoice);
    }

    @Override
    public void update(HoaDon invoice) {
        if (invoice.getId() == null) throw new IllegalArgumentException("Cannot update an invoice without an ID.");
        save(invoice);
    }

    @Override
    public void delete(HoaDon invoice) {
        if (invoice == null || invoice.getId() == null) return;
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(
                    "UPDATE HoaDon SET isDeleted=1, deletedAt=SYSUTCDATETIME(), deletedBy=?, version=version+1 "
                            + "WHERE id=? AND version=? AND isDeleted=0")) {
                lenhTruyVan.setObject(1, invoice.getDeletedBy(), Types.INTEGER);
                lenhTruyVan.setInt(2, invoice.getId());
                lenhTruyVan.setLong(3, version(invoice));
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Invoice changed or no longer exists.");
            }
            invoice.setDeleted(true);
            invoice.setDeletedAt(LocalDateTime.now());
            invoice.setVersion(version(invoice) + 1);
            return null;
        });
    }

    private Optional<HoaDon> queryOne(String sql, SqlBinder binder) {
        return queryMany(sql, binder).stream().findFirst();
    }

    private List<HoaDon> queryMany(String sql, SqlBinder binder) {
        List<HoaDon> cacHoaDon = query(sql, binder, HoaDonRepository::mapInvoice);
        for (HoaDon hoaDon : cacHoaDon) {
            List<ChiTietHoaDon> cacDongChiTiet = queryLines(CAC_COT_DONG_CHI_TIET + " WHERE maHoaDon=? AND isDeleted=0 ORDER BY id",
                    ps -> ps.setInt(1, hoaDon.getId()));
            hoaDon.setChiTietHoaDons(cacDongChiTiet);
            cacDongChiTiet.forEach(line -> line.setHoaDon(hoaDon));
        }
        return cacHoaDon;
    }

    private List<ChiTietHoaDon> queryLines(String sql, SqlBinder binder) {
        return query(sql, binder, HoaDonRepository::mapLine);
    }

    private <T> List<T> query(String sql, SqlBinder binder, RowMapper<T> mapper) {
        return JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, binder::bind, mapper::map,
                "Không thể lưu hoặc truy vấn dữ liệu hóa đơn.");
    }

    private void insertInvoice(Connection connection, HoaDon invoice) throws SQLException {
        String sql = "INSERT INTO HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, tongTien, "
                + "soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan, soTienTamUng, soTienGiamGia, "
                + "chietKhauPhanTram, lyDoGiamGia, soTienHoanTra, soHoaDonDienTu, maTraCuuHddt, trangThai, ghiChu, "
                + "createdBy) OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            bindInvoice(lenhTruyVan, invoice);
            lenhTruyVan.setObject(19, invoice.getCreatedBy(), Types.INTEGER);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Invoice insert returned no identity.");
                invoice.setId(ketQuaTruyVan.getInt(1));
                invoice.setVersion(0L);
            }
        }
    }

    private void updateInvoice(Connection connection, HoaDon invoice) throws SQLException {
        String sql = "UPDATE HoaDon SET soHoaDon=?, maLuotKham=?, maBenhNhan=?, maCoSo=?, ngayLap=?, tongTien=?, "
                + "soTienBaoHiemChiTra=?, soTienBenhNhanChiTra=?, daThanhToan=?, soTienTamUng=?, soTienGiamGia=?, "
                + "chietKhauPhanTram=?, lyDoGiamGia=?, soTienHoanTra=?, soHoaDonDienTu=?, maTraCuuHddt=?, "
                + "trangThai=?, ghiChu=?, updatedBy=?, updatedAt=SYSUTCDATETIME(), version=version+1 "
                + "WHERE id=? AND version=? AND isDeleted=0";
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            bindInvoice(lenhTruyVan, invoice);
            lenhTruyVan.setObject(19, invoice.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(20, invoice.getId());
            lenhTruyVan.setLong(21, version(invoice));
            if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Invoice changed or no longer exists.");
            invoice.setVersion(version(invoice) + 1);
            invoice.setUpdatedAt(LocalDateTime.now());
        }
    }

    private static void bindInvoice(PreparedStatement ps, HoaDon invoice) throws SQLException {
        ps.setString(1, invoice.getSoHoaDon().trim());
        ps.setInt(2, invoice.getMaLuotKham());
        ps.setInt(3, invoice.getMaBenhNhan());
        ps.setInt(4, invoice.getMaCoSo());
        ps.setTimestamp(5, timestamp(invoice.getNgayLap()));
        ps.setBigDecimal(6, invoice.getTongTien());
        ps.setBigDecimal(7, invoice.getSoTienBaoHiemChiTra());
        ps.setBigDecimal(8, invoice.getSoTienBenhNhanChiTra());
        ps.setBigDecimal(9, invoice.getDaThanhToan());
        ps.setBigDecimal(10, invoice.getSoTienTamUng());
        ps.setBigDecimal(11, invoice.getSoTienGiamGia());
        ps.setBigDecimal(12, invoice.getChietKhauPhanTram());
        ps.setString(13, invoice.getLyDoGiamGia());
        ps.setBigDecimal(14, invoice.getSoTienHoanTra());
        ps.setString(15, invoice.getSoHoaDonDienTu());
        ps.setString(16, invoice.getMaTraCuuHddt());
        ps.setString(17, invoice.getTrangThai().name());
        ps.setString(18, invoice.getGhiChu());
    }

    private void saveLines(Connection connection, HoaDon invoice) throws SQLException {
        if (invoice.getId() == null) throw new IllegalStateException("Invoice identity was not assigned.");
        if (invoice.getChiTietHoaDons() == null) throw new IllegalArgumentException("Invoice lines must not be null.");
        String sql = "INSERT INTO ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, "
                + "doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        for (ChiTietHoaDon dongChiTiet : invoice.getChiTietHoaDons()) {
            Objects.requireNonNull(dongChiTiet, "invoice line");
            if (dongChiTiet.getId() != null) {
                updateLine(connection, invoice, dongChiTiet);
                continue;
            }
            if (dongChiTiet.isDeleted()) continue;
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                lenhTruyVan.setInt(1, invoice.getId());
                lenhTruyVan.setString(2, dongChiTiet.getLoaiDoiTuong());
                lenhTruyVan.setInt(3, dongChiTiet.getMaDoiTuong());
                lenhTruyVan.setString(4, dongChiTiet.getMoTa());
                lenhTruyVan.setBigDecimal(5, dongChiTiet.getSoLuong());
                lenhTruyVan.setBigDecimal(6, dongChiTiet.getDonGia());
                lenhTruyVan.setString(7, dongChiTiet.getDoiTuongThanhToan());
                lenhTruyVan.setBigDecimal(8, dongChiTiet.getGiaBHYT());
                lenhTruyVan.setInt(9, dongChiTiet.getTyLeHuong());
                lenhTruyVan.setBigDecimal(10, dongChiTiet.getSoTienBHYT());
                lenhTruyVan.setBigDecimal(11, dongChiTiet.getSoTienMienGiam());
                lenhTruyVan.setBigDecimal(12, dongChiTiet.getSoTienBenhNhan());
                lenhTruyVan.setObject(13, dongChiTiet.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Invoice line insert returned no identity.");
                    dongChiTiet.setId(ketQuaTruyVan.getInt(1));
                    dongChiTiet.setMaHoaDon(invoice.getId());
                    dongChiTiet.setHoaDon(invoice);
                }
            }
        }
    }

    private static void updateLine(Connection connection, HoaDon invoice, ChiTietHoaDon line) throws SQLException {
        String sql = "UPDATE ChiTietHoaDon SET loaiDoiTuong=?, maDoiTuong=?, moTa=?, soLuong=?, donGia=?, "
                + "doiTuongThanhToan=?, giaBHYT=?, tyLeHuong=?, soTienBHYT=?, soTienMienGiam=?, soTienBenhNhan=?, "
                + "isDeleted=?, deletedAt=?, deletedBy=?, updatedBy=?, updatedAt=SYSUTCDATETIME(), version=version+1 "
                + "WHERE id=? AND maHoaDon=? AND version=? AND isDeleted=0";
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            lenhTruyVan.setString(1, line.getLoaiDoiTuong());
            lenhTruyVan.setInt(2, line.getMaDoiTuong());
            lenhTruyVan.setString(3, line.getMoTa());
            lenhTruyVan.setBigDecimal(4, line.getSoLuong());
            lenhTruyVan.setBigDecimal(5, line.getDonGia());
            lenhTruyVan.setString(6, line.getDoiTuongThanhToan());
            lenhTruyVan.setBigDecimal(7, line.getGiaBHYT());
            lenhTruyVan.setInt(8, line.getTyLeHuong());
            lenhTruyVan.setBigDecimal(9, line.getSoTienBHYT());
            lenhTruyVan.setBigDecimal(10, line.getSoTienMienGiam());
            lenhTruyVan.setBigDecimal(11, line.getSoTienBenhNhan());
            lenhTruyVan.setBoolean(12, line.isDeleted());
            lenhTruyVan.setTimestamp(13, timestamp(line.getDeletedAt()));
            lenhTruyVan.setObject(14, line.getDeletedBy(), Types.INTEGER);
            lenhTruyVan.setObject(15, invoice.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(16, line.getId());
            lenhTruyVan.setInt(17, invoice.getId());
            lenhTruyVan.setLong(18, version(line));
            if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Invoice line changed or belongs to another invoice.");
            line.setVersion(version(line) + 1);
        }
    }

    private static void setGeneratedId(PreparedStatement ps, IdSetter setter, String recordName) throws SQLException {
        try (ResultSet ketQuaTruyVan = ps.executeQuery()) {
            if (!ketQuaTruyVan.next()) throw new SQLException(recordName + " insert returned no identity.");
            setter.set(ketQuaTruyVan.getInt(1));
        }
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcTemplateHoTro.withConnection(nguonKetNoiThanhVien, work::execute, "Không thể lưu hoặc truy vấn dữ liệu hóa đơn.");
    }

    private static HoaDon mapInvoice(ResultSet rs) throws SQLException {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(rs.getInt("id"));
        hoaDon.setSoHoaDon(rs.getString("soHoaDon"));
        hoaDon.setMaLuotKham(rs.getInt("maLuotKham"));
        hoaDon.setMaBenhNhan(rs.getInt("maBenhNhan"));
        hoaDon.setMaCoSo(rs.getInt("maCoSo"));
        hoaDon.setNgayLap(ResultSetDocHoTro.localDateTime(rs, "ngayLap"));
        hoaDon.setTongTien(rs.getBigDecimal("tongTien"));
        hoaDon.setSoTienBaoHiemChiTra(rs.getBigDecimal("soTienBaoHiemChiTra"));
        hoaDon.setSoTienBenhNhanChiTra(rs.getBigDecimal("soTienBenhNhanChiTra"));
        hoaDon.setDaThanhToan(rs.getBigDecimal("daThanhToan"));
        hoaDon.setSoTienTamUng(rs.getBigDecimal("soTienTamUng"));
        hoaDon.setSoTienGiamGia(rs.getBigDecimal("soTienGiamGia"));
        hoaDon.setChietKhauPhanTram(rs.getBigDecimal("chietKhauPhanTram"));
        hoaDon.setLyDoGiamGia(rs.getString("lyDoGiamGia"));
        hoaDon.setSoTienHoanTra(rs.getBigDecimal("soTienHoanTra"));
        hoaDon.setSoHoaDonDienTu(rs.getString("soHoaDonDienTu"));
        hoaDon.setMaTraCuuHddt(rs.getString("maTraCuuHddt"));
        hoaDon.setTrangThai(ResultSetDocHoTro.enumValue(rs, "trangThai", TrangThaiHoaDon.class, null));
        hoaDon.setGhiChu(rs.getString("ghiChu"));
        ResultSetDocHoTro.mapBaseAudit(rs, hoaDon);
        return hoaDon;
    }

    private static ChiTietHoaDon mapLine(ResultSet rs) throws SQLException {
        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setId(rs.getInt("id"));
        dongChiTiet.setMaHoaDon(rs.getInt("maHoaDon"));
        dongChiTiet.setLoaiDoiTuong(rs.getString("loaiDoiTuong"));
        dongChiTiet.setMaDoiTuong(rs.getInt("maDoiTuong"));
        dongChiTiet.setMoTa(rs.getString("moTa"));
        dongChiTiet.setSoLuong(rs.getBigDecimal("soLuong"));
        dongChiTiet.setDonGia(rs.getBigDecimal("donGia"));
        dongChiTiet.setDoiTuongThanhToan(rs.getString("doiTuongThanhToan"));
        dongChiTiet.setGiaBHYT(rs.getBigDecimal("giaBHYT"));
        dongChiTiet.setTyLeHuong(rs.getInt("tyLeHuong"));
        dongChiTiet.setSoTienBHYT(rs.getBigDecimal("soTienBHYT"));
        dongChiTiet.setSoTienMienGiam(rs.getBigDecimal("soTienMienGiam"));
        dongChiTiet.setSoTienBenhNhan(rs.getBigDecimal("soTienBenhNhan"));
        ResultSetDocHoTro.mapBaseAudit(rs, dongChiTiet);
        return dongChiTiet;
    }

    private static Timestamp timestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private static long version(vn.clinicmanagement.domain.common.BaseEntity<Integer> entity) {
        return entity.getVersion() == null ? 0L : entity.getVersion();
    }

    @FunctionalInterface private interface SqlBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
    @FunctionalInterface private interface RowMapper<T> {
        T map(ResultSet resultSet) throws SQLException;
    }
    @FunctionalInterface private interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }
    @FunctionalInterface private interface IdSetter {
        void set(Integer id);
    }
}
