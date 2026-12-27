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
final class GoiYDonThuoc {

    private final JTextField txtKhamBenhDonThuocGoiYThuocTen2;
    private final List<MedicineSearchItem> tatCaCacThuoc;
    private final Consumer<MedicineSearchItem> batDaChon;

    private final JPopupMenu pumKhamBenhDonThuocGoiYGoiYCuaSoBatLen;
    private final DefaultListModel<MedicineSearchItem> goiYMoHinhDanhSach;
    private final JList<MedicineSearchItem> cmpKhamBenhDonThuocGoiYGoiY;
    private boolean caiDatVanBanTuMa = false;

    GoiYDonThuoc(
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
            // Hiển thị từng dòng trong danh sách kèm hoạt chất, đường dùng, tồn kho và đơn giá
            @Override
            public Component getListCellRendererComponent(JList<?> lstKhamBenhDonThuocGoiYDanhSach, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(lstKhamBenhDonThuocGoiYDanhSach, value, index, isSelected, cellHasFocus);
                lbl.setBorder(new EmptyBorder(4, 8, 4, 8));
                lbl.setFont(UngDungPhongChu.NHO);
                if (value instanceof MedicineSearchItem m) {
                    String main = escapeHtml(m.maThanhVien + " - " + m.tenThanhVien);
                    StringBuilder sub = new StringBuilder();
                    if (!m.hoatChatThanhVien.isBlank()) sub.append("HC: ").append(escapeHtml(m.hoatChatThanhVien));
                    if (!m.tuyenThanhVien.isBlank()) {
                        if (sub.length() > 0) sub.append(" · ");
                        sub.append(escapeHtml(m.tuyenThanhVien));
                    }
                    if (!m.tonKhoThanhVien2.isBlank()) {
                        if (sub.length() > 0) sub.append(" · ");
                        sub.append("Tồn: ").append(escapeHtml(m.tonKhoThanhVien2));
                        if (!m.donViThanhVien.isBlank()) sub.append(" ").append(escapeHtml(m.donViThanhVien));
                    }
                    if (!m.giaThanhVien.isBlank()) {
                        if (sub.length() > 0) sub.append(" · ");
                        sub.append(escapeHtml(m.giaThanhVien)).append("đ");
                    }
                    if (!m.maAtcThanhVien.isBlank()) {
                        if (sub.length() > 0) sub.append(" · ");
                        sub.append("ATC: ").append(escapeHtml(m.maAtcThanhVien));
                    }
                    String subColor = isSelected ? "#E6F2FF" : "#5B6B7C";
                    lbl.setText("<html><b>" + main + "</b>"
                            + (sub.length() > 0 ? "<br><span style='font-size:10px;color:" + subColor + "'>" + sub + "</span>" : "")
                            + "</html>");
                }
                if (isSelected) {
                    lbl.setBackground(new Color(0, 120, 215));
                    lbl.setForeground(Color.WHITE);
                } else {
                    lbl.setBackground(Color.WHITE);
                    lbl.setForeground(new Color(20, 25, 30));
                }
                return lbl;
            }
        });

        JScrollPane scrKhamBenhDonThuocGoiYCuon = new JScrollPane(cmpKhamBenhDonThuocGoiYGoiY);
        scrKhamBenhDonThuocGoiYCuon.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhDonThuocGoiYCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrKhamBenhDonThuocGoiYCuon.setPreferredSize(new Dimension(540, 360));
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

    // Lọc thuốc thông minh: hỗ trợ nhiều từ khóa, không dấu, tìm trên mã, tên, hoạt chất, biệt dược, mã BHYT, mã ATC, mã vạch và xếp hạng ưu tiên
    List<MedicineSearchItem> filterMedicines(String query) {
        String truyVanDaLamSach = removeAccents(query == null ? "" : query.trim().toLowerCase());
        if (truyVanDaLamSach.isEmpty()) return List.of();
        String[] tokens = truyVanDaLamSach.split("\\s+");
        record Scored(MedicineSearchItem item, int score) {}
        List<Scored> matched = new ArrayList<>();
        for (MedicineSearchItem m : tatCaCacThuoc) {
            String codeNorm = removeAccents(m.maThanhVien.toLowerCase());
            String nameNorm = removeAccents(m.tenThanhVien.toLowerCase());
            String hoatChatNorm = removeAccents(m.hoatChatThanhVien.toLowerCase());
            String bietDuocNorm = removeAccents(m.bietDuocThanhVien.toLowerCase());
            String bhytNorm = removeAccents(m.maBhytThanhVien.toLowerCase());
            String atcNorm = removeAccents(m.maAtcThanhVien.toLowerCase());
            String barcodeNorm = removeAccents(m.maVachThanhVien.toLowerCase());
            String fullNorm = codeNorm + " " + nameNorm + " " + hoatChatNorm + " " + bietDuocNorm + " "
                    + bhytNorm + " " + atcNorm + " " + barcodeNorm;

            boolean allTokensMatch = true;
            for (String token : tokens) {
                if (!fullNorm.contains(token)) {
                    allTokensMatch = false;
                    break;
                }
            }
            if (!allTokensMatch) continue;

            int score = 3;
            if (codeNorm.equals(truyVanDaLamSach) || barcodeNorm.equals(truyVanDaLamSach)
                    || atcNorm.equals(truyVanDaLamSach) || bhytNorm.equals(truyVanDaLamSach)) {
                score = 0;
            } else if (codeNorm.startsWith(truyVanDaLamSach) || nameNorm.startsWith(truyVanDaLamSach)
                    || bietDuocNorm.startsWith(truyVanDaLamSach) || hoatChatNorm.startsWith(truyVanDaLamSach)) {
                score = 1;
            } else if (nameNorm.contains(truyVanDaLamSach) || hoatChatNorm.contains(truyVanDaLamSach)
                    || bietDuocNorm.contains(truyVanDaLamSach)) {
                score = 2;
            }
            matched.add(new Scored(m, score));
        }
        matched.sort(java.util.Comparator.comparingInt(Scored::score)
                .thenComparing(s -> s.item().tenThanhVien, String.CASE_INSENSITIVE_ORDER));
        List<MedicineSearchItem> ketQua = new ArrayList<>(matched.size());
        for (Scored s : matched) ketQua.add(s.item());
        return ketQua;
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // Xóa accents
    private static String removeAccents(String text) {
        if (text == null) return "";
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace('đ', 'd').replace('Đ', 'D');
    }
}
