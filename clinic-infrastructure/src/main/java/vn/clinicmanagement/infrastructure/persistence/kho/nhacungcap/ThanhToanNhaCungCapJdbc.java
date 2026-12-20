package vn.clinicmanagement.infrastructure.persistence.kho.nhacungcap;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.kho.KiemTraQuyenKho;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.SupplierPayment;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;
import vn.clinicmanagement.infrastructure.persistence.jdbc.SqlStringUtils;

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
    private static final DateTimeFormatter THOI_GIAN_MA = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");
    private final KiemTraQuyenKho quyenKho;
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    ThanhToanNhaCungCapJdbc(JdbcConnectionProvider connections, ITransactionBoundary transactions, KiemTraQuyenKho authorization) {
        this.quyenKho = authorization;
        this.nguonKetNoiThanhVien = connections;
        this.quanLyGiaoDichThanhVien = transactions;
    }

    List<SupplierPayment> getDanhSachKhoanThanhToan(String receiptCode, PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.XEM) || receiptCode == null || receiptCode.isBlank()) {
            return List.of();
        }
        String sql = "SELECT t.id, t.soPhieuChi, t.loaiPhieu, t.ngayThanhToan, t.soTien, t.ghiChu, t.trangThai "
                + "FROM ThanhToanPhieuNhap t "
                + "JOIN PhieuNhapKho p ON p.id = t.maPhieuNhap "
                + "JOIN Kho k ON k.id = p.maKho "
                + "WHERE p.soPhieuNhap = ? AND k.maCoSo = ? AND p.isDeleted = 0 AND t.isDeleted = 0 "
                + "ORDER BY t.id DESC";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, receiptCode.trim());
            lenhTruyVan.setInt(2, auth.idCoSo());
            List<SupplierPayment> ketQua = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Timestamp ts = ketQuaTruyVan.getTimestamp("ngayThanhToan");
                    ketQua.add(new SupplierPayment(
                            ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "soPhieuChi"), text(ketQuaTruyVan, "loaiPhieu"),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            money(ketQuaTruyVan, "soTien"), text(ketQuaTruyVan, "ghiChu"), text(ketQuaTruyVan, "trangThai")));
                }
            }
            return List.copyOf(ketQua);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được lịch sử thanh toán phiếu nhập.", ex);
        }
    }

    KetQua<SupplierPayment> addKhoanThanhToan(String receiptCode, String paymentType, BigDecimal amount,
                                       String note, PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.GHI_NHAN_THANH_TOAN)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền thanh toán hóa đơn nhập kho.");
        }
        if (receiptCode == null || receiptCode.isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Vui lòng Lưu Tạm hoặc Nhập Kho trước khi thanh toán.");
        }
        if (amount == null || amount.signum() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Số tiền thanh toán phải lớn hơn 0.");
        }
        String loai = paymentType != null && !paymentType.isBlank() ? trimTo(paymentType, 50) : "Tiền mặt";
        String ghiChuDaLamSach = trimTo(note, 500);
        String ma = "PCNCC-" + LocalDateTime.now().format(THOI_GIAN_MA);

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                int maPhieuThu;
                BigDecimal tongHoaDon;
                String sqlTim = "SELECT p.id, p.tongTien FROM PhieuNhapKho p WITH (UPDLOCK, HOLDLOCK) "
                        + "JOIN Kho k ON k.id = p.maKho "
                        + "WHERE p.soPhieuNhap = ? AND k.maCoSo = ? AND p.isDeleted = 0";
                try (var lenhTruyVan = c.prepareStatement(sqlTim)) {
                    lenhTruyVan.setString(1, receiptCode.trim());
                    lenhTruyVan.setInt(2, auth.idCoSo());
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (!ketQuaTruyVan.next()) {
                            return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu nhập " + receiptCode.trim() + ".");
                        }
                        maPhieuThu = ketQuaTruyVan.getInt(1);
                        tongHoaDon = ketQuaTruyVan.getBigDecimal(2) != null ? ketQuaTruyVan.getBigDecimal(2) : BigDecimal.ZERO;
                    }
                }

                BigDecimal daDaTra = BigDecimal.ZERO;
                String sqlTong = "SELECT ISNULL(SUM(soTien), 0) FROM ThanhToanPhieuNhap "
                        + "WHERE maPhieuNhap = ? AND isDeleted = 0 AND trangThai = 'HOAT_DONG'";
                try (var lenhTruyVan = c.prepareStatement(sqlTong)) {
                    lenhTruyVan.setInt(1, maPhieuThu);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next() && ketQuaTruyVan.getBigDecimal(1) != null) daDaTra = ketQuaTruyVan.getBigDecimal(1);
                    }
                }
                BigDecimal remaining = tongHoaDon.subtract(daDaTra);
                if (amount.compareTo(remaining) > 0) {
                    return KetQua.failure("OVERPAYMENT",
                            "Số tiền thanh toán vượt quá công nợ còn lại (" + remaining.stripTrailingZeros().toPlainString() + "đ).");
                }

                String sqlChen = "INSERT INTO ThanhToanPhieuNhap (maPhieuNhap, soPhieuChi, loaiPhieu, soTien, ghiChu, createdBy) "
                        + "OUTPUT INSERTED.id, INSERTED.ngayThanhToan VALUES (?, ?, ?, ?, ?, ?)";
                try (var lenhTruyVan = c.prepareStatement(sqlChen)) {
                    lenhTruyVan.setInt(1, maPhieuThu);
                    lenhTruyVan.setString(2, ma);
                    lenhTruyVan.setString(3, loai);
                    lenhTruyVan.setBigDecimal(4, amount);
                    lenhTruyVan.setString(5, ghiChuDaLamSach);
                    lenhTruyVan.setInt(6, auth.idNhanVien());
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            Timestamp ts = ketQuaTruyVan.getTimestamp(2);
                            return KetQua.success(new SupplierPayment(
                                    ketQuaTruyVan.getInt(1), ma, loai,
                                    ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                                    amount, ghiChuDaLamSach, "HOAT_DONG"));
                        }
                    }
                }
                return KetQua.failure("SAVE_FAILED", "Không lưu được phiếu thanh toán.");
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể lưu thanh toán hóa đơn nhập kho.", ex);
            }
        });
    }

    KetQua<Void> cancelKhoanThanhToan(int paymentId, PhanQuyenNguCanh auth) {
        if (!quyenKho.duocPhep(auth, HanhDongQuyen.DAO_GIAO_DICH)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền hủy phiếu thanh toán.");
        }
        if (paymentId <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Vui lòng chọn phiếu thanh toán cần hủy.");
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                String sql = "UPDATE t SET t.trangThai = 'DA_HUY', t.updatedAt = SYSDATETIME(), t.updatedBy = ? "
                        + "FROM ThanhToanPhieuNhap t "
                        + "JOIN PhieuNhapKho p ON p.id = t.maPhieuNhap "
                        + "JOIN Kho k ON k.id = p.maKho "
                        + "WHERE t.id = ? AND k.maCoSo = ? AND t.isDeleted = 0 AND t.trangThai = 'HOAT_DONG'";
                try (var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, auth.idNhanVien());
                    lenhTruyVan.setInt(2, paymentId);
                    lenhTruyVan.setInt(3, auth.idCoSo());
                    if (lenhTruyVan.executeUpdate() != 1) {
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
        return ResultSetReader.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.money(rs, col);
    }

    private static String trimTo(String s, int max) {
        return SqlStringUtils.trimTo(s, max);
    }
}
