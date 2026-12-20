package vn.clinicmanagement.infrastructure.persistence.kho.tonkho;

import vn.clinicmanagement.domain.inventory.*;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.*;
import java.util.*;

/** Lưu đơn đặt hàng và phiếu kiểm kê cùng các dòng chi tiết trong một giao dịch. */
final class MuaHangKiemKeJdbc {
    private final JdbcConnectionProvider connections;

    MuaHangKiemKeJdbc(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    DonDatHang saveYeuCauMuaHang(DonDatHang entity) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(entity.getChiTiets(), "details");
        if (entity.getSoDonDatHang() == null || entity.getSoDonDatHang().isBlank()
                || entity.getSoDonDatHang().length() > 50 || entity.getMaNhaCungCap() <= 0
                || entity.getNgayDat() == null || entity.getTrangThai() == null
                || entity.getTongTien() == null || entity.getTongTien().signum() < 0) {
            throw new IllegalArgumentException("Đơn đặt hàng thiếu thông tin hoặc có giá trị không hợp lệ.");
        }
        try (var lease = connections.acquire()) {
            Connection connection = lease.connection();
            boolean localTransaction = !connections.isTransactionActive();
            if (localTransaction) connection.setAutoCommit(false);
            try {
                boolean insert = entity.getId() == null || entity.getId() <= 0;
                int id = saveDonDatHangHeader(connection, entity, insert);
                saveChiTietDonDatHangLines(connection, id, entity);
                if (localTransaction) connection.commit();
                entity.setId(id);
                if (!insert) entity.setVersion(entity.getVersion() + 1);
                return entity;
            } catch (SQLException | RuntimeException ex) {
                if (localTransaction) {
                    try {
                        connection.rollback();
                    } catch (SQLException rollback) {
                        ex.addSuppressed(rollback);
                    }
                }
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu đơn đặt hàng.", ex);
        }
    }

    private int saveDonDatHangHeader(Connection connection, DonDatHang entity, boolean insert) throws SQLException {
        String sql = insert
                ? "INSERT INTO dbo.DonDatHang (soDonDatHang,maNhaCungCap,ngayDat,tongTien,trangThai,createdBy) OUTPUT INSERTED.id VALUES (?,?,?,?,?,?)"
                : "UPDATE dbo.DonDatHang SET soDonDatHang=?,maNhaCungCap=?,ngayDat=?,tongTien=?,trangThai=?,updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 "
                    + "OUTPUT INSERTED.id WHERE id=? AND version=? AND isDeleted=0";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, entity.getSoDonDatHang());
            statement.setObject(2, entity.getMaNhaCungCap());
            statement.setObject(3, entity.getNgayDat());
            statement.setObject(4, entity.getTongTien());
            statement.setString(5, entity.getTrangThai().name());
            statement.setObject(6, insert ? entity.getCreatedBy() : entity.getUpdatedBy(), Types.INTEGER);
            if (!insert) {
                statement.setInt(7, entity.getId());
                statement.setLong(8, entity.getVersion());
            }
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalStateException("Đơn đặt hàng đã thay đổi hoặc đã bị xóa.");
                return result.getInt(1);
            }
        }
    }

    private void saveChiTietDonDatHangLines(Connection connection, int id, DonDatHang entity) throws SQLException {
        try (var delete = connection.prepareStatement("DELETE FROM dbo.ChiTietDonDatHang WHERE maDonDatHang=?")) {
            delete.setInt(1, id);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO dbo.ChiTietDonDatHang (maDonDatHang,maItem,soLuongDat,soLuongDaNhan,donGia,createdBy) "
                + "VALUES (?,?,?,?,?,?)";
        try (var statement = connection.prepareStatement(sql)) {
            for (var line : entity.getChiTiets()) {
                statement.setInt(1, id);
                statement.setObject(2, line.getMaItem());
                statement.setObject(3, line.getSoLuongDat());
                statement.setObject(4, line.getSoLuongDaNhan());
                statement.setObject(5, line.getDonGia());
                statement.setObject(6, entity.getUpdatedBy() != null ? entity.getUpdatedBy() : entity.getCreatedBy(), Types.INTEGER);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    Optional<DonDatHang> findYeuCauMuaHangTheoId(int id) {
        if (id <= 0) return Optional.empty();
        try (var lease = connections.acquire();
             var statement = lease.connection().prepareStatement(
                     "SELECT * FROM dbo.DonDatHang WHERE id=? AND isDeleted=0")) {
            statement.setInt(1, id);
            DonDatHang entity;
            try (var row = statement.executeQuery()) {
                if (!row.next()) return Optional.empty();
                entity = new DonDatHang();
                entity.setId(row.getInt("id"));
                ResultSetReader.mapBaseAudit(row, entity);
                entity.setSoDonDatHang(row.getString("soDonDatHang"));
                entity.setMaNhaCungCap(row.getInt("maNhaCungCap"));
                entity.setNgayDat(ResultSetReader.localDateTime(row, "ngayDat"));
                entity.setTongTien(row.getBigDecimal("tongTien"));
                entity.setTrangThai(TrangThaiDonDatHang.valueOf(row.getString("trangThai")));
            }
            try (var lines = lease.connection().prepareStatement(
                    "SELECT * FROM dbo.ChiTietDonDatHang WHERE maDonDatHang=? AND isDeleted=0 ORDER BY id")) {
                lines.setInt(1, id);
                try (var row = lines.executeQuery()) {
                    while (row.next()) {
                        var detail = new ChiTietDonDatHang();
                        detail.setId(row.getInt("id"));
                        detail.setMaDonDatHang(id);
                        ResultSetReader.mapBaseAudit(row, detail);
                        detail.setMaItem(row.getInt("maItem"));
                        detail.setSoLuongDat(row.getBigDecimal("soLuongDat"));
                        detail.setSoLuongDaNhan(row.getBigDecimal("soLuongDaNhan"));
                        detail.setDonGia(row.getBigDecimal("donGia"));
                        entity.getChiTiets().add(detail);
                    }
                }
            }
            return Optional.of(entity);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc đơn đặt hàng.", ex);
        }
    }

    KiemKe savePhieuKiemKe(KiemKe entity) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(entity.getCounts(), "details");
        if (entity.getMaKho() <= 0 || entity.getNgayKiemKe() == null || entity.getTrangThai() == null) {
            throw new IllegalArgumentException("Phiếu kiểm kê thiếu kho, ngày hoặc trạng thái.");
        }
        try (var lease = connections.acquire()) {
            Connection connection = lease.connection();
            boolean localTransaction = !connections.isTransactionActive();
            if (localTransaction) connection.setAutoCommit(false);
            try {
                boolean insert = entity.getId() == null || entity.getId() <= 0;
                int id = saveKiemKeHeader(connection, entity, insert);
                saveKiemKeDemLines(connection, id, entity);
                if (localTransaction) connection.commit();
                entity.setId(id);
                if (!insert) entity.setVersion(entity.getVersion() + 1);
                return entity;
            } catch (SQLException | RuntimeException ex) {
                if (localTransaction) {
                    try {
                        connection.rollback();
                    } catch (SQLException rollback) {
                        ex.addSuppressed(rollback);
                    }
                }
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu phiếu kiểm kê.", ex);
        }
    }

    private int saveKiemKeHeader(Connection connection, KiemKe entity, boolean insert) throws SQLException {
        String sql = insert
                ? "INSERT INTO dbo.KiemKe (maKho,ngayKiemKe,trangThai,ghiChu,createdBy) OUTPUT INSERTED.id VALUES (?,?,?,?,?)"
                : "UPDATE dbo.KiemKe SET maKho=?,ngayKiemKe=?,trangThai=?,ghiChu=?,updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1 "
                    + "OUTPUT INSERTED.id WHERE id=? AND version=? AND isDeleted=0";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, entity.getMaKho());
            statement.setObject(2, entity.getNgayKiemKe());
            statement.setString(3, entity.getTrangThai().name());
            statement.setObject(4, entity.getGhiChu());
            statement.setObject(5, insert ? entity.getCreatedBy() : entity.getUpdatedBy(), Types.INTEGER);
            if (!insert) {
                statement.setInt(6, entity.getId());
                statement.setLong(7, entity.getVersion());
            }
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalStateException("Phiếu kiểm kê đã thay đổi hoặc đã bị xóa.");
                return result.getInt(1);
            }
        }
    }

    private void saveKiemKeDemLines(Connection connection, int id, KiemKe entity) throws SQLException {
        try (var delete = connection.prepareStatement("DELETE FROM dbo.KiemKeDem WHERE maKiemKe=?")) {
            delete.setInt(1, id);
            delete.executeUpdate();
        }
        String sql = "INSERT INTO dbo.KiemKeDem (maKiemKe,maTonKho,soLuongSoSach,soLuongThucTe,chenhLech,createdBy) "
                + "VALUES (?,?,?,?,?,?)";
        try (var statement = connection.prepareStatement(sql)) {
            for (var line : entity.getCounts()) {
                statement.setInt(1, id);
                statement.setObject(2, line.getMaTonKho());
                statement.setObject(3, line.getSoLuongSoSach());
                statement.setObject(4, line.getSoLuongThucTe());
                statement.setObject(5, line.getChenhLech());
                statement.setObject(6, entity.getUpdatedBy() != null ? entity.getUpdatedBy() : entity.getCreatedBy(), Types.INTEGER);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    Optional<KiemKe> findPhieuKiemKeTheoId(int id) {
        if (id <= 0) return Optional.empty();
        try (var lease = connections.acquire();
             var statement = lease.connection().prepareStatement(
                     "SELECT * FROM dbo.KiemKe WHERE id=? AND isDeleted=0")) {
            statement.setInt(1, id);
            KiemKe entity;
            try (var row = statement.executeQuery()) {
                if (!row.next()) return Optional.empty();
                entity = new KiemKe();
                entity.setId(row.getInt("id"));
                ResultSetReader.mapBaseAudit(row, entity);
                entity.setMaKho(row.getInt("maKho"));
                entity.setNgayKiemKe(ResultSetReader.localDateTime(row, "ngayKiemKe"));
                entity.setTrangThai(TrangThaiKiemKe.valueOf(row.getString("trangThai")));
                entity.setGhiChu(row.getString("ghiChu"));
            }
            try (var lines = lease.connection().prepareStatement(
                    "SELECT * FROM dbo.KiemKeDem WHERE maKiemKe=? AND isDeleted=0 ORDER BY id")) {
                lines.setInt(1, id);
                try (var row = lines.executeQuery()) {
                    while (row.next()) {
                        var detail = new KiemKeDem();
                        detail.setId(row.getInt("id"));
                        detail.setMaStocktake(id);
                        ResultSetReader.mapBaseAudit(row, detail);
                        detail.setMaTonKho(row.getInt("maTonKho"));
                        detail.setSoLuongSoSach(row.getBigDecimal("soLuongSoSach"));
                        detail.setSoLuongThucTe(row.getBigDecimal("soLuongThucTe"));
                        detail.setChenhLech(row.getBigDecimal("chenhLech"));
                        entity.getCounts().add(detail);
                    }
                }
            }
            return Optional.of(entity);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc phiếu kiểm kê.", ex);
        }
    }
}
