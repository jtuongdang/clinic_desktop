package vn.clinicmanagement.desktop.core.config;

import java.awt.*;

public final class GiaoDienHangSo {
    private GiaoDienHangSo() {}

    // Primary Colors
    public static final Color MAU_CHINH = new Color(24, 119, 242);
    public static final Color MAU_XANH_NGOC_DAM = new Color(30, 107, 137);
    public static final Color MAU_XANH_NGOC_NHAT = new Color(42, 135, 168);
    public static final Color MAU_THE_HOAT_DONG = new Color(21, 101, 192);

    // Background Colors
    public static final Color MAU_NEN_GOC = new Color(238, 240, 243);
    public static final Color MAU_NEN_THANH_CONG_CU = new Color(243, 244, 246);
    public static final Color TRANG_THAI_MAU_NEN = new Color(241, 243, 246);
    public static final Color BANG_DIEU_KHIEN_MAU_NEN = new Color(248, 249, 251);
    public static final Color MAU_MAU_NEN_XAM = BANG_DIEU_KHIEN_MAU_NEN;
    public static final Color MAU_TRINH_DON_MAU_NEN = MAU_NEN_THANH_CONG_CU;
    public static final Color MAU_THE_THANH_MAU_NEN = new Color(225, 232, 240);

    // Borders
    public static final Color VIEN_DAU_PHAN_CACH = new Color(195, 202, 211);
    public static final Color VIEN_LUOI = new Color(225, 230, 235);
    public static final Color MAU_VIEN_THANH_VIEN = VIEN_DAU_PHAN_CACH;

    // Fonts: dùng AppFonts làm nguồn duy nhất. FONT_TITLE/FONT_SUBTITLE là chữ banner dạng serif (logo) nên giữ riêng.
    public static final Font TIEU_DE_KIEU_CHU = new Font("Times New Roman", Font.BOLD, 22);
    public static final Font KIEU_CHU_TIEU_DE_PHU = new Font("Times New Roman", Font.ITALIC, 14);
    public static final Font KIEU_CHU_MUC = UngDungPhongChu.MUC;
    public static final Font KIEU_CHU_THUONG = UngDungPhongChu.THAN;
    public static final Font KIEU_CHU_DAM = UngDungPhongChu.THAN_DAM;
    public static final Font KIEU_CHU_NHO = UngDungPhongChu.NHO;
}
