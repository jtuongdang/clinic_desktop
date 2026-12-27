package vn.clinicmanagement.desktop.core.session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Arrays;
import java.util.function.Consumer;

/** Lớp kính chặn nhập liệu hiển thị trên không gian làm việc bảng điều khiển được giữ lại. */
public final class PhienKhoaLopPhu extends JPanel {
    public record Credentials(String username, char[] password) {
        public Credentials { password = password.clone(); }
        // Xóa trắng
        @Override public char[] password() { return password.clone(); }
        public void clear() { Arrays.fill(password, '\0'); }
    }

    private final JLabel lblPhienLamViecPhienKhoaLopPhuPhienLamViecDaBi = new JLabel("Phiên làm việc đã bị khóa. Đăng nhập lại để tiếp tục.", SwingConstants.CENTER);
    private final JLabel lblPhienLamViecPhienKhoaLopPhuThongBao = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField txtPhienLamViecPhienKhoaLopPhuTenNguoiDung = new JTextField(22);
    private final JPasswordField pwdPhienLamViecPhienKhoaLopPhuMatKhau = new JPasswordField(22);
    private final JButton btnPhienLamViecPhienKhoaLopPhuXacThucLai = new JButton("Xác thực lại");
    private final JButton btnPhienLamViecPhienKhoaLopPhuDangXuat = new JButton("Đăng xuất");

    public PhienKhoaLopPhu(Consumer<Credentials> onAuthenticate, Runnable onLogout) {
        super(new GridBagLayout());
        setOpaque(true);
        setFocusCycleRoot(true);
        setFocusTraversalPolicy(new LayoutFocusTraversalPolicy());
        addMouseListener(new java.awt.event.MouseAdapter() {});
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {});
        addMouseWheelListener(event -> event.consume());
        setBackground(new Color(20, 30, 45));
        setBorder(new EmptyBorder(24, 24, 24, 24));
        JPanel pnlPhienLamViecPhienKhoaLopPhuThe = new JPanel(new GridLayout(0, 1, 8, 8));
        pnlPhienLamViecPhienKhoaLopPhuThe.setBorder(new EmptyBorder(24, 32, 24, 32));
        lblPhienLamViecPhienKhoaLopPhuPhienLamViecDaBi.setForeground(new Color(25, 45, 70));
        pnlPhienLamViecPhienKhoaLopPhuThe.add(lblPhienLamViecPhienKhoaLopPhuPhienLamViecDaBi);
        pnlPhienLamViecPhienKhoaLopPhuThe.add(new JLabel("Tên đăng nhập"));
        pnlPhienLamViecPhienKhoaLopPhuThe.add(txtPhienLamViecPhienKhoaLopPhuTenNguoiDung);
        pnlPhienLamViecPhienKhoaLopPhuThe.add(new JLabel("Mật khẩu"));
        pnlPhienLamViecPhienKhoaLopPhuThe.add(pwdPhienLamViecPhienKhoaLopPhuMatKhau);
        JPanel pnlPhienLamViecPhienKhoaLopPhuNut = new JPanel(new FlowLayout());
        pnlPhienLamViecPhienKhoaLopPhuNut.add(btnPhienLamViecPhienKhoaLopPhuXacThucLai);
        pnlPhienLamViecPhienKhoaLopPhuNut.add(btnPhienLamViecPhienKhoaLopPhuDangXuat);
        pnlPhienLamViecPhienKhoaLopPhuThe.add(pnlPhienLamViecPhienKhoaLopPhuNut);
        lblPhienLamViecPhienKhoaLopPhuThongBao.setForeground(new Color(150, 0, 0));
        pnlPhienLamViecPhienKhoaLopPhuThe.add(lblPhienLamViecPhienKhoaLopPhuThongBao);
        add(pnlPhienLamViecPhienKhoaLopPhuThe);
        btnPhienLamViecPhienKhoaLopPhuXacThucLai.addActionListener(e -> {
            char[] biMat = pwdPhienLamViecPhienKhoaLopPhuMatKhau.getPassword();
            pwdPhienLamViecPhienKhoaLopPhuMatKhau.setText("");
            Credentials thongTinXacThuc = new Credentials(txtPhienLamViecPhienKhoaLopPhuTenNguoiDung.getText().trim(), biMat);
            Arrays.fill(biMat, '\0');
            onAuthenticate.accept(thongTinXacThuc);
        });
        pwdPhienLamViecPhienKhoaLopPhuMatKhau.addActionListener(e -> btnPhienLamViecPhienKhoaLopPhuXacThucLai.doClick());
        btnPhienLamViecPhienKhoaLopPhuDangXuat.addActionListener(e -> onLogout.run());
    }

    // Đặt tiêu điểm vào credentials
    public void focusCredentials() { txtPhienLamViecPhienKhoaLopPhuTenNguoiDung.requestFocusInWindow(); }

    // Gán absolute hạn sử dụng
    public void setAbsoluteExpiry(boolean expired) {
        lblPhienLamViecPhienKhoaLopPhuPhienLamViecDaBi.setText(expired
                ? "Phiên làm việc đã hết hạn. Xác thực lại để bắt đầu phiên mới."
                : "Phiên làm việc đã bị khóa do không hoạt động. Xác thực lại để tiếp tục.");
    }

    // Gán thông báo
    public void setMessage(String text) { lblPhienLamViecPhienKhoaLopPhuThongBao.setText(text == null || text.isBlank() ? " " : text); }
    // Gán busy
    public void setBusy(boolean busy) { btnPhienLamViecPhienKhoaLopPhuXacThucLai.setEnabled(!busy); txtPhienLamViecPhienKhoaLopPhuTenNguoiDung.setEnabled(!busy); pwdPhienLamViecPhienKhoaLopPhuMatKhau.setEnabled(!busy); }
    // Kiểm tra xem có phải ô nhập blocked
    public boolean isInputBlocked() { return isVisible() && isOpaque(); }
    // Lấy mở khóa nút bấm
    public JButton getUnlockButton() { return btnPhienLamViecPhienKhoaLopPhuXacThucLai; }
    // Lấy đăng xuất nút bấm
    public JButton getLogoutButton() { return btnPhienLamViecPhienKhoaLopPhuDangXuat; }
}
