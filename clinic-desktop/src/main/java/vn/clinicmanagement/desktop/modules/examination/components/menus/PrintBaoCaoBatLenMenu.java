package vn.clinicmanagement.desktop.modules.examination.components.menus;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Menu xổ xuống (Dropdown Menu) khi nhấn nút "In ▾" trên thanh công cụ khám bệnh.
 * Chỉ giữ các mẫu phiếu/bệnh án đã có bản in thật kết nối CSDL:
 * - Phiếu (7 mục)
 * - Bệnh Án (1 mục)
 */
public class PrintBaoCaoBatLenMenu extends JPopupMenu {

    public PrintBaoCaoBatLenMenu(Component parent, Consumer<String> onSelectPrintAction) {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(135, 148, 165), 1));

        // --- NHÓM 1: PHIẾU (7 mục) ---
        addSectionHeader("Phiếu");
        addReportItem("Đăng Ký Khám Bệnh, Chữa Bệnh", onSelectPrintAction);
        addReportItem("Phiếu Khám Bệnh", onSelectPrintAction);
        addReportItem("Phiếu Hẹn Tái Khám", onSelectPrintAction);
        addReportItem("Phiếu Chỉ Định Cận Lâm Sàng", onSelectPrintAction);
        addReportItem("Phiếu Tổng Hợp Kết Quả CLS", onSelectPrintAction);
        addReportItem("Phiếu Điều Trị", onSelectPrintAction);
        addReportItem("Phiếu Thanh Toán Viện Phí Ngoại Trú", onSelectPrintAction);

        // --- NHÓM 2: BỆNH ÁN (1 mục) ---
        addSectionHeader("Bệnh Án");
        addReportItem("Bệnh Án Khám Bệnh", onSelectPrintAction);
    }

    // Thêm mục phần đầu
    private void addSectionHeader(String title) {
        JLabel lblHeader = new JLabel(title);
        lblHeader.setFont(UngDungPhongChu.SMALL_BOLD);
        lblHeader.setForeground(new Color(40, 50, 65));
        lblHeader.setOpaque(true);
        lblHeader.setBackground(new Color(234, 240, 248)); // Nền xám xanh nhạt phân nhóm
        lblHeader.setBorder(new EmptyBorder(3, 10, 3, 10));
        lblHeader.setPreferredSize(new Dimension(280, 22));

        add(lblHeader);
    }

    // Thêm báo cáo mục
    private void addReportItem(String title, Consumer<String> onSelectPrintAction) {
        JMenuItem mi = new JMenuItem(title);
        mi.setFont(UngDungPhongChu.BODY);
        mi.setForeground(new Color(20, 25, 30));
        mi.setBackground(Color.WHITE);
        mi.setPreferredSize(new Dimension(280, 22));
        mi.setBorder(new EmptyBorder(2, 14, 2, 8));
        mi.setCursor(new Cursor(Cursor.HAND_CURSOR));

        mi.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                mi.setBackground(new Color(220, 235, 250)); // Nền xanh nhạt khi rê chuột
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                mi.setBackground(Color.WHITE);
            }
        });

        mi.addActionListener(e -> {
            if (onSelectPrintAction != null) {
                onSelectPrintAction.accept(title);
            }
        });

        add(mi);
    }
}
