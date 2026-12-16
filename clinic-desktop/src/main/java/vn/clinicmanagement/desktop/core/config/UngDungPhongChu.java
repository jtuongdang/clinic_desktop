package vn.clinicmanagement.desktop.core.config;

import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;

/**
 * Hệ thống chữ DUY NHẤT của toàn ứng dụng.
 *
 * Quy chuẩn phần mềm:
 * - Nhãn (label), nội dung bảng, menu   : 13 thường
 * - Giá trị dữ liệu, tên bệnh nhân, tab : 13 ĐẬM
 * - Tiêu đề cột bảng, tiêu đề nhóm      : 13 ĐẬM
 * - Tiêu đề phân hệ / banner bệnh nhân  : 15 ĐẬM
 * - Tiêu đề lớn (đăng nhập, trang chủ)  : 18 ĐẬM
 * - Chữ phụ (mã BN dưới tên, thanh trạng thái): 12 thường
 *
 * Mọi nơi trong code CHỈ được dùng các hằng số bên dưới, không tự tạo new Font(...).
 * Muốn đổi cỡ chữ toàn hệ thống chỉ cần sửa các hằng số / FONT_SCALE tại đây.
 */
public final class UngDungPhongChu {
    private UngDungPhongChu() {}

    /** Hệ số phóng chữ toàn hệ thống (1.0 = chuẩn). Ví dụ 1.15 cho màn hình độ phân giải cao. */
    private static final float FONT_SCALE = 1.0f;

    /** Ưu tiên Segoe UI (Windows); nếu máy không có thì dùng Tahoma (giống EHC) rồi tới Arial. */
    public static final String FAMILY = resolveFamily("Segoe UI", "Arial", "Tahoma", Font.SANS_SERIF);
    /** Font chuẩn cho nội dung giấy in phiếu y tế và báo cáo. */
    public static final String PRINT_FAMILY = resolveFamily("Times New Roman", Font.SERIF);

    public static final Font BODY          = make(Font.PLAIN, 13);
    public static final Font BODY_BOLD     = make(Font.BOLD, 13);
    public static final Font SMALL         = make(Font.PLAIN, 12);
    public static final Font SMALL_BOLD    = make(Font.BOLD, 12);
    public static final Font TINY          = make(Font.PLAIN, 11);
    public static final Font SECTION       = make(Font.BOLD, 15);
    public static final Font HEADER        = make(Font.BOLD, 18);
    public static final Font PHIEU_IN_NUT  = printFont(Font.PLAIN, 18);
    public static final Font ICON          = make(Font.PLAIN, 14);

    /** Chữ hẹp theo mẫu tiếp đón, độc lập với kiểu chữ của các phân hệ khác. */
    public static final Font TIEP_DON = BODY.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(0.88, 1.0));
    public static final Font TIEP_DON_BOLD = BODY_BOLD.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(0.88, 1.0));

    /** Typography chuẩn phân hệ Xét Nghiệm & Lấy Mẫu (đồng bộ 12-17pt với Khám Bệnh / Thu Ngân / Nhà Thuốc). */
    public static final Font XET_NGHIEM_HEADER = make(Font.BOLD, 12);
    public static final Font XET_NGHIEM = make(Font.PLAIN, 13);
    public static final Font XET_NGHIEM_BOLD = make(Font.BOLD, 13);
    public static final Font LAY_MAU = make(Font.PLAIN, 13);
    public static final Font LAY_MAU_CAPTION = make(Font.PLAIN, 12);
    public static final Font LAY_MAU_BOLD = make(Font.BOLD, 13);
    public static final Font LAY_MAU_BANNER = make(Font.BOLD, 14);
    public static final Font LAY_MAU_BARCODE = make(Font.BOLD, 17);

    /** Treatment-sheet reference typography, measured on an 844px-wide paper. */
    public static final Font TO_DIEU_TRI_UI = make(Font.PLAIN, 18);
    public static final Font TO_DIEU_TRI_TOOL = make(Font.PLAIN, 16);
    public static final Font TO_DIEU_TRI_BUTTON = make(Font.PLAIN, 20);
    public static final Font TO_DIEU_TRI_BANNER = make(Font.BOLD, 18);
    public static final Font TO_DIEU_TRI_TEXT = printFont(Font.PLAIN, 18);
    public static final Font TO_DIEU_TRI_BOLD = printFont(Font.BOLD, 18);
    public static final Font TO_DIEU_TRI_ITALIC = printFont(Font.BOLD | Font.ITALIC, 18);
    public static final Font TO_DIEU_TRI_TITLE = printFont(Font.BOLD, 28);
    public static final Font TO_DIEU_TRI_AGENCY = printFont(Font.BOLD, 20);

    /** CLS paper typography at the 858px reference width. */
    public static final Font CLS_TEXT = printFont(Font.PLAIN, 20);
    public static final Font CLS_BOLD = printFont(Font.BOLD, 20);
    public static final Font CLS_ITALIC = printFont(Font.BOLD | Font.ITALIC, 20);
    public static final Font CLS_TITLE = printFont(Font.BOLD, 22);

    /** Examination billing viewer at the 1586px reference width. */
    public static final Font THANH_TOAN = make(Font.PLAIN, 15);
    public static final Font THANH_TOAN_BOLD = make(Font.BOLD, 15);
    public static final Font THANH_TOAN_BANNER = make(Font.BOLD, 17);
    public static final Font THANH_TOAN_TIEN = make(Font.PLAIN, 19);
    public static final Font THANH_TOAN_MENU = make(Font.PLAIN, 15);
    public static final Font THANH_TOAN_COT = make(Font.PLAIN, 14);

    /** Report catalog typography at the 1586px reference width. */
    public static final Font BAO_CAO_LUU_THU_TU = make(Font.PLAIN, 14);
    public static final Font BAO_CAO_DANH_MUC = make(Font.PLAIN, 16);
    public static final Font BAO_CAO_DANH_MUC_BOLD = make(Font.BOLD, 17);

    /** Service-list typography at the 1586px reference width. */
    public static final Font DICH_VU_DANH_MUC = make(Font.PLAIN, 18);
    public static final Font DICH_VU_DANH_MUC_BOLD = make(Font.BOLD, 18);
    public static final Font DICH_VU_TIEU_DE = DICH_VU_DANH_MUC.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(0.90, 1.0));
    public static final Font DICH_VU_CONG_CU = make(Font.PLAIN, 17);
    public static final Font DICH_VU_CAU_HINH = make(Font.PLAIN, 17);
    public static final Font DICH_VU_CAU_HINH_BOLD = make(Font.BOLD, 17);

    /** Tủ trực vật tư (đồng bộ 12-14pt với các phân hệ Nhà Thuốc / Thu Ngân / Khám Bệnh). */
    public static final Font TU_TRUC = make(Font.PLAIN, 13);
    public static final Font TU_TRUC_DU_LIEU = make(Font.PLAIN, 13);
    public static final Font TU_TRUC_BOLD = make(Font.BOLD, 13);
    public static final Font TU_TRUC_TEN_TU = make(Font.BOLD, 14);
    public static final Font TU_TRUC_MENU = make(Font.PLAIN, 12);
    public static final Font TU_TRUC_MENU_NHOM = make(Font.BOLD, 12);

    // In phông chữ
    public static Font printFont(int style, int size) {
        return new Font(PRINT_FAMILY, style, size);
    }

    // Tạo dữ liệu giao diện
    private static Font make(int style, int size) {
        return new Font(FAMILY, style, Math.round(size * FONT_SCALE));
    }

    // Xác định họ phông chữ
    private static String resolveFamily(String... candidates) {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String c : candidates) {
            if (installed.contains(c)) return c;
        }
        return Font.SANS_SERIF;
    }

    /**
     * Áp font chuẩn lên MỌI thành phần Swing (JLabel, JButton, JTable, JTabbedPane, JComboBox...).
     * Phải gọi một lần trước khi tạo bất kỳ cửa sổ nào.
     */
    public static void installGlobally() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (key instanceof String && ((String) key).endsWith(".font")) {
                String k = (String) key;
                Font target = BODY;
                if (k.startsWith("TableHeader") || k.startsWith("TitledBorder")) target = BODY_BOLD;
                UIManager.put(key, new FontUIResource(target));
            }
        }
        UIManager.put("defaultFont", new FontUIResource(BODY));
        BoGoTiengVietHoTro.installGlobally();
    }
}
