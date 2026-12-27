package vn.clinicmanagement.desktop.core.base;

import javax.swing.*;
import java.awt.*;

/**
 * Lớp trừu tượng cơ sở cho toàn bộ các Form / Panel trong hệ thống.
 * Chuẩn hóa vòng đời (Lifecycle) khi mở, đóng, ẩn, hiện và tải dữ liệu.
 */
public abstract class CoSoManHinhDesktop extends JPanel {
    private final String khoaKhungHienThi;
    private final String tieuDeKhungHienThi;
    private final String bieuTuongCamXuc;

    protected CoSoManHinhDesktop(String viewKey, String viewTitle, String iconEmoji) {
        this.khoaKhungHienThi = viewKey;
        this.tieuDeKhungHienThi = viewTitle;
        this.bieuTuongCamXuc = iconEmoji;
        setLayout(new BorderLayout());
    }

    // Lấy khung hiển thị khóa
    public String getViewKey() { return khoaKhungHienThi; }
    // Lấy khung hiển thị tiêu đề
    public String getViewTitle() { return tieuDeKhungHienThi; }
    // Lấy biểu tượng emoji
    public String getIconEmoji() { return bieuTuongCamXuc; }

    /**
     * Được gọi khi form bắt đầu hiển thị lên màn hình.
     */
    public void onShow() {
        refreshData();
    }

    /**
     * Được gọi khi form bị ẩn đi hoặc người dùng chuyển tab khác.
     */
    public void onHide() {}

    /**
     * Tải mới dữ liệu nghiệp vụ của form.
     */
    public abstract void refreshData();

    /**
     * Kiểm tra có thể đóng tab an toàn không (ví dụ: cảnh báo chưa lưu dữ liệu).
     */
    public boolean canClose() {
        return true;
    }
}
