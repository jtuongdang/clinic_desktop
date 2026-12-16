package vn.clinicmanagement.desktop.modules.auth;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.config.GiaoDienHangSo;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.dashboard.MainBangDieuKhienCuaSo;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungCommand;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienCommand;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.authorization.DieuHuongQuyenHandler;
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

    private static final Color CARD_TITLE_COLOR = new Color(15, 41, 66);
    private static final Color INPUT_BORDER_COLOR = new Color(203, 213, 225);
    private static final Color INPUT_FOCUS_COLOR = new Color(24, 119, 242);
    private static final Color MUTED_TEXT_COLOR = new Color(100, 116, 139);
    private static final Color LINK_COLOR = new Color(24, 119, 242);
    private static final Color DIVIDER_COLOR = new Color(226, 232, 240);
    private static final String PREF_REMEMBER_USER = "rememberedUsername";

    private static BufferedImage bgImage = loadBackgroundImage();

    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JCheckBox chkRemember;
    private JButton btnLogin;
    private long attemptGeneration;
    private boolean loginPending;
    private final AuthenticateNguoiDungHandler authenticateUserHandler;
    private final CompleteDangNhapPhienHandler completeLoginSessionHandler;

    // Tải nền hình ảnh
    private static BufferedImage loadBackgroundImage() {
        try {
            InputStream is = DangNhapBieuMau.class.getResourceAsStream("/images/jtuongtech_login_bg.png");
            if (is != null) {
                try (is) {
                    return ImageIO.read(is);
                }
            }
            File file = new File("desktop/clinic-desktop/src/main/resources/images/jtuongtech_login_bg.png");
            if (file.exists()) {
                return ImageIO.read(file);
            }
            File fileAlt = new File("src/main/resources/images/jtuongtech_login_bg.png");
            if (fileAlt.exists()) {
                return ImageIO.read(fileAlt);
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
        this.authenticateUserHandler = Objects.requireNonNull(authenticateUserHandler, "authenticateUserHandler");
        this.completeLoginSessionHandler = Objects.requireNonNull(
                completeLoginSessionHandler, "completeLoginSessionHandler");
        NguoiDungPhien.getInstance().clearSession();
        initUI();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                attemptGeneration++;
                NguoiDungPhien.getInstance().clearSession();
            }
        });
    }

    @Override public void dispose() {
        attemptGeneration++;
        super.dispose();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setTitle("Sign In - JTuongTech Clinic Management");
        setSize(1280, 760);
        setMinimumSize(new Dimension(960, 600));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel rootPanel = new JPanel(new GridBagLayout()) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                int w = getWidth();
                int h = getHeight();
                if (bgImage != null) {
                    double scale = Math.max((double) w / bgImage.getWidth(), (double) h / bgImage.getHeight());
                    int dw = Math.max(1, (int) Math.round(bgImage.getWidth() * scale));
                    int dh = Math.max(1, (int) Math.round(bgImage.getHeight() * scale));
                    int dx = (w - dw) / 2;
                    int dy = (h - dh) / 2;
                    g2.drawImage(bgImage, dx, dy, dw, dh, null);
                } else {
                    g2.setPaint(new GradientPaint(0, 0, new Color(215, 234, 250), w, h, new Color(240, 247, 255)));
                    g2.fillRect(0, 0, w, h);
                }
                g2.dispose();
            }
        };

        // Floating rounded white Sign In card on the right side
        JPanel card = new JPanel(new GridBagLayout()) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int shadow = 14;
                int w = getWidth() - shadow * 2;
                int h = getHeight() - shadow * 2;
                for (int i = shadow; i >= 1; i--) {
                    int alpha = Math.max(2, 22 - i * 2);
                    g2.setColor(new Color(15, 23, 42, alpha));
                    g2.fill(new RoundRectangle2D.Float(shadow - i + 2, shadow - i + 4, w + i * 2 - 4, h + i * 2 - 4, 24, 24));
                }
                g2.setColor(new Color(255, 255, 255, 248));
                g2.fill(new RoundRectangle2D.Float(shadow, shadow, w, h, 20, 20));
                g2.setColor(new Color(226, 232, 240, 180));
                g2.draw(new RoundRectangle2D.Float(shadow, shadow, w, h, 20, 20));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(46, 48, 42, 48));
        card.setPreferredSize(new Dimension(438, 478));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblTitle = new JLabel("Sign In");
        lblTitle.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 28));
        lblTitle.setForeground(CARD_TITLE_COLOR);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(lblTitle, gbc);

        JLabel lblSub = new JLabel("Access your system account");
        lblSub.setFont(new Font(UngDungPhongChu.FAMILY, Font.PLAIN, 14));
        lblSub.setForeground(MUTED_TEXT_COLOR);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 24, 0);
        card.add(lblSub, gbc);

        // Username field with icon + placeholder
        txtUsername = createPlaceholderTextField("Username");
        txtUsername.getAccessibleContext().setAccessibleName("Username");
        JPanel userFieldWrap = createInputWrapper(createUserIcon(), txtUsername, null);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(userFieldWrap, gbc);

        // Password field with lock icon + placeholder + eye toggle
        txtPassword = createPlaceholderPasswordField("Password");
        txtPassword.getAccessibleContext().setAccessibleName("Password");
        char defaultEcho = txtPassword.getEchoChar();
        JButton btnTogglePass = new JButton(createEyeIcon(false));
        btnTogglePass.setBorderPainted(false);
        btnTogglePass.setContentAreaFilled(false);
        btnTogglePass.setToolTipText("Show password");
        btnTogglePass.getAccessibleContext().setAccessibleName("Show password");
        btnTogglePass.setOpaque(false);
        btnTogglePass.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnTogglePass.setPreferredSize(new Dimension(32, 32));
        btnTogglePass.addActionListener(e -> {
            boolean hidden = txtPassword.getEchoChar() != 0;
            txtPassword.setEchoChar(hidden ? (char) 0 : defaultEcho);
            btnTogglePass.setIcon(createEyeIcon(hidden));
            String action = hidden ? "Hide password" : "Show password";
            btnTogglePass.setToolTipText(action);
            btnTogglePass.getAccessibleContext().setAccessibleName(action);
        });
        JPanel passFieldWrap = createInputWrapper(createLockIcon(), txtPassword, btnTogglePass);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(passFieldWrap, gbc);

        // Remember me & Forgot password row
        JPanel optionsRow = new JPanel(new BorderLayout());
        optionsRow.setOpaque(false);

        chkRemember = new JCheckBox("Remember me");
        chkRemember.setOpaque(false);
        chkRemember.setFocusPainted(false);
        chkRemember.setFont(new Font(UngDungPhongChu.FAMILY, Font.PLAIN, 13));
        chkRemember.setForeground(new Color(71, 85, 105));

        String savedUser = Preferences.userNodeForPackage(DangNhapBieuMau.class).get(PREF_REMEMBER_USER, "");
        if (!savedUser.isBlank()) {
            txtUsername.setText(savedUser);
            chkRemember.setSelected(true);
        }

        JButton btnForgot = new JButton("Forgot password?");
        btnForgot.setFont(new Font(UngDungPhongChu.FAMILY, Font.PLAIN, 13));
        btnForgot.setForeground(LINK_COLOR);
        btnForgot.setContentAreaFilled(false);
        btnForgot.setBorder(new EmptyBorder(0, 2, 0, 2));
        btnForgot.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnForgot.addActionListener(event -> JOptionPane.showMessageDialog(this,
                "Please contact your system administrator to reset your password.",
                "Password Recovery", JOptionPane.INFORMATION_MESSAGE));

        optionsRow.add(chkRemember, BorderLayout.WEST);
        optionsRow.add(btnForgot, BorderLayout.EAST);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 22, 0);
        card.add(optionsRow, gbc);

        // Primary rounded blue Sign In button
        btnLogin = new JButton("Sign In") {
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
        btnLogin.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 15));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFocusPainted(false);
        btnLogin.setBorderPainted(false);
        btnLogin.setContentAreaFilled(false);
        btnLogin.setOpaque(false);
        btnLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogin.setPreferredSize(new Dimension(200, 44));
        btnLogin.addActionListener(e -> onLogin());
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 26, 0);
        card.add(btnLogin, gbc);

        // Divider + Copyright footer
        JSeparator sep = new JSeparator();
        sep.setForeground(DIVIDER_COLOR);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(sep, gbc);

        JLabel lblFooter = new JLabel("© 2026 JTuongTech · JIEXIANGTECH", SwingConstants.CENTER);
        lblFooter.setFont(new Font(UngDungPhongChu.FAMILY, Font.PLAIN, 12));
        lblFooter.setForeground(MUTED_TEXT_COLOR);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(lblFooter, gbc);

        GridBagConstraints rootGbc = new GridBagConstraints();
        rootGbc.gridx = 0;
        rootGbc.gridy = 0;
        rootGbc.weightx = 1.0;
        rootGbc.weighty = 1.0;
        rootGbc.anchor = GridBagConstraints.EAST;
        rootGbc.insets = new Insets(24, 24, 24, 72);
        rootPanel.add(card, rootGbc);

        setContentPane(rootPanel);
        getRootPane().setDefaultButton(btnLogin);
    }

    // Tạo chữ gợi ý nội dung chữ ô nhập
    private JTextField createPlaceholderTextField(String placeholder) {
        JTextField field = new JTextField() {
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
        field.setFont(new Font(UngDungPhongChu.FAMILY, Font.PLAIN, 14));
        field.setBorder(new EmptyBorder(4, 6, 4, 6));
        field.setOpaque(false);
        return field;
    }

    // Tạo chữ gợi ý password ô nhập
    private JPasswordField createPlaceholderPasswordField(String placeholder) {
        JPasswordField field = new JPasswordField() {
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
        field.setFont(new Font(UngDungPhongChu.FAMILY, Font.PLAIN, 14));
        field.setBorder(new EmptyBorder(4, 6, 4, 6));
        field.setOpaque(false);
        return field;
    }

    // Tạo ô nhập khung bọc
    private JPanel createInputWrapper(Icon leftIcon, JComponent input, JComponent rightComponent) {
        JPanel wrap = new JPanel(new BorderLayout(4, 0)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.setColor(input.isFocusOwner() ? INPUT_FOCUS_COLOR : INPUT_BORDER_COLOR);
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        wrap.setOpaque(false);
        wrap.setPreferredSize(new Dimension(200, 44));
        wrap.setBorder(new EmptyBorder(2, 10, 2, 8));
        input.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { wrap.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { wrap.repaint(); }
        });
        JLabel iconLbl = new JLabel(leftIcon);
        iconLbl.setBorder(new EmptyBorder(0, 2, 0, 2));
        wrap.add(iconLbl, BorderLayout.WEST);
        wrap.add(input, BorderLayout.CENTER);
        if (rightComponent != null) wrap.add(rightComponent, BorderLayout.EAST);
        return wrap;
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
                g2.setColor(MUTED_TEXT_COLOR);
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
                g2.setColor(MUTED_TEXT_COLOR);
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
                g2.setColor(MUTED_TEXT_COLOR);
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
    private void onLogin() {
        if (loginPending || !isDisplayable()) return;
        final long generation = ++attemptGeneration;
        NguoiDungPhien.getInstance().clearSession();
        String username = txtUsername.getText().trim();
        char[] password = txtPassword.getPassword();

        if (!validateAndScrubIfInvalid(username, password)) {
            JOptionPane.showMessageDialog(this, "Please enter both username and password.", "Warning", JOptionPane.WARNING_MESSAGE);
            (username.isEmpty() ? txtUsername : txtPassword).requestFocusInWindow();
            return;
        }
        Preferences prefs = Preferences.userNodeForPackage(DangNhapBieuMau.class);
        if (chkRemember.isSelected()) prefs.put(PREF_REMEMBER_USER, username);
        else prefs.remove(PREF_REMEMBER_USER);

        loginPending = true;
        setLoginControlsEnabled(false);
        txtPassword.setText("");
        AuthenticateNguoiDungCommand command = new AuthenticateNguoiDungCommand(username, password);
        java.util.Arrays.fill(password, '\0');

        new SwingWorker<KetQua<DaXacThucNguoiDung>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<DaXacThucNguoiDung> doInBackground() {
                return authenticateUserHandler.handle(command);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (!isDisplayable() || generation != attemptGeneration) return;
                boolean finalizing = false;
                try {
                    KetQua<DaXacThucNguoiDung> result = get();
                    if (result.isFailure()) {
                        String message = toLoginFailureMessage(result, "Unable to sign in.");
                        JOptionPane.showMessageDialog(DangNhapBieuMau.this, message, "Sign In Failed", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    DaXacThucNguoiDung user = result.valueOrThrow();
                    RoleChoice role = chooseRole(user.roles());
                    if (role == null) return;
                    WorkScopeChoice scope = chooseWorkScope(user.workScopes(), choices -> JOptionPane.showInputDialog(
                            DangNhapBieuMau.this, "Chọn cơ sở làm việc:", "Chọn cơ sở",
                            JOptionPane.QUESTION_MESSAGE, null, choices, null));
                    if (scope == null || !isDisplayable() || generation != attemptGeneration) return;

                    finalizing = true;
                    finalizeLoginSession(user, role, scope, generation);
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
                        loginPending = false;
                        setLoginControlsEnabled(true);
                        txtUsername.requestFocusInWindow();
                    }
                }
            }
        }.execute();
    }

    // Xử lý finalize đăng nhập phiên làm việc
    private void finalizeLoginSession(DaXacThucNguoiDung user, RoleChoice role, WorkScopeChoice scope, long generation) {
        CompleteDangNhapPhienCommand finalizeCommand = new CompleteDangNhapPhienCommand(user, role, scope);
        new SwingWorker<FinalizedLoginAttempt, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected FinalizedLoginAttempt doInBackground() {
                FinalizedLoginAttempt attempt = prepareSession(finalizeCommand,
                        completeLoginSessionHandler::handle,
                        completed -> XacThucCompositionRoot.createNavigationPermissionsHandler().handle(
                                completed.role().id(), completed.role().code()),
                        () -> XacThucCompositionRoot.createSessionLifecycleService(NguoiDungPhien.getInstance()));
                if (attempt.lifecycle() != null) {
                    // Giải mã tài nguyên chào mừng ngoài EDT trước khi dựng giao diện Swing.
                    try { Class.forName("vn.clinicmanagement.desktop.modules.home.TrangChuChaoMungDesktop"); }
                    catch (ClassNotFoundException ex) { throw new IllegalStateException("Welcome view unavailable."); }
                }
                return attempt;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (!isDisplayable() || generation != attemptGeneration) return;
                PhienVongDoiDichVu activated = null;
                try {
                    FinalizedLoginAttempt attempt = get();
                    KetQua<DaHoanTatDangNhapPhien> result = attempt.result();
                    if (result.isFailure()) {
                        NguoiDungPhien.getInstance().clearSession();
                        String message = toLoginFailureMessage(result, "Unable to complete sign in.");
                        JOptionPane.showMessageDialog(
                                DangNhapBieuMau.this, message, "Sign In Failed", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    KetQua<Set<String>> navigationResult = attempt.navigationResult();
                    if (navigationResult == null || navigationResult.isFailure()) {
                        NguoiDungPhien.getInstance().clearSession();
                        JOptionPane.showMessageDialog(
                                DangNhapBieuMau.this,
                                "Unable to load navigation permissions. Sign in denied.",
                                "Access Denied",
                                JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    DaHoanTatDangNhapPhien completed = result.valueOrThrow();
                    PhienVongDoiDichVu lifecycle = attempt.lifecycle();
                    if (!attempt.activateIfCurrent(() -> isDisplayable() && generation == attemptGeneration)) return;
                    activated = lifecycle;

                    MainBangDieuKhienCuaSo dashboard = new MainBangDieuKhienCuaSo(
                            completed, navigationResult.valueOrThrow(), lifecycle);
                    dashboard.setVisible(true);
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
                    loginPending = false;
                    if (isDisplayable()) {
                        setLoginControlsEnabled(true);
                        txtUsername.requestFocusInWindow();
                    }
                }
            }
        }.execute();
    }

    // Gán đăng nhập controls cho phép thao tác
    private void setLoginControlsEnabled(boolean enabled) {
        btnLogin.setEnabled(enabled);
        txtUsername.setEnabled(enabled);
        txtPassword.setEnabled(enabled);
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
        return result == null ? fallback : result.getError().map(KetQua.ApplicationError::message).orElse(fallback);
    }

    // Xử lý prepare phiên làm việc
    static FinalizedLoginAttempt prepareSession(
            CompleteDangNhapPhienCommand command,
            java.util.function.Function<CompleteDangNhapPhienCommand, KetQua<DaHoanTatDangNhapPhien>> complete,
            java.util.function.Function<DaHoanTatDangNhapPhien, KetQua<Set<String>>> loadGrants,
            java.util.function.Supplier<PhienVongDoiDichVu> createLifecycle) {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Login I/O requires a worker.");
        KetQua<DaHoanTatDangNhapPhien> result = complete.apply(command);
        if (result.isFailure()) return new FinalizedLoginAttempt(result, null, null);
        KetQua<Set<String>> navigation = loadGrants.apply(result.valueOrThrow());
        if (navigation.isFailure()) return new FinalizedLoginAttempt(result, navigation, null);
        return new FinalizedLoginAttempt(result, navigation, Objects.requireNonNull(createLifecycle.get()));
    }

    // Chọn assigned
    static <T> T chooseAssigned(java.util.List<T> choices, java.util.function.Function<Object[], Object> prompt) {
        if (choices.size() == 1) return choices.get(0);
        if (choices.isEmpty()) return null;
        Object selected = prompt.apply(choices.toArray());
        return choices.stream().filter(choice -> choice == selected).findFirst().orElse(null);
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
        var scopeByFacility = new LinkedHashMap<Integer, WorkScopeChoice>();
        for (WorkScopeChoice scope : scopes) {
            // Khi có nhiều khoa tại một cơ sở, dùng mã khoa nhỏ nhất trong các khoa được gán.
            scopeByFacility.merge(scope.facilityId(), scope,
                    (current, candidate) -> current.departmentId() <= candidate.departmentId() ? current : candidate);
        }

        record FacilityOption(WorkScopeChoice scope) {
            @Override public String toString() {
                return scope.facilityName();
            }
        }
        List<FacilityOption> options = scopeByFacility.values().stream().map(FacilityOption::new).toList();
        FacilityOption selected = chooseAssigned(options, prompt);
        return selected == null ? null : selected.scope();
    }
}
