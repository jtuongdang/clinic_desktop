package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.config.GiaoDienHangSo;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.dashboard.BangDieuKhienChinhManHinh;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungCommand;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienCommand;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.common.KetQua;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.prefs.Preferences;

/**
 * Full-screen Login Screen - JTuongTech / JIEXIANGTECH Clinic Management System
 */
public class DangNhapBieuMau extends JFrame {
    public static final String TIEU_DE = "Đăng nhập — Phòng khám JTuongTech";

    private static final Color MAU_THE_TIEU_DE = new Color(15, 41, 66);
    private static final Color MAU_DAU_VAO_VIEN = new Color(203, 213, 225);
    private static final Color MAU_O_NHAP_DANG_CHON = new Color(24, 119, 242);
    private static final Color MAU_CHU_NHAT = new Color(100, 116, 139);
    private static final Color MAU_LIEN_KET = new Color(24, 119, 242);
    private static final Color MAU_VACH_NGAN = new Color(226, 232, 240);
    private static final String CAI_DAT_NHO_NGUOI_DUNG = "rememberedUsername";

    private static BufferedImage mauNenHinhAnh = loadBackgroundImage();

    private JTextField txtDangNhapTenTaiKhoan;
    private JPasswordField pwdDangNhapMatKhau;
    private JCheckBox chkDangNhapGhiNhoTaiKhoan;
    private JButton btnDangNhapXacThuc;
    private long lanThuTheHe;
    private boolean dangNhapDangCho;
    private final AuthenticateNguoiDungHandler boXuLyXacThucNguoiDung;
    private final CompleteDangNhapPhienHandler boXuLyHoanTatDangNhapPhien;

    // Tải nền hình ảnh
    private static BufferedImage loadBackgroundImage() {
        try {
            InputStream is = DangNhapBieuMau.class.getResourceAsStream("/images/jtuongtech_login_bg.png");
            if (is != null) {
                try (is) {
                    return ImageIO.read(is);
                }
            }
            File tep = new File("desktop/clinic-desktop/src/main/resources/images/jtuongtech_login_bg.png");
            if (tep.exists()) {
                return ImageIO.read(tep);
            }
            File tepThayThe = new File("src/main/resources/images/jtuongtech_login_bg.png");
            if (tepThayThe.exists()) {
                return ImageIO.read(tepThayThe);
            }
        } catch (Exception ignored) {
            // Fallback to gradient background if image cannot be loaded
        }
        return null;
    }

    public DangNhapBieuMau() {
        this(
                XacThucCompositionRoot.createHandler(),
                XacThucCompositionRoot.createCompleteLoginSessionHandler());
    }

    DangNhapBieuMau(
            AuthenticateNguoiDungHandler authenticateUserHandler,
            CompleteDangNhapPhienHandler completeLoginSessionHandler) {
        this.boXuLyXacThucNguoiDung = Objects.requireNonNull(authenticateUserHandler, "authenticateUserHandler");
        this.boXuLyHoanTatDangNhapPhien = Objects.requireNonNull(
                completeLoginSessionHandler, "completeLoginSessionHandler");
        NguoiDungPhien.getInstance().clearSession();
        initUI();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                lanThuTheHe++;
                NguoiDungPhien.getInstance().clearSession();
            }
        });
    }

    @Override public void dispose() {
        lanThuTheHe++;
        super.dispose();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setTitle(TIEU_DE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(960, 600));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel pnlDangNhapKhungChinh = new JPanel(new GridBagLayout()) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                int w = getWidth();
                int h = getHeight();
                if (mauNenHinhAnh != null) {
                    double tyLe = Math.max((double) w / mauNenHinhAnh.getWidth(), (double) h / mauNenHinhAnh.getHeight());
                    int dw = Math.max(1, (int) Math.round(mauNenHinhAnh.getWidth() * tyLe));
                    int dh = Math.max(1, (int) Math.round(mauNenHinhAnh.getHeight() * tyLe));
                    int dx = (w - dw) / 2;
                    int dy = (h - dh) / 2;
                    g2.drawImage(mauNenHinhAnh, dx, dy, dw, dh, null);
                } else {
                    g2.setPaint(new GradientPaint(0, 0, new Color(215, 234, 250), w, h, new Color(240, 247, 255)));
                    g2.fillRect(0, 0, w, h);
                }
                g2.dispose();
            }
        };

        // Floating rounded white Sign In card on the right side
        JPanel pnlDangNhapTheNoiDung = new JPanel(new GridBagLayout()) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int bong = 14;
                int w = getWidth() - bong * 2;
                int h = getHeight() - bong * 2;
                for (int i = bong; i >= 1; i--) {
                    int doTrongSuot = Math.max(2, 22 - i * 2);
                    g2.setColor(new Color(15, 23, 42, doTrongSuot));
                    g2.fill(new RoundRectangle2D.Float(bong - i + 2, bong - i + 4, w + i * 2 - 4, h + i * 2 - 4, 24, 24));
                }
                g2.setColor(new Color(255, 255, 255, 248));
                g2.fill(new RoundRectangle2D.Float(bong, bong, w, h, 20, 20));
                g2.setColor(new Color(226, 232, 240, 180));
                g2.draw(new RoundRectangle2D.Float(bong, bong, w, h, 20, 20));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pnlDangNhapTheNoiDung.setOpaque(false);
        pnlDangNhapTheNoiDung.setBorder(new EmptyBorder(46, 48, 42, 48));
        pnlDangNhapTheNoiDung.setPreferredSize(new Dimension(438, 478));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblDangNhapTieuDe = new JLabel("Sign In");
        lblDangNhapTieuDe.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 28));
        lblDangNhapTieuDe.setForeground(MAU_THE_TIEU_DE);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        pnlDangNhapTheNoiDung.add(lblDangNhapTieuDe, gbc);

        JLabel lblDangNhapMoTa = new JLabel("Access your system account");
        lblDangNhapMoTa.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.PLAIN, 14));
        lblDangNhapMoTa.setForeground(MAU_CHU_NHAT);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 24, 0);
        pnlDangNhapTheNoiDung.add(lblDangNhapMoTa, gbc);

        // Username field with icon + placeholder
        txtDangNhapTenTaiKhoan = createPlaceholderTextField("Username");
        txtDangNhapTenTaiKhoan.getAccessibleContext().setAccessibleName("Username");
        JPanel pnlDangNhapKhungTaiKhoan = createInputWrapper(createUserIcon(), txtDangNhapTenTaiKhoan, null);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 14, 0);
        pnlDangNhapTheNoiDung.add(pnlDangNhapKhungTaiKhoan, gbc);

        // Password field with lock icon + placeholder + eye toggle
        pwdDangNhapMatKhau = createPlaceholderPasswordField("Password");
        pwdDangNhapMatKhau.getAccessibleContext().setAccessibleName("Password");
        char kyTuCheMacDinh = pwdDangNhapMatKhau.getEchoChar();
        JButton btnDangNhapAnHienMatKhau = new JButton(createEyeIcon(false));
        btnDangNhapAnHienMatKhau.setBorderPainted(false);
        btnDangNhapAnHienMatKhau.setContentAreaFilled(false);
        btnDangNhapAnHienMatKhau.setToolTipText("Show password");
        btnDangNhapAnHienMatKhau.getAccessibleContext().setAccessibleName("Show password");
        btnDangNhapAnHienMatKhau.setOpaque(false);
        btnDangNhapAnHienMatKhau.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDangNhapAnHienMatKhau.setPreferredSize(new Dimension(32, 32));
        btnDangNhapAnHienMatKhau.addActionListener(e -> {
            boolean daAn = pwdDangNhapMatKhau.getEchoChar() != 0;
            pwdDangNhapMatKhau.setEchoChar(daAn ? (char) 0 : kyTuCheMacDinh);
            btnDangNhapAnHienMatKhau.setIcon(createEyeIcon(daAn));
            String hanhDong = daAn ? "Hide password" : "Show password";
            btnDangNhapAnHienMatKhau.setToolTipText(hanhDong);
            btnDangNhapAnHienMatKhau.getAccessibleContext().setAccessibleName(hanhDong);
        });
        JPanel pnlDangNhapKhungMatKhau = createInputWrapper(createLockIcon(), pwdDangNhapMatKhau, btnDangNhapAnHienMatKhau);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        pnlDangNhapTheNoiDung.add(pnlDangNhapKhungMatKhau, gbc);

        // Remember me & Forgot password row
        JPanel pnlDangNhapTuyChon = new JPanel(new BorderLayout());
        pnlDangNhapTuyChon.setOpaque(false);

        chkDangNhapGhiNhoTaiKhoan = new JCheckBox("Remember me");
        chkDangNhapGhiNhoTaiKhoan.setOpaque(false);
        chkDangNhapGhiNhoTaiKhoan.setFocusPainted(false);
        chkDangNhapGhiNhoTaiKhoan.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.PLAIN, 13));
        chkDangNhapGhiNhoTaiKhoan.setForeground(new Color(71, 85, 105));

        String daLuuNguoiDung = Preferences.userNodeForPackage(DangNhapBieuMau.class).get(CAI_DAT_NHO_NGUOI_DUNG, "");
        if (!daLuuNguoiDung.isBlank()) {
            txtDangNhapTenTaiKhoan.setText(daLuuNguoiDung);
            chkDangNhapGhiNhoTaiKhoan.setSelected(true);
        }

        JButton btnDangNhapQuenMatKhau = new JButton("Forgot password?");
        btnDangNhapQuenMatKhau.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.PLAIN, 13));
        btnDangNhapQuenMatKhau.setForeground(MAU_LIEN_KET);
        btnDangNhapQuenMatKhau.setContentAreaFilled(false);
        btnDangNhapQuenMatKhau.setBorder(new EmptyBorder(0, 2, 0, 2));
        btnDangNhapQuenMatKhau.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDangNhapQuenMatKhau.addActionListener(event -> JOptionPane.showMessageDialog(this,
                "Please contact your system administrator to reset your password.",
                "Password Recovery", JOptionPane.INFORMATION_MESSAGE));

        pnlDangNhapTuyChon.add(chkDangNhapGhiNhoTaiKhoan, BorderLayout.WEST);
        pnlDangNhapTuyChon.add(btnDangNhapQuenMatKhau, BorderLayout.EAST);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 22, 0);
        pnlDangNhapTheNoiDung.add(pnlDangNhapTuyChon, gbc);

        // Primary rounded blue Sign In button
        btnDangNhapXacThuc = new JButton("Sign In") {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c1 = isEnabled()
                        ? (getModel().isRollover() ? new Color(30, 130, 250) : new Color(24, 119, 242))
                        : new Color(148, 163, 184);
                Color c2 = isEnabled()
                        ? (getModel().isRollover() ? new Color(16, 105, 225) : new Color(13, 99, 214))
                        : new Color(148, 163, 184);
                g2.setPaint(new GradientPaint(0, 0, c1, 0, getHeight(), c2));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnDangNhapXacThuc.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 15));
        btnDangNhapXacThuc.setForeground(Color.WHITE);
        btnDangNhapXacThuc.setFocusPainted(false);
        btnDangNhapXacThuc.setBorderPainted(false);
        btnDangNhapXacThuc.setContentAreaFilled(false);
        btnDangNhapXacThuc.setOpaque(false);
        btnDangNhapXacThuc.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDangNhapXacThuc.setPreferredSize(new Dimension(200, 44));
        btnDangNhapXacThuc.addActionListener(e -> dangNhapBieuMauXuLyDangNhap());
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 26, 0);
        pnlDangNhapTheNoiDung.add(btnDangNhapXacThuc, gbc);

        // Divider + Copyright footer
        JSeparator sepDangNhapPhanCach = new JSeparator();
        sepDangNhapPhanCach.setForeground(MAU_VACH_NGAN);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 14, 0);
        pnlDangNhapTheNoiDung.add(sepDangNhapPhanCach, gbc);

        JLabel lblDangNhapChanTrang = new JLabel("© 2026 JTuongTech · JIEXIANGTECH", SwingConstants.CENTER);
        lblDangNhapChanTrang.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.PLAIN, 12));
        lblDangNhapChanTrang.setForeground(MAU_CHU_NHAT);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlDangNhapTheNoiDung.add(lblDangNhapChanTrang, gbc);

        GridBagConstraints rangBuocBoCucGoc = new GridBagConstraints();
        rangBuocBoCucGoc.gridx = 0;
        rangBuocBoCucGoc.gridy = 0;
        rangBuocBoCucGoc.weightx = 1.0;
        rangBuocBoCucGoc.weighty = 1.0;
        rangBuocBoCucGoc.anchor = GridBagConstraints.EAST;
        rangBuocBoCucGoc.insets = new Insets(24, 24, 24, 72);
        pnlDangNhapKhungChinh.add(pnlDangNhapTheNoiDung, rangBuocBoCucGoc);

        setContentPane(pnlDangNhapKhungChinh);
        getRootPane().setDefaultButton(btnDangNhapXacThuc);
    }

    // Tạo chữ gợi ý nội dung chữ ô nhập
    private JTextField createPlaceholderTextField(String placeholder) {
        JTextField txtDangNhapNoiDungNhap = new JTextField() {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(new Color(148, 163, 184));
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(placeholder, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                    g2.dispose();
                }
            }
        };
        txtDangNhapNoiDungNhap.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.PLAIN, 14));
        txtDangNhapNoiDungNhap.setBorder(new EmptyBorder(4, 6, 4, 6));
        txtDangNhapNoiDungNhap.setOpaque(false);
        return txtDangNhapNoiDungNhap;
    }

    // Tạo chữ gợi ý password ô nhập
    private JPasswordField createPlaceholderPasswordField(String placeholder) {
        JPasswordField pwdDangNhapTruongMatKhau = new JPasswordField() {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getPassword().length == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(new Color(148, 163, 184));
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(placeholder, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                    g2.dispose();
                }
            }
        };
        pwdDangNhapTruongMatKhau.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.PLAIN, 14));
        pwdDangNhapTruongMatKhau.setBorder(new EmptyBorder(4, 6, 4, 6));
        pwdDangNhapTruongMatKhau.setOpaque(false);
        return pwdDangNhapTruongMatKhau;
    }

    // Tạo ô nhập khung bọc
    private JPanel createInputWrapper(Icon leftIcon, JComponent cmpDangNhapTruongNhap, JComponent cmpDangNhapDieuKhienPhu) {
        JPanel pnlDangNhapBaoQuanhTruongNhap = new JPanel(new BorderLayout(4, 0)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.setColor(cmpDangNhapTruongNhap.isFocusOwner() ? MAU_O_NHAP_DANG_CHON : MAU_DAU_VAO_VIEN);
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pnlDangNhapBaoQuanhTruongNhap.setOpaque(false);
        pnlDangNhapBaoQuanhTruongNhap.setPreferredSize(new Dimension(200, 44));
        pnlDangNhapBaoQuanhTruongNhap.setBorder(new EmptyBorder(2, 10, 2, 8));
        cmpDangNhapTruongNhap.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { pnlDangNhapBaoQuanhTruongNhap.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { pnlDangNhapBaoQuanhTruongNhap.repaint(); }
        });
        JLabel lblDangNhapBieuTuong = new JLabel(leftIcon);
        lblDangNhapBieuTuong.setBorder(new EmptyBorder(0, 2, 0, 2));
        pnlDangNhapBaoQuanhTruongNhap.add(lblDangNhapBieuTuong, BorderLayout.WEST);
        pnlDangNhapBaoQuanhTruongNhap.add(cmpDangNhapTruongNhap, BorderLayout.CENTER);
        if (cmpDangNhapDieuKhienPhu != null) pnlDangNhapBaoQuanhTruongNhap.add(cmpDangNhapDieuKhienPhu, BorderLayout.EAST);
        return pnlDangNhapBaoQuanhTruongNhap;
    }

    // Tạo người dùng biểu tượng
    private static Icon createUserIcon() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 18; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 18; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(MAU_CHU_NHAT);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new Ellipse2D.Float(x + 5.5f, y + 2.5f, 7, 7));
                g2.drawArc(x + 2, y + 10, 14, 9, 0, 180);
                g2.dispose();
            }
        };
    }

    // Tạo khóa biểu tượng
    private static Icon createLockIcon() {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 18; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 18; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(MAU_CHU_NHAT);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(x + 3, y + 8, 12, 8, 3, 3));
                g2.drawArc(x + 5, y + 2, 8, 9, 0, 180);
                g2.dispose();
            }
        };
    }

    // Tạo eye biểu tượng
    private static Icon createEyeIcon(boolean visible) {
        return new Icon() {
            // Trả về chiều rộng biểu tượng
            public int getIconWidth() { return 18; }
            // Trả về chiều cao biểu tượng
            public int getIconHeight() { return 18; }
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(MAU_CHU_NHAT);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawArc(x + 1, y + 4, 16, 10, 0, 180);
                g2.drawArc(x + 1, y + 4, 16, 10, 180, 180);
                g2.draw(new Ellipse2D.Float(x + 6.5f, y + 6.5f, 5, 5));
                if (!visible) g2.drawLine(x + 3, y + 15, x + 15, y + 3);
                g2.dispose();
            }
        };
    }

    // Xử lý sự kiện đăng nhập
    private void dangNhapBieuMauXuLyDangNhap() {
        if (dangNhapDangCho || !isDisplayable()) return;
        final long theHe = ++lanThuTheHe;
        NguoiDungPhien.getInstance().clearSession();
        String tenNguoiDung = txtDangNhapTenTaiKhoan.getText().trim();
        char[] matKhau = pwdDangNhapMatKhau.getPassword();

        if (!validateAndScrubIfInvalid(tenNguoiDung, matKhau)) {
            JOptionPane.showMessageDialog(this, "Please enter both username and password.", "Warning", JOptionPane.WARNING_MESSAGE);
            (tenNguoiDung.isEmpty() ? txtDangNhapTenTaiKhoan : pwdDangNhapMatKhau).requestFocusInWindow();
            return;
        }
        Preferences prefs = Preferences.userNodeForPackage(DangNhapBieuMau.class);
        if (chkDangNhapGhiNhoTaiKhoan.isSelected()) prefs.put(CAI_DAT_NHO_NGUOI_DUNG, tenNguoiDung);
        else prefs.remove(CAI_DAT_NHO_NGUOI_DUNG);

        dangNhapDangCho = true;
        setLoginControlsEnabled(false);
        pwdDangNhapMatKhau.setText("");
        AuthenticateNguoiDungCommand lenh = new AuthenticateNguoiDungCommand(tenNguoiDung, matKhau);
        java.util.Arrays.fill(matKhau, '\0');

        new SwingWorker<KetQua<DaXacThucNguoiDung>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<DaXacThucNguoiDung> doInBackground() {
                return boXuLyXacThucNguoiDung.handle(lenh);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (!isDisplayable() || theHe != lanThuTheHe) return;
                boolean finalizing = false;
                try {
                    KetQua<DaXacThucNguoiDung> ketQua = get();
                    if (ketQua.isFailure()) {
                        String thongBao = toLoginFailureMessage(ketQua, "Unable to sign in.");
                        JOptionPane.showMessageDialog(DangNhapBieuMau.this, thongBao, "Đăng nhập thất bại", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    DaXacThucNguoiDung nguoiDung = ketQua.valueOrThrow();
                    RoleChoice vaiTro = chooseRole(nguoiDung.cacVaiTro());
                    if (vaiTro == null) return;
                    WorkScopeChoice phamVi = chooseWorkScope(nguoiDung.cacPhamViLamViec(), choices -> JOptionPane.showInputDialog(
                            DangNhapBieuMau.this, "Chọn cơ sở làm việc:", "Chọn cơ sở",
                            JOptionPane.QUESTION_MESSAGE, null, choices, null));
                    if (phamVi == null || !isDisplayable() || theHe != lanThuTheHe) return;

                    finalizing = true;
                    finalizeLoginSession(nguoiDung, vaiTro, phamVi, theHe);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(DangNhapBieuMau.this, "Sign-in process was interrupted.", "Error", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException ex) {
                    MayTinhTacVuNenChanDoanLoi.logLoginAuthenticationFailure(ex);
                    JOptionPane.showMessageDialog(DangNhapBieuMau.this, "Unable to connect or authenticate account.", "Error", JOptionPane.ERROR_MESSAGE);
                } catch (RuntimeException ex) {
                    MayTinhTacVuNenChanDoanLoi.logLoginAuthenticationFailure(ex);
                    NguoiDungPhien.getInstance().clearSession();
                } finally {
                    if (!finalizing) {
                        dangNhapDangCho = false;
                        setLoginControlsEnabled(true);
                        txtDangNhapTenTaiKhoan.requestFocusInWindow();
                    }
                }
            }
        }.execute();
    }

    // Xử lý finalize đăng nhập phiên làm việc
    private void finalizeLoginSession(DaXacThucNguoiDung user, RoleChoice role, WorkScopeChoice scope, long generation) {
        CompleteDangNhapPhienCommand lenhHoanTat = new CompleteDangNhapPhienCommand(user, role, scope);
        new SwingWorker<FinalizedLoginAttempt, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected FinalizedLoginAttempt doInBackground() {
                FinalizedLoginAttempt lanThu = prepareSession(lenhHoanTat,
                        boXuLyHoanTatDangNhapPhien::handle,
                        completed -> XacThucCompositionRoot.createNavigationPermissionsHandler().handle(
                                completed.vaiTro().id(), completed.vaiTro().ma()),
                        () -> XacThucCompositionRoot.createSessionLifecycleService(NguoiDungPhien.getInstance()));
                if (lanThu.lifecycle() != null) {
                    // Giải mã tài nguyên chào mừng ngoài EDT trước khi dựng giao diện Swing.
                    try { Class.forName("vn.clinicmanagement.desktop.modules.home.TrangChuChaoMungManHinh"); }
                    catch (ClassNotFoundException ex) { throw new IllegalStateException("Welcome view unavailable."); }
                }
                return lanThu;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (!isDisplayable() || generation != lanThuTheHe) return;
                PhienVongDoiDichVu activated = null;
                try {
                    FinalizedLoginAttempt lanThu = get();
                    KetQua<DaHoanTatDangNhapPhien> ketQua = lanThu.result();
                    if (ketQua.isFailure()) {
                        NguoiDungPhien.getInstance().clearSession();
                        String thongBao = toLoginFailureMessage(ketQua, "Unable to complete sign in.");
                        JOptionPane.showMessageDialog(
                                DangNhapBieuMau.this, thongBao, "Đăng nhập thất bại", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    KetQua<Set<String>> ketQuaDieuHuong = lanThu.navigationResult();
                    if (ketQuaDieuHuong == null || ketQuaDieuHuong.isFailure()) {
                        NguoiDungPhien.getInstance().clearSession();
                        JOptionPane.showMessageDialog(
                                DangNhapBieuMau.this,
                                "Unable to load navigation permissions. Sign in denied.",
                                "Access Denied",
                                JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    DaHoanTatDangNhapPhien completed = ketQua.valueOrThrow();
                    PhienVongDoiDichVu vongDoi = lanThu.lifecycle();
                    if (!lanThu.activateIfCurrent(() -> isDisplayable() && generation == lanThuTheHe)) return;
                    activated = vongDoi;

                    BangDieuKhienChinhManHinh bangDieuKhien = new BangDieuKhienChinhManHinh(
                            completed, ketQuaDieuHuong.valueOrThrow(), vongDoi);
                    bangDieuKhien.setVisible(true);
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    NguoiDungPhien.getInstance().clearSession();
                    JOptionPane.showMessageDialog(
                            DangNhapBieuMau.this, "Sign-in process was interrupted.", "Error", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException ex) {
                    MayTinhTacVuNenChanDoanLoi.logLoginSessionCompletionFailure(ex);
                    NguoiDungPhien.getInstance().clearSession();
                    JOptionPane.showMessageDialog(
                            DangNhapBieuMau.this, "Unable to connect or authenticate account.", "Error", JOptionPane.ERROR_MESSAGE);
                } catch (RuntimeException ex) {
                    if (activated != null) activated.clear();
                    else NguoiDungPhien.getInstance().clearSession();
                    MayTinhTacVuNenChanDoanLoi.logLoginSessionCompletionFailure(ex);
                    JOptionPane.showMessageDialog(DangNhapBieuMau.this, "Unable to complete sign in.", "Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    dangNhapDangCho = false;
                    if (isDisplayable()) {
                        setLoginControlsEnabled(true);
                        txtDangNhapTenTaiKhoan.requestFocusInWindow();
                    }
                }
            }
        }.execute();
    }

    // Gán đăng nhập controls cho phép thao tác
    private void setLoginControlsEnabled(boolean enabled) {
        btnDangNhapXacThuc.setEnabled(enabled);
        txtDangNhapTenTaiKhoan.setEnabled(enabled);
        pwdDangNhapMatKhau.setEnabled(enabled);
    }

    // Kiểm tra hợp lệ và scrub nếu không hợp lệ
    static boolean validateAndScrubIfInvalid(String username, char[] password) {
        if (username == null || username.trim().isEmpty() || password == null || password.length == 0) {
            if (password != null) java.util.Arrays.fill(password, '\0');
            return false;
        }
        return true;
    }

    // Chuyển sang đăng nhập failure thông báo
    static String toLoginFailureMessage(KetQua<?> result, String fallback) {
        return result == null ? fallback : result.getError().map(KetQua.ApplicationError::thongDiep).orElse(fallback);
    }

    // Xử lý prepare phiên làm việc
    static FinalizedLoginAttempt prepareSession(
            CompleteDangNhapPhienCommand command,
            java.util.function.Function<CompleteDangNhapPhienCommand, KetQua<DaHoanTatDangNhapPhien>> complete,
            java.util.function.Function<DaHoanTatDangNhapPhien, KetQua<Set<String>>> loadGrants,
            java.util.function.Supplier<PhienVongDoiDichVu> createLifecycle) {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Login I/O requires a worker.");
        KetQua<DaHoanTatDangNhapPhien> ketQua = complete.apply(command);
        if (ketQua.isFailure()) return new FinalizedLoginAttempt(ketQua, null, null);
        KetQua<Set<String>> dieuHuong = loadGrants.apply(ketQua.valueOrThrow());
        if (dieuHuong.isFailure()) return new FinalizedLoginAttempt(ketQua, dieuHuong, null);
        return new FinalizedLoginAttempt(ketQua, dieuHuong, Objects.requireNonNull(createLifecycle.get()));
    }

    // Chọn assigned
    static <T> T chooseAssigned(java.util.List<T> choices, java.util.function.Function<Object[], Object> prompt) {
        if (choices.size() == 1) return choices.get(0);
        if (choices.isEmpty()) return null;
        Object daChon = prompt.apply(choices.toArray());
        return choices.stream().filter(choice -> choice == daChon).findFirst().orElse(null);
    }

    record FinalizedLoginAttempt(
            KetQua<DaHoanTatDangNhapPhien> result,
            KetQua<Set<String>> navigationResult,
            PhienVongDoiDichVu lifecycle) {
        // Bật chế độ nếu hiện tại
        boolean activateIfCurrent(java.util.function.BooleanSupplier stillCurrent) {
            if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Session publication requires EDT.");
            if (!stillCurrent.getAsBoolean() || result.isFailure() || navigationResult == null
                    || navigationResult.isFailure() || lifecycle == null) return false;
            lifecycle.startSession(result.valueOrThrow());
            return true;
        }
    }

    // Chọn vai trò
    private RoleChoice chooseRole(java.util.List<RoleChoice> roles) {
        return chooseAssigned(roles, choices -> JOptionPane.showInputDialog(this,
                "Select working role:", "Select Role", JOptionPane.QUESTION_MESSAGE, null, choices, null));
    }

    static WorkScopeChoice chooseWorkScope(List<WorkScopeChoice> scopes, Function<Object[], Object> prompt) {
        var phamViTheoCoSo = new LinkedHashMap<Integer, WorkScopeChoice>();
        for (WorkScopeChoice phamVi : scopes) {
            // Khi có nhiều khoa tại một cơ sở, dùng mã khoa nhỏ nhất trong các khoa được gán.
            phamViTheoCoSo.merge(phamVi.idCoSo(), phamVi,
                    (current, candidate) -> current.idKhoa() <= candidate.idKhoa() ? current : candidate);
        }

        record FacilityOption(WorkScopeChoice scope) {
            @Override public String toString() {
                return scope.tenCoSo();
            }
        }
        List<FacilityOption> tuyChon = phamViTheoCoSo.values().stream().map(FacilityOption::new).toList();
        FacilityOption daChon = chooseAssigned(tuyChon, prompt);
        return daChon == null ? null : daChon.scope();
    }
}
