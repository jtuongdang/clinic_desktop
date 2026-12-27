package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;
import vn.clinicmanagement.desktop.modules.system.dialogs.HeThongDanhSachVatTuHopThoai;
import vn.clinicmanagement.desktop.modules.system.dialogs.HeThongDanhSachThuocHopThoai;
import vn.clinicmanagement.desktop.modules.system.components.QuyDoiDonViKhung;
import vn.clinicmanagement.desktop.modules.system.components.HeThongDanhMucDuLieuKhung;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.hr.NhanSuManHinh;
import vn.clinicmanagement.desktop.modules.reports.DanhMucMauBaoCaoManHinh;
import vn.clinicmanagement.desktop.modules.system.dichvu.DanhSachDichVuKyThuatHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Giao diện Danh Mục Quản Lý Hệ Thống (hiển thị bảng chuẩn Báo Cáo + mở chi tiết nội tuyến).
 */
public final class DanhMucQuanTriDieuKhien {

    public static final Object[][] DU_LIEU_QUAN_LY_THO = {
            {"Danh Sách Người Dùng", "Quản lý nhân sự & tài khoản"},
            {"Danh Sách Phiếu, Báo Cáo", "Danh mục mẫu biểu & báo cáo"},
            {"Danh Sách Cơ Sở Y Tế Phân Tán", "Quản lý cơ sở / chi nhánh"},
            {"Danh Sách Khoa", "Danh mục khoa chuyên môn"},
            {"Danh Sách Phòng", "Danh mục phòng khám & thực hiện"},
            {"Danh Sách Phòng Lưu Thuốc", "Danh mục kho thuốc & tủ trực"},
            {HeThongTieuDe.DICH_VU_KY_THUAT, "Cấu hình dịch vụ kỹ thuật & giá"},
            {HeThongTieuDe.THUOC, "Danh mục thuốc hệ thống"},
            {"Danh Sách Thuốc Bán Lẻ", "Danh mục thuốc nhà thuốc"},
            {HeThongTieuDe.VAT_TU, "Danh mục vật tư y tế"},
            {"Danh Sách Hàng Hóa", "Toàn bộ hàng hóa hệ thống"},
            {"Quy Đổi Đơn Vị Tính", "Cấu hình quy đổi Hộp / Vỉ / Viên (DonViTinhQuyDoi)"}
    };

    private final Component chaThanhVien;
    private final Runnable dichVuDanhSachBoMo;
    private final JTable tblHeThongDanhMucQuanTriCauHinh;
    private final JTableHeader thdHeThongDanhMucQuanTriTieuDeMacDinh;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> moHinhBoTiepNhan;
    private final BiConsumer<String, JComponent> noiTuyenChiTietBoMo;
    private final Runnable noiTuyenChiTietBoDong;

    public DanhMucQuanTriDieuKhien(
            Component parent,
            Runnable serviceListOpener,
            JTable tblHeThongDanhMucQuanTriCauHinhBang,
            JTableHeader thdHeThongDanhMucQuanTriDefaultDauTrang,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer,
            BiConsumer<String, JComponent> inlineDetailOpener,
            Runnable inlineDetailCloser) {
        this.chaThanhVien = parent;
        this.dichVuDanhSachBoMo = serviceListOpener;
        this.tblHeThongDanhMucQuanTriCauHinh = tblHeThongDanhMucQuanTriCauHinhBang;
        this.thdHeThongDanhMucQuanTriTieuDeMacDinh = thdHeThongDanhMucQuanTriDefaultDauTrang;
        this.moHinhBoTiepNhan = modelConsumer;
        this.noiTuyenChiTietBoMo = inlineDetailOpener;
        this.noiTuyenChiTietBoDong = inlineDetailCloser;
    }

    // Tải khung hiển thị
    public void loadHeThongDanhMucQuanTri(List<String> activeTreeItemFilter) {
        tblHeThongDanhMucQuanTriCauHinh.setTableHeader(thdHeThongDanhMucQuanTriTieuDeMacDinh);
        tblHeThongDanhMucQuanTriCauHinh.setShowGrid(true);
        tblHeThongDanhMucQuanTriCauHinh.setGridColor(new Color(221, 227, 234));
        tblHeThongDanhMucQuanTriCauHinh.setIntercellSpacing(new Dimension(1, 1));

        String[] cacCot = {"Chức Năng Quản Lý", "Mô Tả / Nhóm Dữ Liệu"};
        Object[][] cacDongToHienThi = DU_LIEU_QUAN_LY_THO;
        if (activeTreeItemFilter != null && !activeTreeItemFilter.isEmpty()) {
            cacDongToHienThi = Arrays.stream(DU_LIEU_QUAN_LY_THO)
                    .filter(r -> activeTreeItemFilter.contains(Objects.toString(r[0], "")))
                    .toArray(Object[][]::new);
        }
        DefaultTableModel moHinh = new DefaultTableModel(cacDongToHienThi, cacCot) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblHeThongDanhMucQuanTriCauHinh.setModel(moHinh);
        TableRowSorter<DefaultTableModel> boSapXep = new TableRowSorter<>(moHinh);
        tblHeThongDanhMucQuanTriCauHinh.setRowSorter(boSapXep);
        moHinhBoTiepNhan.accept(moHinh, boSapXep);

        tblHeThongDanhMucQuanTriCauHinh.getColumnModel().getColumn(0).setPreferredWidth(340);
        tblHeThongDanhMucQuanTriCauHinh.getColumnModel().getColumn(1).setPreferredWidth(420);

        tblHeThongDanhMucQuanTriCauHinh.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongDanhMucQuanTriBang2, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lblHeThongDanhMucQuanTriThongTin = (JLabel) super.getTableCellRendererComponent(tblHeThongDanhMucQuanTriBang2, value, isSelected, false, row, col);
                lblHeThongDanhMucQuanTriThongTin.setFont(UngDungPhongChu.THAN_DAM);
                lblHeThongDanhMucQuanTriThongTin.setBorder(new EmptyBorder(0, 10, 0, 6));
                if (!isSelected) {
                    lblHeThongDanhMucQuanTriThongTin.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    lblHeThongDanhMucQuanTriThongTin.setForeground(new Color(25, 35, 50));
                }
                return lblHeThongDanhMucQuanTriThongTin;
            }
        });

        tblHeThongDanhMucQuanTriCauHinh.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongDanhMucQuanTriBang, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lblHeThongDanhMucQuanTriThongTin2 = (JLabel) super.getTableCellRendererComponent(tblHeThongDanhMucQuanTriBang, value, isSelected, false, row, col);
                lblHeThongDanhMucQuanTriThongTin2.setFont(UngDungPhongChu.THAN);
                lblHeThongDanhMucQuanTriThongTin2.setBorder(new EmptyBorder(0, 10, 0, 8));
                if (!isSelected) {
                    lblHeThongDanhMucQuanTriThongTin2.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    lblHeThongDanhMucQuanTriThongTin2.setForeground(new Color(90, 100, 115));
                }
                return lblHeThongDanhMucQuanTriThongTin2;
            }
        });

        if (tblHeThongDanhMucQuanTriCauHinh.getRowCount() > 0) {
            tblHeThongDanhMucQuanTriCauHinh.setRowSelectionInterval(0, 0);
        }
    }

    // Mở management mục
    public boolean openHeThongDanhMucQuanTriMucDaChon(String name) {
        if ("Danh Sách Người Dùng".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(chaThanhVien), name, Dialog.ModalityType.MODELESS);
                dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                dlg.setContentPane(new NhanSuManHinh());
                dlg.setSize(1180, 680);
                dlg.setLocationRelativeTo(chaThanhVien);
                dlg.setVisible(true);
            }
            return true;
        }
        if ("Danh Sách Phiếu, Báo Cáo".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(chaThanhVien), name, Dialog.ModalityType.MODELESS);
                dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                dlg.setContentPane(new DanhMucMauBaoCaoManHinh());
                dlg.setSize(1120, 660);
                dlg.setLocationRelativeTo(chaThanhVien);
                dlg.setVisible(true);
            }
            return true;
        }
        if (HeThongTieuDe.DICH_VU_KY_THUAT.equals(name)) {
            if (dichVuDanhSachBoMo != null) dichVuDanhSachBoMo.run();
            else if (!GraphicsEnvironment.isHeadless()) {
                new DanhSachDichVuKyThuatHopThoai(SwingUtilities.getWindowAncestor(chaThanhVien)).setVisible(true);
            }
            return true;
        }
        if (HeThongTieuDe.THUOC.equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                new HeThongDanhSachThuocHopThoai(SwingUtilities.getWindowAncestor(chaThanhVien)).setVisible(true);
            }
            return true;
        }
        if (HeThongTieuDe.VAT_TU.equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                new HeThongDanhSachVatTuHopThoai(SwingUtilities.getWindowAncestor(chaThanhVien)).setVisible(true);
            }
            return true;
        }
        if ("Quy Đổi Đơn Vị Tính".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                noiTuyenChiTietBoMo.accept(name, new QuyDoiDonViKhung(noiTuyenChiTietBoDong));
            }
            return true;
        }
        if ("Danh Sách Cơ Sở Y Tế Phân Tán".equals(name)
                || "Danh Sách Khoa".equals(name)
                || "Danh Sách Phòng".equals(name)
                || "Danh Sách Phòng Lưu Thuốc".equals(name)
                || "Danh Sách Thuốc Bán Lẻ".equals(name)
                || "Danh Sách Hàng Hóa".equals(name)) {
            if (!GraphicsEnvironment.isHeadless()) {
                noiTuyenChiTietBoMo.accept(name, new HeThongDanhMucDuLieuKhung(name, noiTuyenChiTietBoDong));
            }
            return true;
        }
        return false;
    }
}
