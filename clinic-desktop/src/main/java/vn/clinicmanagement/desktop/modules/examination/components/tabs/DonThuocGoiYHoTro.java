package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.ChiDinhThuocBieuMau.MedicineSearchItem;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Bộ gợi ý tự động (Auto-complete) cho ô tìm kiếm thuốc trên màn hình Chỉ Định Thuốc.
 */
final class DonThuocGoiYHoTro {

    private final JTextField txtKhamBenhDonThuocGoiYThuocTen2;
    private final List<MedicineSearchItem> tatCaCacThuoc;
    private final Consumer<MedicineSearchItem> batDaChon;

    private final JPopupMenu pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen;
    private final DefaultListModel<MedicineSearchItem> goiYMoHinhDanhSach;
    private final JList<MedicineSearchItem> cmpKhamBenhDonThuocGoiYGoiY;
    private boolean caiDatVanBanTuMa = false;

    DonThuocGoiYHoTro(
            JTextField txtKhamBenhDonThuocGoiYThuocTen,
            JButton btnKhamBenhDonThuocGoiYBrowseThuoc,
            List<MedicineSearchItem> allMedicines,
            Consumer<MedicineSearchItem> onSelected) {
        this.txtKhamBenhDonThuocGoiYThuocTen2 = txtKhamBenhDonThuocGoiYThuocTen;
        this.tatCaCacThuoc = allMedicines;
        this.batDaChon = onSelected;

        pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen = new JPopupMenu();
        pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.setBorder(BorderFactory.createLineBorder(new Color(135, 148, 165), 1));
        pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.setFocusable(false);

        goiYMoHinhDanhSach = new DefaultListModel<>();
        cmpKhamBenhDonThuocGoiYGoiY = new JList<>(goiYMoHinhDanhSach);
        cmpKhamBenhDonThuocGoiYGoiY.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhDonThuocGoiYGoiY.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cmpKhamBenhDonThuocGoiYGoiY.setCellRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstKhamBenhDonThuocGoiYDanhSach, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lblKhamBenhDonThuocGoiYThongTin = (JLabel) super.getListCellRendererComponent(lstKhamBenhDonThuocGoiYDanhSach, value, index, isSelected, cellHasFocus);
                lblKhamBenhDonThuocGoiYThongTin.setBorder(new EmptyBorder(2, 6, 2, 6));
                lblKhamBenhDonThuocGoiYThongTin.setFont(UngDungPhongChu.NHO);
                if (isSelected) {
                    lblKhamBenhDonThuocGoiYThongTin.setBackground(new Color(0, 120, 215));
                    lblKhamBenhDonThuocGoiYThongTin.setForeground(Color.WHITE);
                } else {
                    lblKhamBenhDonThuocGoiYThongTin.setBackground(Color.WHITE);
                    lblKhamBenhDonThuocGoiYThongTin.setForeground(new Color(20, 25, 30));
                }
                return lblKhamBenhDonThuocGoiYThongTin;
            }
        });

        JScrollPane scrKhamBenhDonThuocGoiYCuon = new JScrollPane(cmpKhamBenhDonThuocGoiYGoiY);
        scrKhamBenhDonThuocGoiYCuon.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhDonThuocGoiYCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrKhamBenhDonThuocGoiYCuon.setPreferredSize(new Dimension(475, 340));
        pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.add(scrKhamBenhDonThuocGoiYCuon);

        attachListeners(btnKhamBenhDonThuocGoiYBrowseThuoc);
    }

    // Gắn các bộ lắng nghe sự kiện
    private void attachListeners(JButton btnKhamBenhDonThuocGoiYBrowseThuoc2) {
        txtKhamBenhDonThuocGoiYThuocTen2.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onQueryChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onQueryChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onQueryChanged(); }
        });

        txtKhamBenhDonThuocGoiYThuocTen2.addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng nhấn phím
            @Override
            public void keyPressed(KeyEvent e) {
                if (!pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.isShowing()) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        onQueryChanged();
                    }
                    return;
                }
                if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    int keTiep = cmpKhamBenhDonThuocGoiYGoiY.getSelectedIndex() + 1;
                    if (keTiep < goiYMoHinhDanhSach.size()) {
                        cmpKhamBenhDonThuocGoiYGoiY.setSelectedIndex(keTiep);
                        cmpKhamBenhDonThuocGoiYGoiY.ensureIndexIsVisible(keTiep);
                    }
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                    int prev = cmpKhamBenhDonThuocGoiYGoiY.getSelectedIndex() - 1;
                    if (prev >= 0) {
                        cmpKhamBenhDonThuocGoiYGoiY.setSelectedIndex(prev);
                        cmpKhamBenhDonThuocGoiYGoiY.ensureIndexIsVisible(prev);
                    }
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    MedicineSearchItem phanTu = cmpKhamBenhDonThuocGoiYGoiY.getSelectedValue();
                    if (phanTu != null && batDaChon != null) {
                        batDaChon.accept(phanTu);
                    }
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.setVisible(false);
                    e.consume();
                }
            }
        });

        cmpKhamBenhDonThuocGoiYGoiY.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                MedicineSearchItem phanTu = cmpKhamBenhDonThuocGoiYGoiY.getSelectedValue();
                if (phanTu != null && batDaChon != null) {
                    batDaChon.accept(phanTu);
                }
            }
        });

        if (btnKhamBenhDonThuocGoiYBrowseThuoc2 != null) {
            btnKhamBenhDonThuocGoiYBrowseThuoc2.addActionListener(e -> showAll());
        }
    }

    // Hiển thị tất cả
    void showAll() {
        goiYMoHinhDanhSach.clear();
        for (MedicineSearchItem phanTu : tatCaCacThuoc) {
            goiYMoHinhDanhSach.addElement(phanTu);
        }
        if (!goiYMoHinhDanhSach.isEmpty()) {
            cmpKhamBenhDonThuocGoiYGoiY.setSelectedIndex(0);
        }
        if (txtKhamBenhDonThuocGoiYThuocTen2.isShowing()) {
            pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.show(txtKhamBenhDonThuocGoiYThuocTen2, 0, txtKhamBenhDonThuocGoiYThuocTen2.getHeight());
        }
    }

    // Gán thuốc nội dung chữ programmatically
    void setDrugTextProgrammatically(String text) {
        caiDatVanBanTuMa = true;
        try {
            txtKhamBenhDonThuocGoiYThuocTen2.setText(text);
        } finally {
            caiDatVanBanTuMa = false;
        }
    }

    // Ẩn bật lên
    void hidePopup() {
        if (pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.isShowing()) {
            pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.setVisible(false);
        }
    }

    // Đổ dữ liệu vào cho tìm kiếm minh họa
    void populateForSearchDemo(String query) {
        caiDatVanBanTuMa = true;
        try {
            txtKhamBenhDonThuocGoiYThuocTen2.setText(query);
        } finally {
            caiDatVanBanTuMa = false;
        }
        List<MedicineSearchItem> matches = filterMedicines(query);
        goiYMoHinhDanhSach.clear();
        for (MedicineSearchItem phanTu : matches) {
            goiYMoHinhDanhSach.addElement(phanTu);
        }
        if (!goiYMoHinhDanhSach.isEmpty()) {
            cmpKhamBenhDonThuocGoiYGoiY.setSelectedIndex(0);
        }
        if (txtKhamBenhDonThuocGoiYThuocTen2.isShowing()) {
            pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.show(txtKhamBenhDonThuocGoiYThuocTen2, 0, txtKhamBenhDonThuocGoiYThuocTen2.getHeight());
        }
    }

    // Lấy suggest bật lên
    JPopupMenu getSuggestPopup() {
        return pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen;
    }

    // Xử lý sự kiện truy vấn thay đổi
    private void onQueryChanged() {
        if (caiDatVanBanTuMa) return;
        SwingUtilities.invokeLater(() -> {
            String q = txtKhamBenhDonThuocGoiYThuocTen2.getText().trim();
            if (q.isEmpty()) {
                pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.setVisible(false);
                return;
            }
            List<MedicineSearchItem> matches = filterMedicines(q);
            if (matches.isEmpty()) {
                pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.setVisible(false);
                return;
            }
            goiYMoHinhDanhSach.clear();
            for (MedicineSearchItem phanTu : matches) {
                goiYMoHinhDanhSach.addElement(phanTu);
            }
            cmpKhamBenhDonThuocGoiYGoiY.setSelectedIndex(0);
            cmpKhamBenhDonThuocGoiYGoiY.ensureIndexIsVisible(0);

            if (txtKhamBenhDonThuocGoiYThuocTen2.isShowing()) {
                if (!pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.isShowing()) {
                    pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.show(txtKhamBenhDonThuocGoiYThuocTen2, 0, txtKhamBenhDonThuocGoiYThuocTen2.getHeight());
                } else {
                    pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen.pack();
                }
                txtKhamBenhDonThuocGoiYThuocTen2.requestFocusInWindow();
            }
        });
    }

    // Lọc medicines
    private List<MedicineSearchItem> filterMedicines(String query) {
        String truyVanDaLamSach = removeAccents(query.trim().toLowerCase());
        List<MedicineSearchItem> ketQua = new ArrayList<>();
        for (MedicineSearchItem phanTu : tatCaCacThuoc) {
            String tho = phanTu.maThanhVien + " " + phanTu.tenThanhVien;
            String normalized = removeAccents(tho.toLowerCase());
            if (tho.toLowerCase().contains(query.toLowerCase()) || normalized.contains(truyVanDaLamSach)) {
                ketQua.add(phanTu);
            }
        }
        return ketQua;
    }

    // Xóa accents
    private static String removeAccents(String text) {
        if (text == null) return "";
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace('đ', 'd').replace('Đ', 'D');
    }
}
