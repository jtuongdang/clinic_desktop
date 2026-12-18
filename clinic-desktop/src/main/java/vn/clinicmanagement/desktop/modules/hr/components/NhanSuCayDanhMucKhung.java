package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuBangHoTro.ViewSection;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Cây điều hướng bên trái và bảng thống kê nhanh cho phân hệ Quản Lý Nhân Sự.
 */
public final class NhanSuCayDanhMucKhung extends JPanel {
    private final JTree treNhanSuCayDanhMucDieuHuong;
    private final JLabel lblNhanSuCayDanhMuc03 = new JLabel("0");
    private final JLabel lblNhanSuCayDanhMuc0 = new JLabel("0");
    private final JLabel lblNhanSuCayDanhMuc02 = new JLabel("0");
    private final JLabel lblNhanSuCayDanhMuc0D = new JLabel("0đ");

    public NhanSuCayDanhMucKhung(String tieuDe, Consumer<ViewSection> onSectionSelected) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(245, 650));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(1, 1, 0, 1, new Color(192, 192, 192)));

        JLabel lblNhanSuCayDanhMucTieuDe = new JLabel(tieuDe);
        lblNhanSuCayDanhMucTieuDe.setFont(UngDungPhongChu.MUC);
        lblNhanSuCayDanhMucTieuDe.setForeground(Color.RED);
        lblNhanSuCayDanhMucTieuDe.setBorder(new EmptyBorder(8, 10, 6, 6));
        add(lblNhanSuCayDanhMucTieuDe, BorderLayout.NORTH);

        DefaultMutableTreeNode goc = new DefaultMutableTreeNode("Tất Cả Nhân Sự");

        DefaultMutableTreeNode nhomNhanVien = new DefaultMutableTreeNode("Hồ Sơ & Phân Quyền");
        DefaultMutableTreeNode tatCaNutCay = new DefaultMutableTreeNode(ViewSection.ALL_EMPLOYEES);
        nhomNhanVien.add(tatCaNutCay);
        nhomNhanVien.add(new DefaultMutableTreeNode(ViewSection.ACTIVE_EMPLOYEES));
        nhomNhanVien.add(new DefaultMutableTreeNode(ViewSection.LOCKED_EMPLOYEES));

        DefaultMutableTreeNode nhomChamCong = new DefaultMutableTreeNode("Chấm Công & Lịch Trực");
        nhomChamCong.add(new DefaultMutableTreeNode(ViewSection.SCHEDULES));
        nhomChamCong.add(new DefaultMutableTreeNode(ViewSection.ATTENDANCE));

        DefaultMutableTreeNode nhomThanhToan = new DefaultMutableTreeNode("Tiền Lương & Hoa Hồng");
        nhomThanhToan.add(new DefaultMutableTreeNode(ViewSection.PAYROLL));

        goc.add(nhomNhanVien);
        goc.add(nhomChamCong);
        goc.add(nhomThanhToan);

        treNhanSuCayDanhMucDieuHuong = new JTree(new DefaultTreeModel(goc));
        treNhanSuCayDanhMucDieuHuong.setFont(UngDungPhongChu.THAN);
        treNhanSuCayDanhMucDieuHuong.setRowHeight(24);
        treNhanSuCayDanhMucDieuHuong.setBorder(new EmptyBorder(4, 6, 4, 6));
        for (int i = 0; i < treNhanSuCayDanhMucDieuHuong.getRowCount(); i++) treNhanSuCayDanhMucDieuHuong.expandRow(i);
        treNhanSuCayDanhMucDieuHuong.setSelectionPath(new TreePath(tatCaNutCay.getPath()));

        DefaultTreeCellRenderer rdrNhanSuCayDanhMucBoVe = new DefaultTreeCellRenderer();
        rdrNhanSuCayDanhMucBoVe.setLeafIcon(null);
        rdrNhanSuCayDanhMucBoVe.setOpenIcon(null);
        rdrNhanSuCayDanhMucBoVe.setClosedIcon(null);
        treNhanSuCayDanhMucDieuHuong.setCellRenderer(rdrNhanSuCayDanhMucBoVe);

        treNhanSuCayDanhMucDieuHuong.addTreeSelectionListener(e -> {
            if (treNhanSuCayDanhMucDieuHuong.getLastSelectedPathComponent() instanceof DefaultMutableTreeNode nutCay
                    && nutCay.getUserObject() instanceof ViewSection muc
                    && onSectionSelected != null) {
                onSectionSelected.accept(muc);
            }
        });
        add(new JScrollPane(treNhanSuCayDanhMucDieuHuong), BorderLayout.CENTER);

        JPanel pnlNhanSuCayDanhMucTongHop = new JPanel(new GridLayout(4, 2, 6, 5));
        pnlNhanSuCayDanhMucTongHop.setBackground(new Color(248, 250, 252));
        pnlNhanSuCayDanhMucTongHop.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 215, 220)),
                new EmptyBorder(8, 10, 8, 10)));
        pnlNhanSuCayDanhMucTongHop.add(new JLabel("Tổng nhân sự :"));
        lblNhanSuCayDanhMuc03.setHorizontalAlignment(SwingConstants.RIGHT);
        lblNhanSuCayDanhMuc03.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuCayDanhMuc03.setForeground(new Color(10, 86, 179));
        pnlNhanSuCayDanhMucTongHop.add(lblNhanSuCayDanhMuc03);

        pnlNhanSuCayDanhMucTongHop.add(new JLabel("Đang hoạt động :"));
        lblNhanSuCayDanhMuc0.setHorizontalAlignment(SwingConstants.RIGHT);
        lblNhanSuCayDanhMuc0.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuCayDanhMuc0.setForeground(new Color(15, 118, 56));
        pnlNhanSuCayDanhMucTongHop.add(lblNhanSuCayDanhMuc0);

        pnlNhanSuCayDanhMucTongHop.add(new JLabel("Chấm công tháng :"));
        lblNhanSuCayDanhMuc02.setHorizontalAlignment(SwingConstants.RIGHT);
        lblNhanSuCayDanhMuc02.setFont(UngDungPhongChu.THAN_DAM);
        pnlNhanSuCayDanhMucTongHop.add(lblNhanSuCayDanhMuc02);

        pnlNhanSuCayDanhMucTongHop.add(new JLabel("Tổng quỹ lương :"));
        lblNhanSuCayDanhMuc0D.setHorizontalAlignment(SwingConstants.RIGHT);
        lblNhanSuCayDanhMuc0D.setFont(UngDungPhongChu.THAN_DAM);
        lblNhanSuCayDanhMuc0D.setForeground(new Color(180, 30, 30));
        pnlNhanSuCayDanhMucTongHop.add(lblNhanSuCayDanhMuc0D);
        add(pnlNhanSuCayDanhMucTongHop, BorderLayout.SOUTH);
    }

    // Gán tổng employees
    public void setTotalEmployees(int count) {
        lblNhanSuCayDanhMuc03.setText(String.valueOf(count));
    }

    // Gán đang hoạt động employees
    public void setActiveEmployees(long count) {
        lblNhanSuCayDanhMuc0.setText(String.valueOf(count));
    }

    // Gán chấm công số lượng
    public void setAttendanceCount(int count) {
        lblNhanSuCayDanhMuc02.setText(String.valueOf(count));
    }

    // Gán tổng bảng lương nội dung chữ
    public void setTotalPayrollText(String text) {
        lblNhanSuCayDanhMuc0D.setText(text);
    }
}
