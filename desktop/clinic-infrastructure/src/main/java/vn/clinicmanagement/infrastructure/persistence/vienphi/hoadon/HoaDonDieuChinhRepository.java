package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class HoaDonDieuChinhRepository {
    private HoaDonDieuChinhRepository() {}

    /** Kiểm tra chi tiết thẻ BHYT trực tiếp từ bảng dbo.BaoHiem. */
    public static String checkTheBaoHiem(int patientId) {
        String sql = "SELECT TOP 1 soBaoHiem, mucHuong, ngayBatDau, ngayHetHan, maNoiDangKyKCB, noiDangKyKCB, dungTuyen, mienCungChiTra "
                + "FROM dbo.BaoHiem WHERE maBenhNhan = ? AND isDeleted = 0 ORDER BY ngayHetHan DESC, id DESC";
        try (var ketNoi = SqlConnection.getConnection();
             var lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, patientId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) {
                    return "Bệnh nhân chưa có thông tin thẻ BHYT trong hệ thống (đối tượng Thu phí).";
                }
                String soThe = safe(ketQuaTruyVan.getString("soBaoHiem"));
                int muc = ketQuaTruyVan.getInt("mucHuong");
                var tuNgay = ketQuaTruyVan.getDate("ngayBatDau");
                var denNgay = ketQuaTruyVan.getDate("ngayHetHan");
                String maNoi = safe(ketQuaTruyVan.getString("maNoiDangKyKCB"));
                String tenNoi = safe(ketQuaTruyVan.getString("noiDangKyKCB"));
                boolean dungTuyen = ketQuaTruyVan.getBoolean("dungTuyen");
                boolean hopLe = denNgay == null || !denNgay.toLocalDate().isBefore(java.time.LocalDate.now());
                return "KẾT QUẢ KIỂM TRA THẺ BHYT (CSDL NỘI BỘ)\n"
                        + "- Số thẻ BHYT: " + soThe + "\n"
                        + "- Mức hưởng: " + muc + "% (" + (dungTuyen ? "Đúng tuyến" : "Trái tuyến") + ")\n"
                        + "- Hiệu lực: " + (tuNgay != null ? tuNgay : "-") + " → " + (denNgay != null ? denNgay : "-") + "\n"
                        + "- Nơi ĐK KCB BĐ: " + maNoi + (tenNoi.isEmpty() ? "" : " - " + tenNoi) + "\n"
                        + "- Trạng thái: " + (hopLe ? "HỢP LỆ (Còn hạn sử dụng)" : "HẾT HẠN SỬ DỤNG");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Không tra cứu được thông tin thẻ BHYT: " + ex.getMessage(), ex);
        }
    }

    /** Hủy một dòng chi tiết hóa đơn (soft-delete) và đồng bộ lại tổng tiền hóa đơn. */
    public static void cancelDongHoaDon(int invoiceId, int lineId, int employeeId) {
        String memXoa = "UPDATE dbo.ChiTietHoaDon SET isDeleted = 1, deletedAt = SYSDATETIME(), deletedBy = ? "
                + "WHERE id = ? AND maHoaDon = ? AND isDeleted = 0";
        try (var ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try (var lenhTruyVan = ketNoi.prepareStatement(memXoa)) {
                lenhTruyVan.setInt(1, employeeId);
                lenhTruyVan.setInt(2, lineId);
                lenhTruyVan.setInt(3, invoiceId);
                if (lenhTruyVan.executeUpdate() == 0) throw new IllegalStateException("Không tìm thấy dòng dịch vụ cần hủy.");
            }
            recalculateTongTienHoaDon(ketNoi, invoiceId, employeeId);
            ketNoi.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không hủy được dòng dịch vụ: " + ex.getMessage(), ex);
        }
    }

    /** Áp dụng giảm giá theo phần trăm hoặc số tiền cho một dòng chi tiết hóa đơn. */
    public static void applyGiamGiaDongHoaDon(int invoiceId, int lineId, BigDecimal discountAmount, int employeeId) {
        if (discountAmount == null || discountAmount.signum() < 0)
            throw new IllegalArgumentException("Số tiền giảm giá không hợp lệ.");
        String capNhatDongChiTiet = "UPDATE dbo.ChiTietHoaDon "
                + "SET soTienMienGiam = ?, "
                + "    soTienBenhNhan = CASE WHEN (soLuong * donGia - ISNULL(soTienBHYT,0) - ?) < 0 THEN 0 ELSE (soLuong * donGia - ISNULL(soTienBHYT,0) - ?) END, "
                + "    updatedAt = SYSDATETIME(), updatedBy = ? "
                + "WHERE id = ? AND maHoaDon = ? AND isDeleted = 0";
        try (var ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try (var lenhTruyVan = ketNoi.prepareStatement(capNhatDongChiTiet)) {
                lenhTruyVan.setBigDecimal(1, discountAmount);
                lenhTruyVan.setBigDecimal(2, discountAmount);
                lenhTruyVan.setBigDecimal(3, discountAmount);
                lenhTruyVan.setInt(4, employeeId);
                lenhTruyVan.setInt(5, lineId);
                lenhTruyVan.setInt(6, invoiceId);
                if (lenhTruyVan.executeUpdate() == 0) throw new IllegalStateException("Không tìm thấy dòng dịch vụ cần giảm giá.");
            }
            recalculateTongTienHoaDon(ketNoi, invoiceId, employeeId);
            ketNoi.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không áp dụng được giảm giá: " + ex.getMessage(), ex);
        }
    }

    /** Thay đổi đơn giá dòng dịch vụ và đồng bộ lại tổng hóa đơn. */
    public static void updateGiaDongHoaDon(int invoiceId, int lineId, BigDecimal newPrice, int employeeId) {
        if (newPrice == null || newPrice.signum() < 0)
            throw new IllegalArgumentException("Đơn giá mới không hợp lệ.");
        String capNhatDongChiTiet = "UPDATE dbo.ChiTietHoaDon "
                + "SET donGia = ?, "
                + "    soTienBenhNhan = CASE WHEN (soLuong * ? - ISNULL(soTienBHYT,0) - ISNULL(soTienMienGiam,0)) < 0 THEN 0 "
                + "                          ELSE (soLuong * ? - ISNULL(soTienBHYT,0) - ISNULL(soTienMienGiam,0)) END, "
                + "    updatedAt = SYSDATETIME(), updatedBy = ? "
                + "WHERE id = ? AND maHoaDon = ? AND isDeleted = 0";
        try (var ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try (var lenhTruyVan = ketNoi.prepareStatement(capNhatDongChiTiet)) {
                lenhTruyVan.setBigDecimal(1, newPrice);
                lenhTruyVan.setBigDecimal(2, newPrice);
                lenhTruyVan.setBigDecimal(3, newPrice);
                lenhTruyVan.setInt(4, employeeId);
                lenhTruyVan.setInt(5, lineId);
                lenhTruyVan.setInt(6, invoiceId);
                if (lenhTruyVan.executeUpdate() == 0) throw new IllegalStateException("Không tìm thấy dòng dịch vụ cần đổi giá.");
            }
            recalculateTongTienHoaDon(ketNoi, invoiceId, employeeId);
            ketNoi.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không cập nhật được đơn giá: " + ex.getMessage(), ex);
        }
    }

    /** Tính toán lại tổng chi phí hóa đơn từ các dòng ChiTietHoaDon hiện hành. */
    public static void recalculateHoaDon(int invoiceId, int employeeId) {
        try (var ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            recalculateTongTienHoaDon(ketNoi, invoiceId, employeeId);
            ketNoi.commit();
        } catch (Exception ex) {
            throw new IllegalStateException("Không cập nhật lại được chi phí hóa đơn: " + ex.getMessage(), ex);
        }
    }

    /** Đọc lịch sử thao tác hóa đơn từ bảng dbo.NhatKyHeThong. */
    public static List<Object[]> getLichSuHoaDon(int invoiceId) {
        String sql = "SELECT TOP 50 createdAt, ISNULL(hanhDong, N''), ISNULL(moTa, N''), ISNULL(ketQua, N'SUCCESS') "
                + "FROM dbo.NhatKyHeThong "
                + "WHERE (bangTacDong = 'HoaDon' OR bangTacDong = 'ChiTietHoaDon' OR bangTacDong = 'PhieuThu') "
                + "  AND (idBanGhi = ? OR moTa LIKE ?) "
                + "ORDER BY createdAt DESC, id DESC";
        List<Object[]> cacDong = new ArrayList<>();
        try (var ketNoi = SqlConnection.getConnection();
             var lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, invoiceId);
            lenhTruyVan.setString(2, "%" + invoiceId + "%");
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    var ts = ketQuaTruyVan.getTimestamp(1);
                    cacDong.add(new Object[]{
                            ts != null ? ts.toLocalDateTime().toString().replace('T', ' ') : "",
                            ketQuaTruyVan.getString(2), ketQuaTruyVan.getString(3), ketQuaTruyVan.getString(4)
                    });
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Không tải được nhật ký lịch sử dịch vụ: " + ex.getMessage(), ex);
        }
        return cacDong;
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static void recalculateTongTienHoaDon(java.sql.Connection conn, int invoiceId, int employeeId) throws java.sql.SQLException {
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
        try (var lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            lenhTruyVan.setInt(2, invoiceId);
            lenhTruyVan.executeUpdate();
        }
    }
}
