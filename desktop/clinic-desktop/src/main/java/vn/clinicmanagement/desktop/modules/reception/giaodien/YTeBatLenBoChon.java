package vn.clinicmanagement.desktop.modules.reception.giaodien;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.function.Consumer;

/**
 * Hộp nhập liệu dạng Dropdown Popup chuẩn y tế EHC:
 * - Khi focus hoặc bấm vào: Đổi màu nền vàng nhạt (#FFFF8C)
 * - Xổ danh sách popup với thanh cuộn mượt mà
 * - Khi chọn một mục: Cập nhật text, đổi lại nền trắng và kích hoạt callback
 */
public class YTeBatLenBoChon extends JPanel {

    private final JTextField txtTiepDonYTeBatLenVanBan;
    private final JButton btnTiepDonYTeBatLenBrowse;
    private final JPopupMenu pumTiepDonYTeBatLenCuaSoBatLen;
    private final JList<String> cmpTiepDonYTeBatLenDieuKhien;
    private Consumer<String> batChonBoLangNghe;

    public YTeBatLenBoChon(String[] items, String initialValue, int width, int height) {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(width, height));
        setBackground(Color.WHITE);

        txtTiepDonYTeBatLenVanBan = new JTextField(initialValue);
        txtTiepDonYTeBatLenVanBan.setFont(UngDungPhongChu.THAN);
        txtTiepDonYTeBatLenVanBan.setBackground(Color.WHITE);
        txtTiepDonYTeBatLenVanBan.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(120, 120, 120), 1),
                new EmptyBorder(1, 4, 1, 4)
        ));

        btnTiepDonYTeBatLenBrowse = new JButton("...");
        btnTiepDonYTeBatLenBrowse.setFont(UngDungPhongChu.NHO);
        btnTiepDonYTeBatLenBrowse.setPreferredSize(new Dimension(20, height));
        btnTiepDonYTeBatLenBrowse.setMargin(new Insets(0, 0, 0, 0));
        btnTiepDonYTeBatLenBrowse.setFocusPainted(false);
        btnTiepDonYTeBatLenBrowse.setCursor(new Cursor(Cursor.HAND_CURSOR));

        add(txtTiepDonYTeBatLenVanBan, BorderLayout.CENTER);
        add(btnTiepDonYTeBatLenBrowse, BorderLayout.EAST);

        // --- CẤU HÌNH POPUP MENU & DANH SÁCH ---
        pumTiepDonYTeBatLenCuaSoBatLen = new JPopupMenu();
        pumTiepDonYTeBatLenCuaSoBatLen.setBackground(Color.WHITE);
        pumTiepDonYTeBatLenCuaSoBatLen.setBorder(BorderFactory.createLineBorder(new Color(110, 125, 140), 1));

        cmpTiepDonYTeBatLenDieuKhien = new JList<>(items);
        cmpTiepDonYTeBatLenDieuKhien.setFont(UngDungPhongChu.THAN);
        cmpTiepDonYTeBatLenDieuKhien.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cmpTiepDonYTeBatLenDieuKhien.setSelectionBackground(new Color(26, 112, 192)); // Xanh dương đậm chọn hàng
        cmpTiepDonYTeBatLenDieuKhien.setSelectionForeground(Color.WHITE);

        // Renderer cho từng dòng trong danh sách popup
        cmpTiepDonYTeBatLenDieuKhien.setCellRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstTiepDonYTeBatLenDanhSach, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lblTiepDonYTeBatLenThongTin = (JLabel) super.getListCellRendererComponent(lstTiepDonYTeBatLenDanhSach, value, index, isSelected, cellHasFocus);
                lblTiepDonYTeBatLenThongTin.setBorder(new EmptyBorder(3, 8, 3, 8));
                lblTiepDonYTeBatLenThongTin.setFont(UngDungPhongChu.THAN);
                if (isSelected) {
                    lblTiepDonYTeBatLenThongTin.setBackground(new Color(26, 112, 192));
                    lblTiepDonYTeBatLenThongTin.setForeground(Color.WHITE);
                } else {
                    lblTiepDonYTeBatLenThongTin.setBackground(Color.WHITE);
                    lblTiepDonYTeBatLenThongTin.setForeground(new Color(25, 30, 40));
                }
                return lblTiepDonYTeBatLenThongTin;
            }
        });

        JScrollPane scrTiepDonYTeBatLenCuon = new JScrollPane(cmpTiepDonYTeBatLenDieuKhien);
        scrTiepDonYTeBatLenCuon.setBorder(BorderFactory.createEmptyBorder());
        scrTiepDonYTeBatLenCuon.setPreferredSize(new Dimension(Math.max(width + 80, 280), 220));

        pumTiepDonYTeBatLenCuaSoBatLen.add(scrTiepDonYTeBatLenCuon);

        // Khi click vào ô hoặc nút browse -> Mở popup
        MouseAdapter moBoChuyenDoi = new MouseAdapter() {
            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                showPopup();
            }
        };
        txtTiepDonYTeBatLenVanBan.addMouseListener(moBoChuyenDoi);
        btnTiepDonYTeBatLenBrowse.addActionListener(e -> showPopup());

        txtTiepDonYTeBatLenVanBan.addFocusListener(new FocusAdapter() {
            // Xử lý khi ô nhập nhận tiêu điểm
            @Override
            public void focusGained(FocusEvent e) {
                txtTiepDonYTeBatLenVanBan.setBackground(new Color(255, 255, 140)); // Nền vàng nhạt khi focus
            }

            // Xử lý khi ô nhập mất tiêu điểm
            @Override
            public void focusLost(FocusEvent e) {
                if (!pumTiepDonYTeBatLenCuaSoBatLen.isVisible()) {
                    txtTiepDonYTeBatLenVanBan.setBackground(Color.WHITE);
                }
            }
        });

        // Xử lý chọn mục từ danh sách
        cmpTiepDonYTeBatLenDieuKhien.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                selectCurrentItem();
            }
        });

        cmpTiepDonYTeBatLenDieuKhien.addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng nhấn phím
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    selectCurrentItem();
                }
            }
        });

        pumTiepDonYTeBatLenCuaSoBatLen.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            // Hiển thị menu bật lên menu will become hiển thị
            @Override
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                txtTiepDonYTeBatLenVanBan.setBackground(new Color(255, 255, 140));
            }

            // Hiển thị menu bật lên menu will become invisible
            @Override
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {
                txtTiepDonYTeBatLenVanBan.setBackground(Color.WHITE);
            }

            // Hiển thị menu bật lên menu canceled
            @Override
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {
                txtTiepDonYTeBatLenVanBan.setBackground(Color.WHITE);
            }
        });
    }

    // Hiển thị bật lên
    private void showPopup() {
        if (!pumTiepDonYTeBatLenCuaSoBatLen.isVisible()) {
            cmpTiepDonYTeBatLenDieuKhien.setSelectedValue(txtTiepDonYTeBatLenVanBan.getText(), true);
            pumTiepDonYTeBatLenCuaSoBatLen.show(this, 0, getHeight());
        }
    }

    // Chọn hiện tại mục
    private void selectCurrentItem() {
        String val = cmpTiepDonYTeBatLenDieuKhien.getSelectedValue();
        if (val != null) {
            txtTiepDonYTeBatLenVanBan.setText(val);
            pumTiepDonYTeBatLenCuaSoBatLen.setVisible(false);
            txtTiepDonYTeBatLenVanBan.setBackground(Color.WHITE);
            if (batChonBoLangNghe != null) {
                batChonBoLangNghe.accept(val);
            }
        }
    }

    // Lấy nội dung chữ
    public String getText() {
        return txtTiepDonYTeBatLenVanBan.getText();
    }

    // Gán nội dung chữ
    public void setText(String text) {
        txtTiepDonYTeBatLenVanBan.setText(text);
    }

    // Gán các mục
    public void setItems(String[] items) {
        cmpTiepDonYTeBatLenDieuKhien.setListData(items);
    }

    // Lấy nội dung chữ ô nhập
    public JTextField getTextField() {
        return txtTiepDonYTeBatLenVanBan;
    }

    // Gán highlighted
    public void setHighlighted(boolean yellow) {
        txtTiepDonYTeBatLenVanBan.setBackground(yellow ? new Color(255, 255, 140) : Color.WHITE);
        if (yellow) {
            txtTiepDonYTeBatLenVanBan.selectAll();
            txtTiepDonYTeBatLenVanBan.setSelectionColor(new Color(160, 205, 250));
        }
    }

    // Xử lý request tiêu điểm và highlight
    public void requestFocusAndHighlight() {
        setHighlighted(true);
        txtTiepDonYTeBatLenVanBan.requestFocusInWindow();
    }

    // Gán khi chọn bộ lắng nghe sự kiện
    public void setOnSelectListener(Consumer<String> listener) {
        this.batChonBoLangNghe = listener;
    }
}
