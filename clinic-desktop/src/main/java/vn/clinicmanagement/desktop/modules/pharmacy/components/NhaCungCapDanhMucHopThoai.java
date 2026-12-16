package vn.clinicmanagement.desktop.modules.pharmacy.components;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap.Supplier;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.pharmacy.components.NhapNhaCungCapUiHoTro.CHU;

/** Menu xổ xuống và hộp thoại quản lý nhanh danh mục Nhà Cung Cấp. */
final class NhaCungCapDanhMucHopThoai {
    private NhaCungCapDanhMucHopThoai() {}

    /** Ba mục xổ xuống theo thiết kế, có nền vàng khi rê chuột hoặc chọn bằng bàn phím. */
    static JPopupMenu buildSupplierMenu(Component ownerComponent,
                                        java.util.function.Supplier<Consumer<String>> menuListenerSupplier,
                                        Runnable openDirectoryAction) {
        JPopupMenu popup = new JPopupMenu();
        popup.setLayout(new BoxLayout(popup, BoxLayout.Y_AXIS));
        popup.setBackground(Color.WHITE);
        popup.setBorder(new LineBorder(new Color(150, 150, 150)));
        popup.getAccessibleContext().setAccessibleName("Menu nhập thuốc từ nhà cung cấp");
        for (String title : new String[]{"Danh Sách Thuốc", "Danh Sách Vật Tư", "Danh Sách Nhà Cung Cấp", "Đóng"}) {
            if ("Đóng".equals(title)) {
                JSeparator separator = new JSeparator();
                separator.setAlignmentX(Component.LEFT_ALIGNMENT);
                separator.setPreferredSize(new Dimension(268, 2));
                separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
                popup.add(separator);
            }
            JMenuItem item = new JMenuItem(title) {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    boolean selected = getModel().isArmed();
                    g.setPaint(new GradientPaint(0, 0, selected ? new Color(255, 242, 196) : Color.WHITE,
                            0, getHeight(), selected ? new Color(255, 228, 151) : Color.WHITE));
                    g.fillRect(0, 0, getWidth(), getHeight());
                    if (selected) {
                        g.setColor(new Color(235, 184, 63));
                        g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
                    }
                    g.dispose();
                    super.paintComponent(graphics);
                }
            };
            item.setUI(new javax.swing.plaf.basic.BasicMenuItemUI() {
                @Override protected void installDefaults() {
                    super.installDefaults();
                    selectionForeground = Color.BLACK;
                }

                @Override protected void paintBackground(Graphics g, JMenuItem menuItem, Color background) {
                    // Nền được vẽ phía trên để giữ đúng màu thiết kế trên macOS.
                }
            });
            item.setOpaque(false);
            item.setFont(CHU.deriveFont(16f));
            item.setForeground(Color.BLACK);
            item.setBorder(new EmptyBorder(1, 5, 1, 5));
            item.setIcon(new Icon() {
                // Trả về chiều rộng biểu tượng
                public int getIconWidth() { return 28; }
                // Trả về chiều cao biểu tượng
                public int getIconHeight() { return 23; }
                // Vẽ biểu tượng trên giao diện
                public void paintIcon(Component c, Graphics graphics, int x, int y) {
                    if (!"Đóng".equals(title)) return;
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(new Color(212, 20, 20));
                    g.setStroke(new BasicStroke(3));
                    g.drawLine(x + 4, y + 4, x + 19, y + 19);
                    g.drawLine(x + 19, y + 4, x + 4, y + 19);
                    g.dispose();
                }
            });
            item.setIconTextGap(8);
            item.setPreferredSize(new Dimension(268, 29));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 29));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            item.addActionListener(e -> {
                if ("Đóng".equals(title)) {
                    Window window = SwingUtilities.getWindowAncestor(ownerComponent);
                    if (window instanceof JDialog) window.dispose();
                } else if (menuListenerSupplier.get() != null) {
                    menuListenerSupplier.get().accept(title);
                } else if ("Danh Sách Nhà Cung Cấp".equals(title)) {
                    openDirectoryAction.run();
                }
            });
            popup.add(item);
        }
        return popup;
    }

    /** Cả hai nút ba gạch mở cùng menu; nút sáng xanh khi menu đang hiển thị. */
    static void connectSupplierMenu(JButton button, JPopupMenu supplierMenu) {
        button.getAccessibleContext().setAccessibleName("Menu nhập nhà cung cấp");
        button.addActionListener(e -> {
            if (supplierMenu.isVisible()) supplierMenu.setVisible(false);
            else if (button.isShowing()) supplierMenu.show(button, 0, button.getHeight());
        });
        button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DOWN"), "openSupplierMenu");
        button.getActionMap().put("openSupplierMenu", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { button.doClick(); }
        });
        supplierMenu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            // Hiển thị menu bật lên menu will become hiển thị
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) { highlight(); }
            // Hiển thị menu bật lên menu will become invisible
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) { button.setContentAreaFilled(false); }
            // Hiển thị menu bật lên menu canceled
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) { button.setContentAreaFilled(false); }
            // Đánh dấu nổi bật
            private void highlight() {
                if (supplierMenu.getInvoker() == button) {
                    button.setBackground(new Color(216, 235, 249));
                    button.setContentAreaFilled(true);
                }
            }
        });
    }

    /** Mở hộp thoại xem và thêm nhanh Nhà Cung Cấp vào CSDL. */
    static void showDialog(Component parent, NhapNhaCungCap service, PhanQuyenNguCanh auth,
                           BiConsumer<List<Supplier>, Integer> onSupplierCreated) {
        if (GraphicsEnvironment.isHeadless() || service == null) return;
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Danh Sách Nhà Cung Cấp", Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Tên Nhà Cung Cấp", "MST", "Điện Thoại", "Email", "Địa Chỉ"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tbl = new JTable(model);
        tbl.setRowHeight(24);
        root.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JTextField txtName = new JTextField();
        JTextField txtTax = new JTextField();
        JTextField txtPhone = new JTextField();
        JTextField txtEmail = new JTextField();
        JTextField txtAddress = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Tên nhà cung cấp (*):")); form.add(txtName);
        form.add(new JLabel("Mã số thuế:")); form.add(txtTax);
        form.add(new JLabel("Số điện thoại:")); form.add(txtPhone);
        form.add(new JLabel("Email:")); form.add(txtEmail);
        form.add(new JLabel("Địa chỉ:")); form.add(txtAddress);

        JButton btnAdd = new JButton("Thêm Nhà Cung Cấp");
        JButton btnClose = new JButton("Đóng");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(btnAdd);
        buttons.add(btnClose);
        JPanel south = new JPanel(new BorderLayout(6, 6));
        south.add(form, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        Runnable loadRows = () -> {
            model.setRowCount(0);
            for (Supplier s : service.suppliers(auth)) {
                model.addRow(new Object[]{s.id(), s.name(), s.taxCode(), s.phone(), s.email(), s.address()});
            }
        };
        loadRows.run();

        btnAdd.addActionListener(e -> {
            KetQua<Supplier> saved = service.saveSupplier(
                    new Supplier(0, txtName.getText().trim(), txtTax.getText().trim(),
                            txtPhone.getText().trim(), txtEmail.getText().trim(), txtAddress.getText().trim()), auth);
            if (saved.isFailure()) {
                JOptionPane.showMessageDialog(dialog, saved.getError().orElseThrow().message(), "Lỗi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Supplier created = saved.valueOrThrow();
            loadRows.run();
            onSupplierCreated.accept(service.suppliers(auth), created.id());
            txtName.setText("");
            txtTax.setText("");
            txtPhone.setText("");
            txtEmail.setText("");
            txtAddress.setText("");
        });
        btnClose.addActionListener(e -> dialog.dispose());

        dialog.setContentPane(root);
        dialog.setSize(720, 440);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
