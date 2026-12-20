package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor.ConnectionWork;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Objects;

final class HoaDonGhi {
    private final JdbcConnectionProvider connections;

    HoaDonGhi(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    HoaDon luu(HoaDon invoice) {
        withConnection(connection -> {
            if (invoice.getId() == null) addHoaDon(connection, invoice);
            else updateHoaDon(connection, invoice);
            saveDongHoaDon(connection, invoice);
            return null;
        });
        return invoice;
    }

    void xoa(HoaDon invoice) {
        if (invoice == null || invoice.getId() == null) return;
        withConnection(connection -> {
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(
                    "UPDATE HoaDon SET isDeleted=1, deletedAt=SYSUTCDATETIME(), deletedBy=?, version=version+1 "
                            + "WHERE id=? AND version=? AND isDeleted=0")) {
                lenhTruyVan.setObject(1, invoice.getDeletedBy(), Types.INTEGER);
                lenhTruyVan.setInt(2, invoice.getId());
                lenhTruyVan.setLong(3, getPhienBanHoaDon(invoice));
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Invoice changed or no longer exists.");
            }
            invoice.setDeleted(true);
            invoice.setDeletedAt(LocalDateTime.now());
            invoice.setVersion(getPhienBanHoaDon(invoice) + 1);
            return null;
        });
    }

    private void addHoaDon(Connection connection, HoaDon invoice) throws SQLException {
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

    private void updateHoaDon(Connection connection, HoaDon invoice) throws SQLException {
        String sql = "UPDATE HoaDon SET soHoaDon=?, maLuotKham=?, maBenhNhan=?, maCoSo=?, ngayLap=?, tongTien=?, "
                + "soTienBaoHiemChiTra=?, soTienBenhNhanChiTra=?, daThanhToan=?, soTienTamUng=?, soTienGiamGia=?, "
                + "chietKhauPhanTram=?, lyDoGiamGia=?, soTienHoanTra=?, soHoaDonDienTu=?, maTraCuuHddt=?, "
                + "trangThai=?, ghiChu=?, updatedBy=?, updatedAt=SYSUTCDATETIME(), version=version+1 "
                + "WHERE id=? AND version=? AND isDeleted=0";
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            bindInvoice(lenhTruyVan, invoice);
            lenhTruyVan.setObject(19, invoice.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(20, invoice.getId());
            lenhTruyVan.setLong(21, getPhienBanHoaDon(invoice));
            if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Invoice changed or no longer exists.");
            invoice.setVersion(getPhienBanHoaDon(invoice) + 1);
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

    private void saveDongHoaDon(Connection connection, HoaDon invoice) throws SQLException {
        if (invoice.getId() == null) throw new IllegalStateException("Invoice identity was not assigned.");
        if (invoice.getChiTietHoaDons() == null) throw new IllegalArgumentException("Invoice lines must not be null.");
        String sql = "INSERT INTO ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, "
                + "doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        for (ChiTietHoaDon dongChiTiet : invoice.getChiTietHoaDons()) {
            Objects.requireNonNull(dongChiTiet, "invoice line");
            if (dongChiTiet.getId() != null) {
                updateDongHoaDon(connection, invoice, dongChiTiet);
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

    private static void updateDongHoaDon(Connection connection, HoaDon invoice, ChiTietHoaDon line) throws SQLException {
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
            lenhTruyVan.setLong(18, getPhienBanHoaDon(line));
            if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Invoice line changed or belongs to another invoice.");
            line.setVersion(getPhienBanHoaDon(line) + 1);
        }
    }

    private <T> T withConnection(ConnectionWork<T> work) {
        return JdbcExecutor.withConnection(connections, work, "Không thể lưu hoặc truy vấn dữ liệu hóa đơn.");
    }

    private static Timestamp timestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private static long getPhienBanHoaDon(BaseEntity<Integer> entity) {
        return entity.getVersion() == null ? 0L : entity.getVersion();
    }
}
