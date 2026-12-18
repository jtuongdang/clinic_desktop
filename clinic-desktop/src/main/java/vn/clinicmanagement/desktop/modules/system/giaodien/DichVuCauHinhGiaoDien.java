package vn.clinicmanagement.desktop.modules.system.giaodien;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;


import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.text.JTextComponent;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

/** Chuẩn kích thước, màu nền và kiểu chữ dùng chung cho tất cả các tab của Cập Nhật Dịch Vụ. */
public final class DichVuCauHinhGiaoDien {
    public static final Color NEN = new Color(249, 249, 249);
    public static final Color MAU_VIEN = new Color(130, 133, 136);
    public static final Color MAU_MUC_VIEN = new Color(205, 210, 216);
    public static final int CHIEU_CAO_DAU_VAO = 28;
    public static final int CHIEU_RONG_BO_CHON = 26;
    public static final Insets KHOANG_DEM_THE = new Insets(10, 14, 10, 14);

    private DichVuCauHinhGiaoDien() {}

    // Xử lý ô nhập đường viền
    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MAU_VIEN),
                new EmptyBorder(0, 5, 0, 5));
    }

    // Tạo mục đường viền
    public static Border sectionBorder(String title) {
        var coTieuDe = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(MAU_MUC_VIEN),
                " " + title + " ",
                TitledBorder.LEADING,
                TitledBorder.TOP,
                UngDungPhongChu.THAN_DAM,
                new Color(35, 45, 60));
        return BorderFactory.createCompoundBorder(coTieuDe, new EmptyBorder(6, 10, 10, 10));
    }

    // Xử lý caption
    public static JLabel caption(String text) {
        var lblHeThongDichVuCauHinhThongTin = new JLabel(text);
        lblHeThongDichVuCauHinhThongTin.setForeground(Color.BLACK);
        lblHeThongDichVuCauHinhThongTin.setFont(UngDungPhongChu.THAN);
        return lblHeThongDichVuCauHinhThongTin;
    }

    // Định kiểu giao diện nội dung chữ ô nhập
    public static void styleTextField(JTextField txtHeThongDichVuCauHinhNhapLieu) {
        txtHeThongDichVuCauHinhNhapLieu.setForeground(Color.BLACK);
        txtHeThongDichVuCauHinhNhapLieu.setFont(UngDungPhongChu.THAN_DAM);
        txtHeThongDichVuCauHinhNhapLieu.setBorder(inputBorder());
        fixInputHeight(txtHeThongDichVuCauHinhNhapLieu);
    }

    // Định kiểu giao diện hộp chọn hộp
    public static void styleComboBox(JComboBox<?> cboHeThongDichVuCauHinhLuaChon) {
        cboHeThongDichVuCauHinhLuaChon.setFont(UngDungPhongChu.THAN);
        cboHeThongDichVuCauHinhLuaChon.setBackground(Color.WHITE);
        fixInputHeight(cboHeThongDichVuCauHinhLuaChon);
    }

    // Định kiểu giao diện nội dung chữ area
    public static void styleTextArea(JTextArea txaHeThongDichVuCauHinhArea) {
        txaHeThongDichVuCauHinhArea.setForeground(Color.BLACK);
        txaHeThongDichVuCauHinhArea.setFont(UngDungPhongChu.THAN);
        txaHeThongDichVuCauHinhArea.setLineWrap(true);
        txaHeThongDichVuCauHinhArea.setWrapStyleWord(true);
        txaHeThongDichVuCauHinhArea.setMargin(new Insets(4, 5, 4, 5));
    }

    // Định kiểu giao diện kiểm tra hộp
    public static void styleCheckBox(JCheckBox chkHeThongDichVuCauHinhKiemTra) {
        chkHeThongDichVuCauHinhKiemTra.setForeground(Color.BLACK);
        chkHeThongDichVuCauHinhKiemTra.setFont(UngDungPhongChu.THAN);
        chkHeThongDichVuCauHinhKiemTra.setOpaque(false);
        chkHeThongDichVuCauHinhKiemTra.setMargin(new Insets(0, 0, 0, 0));
    }

    // Định kiểu giao diện nút bấm
    public static void styleButton(JButton btnHeThongDichVuCauHinhThaoTac) {
        btnHeThongDichVuCauHinhThaoTac.setFont(UngDungPhongChu.THAN);
        btnHeThongDichVuCauHinhThaoTac.setPreferredSize(new Dimension(btnHeThongDichVuCauHinhThaoTac.getPreferredSize().width, CHIEU_CAO_DAU_VAO));
    }

    // Xử lý fix ô nhập chiều cao
    public static void fixInputHeight(JComponent cmpHeThongDichVuCauHinhThanhPhan) {
        Dimension pref = cmpHeThongDichVuCauHinhThanhPhan.getPreferredSize();
        cmpHeThongDichVuCauHinhThanhPhan.setPreferredSize(new Dimension(Math.max(40, pref.width), CHIEU_CAO_DAU_VAO));
        cmpHeThongDichVuCauHinhThanhPhan.setMinimumSize(new Dimension(36, CHIEU_CAO_DAU_VAO));
        cmpHeThongDichVuCauHinhThanhPhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, CHIEU_CAO_DAU_VAO));
    }

    // Xử lý labeled
    public static JPanel labeled(String title, JTextComponent txtHeThongDichVuCauHinhNhapLieu2, JComponent cmpHeThongDichVuCauHinhEditor) {
        var lblHeThongDichVuCauHinhChuThich = caption(title);
        if (txtHeThongDichVuCauHinhNhapLieu2 != null) lblHeThongDichVuCauHinhChuThich.setLabelFor(txtHeThongDichVuCauHinhNhapLieu2);
        var pnlHeThongDichVuCauHinhNoiDung = new JPanel(new BorderLayout(0, 3));
        pnlHeThongDichVuCauHinhNoiDung.setOpaque(false);
        pnlHeThongDichVuCauHinhNoiDung.add(lblHeThongDichVuCauHinhChuThich, BorderLayout.NORTH);
        pnlHeThongDichVuCauHinhNoiDung.add(cmpHeThongDichVuCauHinhEditor, BorderLayout.CENTER);
        return pnlHeThongDichVuCauHinhNoiDung;
    }

    // Cuộn tới khung
    public static JScrollPane scrollPane(JComponent cmpHeThongDichVuCauHinhXem) {
        var scrHeThongDichVuCauHinhCuon = new JScrollPane(cmpHeThongDichVuCauHinhXem, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrHeThongDichVuCauHinhCuon.setBorder(null);
        scrHeThongDichVuCauHinhCuon.getViewport().setBackground(NEN);
        scrHeThongDichVuCauHinhCuon.getVerticalScrollBar().setUnitIncrement(24);
        return scrHeThongDichVuCauHinhCuon;
    }

    /** Panel theo sát chiều rộng viewport để các form không bị cuộn ngang và không kéo giãn dọc. */
    public static class ScrollableColumn extends JPanel implements Scrollable {
        public ScrollableColumn() {
            setLayout(new GridBagLayout());
            setBackground(NEN);
            setBorder(new EmptyBorder(KHOANG_DEM_THE));
        }

        // Thêm mục
        public void addSection(JComponent cmpHeThongDichVuCauHinhMuc, int row, double weighty) {
            var gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 1.0;
            gbc.weighty = weighty;
            gbc.fill = weighty > 0 ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
            gbc.anchor = GridBagConstraints.NORTH;
            gbc.insets = new Insets(row == 0 ? 0 : 10, 0, 0, 0);
            add(cmpHeThongDichVuCauHinhMuc, gbc);
        }

        // Thêm phía dưới glue
        public void addBottomGlue(int row) {
            var gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.BOTH;
            add(Box.createGlue(), gbc);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return Math.max(24, r.height - 24); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
