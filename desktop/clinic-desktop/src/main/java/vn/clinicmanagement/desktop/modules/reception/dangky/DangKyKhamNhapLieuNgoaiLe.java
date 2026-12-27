package vn.clinicmanagement.desktop.modules.reception.dangky;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Lỗi nhập liệu an toàn để hiển thị, kèm đúng ô cần sửa trên form tiếp đón. */
public final class DangKyKhamNhapLieuNgoaiLe extends IllegalArgumentException {
    private final JComponent cmpTiepDonDangKyKhamNhapLieuNgoaiLe;

    public DangKyKhamNhapLieuNgoaiLe(String message, JComponent cmpTiepDonDangKyKhamNhapNhapLieu) {
        super(message);
        this.cmpTiepDonDangKyKhamNhapLieuNgoaiLe = cmpTiepDonDangKyKhamNhapNhapLieu;
    }

    /** Ô nhận con trỏ sau khi người dùng đóng thông báo. */
    public JComponent getInput() { return cmpTiepDonDangKyKhamNhapLieuNgoaiLe; }

    /** Khôi phục viền gốc khi sửa nội dung hoặc bắt đầu hồ sơ mới. */
    static void clearInput(JComponent cmpTiepDonDangKyKhamNhapThanhPhan) {
        cmpTiepDonDangKyKhamNhapThanhPhan.putClientProperty("JComponent.outline", null);
        if (cmpTiepDonDangKyKhamNhapThanhPhan.getClientProperty("reception.originalValidationBorder") instanceof javax.swing.border.Border[] stored) {
            cmpTiepDonDangKyKhamNhapThanhPhan.setBorder(stored[0]);
            cmpTiepDonDangKyKhamNhapThanhPhan.putClientProperty("reception.originalValidationBorder", null);
        }
    }

    /** Đánh dấu lỗi và đưa con trỏ về ô nhập; tự bỏ dấu lỗi khi nội dung được sửa. */
    public void focusInput() {
        cmpTiepDonDangKyKhamNhapLieuNgoaiLe.putClientProperty("JComponent.outline", "error");
        if (cmpTiepDonDangKyKhamNhapLieuNgoaiLe.getClientProperty("reception.originalValidationBorder") == null) {
            javax.swing.border.Border banGoc = cmpTiepDonDangKyKhamNhapLieuNgoaiLe.getBorder();
            cmpTiepDonDangKyKhamNhapLieuNgoaiLe.putClientProperty("reception.originalValidationBorder", new javax.swing.border.Border[]{banGoc});
            cmpTiepDonDangKyKhamNhapLieuNgoaiLe.setBorder(new javax.swing.border.AbstractBorder() {
                @Override public java.awt.Insets getBorderInsets(java.awt.Component component) {
                    return banGoc == null ? new java.awt.Insets(1, 1, 1, 1) : banGoc.getBorderInsets(component);
                }
                @Override public void paintBorder(java.awt.Component component, java.awt.Graphics graphics, int x, int y, int width, int height) {
                    if (banGoc != null) banGoc.paintBorder(component, graphics, x, y, width, height);
                    graphics.setColor(new java.awt.Color(200, 45, 45));
                    graphics.drawRect(x, y, width - 1, height - 1);
                }
            });
        }
        cmpTiepDonDangKyKhamNhapLieuNgoaiLe.scrollRectToVisible(cmpTiepDonDangKyKhamNhapLieuNgoaiLe.getVisibleRect());
        cmpTiepDonDangKyKhamNhapLieuNgoaiLe.requestFocusInWindow();
        if (cmpTiepDonDangKyKhamNhapLieuNgoaiLe instanceof JTextField txtTiepDonDangKyKhamNhapTruong) {
            txtTiepDonDangKyKhamNhapTruong.selectAll();
            if (txtTiepDonDangKyKhamNhapTruong.getClientProperty("reception.validationListener") == null) {
                txtTiepDonDangKyKhamNhapTruong.getDocument().addDocumentListener(new DocumentListener() {
                    // Xóa trắng
                    private void clear() { clearInput(txtTiepDonDangKyKhamNhapTruong); }
                    @Override public void insertUpdate(DocumentEvent e) { clear(); }
                    @Override public void removeUpdate(DocumentEvent e) { clear(); }
                    @Override public void changedUpdate(DocumentEvent e) { clear(); }
                });
                txtTiepDonDangKyKhamNhapTruong.putClientProperty("reception.validationListener", Boolean.TRUE);
            }
        } else if (cmpTiepDonDangKyKhamNhapLieuNgoaiLe instanceof JComboBox<?> cboTiepDonDangKyKhamNhapLuaChon && cboTiepDonDangKyKhamNhapLuaChon.getClientProperty("reception.validationListener") == null) {
            cboTiepDonDangKyKhamNhapLuaChon.addActionListener(e -> clearInput(cboTiepDonDangKyKhamNhapLuaChon));
            cboTiepDonDangKyKhamNhapLuaChon.putClientProperty("reception.validationListener", Boolean.TRUE);
        }
    }
}
