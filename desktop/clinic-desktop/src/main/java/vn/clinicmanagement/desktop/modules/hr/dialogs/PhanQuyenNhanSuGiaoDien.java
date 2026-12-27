package vn.clinicmanagement.desktop.modules.hr.dialogs;

import java.awt.Component;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

final class PhanQuyenNhanSuGiaoDien {
    private PhanQuyenNhanSuGiaoDien() {}

    private static final Map<String, String> MODULES = Map.ofEntries(
            Map.entry("TRANG_CHU", "Trang chủ"), Map.entry("DANH_MUC", "Danh mục"),
            Map.entry("HE_THONG", "Hệ thống"), Map.entry("BENH_NHAN", "Người bệnh"),
            Map.entry("TIEP_DON", "Tiếp đón"), Map.entry("LICH_HEN", "Lịch hẹn"),
            Map.entry("BENH_AN_DIEN_TU", "Bệnh án điện tử"), Map.entry("CAN_LAM_SANG", "Cận lâm sàng"),
            Map.entry("DON_THUOC", "Đơn thuốc"), Map.entry("KHO", "Kho và tủ trực"),
            Map.entry("VIEN_PHI", "Viện phí"), Map.entry("NHAN_SU", "Nhân sự"),
            Map.entry("BAO_CAO", "Báo cáo"), Map.entry("TIEN_SU_BENH", "Tiền sử bệnh"),
            Map.entry("KIEM_TOAN", "Kiểm toán"));
    private static final Map<String, String> ROLES = Map.of(
            "ADMIN", "Quản trị hệ thống", "DOCTOR", "Bác sĩ", "RECEPTIONIST", "Nhân viên tiếp đón",
            "CASHIER", "Thu ngân", "PHARMACIST", "Dược sĩ", "LAB_TECH", "Kỹ thuật viên xét nghiệm");

    static String module(String code) { return MODULES.getOrDefault(code, code); }
    static String role(String code, String fallback) { return ROLES.getOrDefault(code, fallback); }
    static String scope(String code) {
        try { return PhamViDuLieu.valueOf(code).getDescription(); }
        catch (RuntimeException ex) { return code; }
    }
    static String message(Throwable ex) {
        while (ex.getCause() != null && (ex instanceof java.util.concurrent.ExecutionException
                || ex instanceof java.util.concurrent.CompletionException)) ex = ex.getCause();
        return ex.getMessage() == null ? "Không thực hiện được thao tác." : ex.getMessage();
    }
    static String reason(Component parent) {
        String value = JOptionPane.showInputDialog(parent, "Nhập lý do thay đổi (tối đa 500 ký tự)", "Lý do thay đổi",
                JOptionPane.QUESTION_MESSAGE);
        if (value == null) return null;
        if (value.isBlank() || value.trim().length() > 500) {
            JOptionPane.showMessageDialog(parent, "Lý do cần từ 1 đến 500 ký tự.", "Thông tin", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return value.trim();
    }
    static <T> void background(Component parent, Callable<T> action, Consumer<T> success, Runnable finish) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return action.call(); }
            @Override protected void done() {
                try { success.accept(get()); }
                catch (Exception ex) {
                    JOptionPane.showMessageDialog(parent, message(ex), "Không thực hiện được", JOptionPane.ERROR_MESSAGE);
                } finally { if (finish != null) finish.run(); }
            }
        }.execute();
    }
}
