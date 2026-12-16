package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Lưu và truy vấn Phiếu thu, Phiếu hoàn trả và Công nợ bệnh nhân (tách từ HoaDonRepository). */
final class SoThuHoanCongNoJdbc {
    private static final String RECEIPT_COLUMNS =
            "SELECT id, maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu, requestId, "
                    + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM PhieuThu";
    private static final String REFUND_COLUMNS =
            "SELECT id, maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo, requestId, "
                    + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM PhieuHoanTra";
    private static final String DEBT_COLUMNS =
            "SELECT id, maHoaDon, maBenhNhan, soTienNo, soTienDaTra, hanThanhToan, trangThai, "
                    + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM CongNoBenhNhan";

    private final JdbcConnectionProvider connections;

    SoThuHoanCongNoJdbc(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    void savePhieuThu(PhieuThu receipt) {
        Objects.requireNonNull(receipt, "receipt");
        if (receipt.getMaHoaDon() <= 0 || receipt.getNguoiThu() <= 0 || receipt.getSoTien() == null
                || receipt.getSoTien().signum() <= 0 || receipt.getPhuongThuc() == null) {
            throw new IllegalArgumentException("Receipt invoice, cashier, amount, and method are required.");
        }
        if (receipt.getId() != null) throw new IllegalArgumentException("Phiếu thu đã ghi nhận không được sửa.");
        String sql = "INSERT INTO PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu, createdBy, requestId) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, receipt.getMaHoaDon());
            ps.setBigDecimal(2, receipt.getSoTien());
            ps.setTimestamp(3, timestamp(receipt.getNgayThu()));
            ps.setString(4, receipt.getPhuongThuc().name());
            ps.setInt(5, receipt.getNguoiThu());
            ps.setString(6, receipt.getGhiChu());
            ps.setObject(7, receipt.getCreatedBy(), Types.INTEGER);
            ps.setString(8, receipt.getRequestId() != null ? receipt.getRequestId().toString() : null);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Receipt insert returned no identity.");
                receipt.setId(rs.getInt(1));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu hoặc truy vấn dữ liệu hóa đơn.", ex);
        }
    }

    List<PhieuThu> getPhieuThuByHoaDon(int maHoaDon) {
        if (maHoaDon <= 0) return List.of();
        List<PhieuThu> results = new ArrayList<>();
        String sql = RECEIPT_COLUMNS + " WHERE maHoaDon=? AND isDeleted=0 ORDER BY ngayThu, id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) results.add(mapReceipt(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu hoặc truy vấn dữ liệu hóa đơn.", ex);
        }
    }

    void savePhieuHoanTra(PhieuHoanTra refund) {
        Objects.requireNonNull(refund, "refund");
        if (refund.getMaHoaDon() <= 0 || refund.getNguoiHoan() <= 0 || refund.getSoTien() == null
                || refund.getSoTien().signum() <= 0 || refund.getPhuongThuc() == null) {
            throw new IllegalArgumentException("Refund invoice, cashier, amount, and method are required.");
        }
        if (refund.getId() != null) throw new IllegalArgumentException("Phiếu hoàn trả đã ghi nhận không được sửa.");
        String sql = "INSERT INTO PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo, createdBy, requestId) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, refund.getMaHoaDon());
            ps.setBigDecimal(2, refund.getSoTien());
            ps.setTimestamp(3, timestamp(refund.getNgayHoan()));
            ps.setString(4, refund.getPhuongThuc().name());
            ps.setInt(5, refund.getNguoiHoan());
            ps.setString(6, refund.getLyDo());
            ps.setObject(7, refund.getCreatedBy(), Types.INTEGER);
            ps.setString(8, refund.getRequestId() != null ? refund.getRequestId().toString() : null);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Refund insert returned no identity.");
                refund.setId(rs.getInt(1));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu hoặc truy vấn dữ liệu hóa đơn.", ex);
        }
    }

    List<PhieuHoanTra> getPhieuHoanTraByHoaDon(int maHoaDon) {
        if (maHoaDon <= 0) return List.of();
        List<PhieuHoanTra> results = new ArrayList<>();
        String sql = REFUND_COLUMNS + " WHERE maHoaDon=? AND isDeleted=0 ORDER BY ngayHoan, id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) results.add(mapRefund(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu hoặc truy vấn dữ liệu hóa đơn.", ex);
        }
    }

    void saveCongNo(CongNoBenhNhan debt) {
        Objects.requireNonNull(debt, "debt");
        if (debt.getMaHoaDon() <= 0 || debt.getMaBenhNhan() <= 0 || debt.getSoTienNo() == null
                || debt.getSoTienDaTra() == null || debt.getHanThanhToan() == null || debt.getTrangThai() == null) {
            throw new IllegalArgumentException("Debt invoice, patient, amounts, due date, and status are required.");
        }
        try (var lease = connections.acquire()) {
            Connection connection = lease.connection();
            if (debt.getId() == null) {
                String sql = "INSERT INTO CongNoBenhNhan (maHoaDon, maBenhNhan, soTienNo, soTienDaTra, hanThanhToan, "
                        + "trangThai, createdBy) OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, debt.getMaHoaDon());
                    ps.setInt(2, debt.getMaBenhNhan());
                    ps.setBigDecimal(3, debt.getSoTienNo());
                    ps.setBigDecimal(4, debt.getSoTienDaTra());
                    ps.setObject(5, debt.getHanThanhToan());
                    ps.setString(6, debt.getTrangThai().name());
                    ps.setObject(7, debt.getCreatedBy(), Types.INTEGER);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Debt insert returned no identity.");
                        debt.setId(rs.getInt(1));
                    }
                }
            } else {
                long ver = debt.getVersion() == null ? 0L : debt.getVersion();
                String sql = "UPDATE CongNoBenhNhan SET maBenhNhan=?, soTienNo=?, soTienDaTra=?, hanThanhToan=?, "
                        + "trangThai=?, updatedBy=?, updatedAt=SYSUTCDATETIME(), version=version+1 "
                        + "WHERE id=? AND version=? AND isDeleted=0";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, debt.getMaBenhNhan());
                    ps.setBigDecimal(2, debt.getSoTienNo());
                    ps.setBigDecimal(3, debt.getSoTienDaTra());
                    ps.setObject(4, debt.getHanThanhToan());
                    ps.setString(5, debt.getTrangThai().name());
                    ps.setObject(6, debt.getUpdatedBy(), Types.INTEGER);
                    ps.setInt(7, debt.getId());
                    ps.setLong(8, ver);
                    if (ps.executeUpdate() != 1) throw new IllegalStateException("Debt changed or no longer exists.");
                    debt.setVersion(ver + 1);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu hoặc truy vấn dữ liệu hóa đơn.", ex);
        }
    }

    Optional<CongNoBenhNhan> getCongNoByHoaDon(int maHoaDon) {
        if (maHoaDon <= 0) return Optional.empty();
        return queryDebts(DEBT_COLUMNS + " WHERE maHoaDon=? AND isDeleted=0 ORDER BY id DESC", maHoaDon)
                .stream().findFirst();
    }

    List<CongNoBenhNhan> getCongNoByBenhNhan(int maBenhNhan) {
        if (maBenhNhan <= 0) return List.of();
        return queryDebts(DEBT_COLUMNS + " WHERE maBenhNhan=? AND isDeleted=0 ORDER BY hanThanhToan, id", maBenhNhan);
    }

    private List<CongNoBenhNhan> queryDebts(String sql, int param) {
        List<CongNoBenhNhan> results = new ArrayList<>();
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) results.add(mapDebt(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu hoặc truy vấn dữ liệu hóa đơn.", ex);
        }
    }

    private static PhieuThu mapReceipt(ResultSet rs) throws SQLException {
        PhieuThu r = new PhieuThu();
        r.setId(rs.getInt("id"));
        r.setMaHoaDon(rs.getInt("maHoaDon"));
        r.setSoTien(rs.getBigDecimal("soTien"));
        r.setNgayThu(ResultSetDocHoTro.localDateTime(rs, "ngayThu"));
        r.setPhuongThuc(ResultSetDocHoTro.enumValue(rs, "phuongThuc", PhuongThucThanhToan.class, null));
        r.setNguoiThu(rs.getInt("nguoiThu"));
        r.setGhiChu(rs.getString("ghiChu"));
        String req = rs.getString("requestId");
        if (req != null) r.setRequestId(UUID.fromString(req));
        ResultSetDocHoTro.mapBaseAudit(rs, r);
        return r;
    }

    private static PhieuHoanTra mapRefund(ResultSet rs) throws SQLException {
        PhieuHoanTra r = new PhieuHoanTra();
        r.setId(rs.getInt("id"));
        r.setMaHoaDon(rs.getInt("maHoaDon"));
        r.setSoTien(rs.getBigDecimal("soTien"));
        r.setNgayHoan(ResultSetDocHoTro.localDateTime(rs, "ngayHoan"));
        r.setPhuongThuc(ResultSetDocHoTro.enumValue(rs, "phuongThuc", PhuongThucThanhToan.class, null));
        r.setNguoiHoan(rs.getInt("nguoiHoan"));
        r.setLyDo(rs.getString("lyDo"));
        String req = rs.getString("requestId");
        if (req != null) r.setRequestId(UUID.fromString(req));
        ResultSetDocHoTro.mapBaseAudit(rs, r);
        return r;
    }

    private static CongNoBenhNhan mapDebt(ResultSet rs) throws SQLException {
        CongNoBenhNhan d = new CongNoBenhNhan();
        d.setId(rs.getInt("id"));
        d.setMaHoaDon(rs.getInt("maHoaDon"));
        d.setMaBenhNhan(rs.getInt("maBenhNhan"));
        d.setSoTienNo(rs.getBigDecimal("soTienNo"));
        d.setSoTienDaTra(rs.getBigDecimal("soTienDaTra"));
        d.setHanThanhToan(ResultSetDocHoTro.localDate(rs, "hanThanhToan"));
        d.setTrangThai(ResultSetDocHoTro.enumValue(rs, "trangThai", TrangThaiCongNo.class, null));
        ResultSetDocHoTro.mapBaseAudit(rs, d);
        return d;
    }

    private static Timestamp timestamp(LocalDateTime v) {
        return v == null ? null : Timestamp.valueOf(v);
    }
}
