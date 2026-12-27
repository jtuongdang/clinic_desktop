package vn.clinicmanagement.infrastructure.persistence.dicu;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * ============================================================================
 * TIỆN ÍCH DỌN DẸP / RESET DỮ LIỆU GIAO DỊCH TEST TRONG CƠ SỞ DỮ LIỆU
 * ============================================================================
 * 
 * Chức năng:
 * 1. Xóa toàn bộ dữ liệu phát sinh (Bệnh nhân, Lượt khám, Đơn thuốc, Viện phí,
 *    Cận lâm sàng, Hóa đơn, Lịch hẹn, Chấm công, Bảng lương, Nhật ký...).
 * 2. Bảo toàn 100% dữ liệu danh mục & tài khoản hệ thống (NhanVien, PhongKham,
 *    DanhMucDichVu, Item, Kho, ThamSoHeThong, MaTranPhanQuyen...).
 * 3. Hỗ trợ chạy trực tiếp qua hàm main() hoặc qua script shell.
 */
public class CoSoDuLieuResetCongCu {

    private static final String[] THUOC_GIAO_DICH_CAC_BANG = {
            "ChiTietHoaDon", "PhieuThu", "HoaDon", "CongNoBenhNhan",
            "ChiTietDonThuoc", "DonThuoc",
            "ChiTietKetQuaXetNghiem", "ChiDinhDichVu",
            "SinhHieu", "ChanDoan",
            "LichHen", "LuotKham",
            "TienSuBenh", "BaoHiem", "BenhNhanCoSo", "BenhNhan",
            "InventoryTransaction", "ChiTietXuatKho", "PhieuXuatKho", "ChiTietNhapKho", "PhieuNhapKho",
            "BangLuong", "KyLuong", "ChamCong", "LichLamViec",
            "NhatKyHoSoBenhAn", "NhatKyHeThong"
    };

    private static final String[] DANH_MUC_CAC_BANG = {
            "CoSo", "Khoa", "PhongKham",
            "VaiTro", "ChucVu", "NhanVien", "NhanVienVaiTro", "NhanVienKhoa", "PhanQuyenCoSo",
            "ICD", "DanhMucDichVu", "Item", "Kho", "ThamSoHeThong", "MaTranPhanQuyen"
    };

    public static boolean resetTransactionalData() {
        return resetTransactionalData(SqlConnection::getConnection);
    }

    @FunctionalInterface
    interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    public static boolean resetTransactionalData(ConnectionSupplier connectionSupplier) {
        System.out.println("=================================================================");
        System.out.println(" BẮT ĐẦU DỌN DẸP DỮ LIỆU GIAO DỊCH TEST TRONG CƠ SỞ DỮ LIỆU");
        System.out.println("=================================================================");

        try (Connection ketNoi = connectionSupplier.get()) {
            ketNoi.setAutoCommit(false);

            // Đọc và chạy script SQL xóa sạch dữ liệu
            String noiDungKichBan = loadScriptContent();
            if (noiDungKichBan == null || noiDungKichBan.trim().isEmpty()) {
                System.err.println(" Không tìm thấy nội dung script: scripts/sql-phu/clear_all_transaction_data.sql");
                ketNoi.rollback();
                return false;
            }

            List<String> batches = SQLMayChuLoTach.split(noiDungKichBan);
            try (Statement stmt = ketNoi.createStatement()) {
                for (String lo : batches) {
                    if (!lo.trim().isEmpty()) {
                        stmt.execute(lo);
                    }
                }
            }

            ketNoi.commit();
            ketNoi.setAutoCommit(true);

            // Báo cáo số lượng dòng còn lại sau khi reset
            printVerificationReport(ketNoi);

            System.out.println("=================================================================");
            System.out.println(" Hoàn tất dọn dẹp dữ liệu giao dịch test.");
            System.out.println("=================================================================");
            return true;

        } catch (Exception ex) {
            System.err.println(" DỌN DẸP DỮ LIỆU THẤT BẠI: " + ex.getMessage());
            return false;
        }
    }

    private static void printVerificationReport(Connection conn) {
        System.out.println("\n--- BÁO CÁO KIỂM TRA BẢO TOÀN DANH MỤC HỆ THỐNG ---");
        for (String bang : DANH_MUC_CAC_BANG) {
            int soLuong = countTableRows(conn, bang);
            if (soLuong >= 0) {
                System.out.printf("  - Danh muc [%-18s]: %3d ban ghi%n", bang, soLuong);
            }
        }

        System.out.println("\n--- Kiem tra du lieu giao dich da xoa ---");
        for (String bang : THUOC_GIAO_DICH_CAC_BANG) {
            int soLuong = countTableRows(conn, bang);
            if (soLuong >= 0) {
                System.out.printf("  - Giao dich [%-22s]: %3d ban ghi%n", bang, soLuong);
            }
        }
        System.out.println();
    }

    private static int countTableRows(Connection conn, String tableName) {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Statement stmt = conn.createStatement();
             ResultSet ketQuaTruyVan = stmt.executeQuery(sql)) {
            if (ketQuaTruyVan.next()) {
                return ketQuaTruyVan.getInt(1);
            }
        } catch (SQLException ignored) {
            // Bảng có thể chưa tồn tại trong schema hiện tại
        }
        return -1;
    }

    private static String loadScriptContent() {
        Path[] cacUngVien = new Path[]{
                Paths.get("scripts/sql-phu/clear_all_transaction_data.sql"),
                Paths.get("desktop/scripts/sql-phu/clear_all_transaction_data.sql"),
                Paths.get("../scripts/sql-phu/clear_all_transaction_data.sql"),
                Paths.get(System.getProperty("user.dir", "."), "scripts/sql-phu/clear_all_transaction_data.sql")
        };
        for (Path duongDan : cacUngVien) {
            if (Files.exists(duongDan)) {
                try {
                    return Files.readString(duongDan, StandardCharsets.UTF_8);
                } catch (Exception ignored) {}
            }
        }
        return null;
    }

    public static void main(String[] args) {
        boolean thanhCong = resetTransactionalData();
        System.exit(thanhCong ? 0 : 1);
    }
}
