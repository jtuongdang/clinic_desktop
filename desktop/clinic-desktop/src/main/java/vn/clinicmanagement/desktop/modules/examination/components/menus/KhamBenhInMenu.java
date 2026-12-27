package vn.clinicmanagement.desktop.modules.examination.components.menus;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuHenTaiKhamInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnKhamBenhInHopThoai;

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
public class KhamBenhInMenu extends JPopupMenu {

    public KhamBenhInMenu(Component parent, Consumer<String> onSelectPrintAction) {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(135, 148, 165), 1));

        // --- NHÓM 1: PHIẾU (7 mục) ---
        addSectionHeader("Phiếu");
        addReportItem(PhieuDangKyKhamXemTruocKhung.TEN_PHIEU, "Đăng Ký Khám Bệnh, Chữa Bệnh", onSelectPrintAction);
        addReportItem(PhieuKhamVaoVienInHopThoai.TEN_PHIEU, "Phiếu Khám Bệnh", onSelectPrintAction);
        addReportItem(PhieuHenTaiKhamInHopThoai.TEN_PHIEU, onSelectPrintAction);
        addReportItem(PhieuChiDinhCanLamSangInHopThoai.TEN_PHIEU, onSelectPrintAction);
        addReportItem(KetQuaXetNghiemInHopThoai.TEN_PHIEU, "Phiếu Tổng Hợp Kết Quả CLS", onSelectPrintAction);
        addReportItem(ToDieuTriInHopThoai.TEN_PHIEU, "Phiếu Điều Trị", onSelectPrintAction);
        addReportItem(BangKeChiPhiKhamChuaBenhInHopThoai.TEN_PHIEU, "Phiếu Thanh Toán Viện Phí Ngoại Trú", onSelectPrintAction);

        // --- NHÓM 2: BỆNH ÁN (1 mục) ---
        addSectionHeader("Bệnh Án");
        addReportItem(BenhAnKhamBenhInHopThoai.TEN_PHIEU, onSelectPrintAction);
    }

    // Thêm mục phần đầu
    private void addSectionHeader(String title) {
        JLabel lblKhamBenhTrongTieuDe = new JLabel(title);
        lblKhamBenhTrongTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhTrongTieuDe.setForeground(new Color(40, 50, 65));
        lblKhamBenhTrongTieuDe.setOpaque(true);
        lblKhamBenhTrongTieuDe.setBackground(new Color(234, 240, 248)); // Nền xám xanh nhạt phân nhóm
        lblKhamBenhTrongTieuDe.setBorder(new EmptyBorder(3, 10, 3, 10));
        lblKhamBenhTrongTieuDe.setPreferredSize(new Dimension(280, 22));

        add(lblKhamBenhTrongTieuDe);
    }

    // Thêm báo cáo mục
    private void addReportItem(String title, Consumer<String> onSelectPrintAction) {
        addReportItem(title, title, onSelectPrintAction);
    }

    private void addReportItem(String title, String printAction, Consumer<String> onSelectPrintAction) {
        JMenuItem mniKhamBenhTrongMucTrinhDon = new JMenuItem(title);
        mniKhamBenhTrongMucTrinhDon.setFont(UngDungPhongChu.THAN);
        mniKhamBenhTrongMucTrinhDon.setForeground(new Color(20, 25, 30));
        mniKhamBenhTrongMucTrinhDon.setBackground(Color.WHITE);
        mniKhamBenhTrongMucTrinhDon.setPreferredSize(new Dimension(280, 22));
        mniKhamBenhTrongMucTrinhDon.setBorder(new EmptyBorder(2, 14, 2, 8));
        mniKhamBenhTrongMucTrinhDon.setCursor(new Cursor(Cursor.HAND_CURSOR));

        mniKhamBenhTrongMucTrinhDon.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                mniKhamBenhTrongMucTrinhDon.setBackground(new Color(220, 235, 250)); // Nền xanh nhạt khi rê chuột
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                mniKhamBenhTrongMucTrinhDon.setBackground(Color.WHITE);
            }
        });

        mniKhamBenhTrongMucTrinhDon.addActionListener(e -> {
            if (onSelectPrintAction != null) {
                onSelectPrintAction.accept(printAction);
            }
        });

        add(mniKhamBenhTrongMucTrinhDon);
    }
}
