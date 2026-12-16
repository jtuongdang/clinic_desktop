package vn.clinicmanagement.desktop.modules.cabinet;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.Kho;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hộp thoại bước 1: "XUẤT NHẬP BÙ TỦ TRỰC" — chọn Tủ trực và Kho thuốc, vật tư từ CSDL
 * trước khi mở màn hình Nhập Xuất Bù Cơ Số Tủ Trực.
 */
final class TuTrucChonNhapBuHopThoai extends JDialog {

    private static final Color TITLE_RED = new Color(128, 20, 20);
    private static final Color FOCUS_YELLOW = new Color(255, 241, 184);
    private static final Color BORDER_GRAY = new Color(195, 203, 214);
    private static final Color MENU_BLUE = new Color(72, 118, 175);

    private record CabinetChoice(Kho cabinet, int departmentId, String departmentName) {
        @Override public String toString() {
            return departmentName.isBlank() ? cabinet.name() : cabinet.name() + " — " + departmentName;
        }
    }

    private record Choices(List<CabinetChoice> cabinets, List<Kho> warehouses) {}

    private final TuTrucConnection data;
    private final JComboBox<CabinetChoice> cboCabinet = new JComboBox<>();
    private final JComboBox<Kho> cboWarehouse = new JComboBox<>();
    private final JLabel lblStatus = new JLabel("Đang tải danh sách tủ trực và kho cấp...");
    private final JButton btnSave = new JButton("Lưu", new SaveFloppyIcon());

    private CabinetChoice chosenCabinet;
    private Kho chosenWarehouse;

    private TuTrucChonNhapBuHopThoai(Window owner, TuTrucConnection data, Kho preselectedCabinet,
                                   int preselectedDepartmentId) {
        super(owner, buildWindowTitle(), ModalityType.DOCUMENT_MODAL);
        this.data = data;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(buildContent());
        pack();
        setSize(560, 232);
        setLocationRelativeTo(owner);

        loadRealWarehouses(preselectedCabinet, preselectedDepartmentId);
    }

    static void openFlow(Window owner, TuTrucConnection data, Kho preselectedCabinet,
                         int preselectedDepartmentId, Runnable onSaved) {
        if (GraphicsEnvironment.isHeadless()) return;
        TuTrucChonNhapBuHopThoai picker = new TuTrucChonNhapBuHopThoai(owner, data, preselectedCabinet, preselectedDepartmentId);
        picker.setVisible(true);
        if (picker.chosenCabinet != null && picker.chosenWarehouse != null) {
            TuTrucNhapXuatBuHopThoai.open(owner, data, picker.chosenCabinet.cabinet(), picker.chosenWarehouse,
                    picker.chosenCabinet.departmentId(), onSaved);
        }
    }

    private static String buildWindowTitle() {
        String user = NguoiDungPhien.getInstance().getFullName();
        if (user == null || user.isBlank()) user = "Quản Trị Hệ Thống";
        return "JTuongTech - Xuất Nhập Bù Tủ Trực   ----- Người đăng nhập : " + user + " -----";
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER_GRAY),
                new EmptyBorder(10, 14, 10, 14)));
        JLabel title = new JLabel("XUẤT NHẬP BÙ TỦ TRỰC");
        title.setFont(UngDungPhongChu.HEADER.deriveFont(Font.BOLD, 17f));
        title.setForeground(TITLE_RED);
        header.add(title, BorderLayout.WEST);
        header.add(new JLabel(new HamburgerIcon()), BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Form body
        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(14, 16, 12, 16));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 4, 5, 4);
        gc.anchor = GridBagConstraints.WEST;

        JLabel lblCabinet = new JLabel("Tủ trực");
        lblCabinet.setFont(UngDungPhongChu.BODY);
        lblCabinet.setForeground(new Color(40, 48, 60));

        JLabel lblWarehouse = new JLabel("Kho thuốc, vật tư");
        lblWarehouse.setFont(UngDungPhongChu.BODY);
        lblWarehouse.setForeground(new Color(40, 48, 60));

        styleCombo(cboCabinet, false);
        styleCombo(cboWarehouse, true);

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        gc.ipadx = 46;
        body.add(lblCabinet, gc);

        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.ipadx = 0;
        body.add(cboCabinet, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        body.add(lblWarehouse, gc);

        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        body.add(cboWarehouse, gc);

        root.add(body, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, BORDER_GRAY),
                new EmptyBorder(8, 14, 8, 14)));
        lblStatus.setFont(UngDungPhongChu.SMALL);
        lblStatus.setForeground(new Color(90, 100, 115));
        footer.add(lblStatus, BorderLayout.CENTER);

        btnSave.setFont(UngDungPhongChu.BODY_BOLD);
        btnSave.setIconTextGap(8);
        btnSave.setFocusPainted(false);
        btnSave.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSave.setPreferredSize(new Dimension(112, 34));
        btnSave.setBackground(new Color(248, 250, 252));
        btnSave.setBorder(new LineBorder(new Color(180, 190, 205)));
        btnSave.setEnabled(false);
        btnSave.addActionListener(e -> confirmSelection());
        footer.add(btnSave, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private void styleCombo(JComboBox<?> combo, boolean highlightYellow) {
        combo.setFont(UngDungPhongChu.BODY);
        combo.setPreferredSize(new Dimension(340, 28));
        combo.setBackground(highlightYellow ? FOCUS_YELLOW : Color.WHITE);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(UngDungPhongChu.BODY);
                lbl.setBorder(new EmptyBorder(3, 6, 3, 6));
                if (!isSelected) {
                    lbl.setBackground(index == -1 && highlightYellow ? FOCUS_YELLOW : Color.WHITE);
                    lbl.setForeground(new Color(25, 32, 42));
                }
                return lbl;
            }
        });
    }

    private void loadRealWarehouses(Kho preselectedCabinet, int preselectedDepartmentId) {
        PhanQuyenNguCanh context = KhamBenhPhienNguCanh.current();
        if (context == null || data == null) {
            lblStatus.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }
        TuTrucVatTuDesktop.async(() -> {
            List<CabinetChoice> cabinets = new ArrayList<>();
            if ("ADMIN".equalsIgnoreCase(context.roleCode())) {
                for (var dept : data.getDepartmentsWithCabinets(context)) {
                    for (Kho cabinet : data.getCabinets(context, dept.id())) {
                        cabinets.add(new CabinetChoice(cabinet, dept.id(), dept.name()));
                    }
                }
            }
            if (cabinets.isEmpty()) {
                for (Kho cabinet : data.getCabinets(context)) {
                    cabinets.add(new CabinetChoice(cabinet, context.departmentId(), ""));
                }
            }
            return new Choices(List.copyOf(cabinets), data.getSupplyWarehouses(context));
        }, loaded -> {
            if (!isDisplayable()) return;
            List<CabinetChoice> cabinets = loaded.cabinets();
            List<Kho> warehouses = loaded.warehouses();

            cboCabinet.setModel(new DefaultComboBoxModel<>(cabinets.toArray(CabinetChoice[]::new)));
            if (preselectedCabinet != null) {
                for (int i = 0; i < cabinets.size(); i++) {
                    CabinetChoice choice = cabinets.get(i);
                    if (choice.cabinet().id() == preselectedCabinet.id() && choice.departmentId() == preselectedDepartmentId) {
                        cboCabinet.setSelectedIndex(i);
                        break;
                    }
                }
            }

            cboWarehouse.setModel(new DefaultComboBoxModel<>(warehouses.toArray(Kho[]::new)));
            warehouses.stream()
                    .filter(w -> "KHO_TONG".equalsIgnoreCase(w.type()) || "VAT_TU".equalsIgnoreCase(w.type()))
                    .findFirst()
                    .ifPresent(cboWarehouse::setSelectedItem);

            boolean ready = !cabinets.isEmpty() && !warehouses.isEmpty();
            btnSave.setEnabled(ready);
            if (!ready) {
                lblStatus.setText(cabinets.isEmpty()
                        ? "Chưa có Tủ trực hoạt động trong cơ sở."
                        : "Chưa có Kho thuốc, vật tư cấp hoạt động trong cơ sở.");
            } else {
                lblStatus.setText("Chọn Tủ trực và Kho cấp rồi bấm Lưu để tiếp tục.");
            }
        }, err -> {
            if (isDisplayable()) {
                lblStatus.setText("Không tải được danh sách kho: " + Objects.toString(err.getMessage(), ""));
            }
        });
    }

    private void confirmSelection() {
        CabinetChoice cab = (CabinetChoice) cboCabinet.getSelectedItem();
        Kho wh = (Kho) cboWarehouse.getSelectedItem();
        if (cab == null || wh == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đầy đủ Tủ trực và Kho thuốc, vật tư.",
                    "Xuất Nhập Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
            return;
        }
        chosenCabinet = cab;
        chosenWarehouse = wh;
        dispose();
    }

    private static final class HamburgerIcon implements Icon {
        @Override public int getIconWidth() { return 24; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(MENU_BLUE);
            g2.fillRect(x, y + 1, 24, 3);
            g2.fillRect(x, y + 7, 24, 3);
            g2.fillRect(x, y + 13, 24, 3);
            g2.dispose();
        }
    }

    private static final class SaveFloppyIcon implements Icon {
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 20; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(122, 108, 175));
            g2.fillRoundRect(x + 1, y + 1, 18, 18, 3, 3);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 5, y + 2, 10, 6);
            g2.fillRect(x + 4, y + 11, 12, 7);
            g2.setColor(new Color(122, 108, 175));
            g2.fillRect(x + 11, y + 3, 2, 4);
            g2.dispose();
        }
    }
}
