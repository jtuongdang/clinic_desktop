package vn.clinicmanagement.desktop.modules.pharmacy.giaodien;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;

import vn.clinicmanagement.desktop.modules.pharmacy.baocao.NhaThuocBaoCaoMenu;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/**
 * Thanh công cụ phụ (Sub-Toolbar) trên đầu màn hình Quản lý Kho / Tủ Trực Vật Tư.
 * Khớp 100% tỷ lệ và màu sắc ảnh mẫu EHC.
 */
public class NhaThuocPhuThanhCongCu extends JPanel {

    private final JButton btnNhaThuocPhuTrinhDon;
    private final JButton btnNhaThuocPhuBaoCao;
    private final JButton btnNhaThuocPhuDanhSach;
    private final JButton btnNhaThuocPhuXuat;
    // Lấy nút xuất
    public JButton getBtnExport(){return btnNhaThuocPhuXuat;}
    private final JButton btnNhaThuocPhuTao;
    private final JButton btnNhaThuocPhuTimKiem2;
    private final JTextField txtNhaThuocPhuTicketMa;
    private final JTextField txtNhaThuocPhuTuNgay;
    private final JTextField txtNhaThuocPhuDenNgay;

    private JComboBox<String> cmpNhaThuocPhuTimKiemCheDo;
    private JPopupMenu pumNhaThuocPhuMauTimKiem;
    private Consumer<String> timKiemBoLangNghe;
    /** Hàm được gọi khi chọn một loại phiếu trong menu. */
    private Consumer<String> taoPhieuBoLangNghe;
    private final NhaThuocTaoPhieuMenu cmpNhaThuocPhuTaoPhieu;
    private final NhaThuocDanhSachMenu cmpNhaThuocPhuDanhSach;
    private Consumer<INhaThuocDanhSachRepository.DanhSach> danhSachBoLangNghe;
    private Runnable vatTuDanhSachBoLangNghe;
    private final NhaThuocBaoCaoMenu cmpNhaThuocPhuBaoCao;
    private Consumer<INhaThuocBaoCaoRepository.LoaiBaoCao> baoCaoBoLangNghe;
    // Lấy danh sách menu
    public NhaThuocDanhSachMenu getListMenu(){return cmpNhaThuocPhuDanhSach;}
    // Gán khi danh sách đang chọn
    public void setOnListSelected(Consumer<INhaThuocDanhSachRepository.DanhSach> listener){danhSachBoLangNghe=listener;}
    // Gán khi vật tư danh sách đang chọn
    public void setOnSupplyListSelected(Runnable listener){vatTuDanhSachBoLangNghe=listener;}
    // Lấy báo cáo menu
    public NhaThuocBaoCaoMenu getReportMenu(){return cmpNhaThuocPhuBaoCao;}
    // Gán khi báo cáo đang chọn
    public void setOnReportSelected(Consumer<INhaThuocBaoCaoRepository.LoaiBaoCao> listener){baoCaoBoLangNghe=listener;}


    public NhaThuocPhuThanhCongCu() {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(1000, 58));
        setBackground(new Color(235, 241, 247));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(189, 202, 215)));

        // --- CỤM BÊN TRÁI: Menu, Báo Cáo, Danh Sách, Tạo Phiếu, Mã Phiếu ---
        JPanel pnlNhaThuocPhuTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlNhaThuocPhuTrai.setOpaque(false);

        btnNhaThuocPhuTrinhDon = createToolbarButton("Menu", NhaThuocBieuTuong.createMenuIcon(), false);
        btnNhaThuocPhuBaoCao = createToolbarButton("Báo Cáo ▾", NhaThuocBieuTuong.createReportIcon(), false);
        cmpNhaThuocPhuBaoCao = new NhaThuocBaoCaoMenu(type -> {
            if (baoCaoBoLangNghe != null) {
                baoCaoBoLangNghe.accept(type);
            }
        });
        cmpNhaThuocPhuBaoCao.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                btnNhaThuocPhuBaoCao.putClientProperty("menuTaoPhieuMo", true);
                btnNhaThuocPhuBaoCao.repaint();
            }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {
                btnNhaThuocPhuBaoCao.putClientProperty("menuTaoPhieuMo", false);
                btnNhaThuocPhuBaoCao.repaint();
            }
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {
                popupMenuWillBecomeInvisible(e);
            }
        });
        btnNhaThuocPhuBaoCao.addActionListener(e -> {
            if (cmpNhaThuocPhuBaoCao.isVisible()) {
                cmpNhaThuocPhuBaoCao.setVisible(false);
            } else if (btnNhaThuocPhuBaoCao.isShowing()) {
                cmpNhaThuocPhuBaoCao.show(btnNhaThuocPhuBaoCao, 0, btnNhaThuocPhuBaoCao.getHeight());
            }
        });
        btnNhaThuocPhuBaoCao.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "openReportMenu");
        btnNhaThuocPhuBaoCao.getActionMap().put("openReportMenu", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                btnNhaThuocPhuBaoCao.doClick();
            }
        });
        btnNhaThuocPhuXuat=createToolbarButton("Xuất Dữ Liệu",NhaThuocBieuTuong.createReportIcon(),false);
        btnNhaThuocPhuXuat.setPreferredSize(new Dimension(92,54));
        btnNhaThuocPhuDanhSach = createToolbarButton("Danh Sách", NhaThuocBieuTuong.createListIcon(), false);
        cmpNhaThuocPhuDanhSach=new NhaThuocDanhSachMenu(
                type->{if(danhSachBoLangNghe!=null)danhSachBoLangNghe.accept(type);},
                ()->{if(vatTuDanhSachBoLangNghe!=null)vatTuDanhSachBoLangNghe.run();});
        cmpNhaThuocPhuDanhSach.addPopupMenuListener(new javax.swing.event.PopupMenuListener(){
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e){btnNhaThuocPhuDanhSach.putClientProperty("menuTaoPhieuMo",true);btnNhaThuocPhuDanhSach.repaint();}
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e){btnNhaThuocPhuDanhSach.putClientProperty("menuTaoPhieuMo",false);btnNhaThuocPhuDanhSach.repaint();}
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e){popupMenuWillBecomeInvisible(e);}
        });
        btnNhaThuocPhuDanhSach.addActionListener(e->{if(cmpNhaThuocPhuDanhSach.isVisible())cmpNhaThuocPhuDanhSach.setVisible(false);else if(btnNhaThuocPhuDanhSach.isShowing())cmpNhaThuocPhuDanhSach.show(btnNhaThuocPhuDanhSach,0,btnNhaThuocPhuDanhSach.getHeight());});
        btnNhaThuocPhuDanhSach.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"),"openList");
        btnNhaThuocPhuDanhSach.getActionMap().put("openList",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){btnNhaThuocPhuDanhSach.doClick();}});
        // // Đang chọn (highlight)
        btnNhaThuocPhuTao = createToolbarButton("Tạo Phiếu ▾", NhaThuocBieuTuong.createPlusIcon(), false);
        btnNhaThuocPhuTao.setContentAreaFilled(false);
        btnNhaThuocPhuTao.getAccessibleContext().setAccessibleName("Tạo Phiếu");
        cmpNhaThuocPhuTaoPhieu = new NhaThuocTaoPhieuMenu(type -> {
            if (taoPhieuBoLangNghe != null) taoPhieuBoLangNghe.accept(type);
        });
        cmpNhaThuocPhuTaoPhieu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) { highlightCreate(true); }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) { highlightCreate(false); }
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) { highlightCreate(false); }
        });
        btnNhaThuocPhuTao.addActionListener(e -> {
            if (cmpNhaThuocPhuTaoPhieu.isVisible()) cmpNhaThuocPhuTaoPhieu.setVisible(false);
            else if (btnNhaThuocPhuTao.isShowing()) cmpNhaThuocPhuTaoPhieu.show(btnNhaThuocPhuTao, 0, btnNhaThuocPhuTao.getHeight());
        });
        btnNhaThuocPhuTao.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "openCreateMenu");
        btnNhaThuocPhuTao.getActionMap().put("openCreateMenu", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { btnNhaThuocPhuTao.doClick(); }
        });

        JLabel lblNhaThuocPhuMaPhieu = new JLabel("Mã phiếu:");
        lblNhaThuocPhuMaPhieu.setFont(UngDungPhongChu.THAN_DAM);
        lblNhaThuocPhuMaPhieu.setForeground(new Color(20, 20, 20));
        lblNhaThuocPhuMaPhieu.setBorder(new EmptyBorder(0, 8, 0, 2));

        txtNhaThuocPhuTicketMa = new JTextField();
        txtNhaThuocPhuTicketMa.setFont(UngDungPhongChu.THAN);
        txtNhaThuocPhuTicketMa.setPreferredSize(new Dimension(115, 24));
        txtNhaThuocPhuTicketMa.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(165, 180, 196), 1),
                new EmptyBorder(1, 4, 1, 4)
        ));
        txtNhaThuocPhuTicketMa.addActionListener(e -> triggerSearch());

        pnlNhaThuocPhuTrai.add(btnNhaThuocPhuTrinhDon);
        pnlNhaThuocPhuTrai.add(btnNhaThuocPhuBaoCao);
        pnlNhaThuocPhuTrai.add(btnNhaThuocPhuXuat);
        pnlNhaThuocPhuTrai.add(btnNhaThuocPhuDanhSach);
        pnlNhaThuocPhuTrai.add(btnNhaThuocPhuTao);


        // --- CỤM BÊN PHẢI: Tìm theo, Mã phiếu, Từ ngày, Đến ngày, Nút Tìm Kiếm ▾ ---
        JPanel pnlNhaThuocPhuPhai = new JPanel(new BorderLayout(8, 0));
        pnlNhaThuocPhuPhai.setOpaque(false);
        pnlNhaThuocPhuPhai.setBorder(new EmptyBorder(4, 4, 4, 6));

        JLabel lblNhaThuocPhuTimTheo = new JLabel("Tìm theo:");
        lblNhaThuocPhuTimTheo.setFont(UngDungPhongChu.THAN);
        lblNhaThuocPhuTimTheo.setForeground(new Color(30, 30, 30));

        cmpNhaThuocPhuTimKiemCheDo = new JComboBox<>(new String[]{"Hiển thị tổng hợp", "Ngày tạo", "Ngày nhập xuất"});
        cmpNhaThuocPhuTimKiemCheDo.setFont(UngDungPhongChu.THAN);
        cmpNhaThuocPhuTimKiemCheDo.setBackground(Color.WHITE);
        cmpNhaThuocPhuTimKiemCheDo.setPreferredSize(new Dimension(140, 22));
        cmpNhaThuocPhuTimKiemCheDo.addActionListener(e -> triggerSearch());

        lblNhaThuocPhuMaPhieu.setBorder(new EmptyBorder(0, 0, 0, 0));
        txtNhaThuocPhuTicketMa.setPreferredSize(new Dimension(140, 22));

        JLabel lblNhaThuocPhuTuNgay = new JLabel("Từ ngày:");
        lblNhaThuocPhuTuNgay.setFont(UngDungPhongChu.THAN);
        lblNhaThuocPhuTuNgay.setForeground(new Color(30, 30, 30));

        var ngayHienTai=java.time.LocalDate.now();
        var dinhDangNgay=java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        txtNhaThuocPhuTuNgay = createDateTimeBox("00:00 " + ngayHienTai.minusDays(29).format(dinhDangNgay));

        JLabel lblNhaThuocPhuDenNgay = new JLabel("Đến ngày:");
        lblNhaThuocPhuDenNgay.setFont(UngDungPhongChu.THAN);
        lblNhaThuocPhuDenNgay.setForeground(new Color(30, 30, 30));

        txtNhaThuocPhuDenNgay = createDateTimeBox("23:59 " + ngayHienTai.format(dinhDangNgay));

        pumNhaThuocPhuMauTimKiem = buildSearchPresetMenu();
        btnNhaThuocPhuTimKiem2 = createSearchButton();
        btnNhaThuocPhuTimKiem2.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e) || e.getX() >= btnNhaThuocPhuTimKiem2.getWidth() - 22) {
                    e.consume();
                    btnNhaThuocPhuTimKiem2.putClientProperty("skipNextClick", Boolean.TRUE);
                    if (btnNhaThuocPhuTimKiem2.isShowing()) {
                        pumNhaThuocPhuMauTimKiem.show(btnNhaThuocPhuTimKiem2, btnNhaThuocPhuTimKiem2.getWidth() - pumNhaThuocPhuMauTimKiem.getPreferredSize().width, btnNhaThuocPhuTimKiem2.getHeight());
                    }
                }
            }
        });
        btnNhaThuocPhuTimKiem2.addActionListener(e -> {
            if (Boolean.TRUE.equals(btnNhaThuocPhuTimKiem2.getClientProperty("skipNextClick"))) {
                btnNhaThuocPhuTimKiem2.putClientProperty("skipNextClick", Boolean.FALSE);
                return;
            }
            triggerSearch();
        });
        btnNhaThuocPhuTimKiem2.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "openSearchPresets");
        btnNhaThuocPhuTimKiem2.getActionMap().put("openSearchPresets", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (btnNhaThuocPhuTimKiem2.isShowing()) {
                    pumNhaThuocPhuMauTimKiem.show(btnNhaThuocPhuTimKiem2, btnNhaThuocPhuTimKiem2.getWidth() - pumNhaThuocPhuMauTimKiem.getPreferredSize().width, btnNhaThuocPhuTimKiem2.getHeight());
                }
            }
        });

        JPanel pnlNhaThuocPhuTruong = new JPanel(new GridBagLayout());
        pnlNhaThuocPhuTruong.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(1, 4, 1, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = 0;
        gbc.gridx = 0; pnlNhaThuocPhuTruong.add(lblNhaThuocPhuTimTheo, gbc);
        gbc.gridx = 1; pnlNhaThuocPhuTruong.add(cmpNhaThuocPhuTimKiemCheDo, gbc);
        gbc.gridx = 2; pnlNhaThuocPhuTruong.add(lblNhaThuocPhuTuNgay, gbc);
        gbc.gridx = 3; pnlNhaThuocPhuTruong.add(txtNhaThuocPhuTuNgay, gbc);
        gbc.gridy = 1;
        gbc.gridx = 0; pnlNhaThuocPhuTruong.add(lblNhaThuocPhuMaPhieu, gbc);
        gbc.gridx = 1; pnlNhaThuocPhuTruong.add(txtNhaThuocPhuTicketMa, gbc);
        gbc.gridx = 2; pnlNhaThuocPhuTruong.add(lblNhaThuocPhuDenNgay, gbc);
        gbc.gridx = 3; pnlNhaThuocPhuTruong.add(txtNhaThuocPhuDenNgay, gbc);
        pnlNhaThuocPhuPhai.add(pnlNhaThuocPhuTruong, BorderLayout.CENTER);
        pnlNhaThuocPhuPhai.add(btnNhaThuocPhuTimKiem2, BorderLayout.EAST);

        add(pnlNhaThuocPhuTrai, BorderLayout.WEST);
        add(pnlNhaThuocPhuPhai, BorderLayout.EAST);
    }

    /** Tô nền nút khi menu đang mở; tự bỏ chọn khi đóng hoặc nhấn Escape. */
    private void highlightCreate(boolean visible) {
        btnNhaThuocPhuTao.putClientProperty("menuTaoPhieuMo", visible);
        btnNhaThuocPhuTao.repaint();
    }

    /** Đăng ký xử lý khi chọn một loại phiếu, chưa gắn thao tác ghi dữ liệu. */
    public void setOnCreateTicketListener(Consumer<String> listener) {
        this.taoPhieuBoLangNghe = listener;
    }

    // Lấy tạo phiếu menu
    public NhaThuocTaoPhieuMenu getCreateTicketMenu() {
        return cmpNhaThuocPhuTaoPhieu;
    }

    // Tạo thanh công cụ nút bấm
    private JButton createToolbarButton(String text, Icon icon, boolean isSelected) {
        Icon bieuTuongLon=new Icon(){
            // Trả về chiều rộng biểu tượng
            public int getIconWidth(){return 24;}public int getIconHeight(){return 24;}
            // Vẽ biểu tượng trên giao diện
            public void paintIcon(Component c,Graphics g,int x,int y){var banSao=(Graphics2D)g.create();banSao.translate(x,y);banSao.scale(24d/icon.getIconWidth(),24d/icon.getIconHeight());icon.paintIcon(c,banSao,0,0);banSao.dispose();}
        };
        JButton btnNhaThuocPhuTrinhDonTaoPhieuMo = new JButton(text, bieuTuongLon) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                if (isSelected || Boolean.TRUE.equals(getClientProperty("menuTaoPhieuMo"))) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(220, 233, 246));
                    g2.fill(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 4, 4));
                    g2.setColor(new Color(75, 145, 215));
                    g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3, 4, 4));
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };

        btnNhaThuocPhuTrinhDonTaoPhieuMo.setFont(UngDungPhongChu.NHO);
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setForeground(new Color(25, 35, 45));
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setFocusPainted(false);
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setContentAreaFilled(!isSelected);
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setOpaque(false);
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setIconTextGap(2);
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setVerticalTextPosition(SwingConstants.BOTTOM);btnNhaThuocPhuTrinhDonTaoPhieuMo.setHorizontalTextPosition(SwingConstants.CENTER);
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setPreferredSize(new Dimension(text.equals("Menu")?54:text.startsWith("Tạo")?88:80,54));
        btnNhaThuocPhuTrinhDonTaoPhieuMo.setMargin(new Insets(2, 6, 2, 6));

        if (!isSelected) {
            btnNhaThuocPhuTrinhDonTaoPhieuMo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            btnNhaThuocPhuTrinhDonTaoPhieuMo.addMouseListener(new MouseAdapter() {
                // Xử lý khi chuột đi vào vùng giao diện
                @Override
                public void mouseEntered(MouseEvent e) {
                    btnNhaThuocPhuTrinhDonTaoPhieuMo.setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(new Color(185, 205, 225), 1),
                            new EmptyBorder(1, 5, 1, 5)
                    ));
                }

                // Xử lý khi chuột rời khỏi vùng giao diện
                @Override
                public void mouseExited(MouseEvent e) {
                    btnNhaThuocPhuTrinhDonTaoPhieuMo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                }
            });
        }

        return btnNhaThuocPhuTrinhDonTaoPhieuMo;
    }

    // Tạo ngày thời gian hộp
    private JTextField createDateTimeBox(String text) {
        JTextField txtNhaThuocPhuTf2 = new JTextField(text);
        txtNhaThuocPhuTf2.setFont(UngDungPhongChu.THAN);
        txtNhaThuocPhuTf2.setEditable(true);
        txtNhaThuocPhuTf2.setPreferredSize(new Dimension(132, 22));
        txtNhaThuocPhuTf2.setBackground(Color.WHITE);

        // Icon mũi tên trỏ xuống bên phải — bấm để chọn nhanh ngày
        txtNhaThuocPhuTf2.setLayout(new BorderLayout());
        JLabel lblNhaThuocPhuMuiTen2 = new JLabel(NhaThuocBieuTuong.createSmallArrowDownIcon());
        lblNhaThuocPhuMuiTen2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblNhaThuocPhuMuiTen2.setBorder(new EmptyBorder(0, 2, 0, 4));
        lblNhaThuocPhuMuiTen2.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                pickDateForField(txtNhaThuocPhuTf2);
            }
        });
        txtNhaThuocPhuTf2.add(lblNhaThuocPhuMuiTen2, BorderLayout.EAST);
        txtNhaThuocPhuTf2.addActionListener(e -> triggerSearch());

        txtNhaThuocPhuTf2.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(165, 180, 196), 1),
                new EmptyBorder(1, 6, 1, 18)
        ));
        return txtNhaThuocPhuTf2;
    }

    // Chọn ngày cho ô nhập
    private void pickDateForField(JTextField txtNhaThuocPhuTf) {
        if (GraphicsEnvironment.isHeadless()) return;
        var fmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT);
        java.time.LocalDateTime hienTai;
        try {
            hienTai = java.time.LocalDateTime.parse(txtNhaThuocPhuTf.getText().trim(), fmt);
        } catch (Exception ex) {
            hienTai = java.time.LocalDateTime.now();
        }
        var spnNhaThuocPhuBoChonSo = new JSpinner(new SpinnerDateModel(java.sql.Timestamp.valueOf(hienTai), null, null, java.util.Calendar.DAY_OF_MONTH));
        spnNhaThuocPhuBoChonSo.setEditor(new JSpinner.DateEditor(spnNhaThuocPhuBoChonSo, "HH:mm dd/MM/yyyy"));
        if (JOptionPane.showConfirmDialog(this, spnNhaThuocPhuBoChonSo, "Chọn ngày giờ", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                spnNhaThuocPhuBoChonSo.commitEdit();
                java.util.Date val = (java.util.Date) spnNhaThuocPhuBoChonSo.getValue();
                txtNhaThuocPhuTf.setText(new java.text.SimpleDateFormat("HH:mm dd/MM/yyyy").format(val));
                triggerSearch();
            } catch (java.text.ParseException ignored) {}
        }
    }

    // Dựng tìm kiếm preset menu
    private JPopupMenu buildSearchPresetMenu() {
        JPopupMenu pumNhaThuocPhuTrinhDon = new JPopupMenu();
        pumNhaThuocPhuTrinhDon.setBackground(Color.WHITE);
        pumNhaThuocPhuTrinhDon.setBorder(new LineBorder(new Color(163, 163, 155)));
        addPreset(pumNhaThuocPhuTrinhDon, "Hôm Nay");
        addPreset(pumNhaThuocPhuTrinhDon, "Trong Tuần");
        addPreset(pumNhaThuocPhuTrinhDon, "Trong Tháng");
        pumNhaThuocPhuTrinhDon.addSeparator();
        addPreset(pumNhaThuocPhuTrinhDon, "Hôm Qua");
        addPreset(pumNhaThuocPhuTrinhDon, "7 Ngày Gần Đây");
        addPreset(pumNhaThuocPhuTrinhDon, "30 Ngày Gần Đây");
        pumNhaThuocPhuTrinhDon.addSeparator();
        addPreset(pumNhaThuocPhuTrinhDon, "3 Ngày Tới");
        addPreset(pumNhaThuocPhuTrinhDon, "7 Ngày Tới");
        return pumNhaThuocPhuTrinhDon;
    }

    // Thêm preset
    private void addPreset(JPopupMenu pumNhaThuocPhuTrinhDon2, String label) {
        JMenuItem mniNhaThuocPhuPhanTu = new JMenuItem(label);
        mniNhaThuocPhuPhanTu.setFont(UngDungPhongChu.THAN);
        mniNhaThuocPhuPhanTu.setBackground(Color.WHITE);
        mniNhaThuocPhuPhanTu.setPreferredSize(new Dimension(160, 24));
        mniNhaThuocPhuPhanTu.addActionListener(e -> datNhaThuocKhoangNgayTheoMoc(label));
        pumNhaThuocPhuTrinhDon2.add(mniNhaThuocPhuPhanTu);
    }

    /** Áp dụng mốc thời gian nhanh và tự động tìm kiếm lại. */
    public void datNhaThuocKhoangNgayTheoMoc(String preset) {
        java.time.LocalDate homNay = java.time.LocalDate.now();
        java.time.LocalDate tu;
        java.time.LocalDate to;
        switch (preset) {
            case "Trong Tuần" -> {
                tu = homNay.with(java.time.DayOfWeek.MONDAY);
                to = homNay.with(java.time.DayOfWeek.SUNDAY);
            }
            case "Trong Tháng" -> {
                tu = homNay.withDayOfMonth(1);
                to = homNay.withDayOfMonth(homNay.lengthOfMonth());
            }
            case "Hôm Qua" -> {
                tu = homNay.minusDays(1);
                to = tu;
            }
            case "7 Ngày Gần Đây" -> {
                tu = homNay.minusDays(6);
                to = homNay;
            }
            case "30 Ngày Gần Đây" -> {
                tu = homNay.minusDays(29);
                to = homNay;
            }
            case "3 Ngày Tới" -> {
                tu = homNay;
                to = homNay.plusDays(2);
            }
            case "7 Ngày Tới" -> {
                tu = homNay;
                to = homNay.plusDays(6);
            }
            default -> {
                tu = homNay;
                to = homNay;
            }
        }
        var ngayDinhDang = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        txtNhaThuocPhuTuNgay.setText("00:00 " + tu.format(ngayDinhDang));
        txtNhaThuocPhuDenNgay.setText("23:59 " + to.format(ngayDinhDang));
        triggerSearch();
    }

    // Tạo tìm kiếm nút bấm
    private JButton createSearchButton() {
        JButton btnNhaThuocPhuTimKiem = new JButton("Tìm Kiếm", NhaThuocBieuTuong.createSearchIcon()) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                GradientPaint gp = new GradientPaint(0, 0, new Color(248, 250, 252), 0, h, new Color(225, 234, 244));
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 4, 4));

                g2.setColor(new Color(155, 175, 198));
                g2.draw(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 4, 4));

                g2.dispose();
                super.paintComponent(g);
            }
        };

        btnNhaThuocPhuTimKiem.setFont(UngDungPhongChu.THAN_DAM);
        btnNhaThuocPhuTimKiem.setForeground(new Color(25, 45, 75));
        btnNhaThuocPhuTimKiem.setFocusPainted(false);
        btnNhaThuocPhuTimKiem.setContentAreaFilled(false);
        btnNhaThuocPhuTimKiem.setOpaque(false);
        btnNhaThuocPhuTimKiem.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnNhaThuocPhuTimKiem.setIconTextGap(4);
        btnNhaThuocPhuTimKiem.setMargin(new Insets(2, 8, 2, 4));

        // Thêm mũi tên dropdown nhỏ ▾ bên phải chữ
        btnNhaThuocPhuTimKiem.setLayout(new BorderLayout());
        JLabel lblNhaThuocPhuMuiTen = new JLabel(NhaThuocBieuTuong.createSmallArrowDownIcon());
        lblNhaThuocPhuMuiTen.setBorder(new EmptyBorder(0, 0, 0, 6));
        btnNhaThuocPhuTimKiem.add(lblNhaThuocPhuMuiTen, BorderLayout.EAST);
        btnNhaThuocPhuTimKiem.setPreferredSize(new Dimension(115, 26));

        return btnNhaThuocPhuTimKiem;
    }

    // Gán khi tìm kiếm bộ lắng nghe sự kiện
    public void setOnSearchListener(Consumer<String> listener) {
        this.timKiemBoLangNghe = listener;
    }

    // Kích hoạt tìm kiếm
    private void triggerSearch() {
        if (timKiemBoLangNghe != null) {
            timKiemBoLangNghe.accept(getTicketCode());
        }
    }

    // Lấy phiếu mã
    public String getTicketCode() {
        return txtNhaThuocPhuTicketMa.getText();
    }

    // Lấy nút menu
    public JButton getBtnMenu() {
        return btnNhaThuocPhuTrinhDon;
    }

    // Lấy nút báo cáo
    public JButton getBtnReport() {
        return btnNhaThuocPhuBaoCao;
    }

    // Lấy nút danh sách
    public JButton getBtnList() {
        return btnNhaThuocPhuDanhSach;
    }

    // Lấy nút tạo
    public JButton getBtnCreate() {
        return btnNhaThuocPhuTao;
    }

    // Lấy nút tìm kiếm
    public JButton getBtnSearch() {
        return btnNhaThuocPhuTimKiem2;
    }

    // Lấy txt phiếu mã
    public JTextField getTxtTicketCode() {
        return txtNhaThuocPhuTicketMa;
    }

    // Lấy txt từ ngày
    public JTextField getTxtFromDate() {
        return txtNhaThuocPhuTuNgay;
    }

    // Lấy txt đến ngày
    public JTextField getTxtToDate() {
        return txtNhaThuocPhuDenNgay;
    }

    // Lấy tìm kiếm preset menu
    public JPopupMenu getSearchPresetMenu() {
        return pumNhaThuocPhuMauTimKiem;
    }

    // Lấy cbo tìm kiếm mode
    public JComboBox<String> getCboSearchMode() {
        return cmpNhaThuocPhuTimKiemCheDo;
    }
}
