package vn.clinicmanagement.desktop.modules.cabinet.nhapbu;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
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
 * Hộp thoại bước 1 để chọn tủ trực và kho thuốc, vật tư từ CSDL
 * trước khi mở màn hình Nhập Xuất Bù Cơ Số Tủ Trực.
 */
public final class ChonKhoNhapBuTuTrucHopThoai extends JDialog {
    private static final String TIEU_DE = "Chọn kho nhập bù tủ trực";

    private static final Color TIEU_DE_DO = new Color(128, 20, 20);
    private static final Color VANG_KHI_CHON = new Color(255, 241, 184);
    private static final Color VIEN_XAM = new Color(195, 203, 214);
    private static final Color TRINH_DON_XANH_DUONG = new Color(72, 118, 175);

    private record CabinetChoice(Kho cabinet, int departmentId, String departmentName) {
        @Override public String toString() {
            return departmentName.isBlank() ? cabinet.ten() : cabinet.ten() + " — " + departmentName;
        }
    }

    private record Choices(List<CabinetChoice> cabinets, List<Kho> warehouses) {}

    private final ITuTrucRepository duLieuThanhVien;
    private final JComboBox<CabinetChoice> cmpTuTrucChonKhoNhapBuTuTruc = new JComboBox<>();
    private final JComboBox<Kho> cmpTuTrucChonKhoNhapBuKho = new JComboBox<>();
    private final JLabel lblTuTrucChonKhoNhapBuDangTaiDanhSachTu = new JLabel("Đang tải danh sách tủ trực và kho cấp...");
    private final JButton btnTuTrucChonKhoNhapBuLuu = new JButton("Lưu", new SaveFloppyIcon());

    private CabinetChoice daChonTuTruc;
    private Kho daChonKho;

    private ChonKhoNhapBuTuTrucHopThoai(Window owner, ITuTrucRepository data, Kho preselectedCabinet,
                                   int preselectedDepartmentId) {
        super(owner, buildWindowTitle(), ModalityType.DOCUMENT_MODAL);
        this.duLieuThanhVien = data;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(buildContent());
        pack();
        setSize(560, 232);
        setLocationRelativeTo(owner);

        loadTuTrucVatTuDanhSachKhoNhapBu(preselectedCabinet, preselectedDepartmentId);
    }

    public static void openTuTrucVatTuLuonChonKhoNhapBu(Window owner, ITuTrucRepository data, Kho preselectedCabinet,
                         int preselectedDepartmentId, Runnable onSaved) {
        if (GraphicsEnvironment.isHeadless()) return;
        ChonKhoNhapBuTuTrucHopThoai boChon = new ChonKhoNhapBuTuTrucHopThoai(owner, data, preselectedCabinet, preselectedDepartmentId);
        boChon.setVisible(true);
        if (boChon.daChonTuTruc != null && boChon.daChonKho != null) {
            LapPhieuNhapBuTuTrucHopThoai.openTuTrucVatTuHopThoaiLapPhieuNhapBu(owner, data, boChon.daChonTuTruc.cabinet(), boChon.daChonKho,
                    boChon.daChonTuTruc.departmentId(), onSaved);
        }
    }

    private static String buildWindowTitle() {
        String nguoiDung = NguoiDungPhien.getInstance().getFullName();
        if (nguoiDung == null || nguoiDung.isBlank()) nguoiDung = "Quản Trị Hệ Thống";
        return TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }

    private JPanel buildContent() {
        JPanel pnlTuTrucChonKhoNhapBuGoc = new JPanel(new BorderLayout());
        pnlTuTrucChonKhoNhapBuGoc.setBackground(Color.WHITE);

        // Header
        JPanel pnlTuTrucChonKhoNhapBuTieuDe = new JPanel(new BorderLayout());
        pnlTuTrucChonKhoNhapBuTieuDe.setBackground(Color.WHITE);
        pnlTuTrucChonKhoNhapBuTieuDe.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, VIEN_XAM),
                new EmptyBorder(10, 14, 10, 14)));
        JLabel lblTuTrucChonKhoNhapBuTieuDe2 = new JLabel(TIEU_DE.toUpperCase(java.util.Locale.ROOT));
        lblTuTrucChonKhoNhapBuTieuDe2.setFont(UngDungPhongChu.TIEU_DE_THANH_VIEN.deriveFont(Font.BOLD, 17f));
        lblTuTrucChonKhoNhapBuTieuDe2.setForeground(TIEU_DE_DO);
        pnlTuTrucChonKhoNhapBuTieuDe.add(lblTuTrucChonKhoNhapBuTieuDe2, BorderLayout.WEST);
        pnlTuTrucChonKhoNhapBuTieuDe.add(new JLabel(new HamburgerIcon()), BorderLayout.EAST);
        pnlTuTrucChonKhoNhapBuGoc.add(pnlTuTrucChonKhoNhapBuTieuDe, BorderLayout.NORTH);

        // Form body
        JPanel pnlTuTrucChonKhoNhapBuThan = new JPanel(new GridBagLayout());
        pnlTuTrucChonKhoNhapBuThan.setBackground(Color.WHITE);
        pnlTuTrucChonKhoNhapBuThan.setBorder(new EmptyBorder(14, 16, 12, 16));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 4, 5, 4);
        gc.anchor = GridBagConstraints.WEST;

        JLabel lblTuTrucChonKhoNhapBuTuTruc = new JLabel("Tủ trực");
        lblTuTrucChonKhoNhapBuTuTruc.setFont(UngDungPhongChu.THAN);
        lblTuTrucChonKhoNhapBuTuTruc.setForeground(new Color(40, 48, 60));

        JLabel lblTuTrucChonKhoNhapBuKhoThuocVatTu = new JLabel("Kho thuốc, vật tư");
        lblTuTrucChonKhoNhapBuKhoThuocVatTu.setFont(UngDungPhongChu.THAN);
        lblTuTrucChonKhoNhapBuKhoThuocVatTu.setForeground(new Color(40, 48, 60));

        styleCombo(cmpTuTrucChonKhoNhapBuTuTruc, false);
        styleCombo(cmpTuTrucChonKhoNhapBuKho, true);

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        gc.ipadx = 46;
        pnlTuTrucChonKhoNhapBuThan.add(lblTuTrucChonKhoNhapBuTuTruc, gc);

        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.ipadx = 0;
        pnlTuTrucChonKhoNhapBuThan.add(cmpTuTrucChonKhoNhapBuTuTruc, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        pnlTuTrucChonKhoNhapBuThan.add(lblTuTrucChonKhoNhapBuKhoThuocVatTu, gc);

        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        pnlTuTrucChonKhoNhapBuThan.add(cmpTuTrucChonKhoNhapBuKho, gc);

        pnlTuTrucChonKhoNhapBuGoc.add(pnlTuTrucChonKhoNhapBuThan, BorderLayout.CENTER);

        // Footer
        JPanel pnlTuTrucChonKhoNhapBuChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlTuTrucChonKhoNhapBuChanTrang.setBackground(Color.WHITE);
        pnlTuTrucChonKhoNhapBuChanTrang.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, VIEN_XAM),
                new EmptyBorder(8, 14, 8, 14)));
        lblTuTrucChonKhoNhapBuDangTaiDanhSachTu.setFont(UngDungPhongChu.NHO);
        lblTuTrucChonKhoNhapBuDangTaiDanhSachTu.setForeground(new Color(90, 100, 115));
        pnlTuTrucChonKhoNhapBuChanTrang.add(lblTuTrucChonKhoNhapBuDangTaiDanhSachTu, BorderLayout.CENTER);

        btnTuTrucChonKhoNhapBuLuu.setFont(UngDungPhongChu.THAN_DAM);
        btnTuTrucChonKhoNhapBuLuu.setIconTextGap(8);
        btnTuTrucChonKhoNhapBuLuu.setFocusPainted(false);
        btnTuTrucChonKhoNhapBuLuu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnTuTrucChonKhoNhapBuLuu.setPreferredSize(new Dimension(112, 34));
        btnTuTrucChonKhoNhapBuLuu.setBackground(new Color(248, 250, 252));
        btnTuTrucChonKhoNhapBuLuu.setBorder(new LineBorder(new Color(180, 190, 205)));
        btnTuTrucChonKhoNhapBuLuu.setEnabled(false);
        btnTuTrucChonKhoNhapBuLuu.addActionListener(e -> confirmTuTrucVatTuKhoNhapBu());
        pnlTuTrucChonKhoNhapBuChanTrang.add(btnTuTrucChonKhoNhapBuLuu, BorderLayout.EAST);

        pnlTuTrucChonKhoNhapBuGoc.add(pnlTuTrucChonKhoNhapBuChanTrang, BorderLayout.SOUTH);
        return pnlTuTrucChonKhoNhapBuGoc;
    }

    private void styleCombo(JComboBox<?> cboTuTrucChonKhoNhapBuLuaChon, boolean highlightYellow) {
        cboTuTrucChonKhoNhapBuLuaChon.setFont(UngDungPhongChu.THAN);
        cboTuTrucChonKhoNhapBuLuaChon.setPreferredSize(new Dimension(340, 28));
        cboTuTrucChonKhoNhapBuLuaChon.setBackground(highlightYellow ? VANG_KHI_CHON : Color.WHITE);
        cboTuTrucChonKhoNhapBuLuaChon.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lstTuTrucChonKhoNhapBuDanhSach, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lblTuTrucChonKhoNhapBuThongTin = (JLabel) super.getListCellRendererComponent(lstTuTrucChonKhoNhapBuDanhSach, value, index, isSelected, cellHasFocus);
                lblTuTrucChonKhoNhapBuThongTin.setFont(UngDungPhongChu.THAN);
                lblTuTrucChonKhoNhapBuThongTin.setBorder(new EmptyBorder(3, 6, 3, 6));
                if (!isSelected) {
                    lblTuTrucChonKhoNhapBuThongTin.setBackground(index == -1 && highlightYellow ? VANG_KHI_CHON : Color.WHITE);
                    lblTuTrucChonKhoNhapBuThongTin.setForeground(new Color(25, 32, 42));
                }
                return lblTuTrucChonKhoNhapBuThongTin;
            }
        });
    }

    private void loadTuTrucVatTuDanhSachKhoNhapBu(Kho preselectedCabinet, int preselectedDepartmentId) {
        PhanQuyenNguCanh nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null || duLieuThanhVien == null) {
            lblTuTrucChonKhoNhapBuDangTaiDanhSachTu.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }
        TuTrucVatTuManHinh.async(() -> {
            List<CabinetChoice> cacTuTruc = new ArrayList<>();
            if ("ADMIN".equalsIgnoreCase(nguCanh.maVaiTro())) {
                for (var dept : new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoaCoTuTruc(nguCanh)) {
                    for (Kho tuTruc : new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTuTruc(nguCanh, dept.id())) {
                        cacTuTruc.add(new CabinetChoice(tuTruc, dept.id(), dept.ten()));
                    }
                }
            }
            if (cacTuTruc.isEmpty()) {
                for (Kho tuTruc : new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachTuTruc(nguCanh)) {
                    cacTuTruc.add(new CabinetChoice(tuTruc, nguCanh.idKhoa(), ""));
                }
            }
            return new Choices(List.copyOf(cacTuTruc), new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachKhoCapVatTu(nguCanh));
        }, loaded -> {
            if (!isDisplayable()) return;
            List<CabinetChoice> cacTuTruc = loaded.cabinets();
            List<Kho> cacKho = loaded.warehouses();

            cmpTuTrucChonKhoNhapBuTuTruc.setModel(new DefaultComboBoxModel<>(cacTuTruc.toArray(CabinetChoice[]::new)));
            if (preselectedCabinet != null) {
                for (int i = 0; i < cacTuTruc.size(); i++) {
                    CabinetChoice luaChon = cacTuTruc.get(i);
                    if (luaChon.cabinet().id() == preselectedCabinet.id() && luaChon.departmentId() == preselectedDepartmentId) {
                        cmpTuTrucChonKhoNhapBuTuTruc.setSelectedIndex(i);
                        break;
                    }
                }
            }

            cmpTuTrucChonKhoNhapBuKho.setModel(new DefaultComboBoxModel<>(cacKho.toArray(Kho[]::new)));
            cacKho.stream()
                    .filter(w -> "KHO_TONG".equalsIgnoreCase(w.loai()) || "VAT_TU".equalsIgnoreCase(w.loai()))
                    .findFirst()
                    .ifPresent(cmpTuTrucChonKhoNhapBuKho::setSelectedItem);

            boolean sanSang = !cacTuTruc.isEmpty() && !cacKho.isEmpty();
            btnTuTrucChonKhoNhapBuLuu.setEnabled(sanSang);
            if (!sanSang) {
                lblTuTrucChonKhoNhapBuDangTaiDanhSachTu.setText(cacTuTruc.isEmpty()
                        ? "Chưa có Tủ trực hoạt động trong cơ sở."
                        : "Chưa có Kho thuốc, vật tư cấp hoạt động trong cơ sở.");
            } else {
                lblTuTrucChonKhoNhapBuDangTaiDanhSachTu.setText("Chọn Tủ trực và Kho cấp rồi bấm Lưu để tiếp tục.");
            }
        }, err -> {
            if (isDisplayable()) {
                lblTuTrucChonKhoNhapBuDangTaiDanhSachTu.setText("Không tải được danh sách kho: " + Objects.toString(err.getMessage(), ""));
            }
        });
    }

    private void confirmTuTrucVatTuKhoNhapBu() {
        CabinetChoice tuTruc2 = (CabinetChoice) cmpTuTrucChonKhoNhapBuTuTruc.getSelectedItem();
        Kho wh = (Kho) cmpTuTrucChonKhoNhapBuKho.getSelectedItem();
        if (tuTruc2 == null || wh == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đầy đủ Tủ trực và Kho thuốc, vật tư.",
                    "Xuất Nhập Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
            return;
        }
        daChonTuTruc = tuTruc2;
        daChonKho = wh;
        dispose();
    }

    private static final class HamburgerIcon implements Icon {
        @Override public int getIconWidth() { return 24; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(TRINH_DON_XANH_DUONG);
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
