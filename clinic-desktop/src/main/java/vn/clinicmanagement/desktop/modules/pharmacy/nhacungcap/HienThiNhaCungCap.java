package vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap;

import vn.clinicmanagement.application.inventory.handler.NhapNhaCungCapHandler;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.Supplier;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.pharmacy.nhacungcap.ThanhPhanNhapNhaCungCap.CHU;

/** Menu xổ xuống và hộp thoại quản lý nhanh danh mục Nhà Cung Cấp. */
final class HienThiNhaCungCap {
    private HienThiNhaCungCap() {}

    /** Ba mục xổ xuống theo thiết kế, có nền vàng khi rê chuột hoặc chọn bằng bàn phím. */
    static JPopupMenu buildSupplierMenu(Component ownerComponent,
                                        java.util.function.Supplier<Consumer<String>> menuListenerSupplier,
                                        Runnable openDirectoryAction) {
        JPopupMenu pumNhaThuocDanhSachNhaCungCuaSoBatLen = new JPopupMenu();
        pumNhaThuocDanhSachNhaCungCuaSoBatLen.setLayout(new BoxLayout(pumNhaThuocDanhSachNhaCungCuaSoBatLen, BoxLayout.Y_AXIS));
        pumNhaThuocDanhSachNhaCungCuaSoBatLen.setBackground(Color.WHITE);
        pumNhaThuocDanhSachNhaCungCuaSoBatLen.setBorder(new LineBorder(new Color(150, 150, 150)));
        pumNhaThuocDanhSachNhaCungCuaSoBatLen.getAccessibleContext().setAccessibleName("Menu nhập thuốc từ nhà cung cấp");
        for (String tieuDe : new String[]{"Danh Sách Thuốc", "Danh Sách Vật Tư", "Danh Sách Nhà Cung Cấp", "Đóng"}) {
            if ("Đóng".equals(tieuDe)) {
                JSeparator sepNhaThuocDanhSachNhaCungDauPhanCach = new JSeparator();
                sepNhaThuocDanhSachNhaCungDauPhanCach.setAlignmentX(Component.LEFT_ALIGNMENT);
                sepNhaThuocDanhSachNhaCungDauPhanCach.setPreferredSize(new Dimension(268, 2));
                sepNhaThuocDanhSachNhaCungDauPhanCach.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
                pumNhaThuocDanhSachNhaCungCuaSoBatLen.add(sepNhaThuocDanhSachNhaCungDauPhanCach);
            }
            JMenuItem mniNhaThuocDanhSachNhaCungPhanTu = new JMenuItem(tieuDe) {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    boolean daChon = getModel().isArmed();
                    g.setPaint(new GradientPaint(0, 0, daChon ? new Color(255, 242, 196) : Color.WHITE,
                            0, getHeight(), daChon ? new Color(255, 228, 151) : Color.WHITE));
                    g.fillRect(0, 0, getWidth(), getHeight());
                    if (daChon) {
                        g.setColor(new Color(235, 184, 63));
                        g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
                    }
                    g.dispose();
                    super.paintComponent(graphics);
                }
            };
            mniNhaThuocDanhSachNhaCungPhanTu.setUI(new javax.swing.plaf.basic.BasicMenuItemUI() {
                @Override protected void installDefaults() {
                    super.installDefaults();
                    selectionForeground = Color.BLACK;
                }

                @Override protected void paintBackground(Graphics g, JMenuItem mniNhaThuocDanhSachNhaCungMuc, Color background) {
                    // Nền được vẽ phía trên để giữ đúng màu thiết kế trên macOS.
                }
            });
            mniNhaThuocDanhSachNhaCungPhanTu.setOpaque(false);
            mniNhaThuocDanhSachNhaCungPhanTu.setFont(CHU.deriveFont(16f));
            mniNhaThuocDanhSachNhaCungPhanTu.setForeground(Color.BLACK);
            mniNhaThuocDanhSachNhaCungPhanTu.setBorder(new EmptyBorder(1, 5, 1, 5));
            mniNhaThuocDanhSachNhaCungPhanTu.setIcon(new Icon() {
                // Trả về chiều rộng biểu tượng
                public int getIconWidth() { return 28; }
                // Trả về chiều cao biểu tượng
                public int getIconHeight() { return 23; }
                // Vẽ biểu tượng trên giao diện
                public void paintIcon(Component c, Graphics graphics, int x, int y) {
                    if (!"Đóng".equals(tieuDe)) return;
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(new Color(212, 20, 20));
                    g.setStroke(new BasicStroke(3));
                    g.drawLine(x + 4, y + 4, x + 19, y + 19);
                    g.drawLine(x + 19, y + 4, x + 4, y + 19);
                    g.dispose();
                }
            });
            mniNhaThuocDanhSachNhaCungPhanTu.setIconTextGap(8);
            mniNhaThuocDanhSachNhaCungPhanTu.setPreferredSize(new Dimension(268, 29));
            mniNhaThuocDanhSachNhaCungPhanTu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 29));
            mniNhaThuocDanhSachNhaCungPhanTu.setAlignmentX(Component.LEFT_ALIGNMENT);
            mniNhaThuocDanhSachNhaCungPhanTu.addActionListener(e -> {
                if ("Đóng".equals(tieuDe)) {
                    Window cuaSo = SwingUtilities.getWindowAncestor(ownerComponent);
                    if (cuaSo instanceof JDialog) cuaSo.dispose();
                } else if (menuListenerSupplier.get() != null) {
                    menuListenerSupplier.get().accept(tieuDe);
                } else if ("Danh Sách Nhà Cung Cấp".equals(tieuDe)) {
                    openDirectoryAction.run();
                }
            });
            pumNhaThuocDanhSachNhaCungCuaSoBatLen.add(mniNhaThuocDanhSachNhaCungPhanTu);
        }
        return pumNhaThuocDanhSachNhaCungCuaSoBatLen;
    }

    /** Cả hai nút ba gạch mở cùng menu; nút sáng xanh khi menu đang hiển thị. */
    static void connectSupplierMenu(JButton btnNhaThuocDanhSachNhaCungThaoTac, JPopupMenu pumNhaThuocDanhSachNhaCungNhaCungCapTrinhDon) {
        btnNhaThuocDanhSachNhaCungThaoTac.getAccessibleContext().setAccessibleName("Menu nhập nhà cung cấp");
        btnNhaThuocDanhSachNhaCungThaoTac.addActionListener(e -> {
            if (pumNhaThuocDanhSachNhaCungNhaCungCapTrinhDon.isVisible()) pumNhaThuocDanhSachNhaCungNhaCungCapTrinhDon.setVisible(false);
            else if (btnNhaThuocDanhSachNhaCungThaoTac.isShowing()) pumNhaThuocDanhSachNhaCungNhaCungCapTrinhDon.show(btnNhaThuocDanhSachNhaCungThaoTac, 0, btnNhaThuocDanhSachNhaCungThaoTac.getHeight());
        });
        btnNhaThuocDanhSachNhaCungThaoTac.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "openSupplierMenu");
        btnNhaThuocDanhSachNhaCungThaoTac.getActionMap().put("openSupplierMenu", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { btnNhaThuocDanhSachNhaCungThaoTac.doClick(); }
        });
        pumNhaThuocDanhSachNhaCungNhaCungCapTrinhDon.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) { highlight(); }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) { btnNhaThuocDanhSachNhaCungThaoTac.setContentAreaFilled(false); }
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) { btnNhaThuocDanhSachNhaCungThaoTac.setContentAreaFilled(false); }
            // Đánh dấu nổi bật
            private void highlight() {
                if (pumNhaThuocDanhSachNhaCungNhaCungCapTrinhDon.getInvoker() == btnNhaThuocDanhSachNhaCungThaoTac) {
                    btnNhaThuocDanhSachNhaCungThaoTac.setBackground(new Color(216, 235, 249));
                    btnNhaThuocDanhSachNhaCungThaoTac.setContentAreaFilled(true);
                }
            }
        });
    }

    /** Mở hộp thoại xem và thêm nhanh Nhà Cung Cấp vào CSDL. */
    static void showDialog(Component parent, IPhieuNhapNhaCungCapRepository service, PhanQuyenNguCanh auth,
                           BiConsumer<List<Supplier>, Integer> onSupplierCreated) {
        if (GraphicsEnvironment.isHeadless() || service == null) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(parent);
        JDialog hopThoai = new JDialog(chuSoHuu, "Danh Sách Nhà Cung Cấp", Dialog.ModalityType.APPLICATION_MODAL);
        JPanel pnlNhaThuocDanhSachNhaCungGoc = new JPanel(new BorderLayout(8, 8));
        pnlNhaThuocDanhSachNhaCungGoc.setBorder(new EmptyBorder(10, 10, 10, 10));

        DefaultTableModel moHinh = new DefaultTableModel(new String[]{"ID", "Tên Nhà Cung Cấp", "MST", "Điện Thoại", "Email", "Địa Chỉ"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblNhaThuocDanhSachNhaCungDanhSach = new JTable(moHinh);
        tblNhaThuocDanhSachNhaCungDanhSach.setRowHeight(24);
        pnlNhaThuocDanhSachNhaCungGoc.add(new JScrollPane(tblNhaThuocDanhSachNhaCungDanhSach), BorderLayout.CENTER);

        JTextField txtNhaThuocDanhSachNhaCungTen = new JTextField();
        JTextField txtNhaThuocDanhSachNhaCungThue = new JTextField();
        JTextField txtNhaThuocDanhSachNhaCungSoDienThoai = new JTextField();
        JTextField txtNhaThuocDanhSachNhaCungEmail = new JTextField();
        JTextField txtNhaThuocDanhSachNhaCungDiaChi = new JTextField();
        JPanel pnlNhaThuocDanhSachNhaCungBieuMau = new JPanel(new GridLayout(0, 2, 6, 6));
        pnlNhaThuocDanhSachNhaCungBieuMau.add(new JLabel("Tên nhà cung cấp (*):")); pnlNhaThuocDanhSachNhaCungBieuMau.add(txtNhaThuocDanhSachNhaCungTen);
        pnlNhaThuocDanhSachNhaCungBieuMau.add(new JLabel("Mã số thuế:")); pnlNhaThuocDanhSachNhaCungBieuMau.add(txtNhaThuocDanhSachNhaCungThue);
        pnlNhaThuocDanhSachNhaCungBieuMau.add(new JLabel("Số điện thoại:")); pnlNhaThuocDanhSachNhaCungBieuMau.add(txtNhaThuocDanhSachNhaCungSoDienThoai);
        pnlNhaThuocDanhSachNhaCungBieuMau.add(new JLabel("Email:")); pnlNhaThuocDanhSachNhaCungBieuMau.add(txtNhaThuocDanhSachNhaCungEmail);
        pnlNhaThuocDanhSachNhaCungBieuMau.add(new JLabel("Địa chỉ:")); pnlNhaThuocDanhSachNhaCungBieuMau.add(txtNhaThuocDanhSachNhaCungDiaChi);

        JButton btnNhaThuocDanhSachNhaCungThemNhaCungCap = new JButton("Thêm Nhà Cung Cấp");
        JButton btnNhaThuocDanhSachNhaCungDong = new JButton("Đóng");
        JPanel pnlNhaThuocDanhSachNhaCungNut = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pnlNhaThuocDanhSachNhaCungNut.add(btnNhaThuocDanhSachNhaCungThemNhaCungCap);
        pnlNhaThuocDanhSachNhaCungNut.add(btnNhaThuocDanhSachNhaCungDong);
        JPanel pnlNhaThuocDanhSachNhaCungPhiaDuoi = new JPanel(new BorderLayout(6, 6));
        pnlNhaThuocDanhSachNhaCungPhiaDuoi.add(pnlNhaThuocDanhSachNhaCungBieuMau, BorderLayout.CENTER);
        pnlNhaThuocDanhSachNhaCungPhiaDuoi.add(pnlNhaThuocDanhSachNhaCungNut, BorderLayout.SOUTH);
        pnlNhaThuocDanhSachNhaCungGoc.add(pnlNhaThuocDanhSachNhaCungPhiaDuoi, BorderLayout.SOUTH);

        Runnable cacDongTai = () -> {
            moHinh.setRowCount(0);
            for (Supplier s : new NhapNhaCungCapHandler(service).getDanhSachNhaCungCap(auth)) {
                moHinh.addRow(new Object[]{s.id(), s.ten(), s.maSoThue(), s.soDienThoai(), s.thuDienTu(), s.diaChi()});
            }
        };
        cacDongTai.run();

        btnNhaThuocDanhSachNhaCungThemNhaCungCap.addActionListener(e -> {
            KetQua<Supplier> daLuu = new NhapNhaCungCapHandler(service).saveNhaCungCap(
                    new Supplier(0, txtNhaThuocDanhSachNhaCungTen.getText().trim(), txtNhaThuocDanhSachNhaCungThue.getText().trim(),
                            txtNhaThuocDanhSachNhaCungSoDienThoai.getText().trim(), txtNhaThuocDanhSachNhaCungEmail.getText().trim(), txtNhaThuocDanhSachNhaCungDiaChi.getText().trim()), auth);
            if (daLuu.isFailure()) {
                JOptionPane.showMessageDialog(hopThoai, daLuu.getError().orElseThrow().thongDiep(), "Lỗi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Supplier created = daLuu.valueOrThrow();
            cacDongTai.run();
            onSupplierCreated.accept(new NhapNhaCungCapHandler(service).getDanhSachNhaCungCap(auth), created.id());
            txtNhaThuocDanhSachNhaCungTen.setText("");
            txtNhaThuocDanhSachNhaCungThue.setText("");
            txtNhaThuocDanhSachNhaCungSoDienThoai.setText("");
            txtNhaThuocDanhSachNhaCungEmail.setText("");
            txtNhaThuocDanhSachNhaCungDiaChi.setText("");
        });
        btnNhaThuocDanhSachNhaCungDong.addActionListener(e -> hopThoai.dispose());

        hopThoai.setContentPane(pnlNhaThuocDanhSachNhaCungGoc);
        hopThoai.setSize(720, 440);
        hopThoai.setLocationRelativeTo(parent);
        hopThoai.setVisible(true);
    }
}
