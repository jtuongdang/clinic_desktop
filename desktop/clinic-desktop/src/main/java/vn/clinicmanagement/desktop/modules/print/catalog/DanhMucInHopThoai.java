package vn.clinicmanagement.desktop.modules.print.catalog;

import vn.clinicmanagement.desktop.core.print.PhieuInBangNhieuTrangBoCuc;
import vn.clinicmanagement.desktop.core.print.PhieuInBangNhieuTrangBoCuc.TablePrintSpec;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình xem trước và in danh mục dùng chung khung in bảng nhiều trang (A4/A5, dọc/ngang, PDF).
 */
public final class DanhMucInHopThoai extends JDialog {

    private record PrintTemplate(
            String reportTitle,
            String formCode,
            String leftSigner,
            String rightSigner,
            String[] columns,
            int[] widths,
            int[] alignments) {}

    // Xử lý mẫu kết quả cho
    private static PrintTemplate templateFor(int categoryIndex) {
        return switch (categoryIndex) {
            case 0 -> new PrintTemplate(
                    "DANH MỤC MÃ BỆNH ICD-10 THEO BỘ Y TẾ",
                    "Mẫu: DM-ICD10",
                    "Người lập danh mục",
                    "Trưởng phòng Kế hoạch Tổng hợp",
                    new String[]{"STT", "Mã ICD-10", "Tên Bệnh Theo BYT", "Nhóm / Mô Tả", "Trạng Thái"},
                    new int[]{46, 86, 270, 220, 88},
                    new int[]{SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.CENTER});
            case 1 -> new PrintTemplate(
                    "BẢNG GIÁ DỊCH VỤ KỸ THUẬT VÀ VIỆN PHÍ",
                    "Mẫu: DM-DVKT",
                    "Người lập bảng giá",
                    "Trưởng phòng Tài chính Kế toán",
                    new String[]{"STT", "Mã Dịch Vụ", "Tên Dịch Vụ Kỹ Thuật", "Loại Dịch Vụ", "Đơn Giá (VNĐ)", "Giá BHYT (VNĐ)", "Trạng Thái"},
                    new int[]{42, 95, 220, 120, 95, 95, 80},
                    new int[]{SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.RIGHT, SwingConstants.RIGHT, SwingConstants.CENTER});
            case 2 -> new PrintTemplate(
                    "DANH MỤC THUỐC VÀ VẬT TƯ Y TẾ",
                    "Mẫu: DM-DUOC",
                    "Người lập danh mục",
                    "Trưởng khoa Dược",
                    new String[]{"STT", "Mã Thuốc", "Tên Thuốc / Mặt Hàng", "Hoạt Chất", "Hàm Lượng", "Đơn Vị", "Giá Bán (VNĐ)", "Trạng Thái"},
                    new int[]{38, 78, 180, 130, 78, 62, 90, 76},
                    new int[]{SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.RIGHT, SwingConstants.CENTER});
            default -> new PrintTemplate(
                    "DANH MỤC PHÒNG KHÁM VÀ KHOA CHUYÊN MÔN",
                    "Mẫu: DM-PHONG",
                    "Người lập danh mục",
                    "Trưởng phòng Tổ chức Hành chính",
                    new String[]{"STT", "Mã Phòng", "Tên Phòng Khám", "Tên Khoa", "Vị Trí", "Trạng Thái"},
                    new int[]{44, 80, 200, 165, 135, 86},
                    new int[]{SwingConstants.CENTER, SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.CENTER});
        };
    }

    public DanhMucInHopThoai(Window owner, int categoryIndex, String categoryName, String keyword, List<Object[]> rows) {
        super(owner, "In Danh Mục - " + categoryName, ModalityType.APPLICATION_MODAL);
        PrintTemplate mau = templateFor(categoryIndex);
        String kw = keyword == null ? "" : keyword.trim();

        List<Object[]> cacDongDaDanhSo = new ArrayList<>();
        int stt = 1;
        if (rows != null) {
            for (Object[] r : rows) {
                Object[] dongChiTiet = new Object[mau.columns().length];
                dongChiTiet[0] = stt++;
                for (int i = 0; i < Math.min(r.length, dongChiTiet.length - 1); i++) {
                    dongChiTiet[i + 1] = r[i];
                }
                cacDongDaDanhSo.add(dongChiTiet);
            }
        }

        String tieuDePhu = "Tổng số bản ghi: " + cacDongDaDanhSo.size()
                + (kw.isBlank() ? "" : " | Lọc theo từ khóa: \"" + kw + "\"");
        TablePrintSpec tieuChuan = new TablePrintSpec(
                mau.reportTitle(),
                tieuDePhu,
                mau.formCode(),
                categoryName,
                mau.leftSigner(),
                mau.rightSigner(),
                mau.columns(),
                mau.widths(),
                mau.alignments(),
                cacDongDaDanhSo,
                mau.formCode().replace("Mẫu: ", "").toLowerCase());

        PhieuInBangNhieuTrangBoCuc cmpInDanhMucInNoiDung = new PhieuInBangNhieuTrangBoCuc(tieuChuan, this::dispose);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        if (!GraphicsEnvironment.isHeadless()) {
            setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        } else {
            setSize(1200, 800);
        }
        setContentPane(cmpInDanhMucInNoiDung);
        PhieuInBangNhieuTrangBoCuc.installDialogShortcuts(this, cmpInDanhMucInNoiDung);
    }
}
