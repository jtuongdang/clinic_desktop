package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Tiện ích dùng chung cho các panel con trong phân hệ Quản Lý Nhân Sự.
 */
public final class NhanSuBangHoTro {
    public static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    public static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");

    public enum ViewSection {
        ALL_EMPLOYEES("Danh Sách Nhân Viên"),
        ACTIVE_EMPLOYEES("Đang Hoạt Động"),
        LOCKED_EMPLOYEES("Đã Khóa"),
        SCHEDULES("Lịch Làm Việc / Ca Trực"),
        ATTENDANCE("Bảng Chấm Công Tháng"),
        PAYROLL("Kỳ Lương & Bảng Lương");

        public final String nhanThanhVien;

        ViewSection(String label) {
            this.nhanThanhVien = label;
        }

        // Chuyển đối tượng thành chuỗi hiển thị
        @Override
        public String toString() {
            return nhanThanhVien;
        }
    }

    private NhanSuBangHoTro() {}

    // Thêm menu mục
    public static void addMenuItem(JPopupMenu pumNhanSuBangTrinhDon, String title, Runnable action) {
        JMenuItem mniNhanSuBangPhanTu = new JMenuItem(title);
        mniNhanSuBangPhanTu.setFont(UngDungPhongChu.THAN);
        mniNhanSuBangPhanTu.addActionListener(e -> action.run());
        pumNhanSuBangTrinhDon.add(mniNhanSuBangPhanTu);
    }

    // Cuộn tới của
    public static JScrollPane scrollOf(JTable tblNhanSuBangDanhSach2) {
        JScrollPane scrNhanSuBangVungCuon = new JScrollPane(tblNhanSuBangDanhSach2);
        scrNhanSuBangVungCuon.setBorder(BorderFactory.createEmptyBorder());
        scrNhanSuBangVungCuon.getViewport().setBackground(Color.WHITE);
        return scrNhanSuBangVungCuon;
    }

    // Đọc chỉ mô hình dữ liệu
    public static DefaultTableModel readOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    // Tạo styled bảng
    public static JTable createStyledTable(DefaultTableModel model) {
        JTable tblNhanSuBangDanhSach = new JTable(model);
        tblNhanSuBangDanhSach.setRowHeight(25);
        tblNhanSuBangDanhSach.setFont(UngDungPhongChu.THAN);
        tblNhanSuBangDanhSach.setGridColor(new Color(235, 238, 242));
        tblNhanSuBangDanhSach.setShowVerticalLines(false);
        tblNhanSuBangDanhSach.setSelectionBackground(new Color(214, 232, 250));
        tblNhanSuBangDanhSach.setSelectionForeground(Color.BLACK);
        tblNhanSuBangDanhSach.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblNhanSuBangDanhSach.getTableHeader().setBackground(new Color(240, 244, 248));
        tblNhanSuBangDanhSach.getTableHeader().setReorderingAllowed(false);
        return tblNhanSuBangDanhSach;
    }

    // Xuất bảng file CSV
    public static void exportTableCsv(Component parent, JTable tblNhanSuBangDich, String fileName, Consumer<String> onStatus) {
        if (GraphicsEnvironment.isHeadless() || tblNhanSuBangDich == null) return;
        JFileChooser fchNhanSuBangFc = new JFileChooser();
        fchNhanSuBangFc.setSelectedFile(new File(fileName));
        if (fchNhanSuBangFc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        try (var w = Files.newBufferedWriter(fchNhanSuBangFc.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            w.write('\ufeff');
            for (int r = -1; r < tblNhanSuBangDich.getRowCount(); r++) {
                for (int c = 0; c < tblNhanSuBangDich.getColumnCount(); c++) {
                    if (c > 0) w.write(',');
                    String v = Objects.toString(r < 0 ? tblNhanSuBangDich.getColumnModel().getColumn(c).getHeaderValue() : tblNhanSuBangDich.getValueAt(r, c), "");
                    if (v.startsWith("=") || v.startsWith("+") || v.startsWith("-") || v.startsWith("@")) v = "'" + v;
                    w.write("\"" + v.replace("\"", "\"\"") + "\"");
                }
                w.newLine();
            }
            if (onStatus != null) onStatus.accept("Đã xuất CSV thành công.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent, "Không thể xuất CSV: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
