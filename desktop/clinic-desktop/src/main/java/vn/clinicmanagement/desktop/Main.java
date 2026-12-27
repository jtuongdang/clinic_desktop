package vn.clinicmanagement.desktop;

import vn.clinicmanagement.desktop.modules.auth.DangNhapBieuMau;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.diagnostics.DevUiInspector;
import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import javax.swing.*;
import java.lang.reflect.InvocationTargetException;

/**
 * Điểm khởi chạy ứng dụng (Bootstrap Main Entry Point)
 */
public final class Main {
    private Main() {}

    // Điểm khởi chạy chính của ứng dụng
    public static void main(String[] args) {
        configureLookAndFeel("com.formdev.flatlaf.FlatLightLaf");

        // Áp font chuẩn lên mọi thành phần Swing SAU khi đã chọn Look and Feel
        UngDungPhongChu.installGlobally();

        // Kích hoạt phím tắt Dev UI Inspector (Ctrl+Shift+I / Cmd+Shift+I / F12)
        DevUiInspector.installGlobally();

        CoSoDuLieuDiCuChay.runMigrations();
        SqlConnection.enableDesktopPool();
        Runtime.getRuntime().addShutdownHook(new Thread(SqlConnection::closeDesktopPool, "desktop-db-close"));

        // Khởi chạy cửa sổ đăng nhập trên Swing Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            DangNhapBieuMau dangNhapBieuMau = new DangNhapBieuMau();
            dangNhapBieuMau.setVisible(true);
        });
    }

    // Cấu hình giao diện và hiển thị
    static void configureLookAndFeel(String flatLafClassName) {
        try {
            Class<?> lopGiaoDienFlatLaf = Class.forName(flatLafClassName);
            lopGiaoDienFlatLaf.getMethod("setup").invoke(null);
        } catch (InvocationTargetException setupFailure) {
            if (setupFailure.getCause() instanceof Error loiNghiemTrong) {
                throw loiNghiemTrong;
            }
            installSystemLookAndFeel();
        } catch (ReflectiveOperationException | NoClassDefFoundError unavailableFlatLaf) {
            installSystemLookAndFeel();
        }
    }

    // Cài đặt hệ thống giao diện và hiển thị
    private static void installSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
    }
}
