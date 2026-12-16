package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap.SupplierPayment;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.SqlChuoiHoTro;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Truy vấn và ghi nhận phiếu chi thanh toán / hủy thanh toán hóa đơn nhập nhà cung cấp. */
final class ThanhToanNhaCungCapJdbc {
    private static final DateTimeFormatter CODE_TIME = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");
    private final JdbcConnectionProvider connections;
    private final TransactionBoundary transactions;

    ThanhToanNhaCungCapJdbc(JdbcConnectionProvider connections, TransactionBoundary transactions) {
        this.connections = connections;
        this.transactions = transactions;
    }

    List<SupplierPayment> payments(String receiptCode, PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth) || receiptCode == null || receiptCode.isBlank()) {
            return List.of();
        }
        String sql = "SELECT t.id, t.soPhieuChi, t.loaiPhieu, t.ngayThanhToan, t.soTien, t.ghiChu, t.trangThai "
                + "FROM ThanhToanPhieuNhap t "
                + "JOIN PhieuNhapKho p ON p.id = t.maPhieuNhap "
                + "JOIN Kho k ON k.id = p.maKho "
                + "WHERE p.soPhieuNhap = ? AND k.maCoSo = ? AND p.isDeleted = 0 AND t.isDeleted = 0 "
                + "ORDER BY t.id DESC";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setString(1, receiptCode.trim());
            ps.setInt(2, auth.facilityId());
            List<SupplierPayment> result = new ArrayList<>();
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("ngayThanhToan");
                    result.add(new SupplierPayment(
                            rs.getInt("id"), text(rs, "soPhieuChi"), text(rs, "loaiPhieu"),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            money(rs, "soTien"), text(rs, "ghiChu"), text(rs, "trangThai")));
                }
            }
            return List.copyOf(result);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được lịch sử thanh toán phiếu nhập.", ex);
        }
    }

    KetQua<SupplierPayment> addPayment(String receiptCode, String paymentType, BigDecimal amount,
                                       String note, PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền thanh toán hóa đơn nhập kho.");
        }
        if (receiptCode == null || receiptCode.isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Vui lòng Lưu Tạm hoặc Nhập Kho trước khi thanh toán.");
        }
        if (amount == null || amount.signum() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Số tiền thanh toán phải lớn hơn 0.");
        }
        String type = paymentType != null && !paymentType.isBlank() ? trimTo(paymentType, 50) : "Tiền mặt";
        String cleanNote = trimTo(note, 500);
        String code = "PCNCC-" + LocalDateTime.now().format(CODE_TIME);

        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection();
                int receiptId;
                BigDecimal totalBill;
                String findSql = "SELECT p.id, p.tongTien FROM PhieuNhapKho p WITH (UPDLOCK, HOLDLOCK) "
                        + "JOIN Kho k ON k.id = p.maKho "
                        + "WHERE p.soPhieuNhap = ? AND k.maCoSo = ? AND p.isDeleted = 0";
                try (var ps = c.prepareStatement(findSql)) {
                    ps.setString(1, receiptCode.trim());
                    ps.setInt(2, auth.facilityId());
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu nhập " + receiptCode.trim() + ".");
                        }
                        receiptId = rs.getInt(1);
                        totalBill = rs.getBigDecimal(2) != null ? rs.getBigDecimal(2) : BigDecimal.ZERO;
                    }
                }

                BigDecimal alreadyPaid = BigDecimal.ZERO;
                String sumSql = "SELECT ISNULL(SUM(soTien), 0) FROM ThanhToanPhieuNhap "
                        + "WHERE maPhieuNhap = ? AND isDeleted = 0 AND trangThai = 'HOAT_DONG'";
                try (var ps = c.prepareStatement(sumSql)) {
                    ps.setInt(1, receiptId);
                    try (var rs = ps.executeQuery()) {
                        if (rs.next() && rs.getBigDecimal(1) != null) alreadyPaid = rs.getBigDecimal(1);
                    }
                }
                BigDecimal remaining = totalBill.subtract(alreadyPaid);
                if (amount.compareTo(remaining) > 0) {
                    return KetQua.failure("OVERPAYMENT",
                            "Số tiền thanh toán vượt quá công nợ còn lại (" + remaining.stripTrailingZeros().toPlainString() + "đ).");
                }

                String insertSql = "INSERT INTO ThanhToanPhieuNhap (maPhieuNhap, soPhieuChi, loaiPhieu, soTien, ghiChu, createdBy) "
                        + "OUTPUT INSERTED.id, INSERTED.ngayThanhToan VALUES (?, ?, ?, ?, ?, ?)";
                try (var ps = c.prepareStatement(insertSql)) {
                    ps.setInt(1, receiptId);
                    ps.setString(2, code);
                    ps.setString(3, type);
                    ps.setBigDecimal(4, amount);
                    ps.setString(5, cleanNote);
                    ps.setInt(6, auth.employeeId());
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            Timestamp ts = rs.getTimestamp(2);
                            return KetQua.success(new SupplierPayment(
                                    rs.getInt(1), code, type,
                                    ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                                    amount, cleanNote, "HOAT_DONG"));
                        }
                    }
                }
                return KetQua.failure("SAVE_FAILED", "Không lưu được phiếu thanh toán.");
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể lưu thanh toán hóa đơn nhập kho.", ex);
            }
        });
    }

    KetQua<Void> cancelPayment(int paymentId, PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền hủy phiếu thanh toán.");
        }
        if (paymentId <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Vui lòng chọn phiếu thanh toán cần hủy.");
        }
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                String sql = "UPDATE t SET t.trangThai = 'DA_HUY', t.updatedAt = SYSDATETIME(), t.updatedBy = ? "
                        + "FROM ThanhToanPhieuNhap t "
                        + "JOIN PhieuNhapKho p ON p.id = t.maPhieuNhap "
                        + "JOIN Kho k ON k.id = p.maKho "
                        + "WHERE t.id = ? AND k.maCoSo = ? AND t.isDeleted = 0 AND t.trangThai = 'HOAT_DONG'";
                try (var ps = lease.connection().prepareStatement(sql)) {
                    ps.setInt(1, auth.employeeId());
                    ps.setInt(2, paymentId);
                    ps.setInt(3, auth.facilityId());
                    if (ps.executeUpdate() != 1) {
                        return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu thanh toán đang hoạt động để hủy.");
                    }
                }
                return KetQua.success(null);
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể hủy phiếu thanh toán.", ex);
            }
        });
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.money(rs, col);
    }

    private static String trimTo(String s, int max) {
        return SqlChuoiHoTro.trimTo(s, max);
    }
}
