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
    private static final String INVOICE_COLUMNS = "SELECT id, soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, "
            + "tongTien, soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan, soTienTamUng, soTienGiamGia, "
            + "chietKhauPhanTram, lyDoGiamGia, soTienHoanTra, soHoaDonDienTu, maTraCuuHddt, trangThai, ghiChu, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM HoaDon";
    private static final String LINE_COLUMNS = "SELECT id, maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, "
            + "doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy "
            + "FROM ChiTietHoaDon";

    private final JdbcConnectionProvider connections;
    private final SoThuHoanCongNoJdbc ledger;

    public HoaDonRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
        this.ledger = new SoThuHoanCongNoJdbc(this.connections);
    }

    @Override
    public Optional<HoaDon> getById(int id) {
        return queryOne(INVOICE_COLUMNS + " WHERE id=? AND isDeleted=0", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<HoaDon> getBySoHoaDon(String soHoaDon) {
        if (soHoaDon == null || soHoaDon.isBlank()) return Optional.empty();
        return queryOne(INVOICE_COLUMNS + " WHERE soHoaDon=? AND isDeleted=0",
                ps -> ps.setString(1, soHoaDon.trim()));
    }

    @Override
    public Optional<HoaDon> getByLuotKham(int maLuotKham) {
        if (maLuotKham <= 0) return Optional.empty();
        return queryOne(INVOICE_COLUMNS + " WHERE maLuotKham=? AND isDeleted=0 ORDER BY id DESC",
                ps -> ps.setInt(1, maLuotKham));
    }

    @Override
    public List<HoaDon> getByBenhNhan(int maBenhNhan) {
        if (maBenhNhan <= 0) return List.of();
        return queryMany(INVOICE_COLUMNS + " WHERE maBenhNhan=? AND isDeleted=0 ORDER BY ngayLap DESC, id DESC",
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
        for (ChiTietHoaDon line : invoice.getChiTietHoaDons()) {
            if (line == null || line.getLoaiDoiTuong() == null || line.getMoTa() == null
                    || line.getSoLuong() == null || line.getDonGia() == null) {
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

    @Override public void savePhieuThu(PhieuThu receipt) { ledger.savePhieuThu(receipt); }
    @Override public List<PhieuThu> getPhieuThuByHoaDon(int maHoaDon) { return ledger.getPhieuThuByHoaDon(maHoaDon); }
    @Override public void savePhieuHoanTra(PhieuHoanTra refund) { ledger.savePhieuHoanTra(refund); }
    @Override public List<PhieuHoanTra> getPhieuHoanTraByHoaDon(int maHoaDon) { return ledger.getPhieuHoanTraByHoaDon(maHoaDon); }
    @Override public void saveCongNo(CongNoBenhNhan debt) { ledger.saveCongNo(debt); }
    @Override public Optional<CongNoBenhNhan> getCongNoByHoaDon(int maHoaDon) { return ledger.getCongNoByHoaDon(maHoaDon); }
    @Override public List<CongNoBenhNhan> getCongNoByBenhNhan(int maBenhNhan) { return ledger.getCongNoByBenhNhan(maBenhNhan); }

    @Override
    public List<HoaDon> getAll() {
        return queryMany(INVOICE_COLUMNS + " WHERE isDeleted=0 ORDER BY id DESC", ps -> {});
    }

    @Override
    public PhanTrangKetQua<HoaDon> getPaged(int pageIndex, int pageSize, ITieuChuan<HoaDon> specification) {
        int page = Math.max(1, pageIndex);
        int size = Math.max(1, Math.min(500, pageSize));
        List<HoaDon> invoices = find(specification);
        int from = (int) Math.min((long) (page - 1) * size, invoices.size());
        int to = Math.min(from + size, invoices.size());
        return new PhanTrangKetQua<>(invoices.subList(from, to), invoices.size(), page, size);
    }

    @Override
    public List<HoaDon> find(ITieuChuan<HoaDon> specification) {
        List<HoaDon> invoices = getAll();
        return specification == null ? invoices : invoices.stream().filter(specification.toPredicate()).toList();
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
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE HoaDon SET isDeleted=1, deletedAt=SYSUTCDATETIME(), deletedBy=?, version=version+1 "
                            + "WHERE id=? AND version=? AND isDeleted=0")) {
                ps.setObject(1, invoice.getDeletedBy(), Types.INTEGER);
                ps.setInt(2, invoice.getId());
                ps.setLong(3, version(invoice));
                if (ps.executeUpdate() != 1) throw new IllegalStateException("Invoice changed or no longer exists.");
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
        List<HoaDon> invoices = query(sql, binder, HoaDonRepository::mapInvoice);
        for (HoaDon invoice : invoices) {
            List<ChiTietHoaDon> lines = queryLines(LINE_COLUMNS + " WHERE maHoaDon=? AND isDeleted=0 ORDER BY id",
                    ps -> ps.setInt(1, invoice.getId()));
            invoice.setChiTietHoaDons(lines);
            lines.forEach(line -> line.setHoaDon(invoice));
        }
        return invoices;
    }

    private List<ChiTietHoaDon> queryLines(String sql, SqlBinder binder) {
        return query(sql, binder, HoaDonRepository::mapLine);
    }

    private <T> List<T> query(String sql, SqlBinder binder, RowMapper<T> mapper) {
        return JdbcTemplateHoTro.queryList(connections, sql, binder::bind, mapper::map,
                "Không thể lưu hoặc truy vấn dữ liệu hóa đơn.");
    }

    private void insertInvoice(Connection connection, HoaDon invoice) throws SQLException {
        String sql = "INSERT INTO HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, tongTien, "
                + "soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan, soTienTamUng, soTienGiamGia, "
                + "chietKhauPhanTram, lyDoGiamGia, soTienHoanTra, soHoaDonDienTu, maTraCuuHddt, trangThai, ghiChu, "
                + "createdBy) OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindInvoice(ps, invoice);
            ps.setObject(19, invoice.getCreatedBy(), Types.INTEGER);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Invoice insert returned no identity.");
                invoice.setId(rs.getInt(1));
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
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindInvoice(ps, invoice);
            ps.setObject(19, invoice.getUpdatedBy(), Types.INTEGER);
            ps.setInt(20, invoice.getId());
            ps.setLong(21, version(invoice));
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Invoice changed or no longer exists.");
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
        for (ChiTietHoaDon line : invoice.getChiTietHoaDons()) {
            Objects.requireNonNull(line, "invoice line");
            if (line.getId() != null) {
                updateLine(connection, invoice, line);
                continue;
            }
            if (line.isDeleted()) continue;
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, invoice.getId());
                ps.setString(2, line.getLoaiDoiTuong());
                ps.setInt(3, line.getMaDoiTuong());
                ps.setString(4, line.getMoTa());
                ps.setBigDecimal(5, line.getSoLuong());
                ps.setBigDecimal(6, line.getDonGia());
                ps.setString(7, line.getDoiTuongThanhToan());
                ps.setBigDecimal(8, line.getGiaBHYT());
                ps.setInt(9, line.getTyLeHuong());
                ps.setBigDecimal(10, line.getSoTienBHYT());
                ps.setBigDecimal(11, line.getSoTienMienGiam());
                ps.setBigDecimal(12, line.getSoTienBenhNhan());
                ps.setObject(13, line.getCreatedBy(), Types.INTEGER);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Invoice line insert returned no identity.");
                    line.setId(rs.getInt(1));
                    line.setMaHoaDon(invoice.getId());
                    line.setHoaDon(invoice);
                }
            }
        }
    }

    private static void updateLine(Connection connection, HoaDon invoice, ChiTietHoaDon line) throws SQLException {
        String sql = "UPDATE ChiTietHoaDon SET loaiDoiTuong=?, maDoiTuong=?, moTa=?, soLuong=?, donGia=?, "
                + "doiTuongThanhToan=?, giaBHYT=?, tyLeHuong=?, soTienBHYT=?, soTienMienGiam=?, soTienBenhNhan=?, "
                + "isDeleted=?, deletedAt=?, deletedBy=?, updatedBy=?, updatedAt=SYSUTCDATETIME(), version=version+1 "
                + "WHERE id=? AND maHoaDon=? AND version=? AND isDeleted=0";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, line.getLoaiDoiTuong());
            ps.setInt(2, line.getMaDoiTuong());
            ps.setString(3, line.getMoTa());
            ps.setBigDecimal(4, line.getSoLuong());
            ps.setBigDecimal(5, line.getDonGia());
            ps.setString(6, line.getDoiTuongThanhToan());
            ps.setBigDecimal(7, line.getGiaBHYT());
            ps.setInt(8, line.getTyLeHuong());
            ps.setBigDecimal(9, line.getSoTienBHYT());
            ps.setBigDecimal(10, line.getSoTienMienGiam());
            ps.setBigDecimal(11, line.getSoTienBenhNhan());
            ps.setBoolean(12, line.isDeleted());
            ps.setTimestamp(13, timestamp(line.getDeletedAt()));
            ps.setObject(14, line.getDeletedBy(), Types.INTEGER);
            ps.setObject(15, invoice.getUpdatedBy(), Types.INTEGER);
            ps.setInt(16, line.getId());
            ps.setInt(17, invoice.getId());
            ps.setLong(18, version(line));
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Invoice line changed or belongs to another invoice.");
            line.setVersion(version(line) + 1);
        }
    }

    private static void setGeneratedId(PreparedStatement ps, IdSetter setter, String recordName) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new SQLException(recordName + " insert returned no identity.");
            setter.set(rs.getInt(1));
        }
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcTemplateHoTro.withConnection(connections, work::execute, "Không thể lưu hoặc truy vấn dữ liệu hóa đơn.");
    }

    private static HoaDon mapInvoice(ResultSet rs) throws SQLException {
        HoaDon invoice = new HoaDon();
        invoice.setId(rs.getInt("id"));
        invoice.setSoHoaDon(rs.getString("soHoaDon"));
        invoice.setMaLuotKham(rs.getInt("maLuotKham"));
        invoice.setMaBenhNhan(rs.getInt("maBenhNhan"));
        invoice.setMaCoSo(rs.getInt("maCoSo"));
        invoice.setNgayLap(ResultSetDocHoTro.localDateTime(rs, "ngayLap"));
        invoice.setTongTien(rs.getBigDecimal("tongTien"));
        invoice.setSoTienBaoHiemChiTra(rs.getBigDecimal("soTienBaoHiemChiTra"));
        invoice.setSoTienBenhNhanChiTra(rs.getBigDecimal("soTienBenhNhanChiTra"));
        invoice.setDaThanhToan(rs.getBigDecimal("daThanhToan"));
        invoice.setSoTienTamUng(rs.getBigDecimal("soTienTamUng"));
        invoice.setSoTienGiamGia(rs.getBigDecimal("soTienGiamGia"));
        invoice.setChietKhauPhanTram(rs.getBigDecimal("chietKhauPhanTram"));
        invoice.setLyDoGiamGia(rs.getString("lyDoGiamGia"));
        invoice.setSoTienHoanTra(rs.getBigDecimal("soTienHoanTra"));
        invoice.setSoHoaDonDienTu(rs.getString("soHoaDonDienTu"));
        invoice.setMaTraCuuHddt(rs.getString("maTraCuuHddt"));
        invoice.setTrangThai(ResultSetDocHoTro.enumValue(rs, "trangThai", TrangThaiHoaDon.class, null));
        invoice.setGhiChu(rs.getString("ghiChu"));
        ResultSetDocHoTro.mapBaseAudit(rs, invoice);
        return invoice;
    }

    private static ChiTietHoaDon mapLine(ResultSet rs) throws SQLException {
        ChiTietHoaDon line = new ChiTietHoaDon();
        line.setId(rs.getInt("id"));
        line.setMaHoaDon(rs.getInt("maHoaDon"));
        line.setLoaiDoiTuong(rs.getString("loaiDoiTuong"));
        line.setMaDoiTuong(rs.getInt("maDoiTuong"));
        line.setMoTa(rs.getString("moTa"));
        line.setSoLuong(rs.getBigDecimal("soLuong"));
        line.setDonGia(rs.getBigDecimal("donGia"));
        line.setDoiTuongThanhToan(rs.getString("doiTuongThanhToan"));
        line.setGiaBHYT(rs.getBigDecimal("giaBHYT"));
        line.setTyLeHuong(rs.getInt("tyLeHuong"));
        line.setSoTienBHYT(rs.getBigDecimal("soTienBHYT"));
        line.setSoTienMienGiam(rs.getBigDecimal("soTienMienGiam"));
        line.setSoTienBenhNhan(rs.getBigDecimal("soTienBenhNhan"));
        ResultSetDocHoTro.mapBaseAudit(rs, line);
        return line;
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
