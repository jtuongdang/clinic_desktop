package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class HoaDonDieuChinhRepository {
    private HoaDonDieuChinhRepository() {}

    /** Kiểm tra chi tiết thẻ BHYT trực tiếp từ bảng dbo.BaoHiem. */
    public static String checkInsuranceCard(int patientId) {
        String sql = "SELECT TOP 1 soBaoHiem, mucHuong, ngayBatDau, ngayHetHan, maNoiDangKyKCB, noiDangKyKCB, dungTuyen, mienCungChiTra "
                + "FROM dbo.BaoHiem WHERE maBenhNhan = ? AND isDeleted = 0 ORDER BY ngayHetHan DESC, id DESC";
        try (var conn = CoSoDuLieuKetNoi.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "Bệnh nhân chưa có thông tin thẻ BHYT trong hệ thống (đối tượng Thu phí).";
                }
                String soThe = safe(rs.getString("soBaoHiem"));
                int muc = rs.getInt("mucHuong");
                var tuNgay = rs.getDate("ngayBatDau");
                var denNgay = rs.getDate("ngayHetHan");
                String maNoi = safe(rs.getString("maNoiDangKyKCB"));
                String tenNoi = safe(rs.getString("noiDangKyKCB"));
                boolean dungTuyen = rs.getBoolean("dungTuyen");
                boolean valid = denNgay == null || !denNgay.toLocalDate().isBefore(java.time.LocalDate.now());
                return "KẾT QUẢ KIỂM TRA THẺ BHYT (CSDL NỘI BỘ)\n"
                        + "- Số thẻ BHYT: " + soThe + "\n"
                        + "- Mức hưởng: " + muc + "% (" + (dungTuyen ? "Đúng tuyến" : "Trái tuyến") + ")\n"
                        + "- Hiệu lực: " + (tuNgay != null ? tuNgay : "-") + " → " + (denNgay != null ? denNgay : "-") + "\n"
                        + "- Nơi ĐK KCB BĐ: " + maNoi + (tenNoi.isEmpty() ? "" : " - " + tenNoi) + "\n"
                        + "- Trạng thái: " + (valid ? "HỢP LỆ (Còn hạn sử dụng)" : "HẾT HẠN SỬ DỤNG");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Không tra cứu được thông tin thẻ BHYT: " + ex.getMessage(), ex);
        }
    }

    /** Hủy một dòng chi tiết hóa đơn (soft-delete) và đồng bộ lại tổng tiền hóa đơn. */
    public static void cancelInvoiceLine(int invoiceId, int lineId, int employeeId) {
        String softDelete = "UPDATE dbo.ChiTietHoaDon SET isDeleted = 1, deletedAt = SYSDATETIME(), deletedBy = ? "
                + "WHERE id = ? AND maHoaDon = ? AND isDeleted = 0";
        try (var conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(softDelete)) {
                ps.setInt(1, employeeId);
                ps.setInt(2, lineId);
                ps.setInt(3, invoiceId);
                if (ps.executeUpdate() == 0) throw new IllegalStateException("Không tìm thấy dòng dịch vụ cần hủy.");
            }
            recalculateInvoiceTotals(conn, invoiceId, employeeId);
            conn.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không hủy được dòng dịch vụ: " + ex.getMessage(), ex);
        }
    }

    /** Áp dụng giảm giá theo phần trăm hoặc số tiền cho một dòng chi tiết hóa đơn. */
    public static void applyLineDiscount(int invoiceId, int lineId, BigDecimal discountAmount, int employeeId) {
        if (discountAmount == null || discountAmount.signum() < 0)
            throw new IllegalArgumentException("Số tiền giảm giá không hợp lệ.");
        String updateLine = "UPDATE dbo.ChiTietHoaDon "
                + "SET soTienMienGiam = ?, "
                + "    soTienBenhNhan = CASE WHEN (soLuong * donGia - ISNULL(soTienBHYT,0) - ?) < 0 THEN 0 ELSE (soLuong * donGia - ISNULL(soTienBHYT,0) - ?) END, "
                + "    updatedAt = SYSDATETIME(), updatedBy = ? "
                + "WHERE id = ? AND maHoaDon = ? AND isDeleted = 0";
        try (var conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(updateLine)) {
                ps.setBigDecimal(1, discountAmount);
                ps.setBigDecimal(2, discountAmount);
                ps.setBigDecimal(3, discountAmount);
                ps.setInt(4, employeeId);
                ps.setInt(5, lineId);
                ps.setInt(6, invoiceId);
                if (ps.executeUpdate() == 0) throw new IllegalStateException("Không tìm thấy dòng dịch vụ cần giảm giá.");
            }
            recalculateInvoiceTotals(conn, invoiceId, employeeId);
            conn.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không áp dụng được giảm giá: " + ex.getMessage(), ex);
        }
    }

    /** Thay đổi đơn giá dòng dịch vụ và đồng bộ lại tổng hóa đơn. */
    public static void updateLinePrice(int invoiceId, int lineId, BigDecimal newPrice, int employeeId) {
        if (newPrice == null || newPrice.signum() < 0)
            throw new IllegalArgumentException("Đơn giá mới không hợp lệ.");
        String updateLine = "UPDATE dbo.ChiTietHoaDon "
                + "SET donGia = ?, "
                + "    soTienBenhNhan = CASE WHEN (soLuong * ? - ISNULL(soTienBHYT,0) - ISNULL(soTienMienGiam,0)) < 0 THEN 0 "
                + "                          ELSE (soLuong * ? - ISNULL(soTienBHYT,0) - ISNULL(soTienMienGiam,0)) END, "
                + "    updatedAt = SYSDATETIME(), updatedBy = ? "
                + "WHERE id = ? AND maHoaDon = ? AND isDeleted = 0";
        try (var conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            try (var ps = conn.prepareStatement(updateLine)) {
                ps.setBigDecimal(1, newPrice);
                ps.setBigDecimal(2, newPrice);
                ps.setBigDecimal(3, newPrice);
                ps.setInt(4, employeeId);
                ps.setInt(5, lineId);
                ps.setInt(6, invoiceId);
                if (ps.executeUpdate() == 0) throw new IllegalStateException("Không tìm thấy dòng dịch vụ cần đổi giá.");
            }
            recalculateInvoiceTotals(conn, invoiceId, employeeId);
            conn.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không cập nhật được đơn giá: " + ex.getMessage(), ex);
        }
    }

    /** Tính toán lại tổng chi phí hóa đơn từ các dòng ChiTietHoaDon hiện hành. */
    public static void recalculateInvoice(int invoiceId, int employeeId) {
        try (var conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            recalculateInvoiceTotals(conn, invoiceId, employeeId);
            conn.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không cập nhật lại được chi phí hóa đơn: " + ex.getMessage(), ex);
        }
    }

    /** Đọc lịch sử thao tác hóa đơn từ bảng dbo.NhatKyHeThong. */
    public static List<Object[]> loadInvoiceHistory(int invoiceId) {
        String sql = "SELECT TOP 50 createdAt, ISNULL(hanhDong, N''), ISNULL(moTa, N''), ISNULL(ketQua, N'SUCCESS') "
                + "FROM dbo.NhatKyHeThong "
                + "WHERE (bangTacDong = 'HoaDon' OR bangTacDong = 'ChiTietHoaDon' OR bangTacDong = 'PhieuThu') "
                + "  AND (idBanGhi = ? OR moTa LIKE ?) "
                + "ORDER BY createdAt DESC, id DESC";
        List<Object[]> rows = new ArrayList<>();
        try (var conn = CoSoDuLieuKetNoi.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            ps.setString(2, "%" + invoiceId + "%");
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    var ts = rs.getTimestamp(1);
                    rows.add(new Object[]{
                            ts != null ? ts.toLocalDateTime().toString().replace('T', ' ') : "",
                            rs.getString(2), rs.getString(3), rs.getString(4)
                    });
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Không tải được nhật ký lịch sử dịch vụ: " + ex.getMessage(), ex);
        }
        return rows;
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static void recalculateInvoiceTotals(java.sql.Connection conn, int invoiceId, int employeeId) throws java.sql.SQLException {
        String sql = "UPDATE h SET "
                + "  h.tongTien = ISNULL(c.sumTong, 0), "
                + "  h.soTienBaoHiemChiTra = ISNULL(c.sumBhyt, 0), "
                + "  h.soTienGiamGia = ISNULL(c.sumGiam, 0), "
                + "  h.soTienBenhNhanChiTra = ISNULL(c.sumBn, 0), "
                + "  h.trangThai = CASE WHEN ISNULL(h.daThanhToan, 0) >= ISNULL(c.sumBn, 0) THEN 'DA_THANH_TOAN' "
                + "                     WHEN ISNULL(h.daThanhToan, 0) > 0 THEN 'THANH_TOAN_MOT_PHAN' "
                + "                     ELSE 'CHO_THANH_TOAN' END, "
                + "  h.updatedAt = SYSDATETIME(), h.updatedBy = ? "
                + "FROM dbo.HoaDon h "
                + "OUTER APPLY ( "
                + "  SELECT SUM(soLuong * donGia) AS sumTong, "
                + "         SUM(ISNULL(soTienBHYT, 0)) AS sumBhyt, "
                + "         SUM(ISNULL(soTienMienGiam, 0)) AS sumGiam, "
                + "         SUM(ISNULL(soTienBenhNhan, 0)) AS sumBn "
                + "  FROM dbo.ChiTietHoaDon WHERE maHoaDon = h.id AND isDeleted = 0 "
                + ") c "
                + "WHERE h.id = ? AND h.isDeleted = 0";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.setInt(2, invoiceId);
            ps.executeUpdate();
        }
    }
}
