package vn.clinicmanagement.desktop.modules.system.canlamsang;

import vn.clinicmanagement.desktop.modules.system.dichvu.CapNhatDichVuBieuMau;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Giao diện cấu hình "Chỉ Số CLS" (đồng bộ mẫu EHC - Cập Nhật Dịch Vụ).
 * Dùng chung cho tab Chỉ Số Xét Nghiệm trong Cấu Hình Dịch Vụ và mục Quản Lý Doanh Thu.
 */
public final class ChiSoCanLamSangTheoDichVuKhung extends JPanel {
    private static final Color MAU_NEN_THANH_VIEN = new Color(249, 249, 249);
    private static final Color VIEN_THANH_VIEN = new Color(185, 188, 194);
    private static final Color LUOI = new Color(207, 210, 215);

    private static final String[] CAC_COT_KHOANG = {
            "Khoảng Giá Trị", "Tuổi", "Giới", "Mô Tả", "Bất Thường",
            "Thấp", "Cao", "Quá Thấp", "Quá Cao", "In", "In Thay KQ", "Ghi Chú"
    };

    final JTextField txtHeThongChiSoCanLamXetNghiemDonVi = new JTextField("ng/mL");
    final JTextField txtHeThongChiSoCanLamLoaiGen = new JTextField();
    final JComboBox<String> cmpHeThongChiSoCanLamBenhPhamHopChon = new JComboBox<>(new String[]{
            "(Chưa xác định)", "Máu toàn phần", "Huyết thanh", "Huyết tương", "Nước tiểu", "Phân", "Dịch não tủy", "Đờm"
    });
    final JComboBox<String> cmpHeThongChiSoCanLamNhomMay = new JComboBox<>(new String[]{
            "", "Sinh hóa", "Huyết học", "Miễn dịch", "Vi sinh", "Nước tiểu"
    });
    final JTextField txtHeThongChiSoCanLamKetQuaThuCong = new JTextField();

    final JTextField txtHeThongChiSoCanLamSoChuSoThapPhan = new JTextField("0");
    final JTextField txtHeThongChiSoCanLamPhaiThutLe = new JTextField("0");
    final JComboBox<String> cmpHeThongChiSoCanLamPhuongThucHopChon = new JComboBox<>(new String[]{
            "(Không xác định)", "Đo quang", "ELISA", "Điện hóa phát quang", "PCR", "Đếm tế bào"
    });
    final JTextField txtHeThongChiSoCanLamHenGhiChu = new JTextField();
    final JTextField txtHeThongChiSoCanLamTienDenMaVach = new JTextField();
    final JTextField txtHeThongChiSoCanLamKiemThuPhuongThuc = new JTextField();

    final JCheckBox chkHeThongChiSoCanLamInDamTenXn = new JCheckBox("In đậm tên XN");
    final JCheckBox chkHeThongChiSoCanLamBoKiemTraTrangThai = new JCheckBox("Bỏ kiểm tra trạng thái có kết quả");
    final JCheckBox chkHeThongChiSoCanLamBoInKhiKhongCo = new JCheckBox("Bỏ in khi không có kết quả");
    final JCheckBox chkHeThongChiSoCanLamIso = new JCheckBox("ISO");
    final JCheckBox chkHeThongChiSoCanLamXoaKetQuaKhiHuy = new JCheckBox("Xóa kết quả khi \"Hủy Kết Quả\"");
    final JCheckBox chkHeThongChiSoCanLamInRiengHen = new JCheckBox("In riêng HEN");
    final JCheckBox chkHeThongChiSoCanLamInOngHen = new JCheckBox("In ống HEN");
    final JCheckBox chkHeThongChiSoCanLamKhongInOngHen = new JCheckBox("Không in ống HEN");
    final JCheckBox chkHeThongChiSoCanLamInNghiengTenXetNghiem = new JCheckBox("In nghiêng tên xét nghiệm trên phiếu trả kết quả");

    final JTextArea txaHeThongChiSoCanLamBinhThuongKhoangVung = new JTextArea("(<250.0)");
    final JTextArea txaHeThongChiSoCanLamVungCongThucTuDong = new JTextArea();
    final JTextArea txaHeThongChiSoCanLamInKetQuaVung = new JTextArea();

    final DefaultTableModel moHinhKhoang = new DefaultTableModel(CAC_COT_KHOANG, 0);
    final JTable tblHeThongChiSoCanLamKhoang = new JTable(moHinhKhoang);

    public ChiSoCanLamSangTheoDichVuKhung() {
        this(true);
    }

    public ChiSoCanLamSangTheoDichVuKhung(boolean showSaveFooter) {
        super(new BorderLayout());
        setBackground(MAU_NEN_THANH_VIEN);

        JPanel pnlHeThongChiSoCanLamTren = buildTopForm();
        JTabbedPane tabHeThongChiSoCanLamPhuThe2 = buildSubTabs();

        JPanel pnlHeThongChiSoCanLamNoiDung = new JPanel(new BorderLayout(0, 6));
        pnlHeThongChiSoCanLamNoiDung.setBackground(MAU_NEN_THANH_VIEN);
        pnlHeThongChiSoCanLamNoiDung.setBorder(new EmptyBorder(6, 10, 4, 10));
        pnlHeThongChiSoCanLamNoiDung.add(pnlHeThongChiSoCanLamTren, BorderLayout.NORTH);
        pnlHeThongChiSoCanLamNoiDung.add(tabHeThongChiSoCanLamPhuThe2, BorderLayout.CENTER);
        add(pnlHeThongChiSoCanLamNoiDung, BorderLayout.CENTER);

        if (showSaveFooter) {
            add(buildFooter(), BorderLayout.SOUTH);
        }
    }

    // Dựng nổi bật biểu mẫu
    private JPanel buildTopForm() {
        JPanel pnlHeThongChiSoCanLamTren2 = new JPanel();
        pnlHeThongChiSoCanLamTren2.setLayout(new BoxLayout(pnlHeThongChiSoCanLamTren2, BoxLayout.Y_AXIS));
        pnlHeThongChiSoCanLamTren2.setOpaque(false);

        // Row 1
        JPanel pnlHeThongChiSoCanLamR1 = new JPanel(new GridLayout(1, 5, 8, 0));
        pnlHeThongChiSoCanLamR1.setOpaque(false);
        pnlHeThongChiSoCanLamR1.add(labeled("Đơn vị xét nghiệm", txtHeThongChiSoCanLamXetNghiemDonVi));
        pnlHeThongChiSoCanLamR1.add(labeledWithPicker("Loại gen sinh học phân tử", txtHeThongChiSoCanLamLoaiGen));
        pnlHeThongChiSoCanLamR1.add(labeled("Loại bệnh phẩm xét nghiệm", cmpHeThongChiSoCanLamBenhPhamHopChon));
        pnlHeThongChiSoCanLamR1.add(labeled("Nhóm máy thực hiện xét nghiệm", cmpHeThongChiSoCanLamNhomMay));
        pnlHeThongChiSoCanLamR1.add(labeled("Kết quả thủ công (ngăn cách bởi '/')", txtHeThongChiSoCanLamKetQuaThuCong));
        pnlHeThongChiSoCanLamTren2.add(pnlHeThongChiSoCanLamR1);
        pnlHeThongChiSoCanLamTren2.add(Box.createVerticalStrut(4));

        // Row 2 + 3 (compact GridBag)
        JPanel pnlHeThongChiSoCanLamR2 = new JPanel(new GridBagLayout());
        pnlHeThongChiSoCanLamR2.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(2, 0, 2, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;

        gc.gridy = 0; gc.gridx = 0; gc.weightx = 0.16;
        pnlHeThongChiSoCanLamR2.add(labeled("Số ký số sau dấu , ở kết quả khi in", txtHeThongChiSoCanLamSoChuSoThapPhan), gc);
        gc.gridx = 1; gc.weightx = 0.08;
        pnlHeThongChiSoCanLamR2.add(labeled("Số tab lùi phải", txtHeThongChiSoCanLamPhaiThutLe), gc);
        gc.gridx = 2; gc.weightx = 0.12;
        pnlHeThongChiSoCanLamR2.add(labeled("Phương pháp XN", cmpHeThongChiSoCanLamPhuongThucHopChon), gc);
        gc.gridx = 3; gc.weightx = 0.14;
        pnlHeThongChiSoCanLamR2.add(labeled("Ghi chú HEN", txtHeThongChiSoCanLamHenGhiChu), gc);

        JPanel pnlHeThongChiSoCanLamKiemTraLuoi = new JPanel(new GridLayout(2, 3, 8, 2));
        pnlHeThongChiSoCanLamKiemTraLuoi.setOpaque(false);
        for (JCheckBox chkHeThongChiSoCanLamLuaChon : List.of(
                chkHeThongChiSoCanLamInDamTenXn, chkHeThongChiSoCanLamBoKiemTraTrangThai, chkHeThongChiSoCanLamBoInKhiKhongCo,
                chkHeThongChiSoCanLamIso, chkHeThongChiSoCanLamXoaKetQuaKhiHuy, chkHeThongChiSoCanLamInRiengHen)) {
            chkHeThongChiSoCanLamLuaChon.setFont(UngDungPhongChu.NHO);
            chkHeThongChiSoCanLamLuaChon.setOpaque(false);
            pnlHeThongChiSoCanLamKiemTraLuoi.add(chkHeThongChiSoCanLamLuaChon);
        }
        gc.gridx = 4; gc.weightx = 0.50;
        gc.insets = new Insets(10, 4, 2, 0);
        pnlHeThongChiSoCanLamR2.add(pnlHeThongChiSoCanLamKiemTraLuoi, gc);

        // Row 3
        gc.gridy = 1; gc.insets = new Insets(2, 0, 2, 8);
        JPanel pnlHeThongChiSoCanLamHenKiemTra = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlHeThongChiSoCanLamHenKiemTra.setOpaque(false);
        chkHeThongChiSoCanLamInOngHen.setFont(UngDungPhongChu.NHO);
        chkHeThongChiSoCanLamInOngHen.setOpaque(false);
        chkHeThongChiSoCanLamKhongInOngHen.setFont(UngDungPhongChu.NHO);
        chkHeThongChiSoCanLamKhongInOngHen.setOpaque(false);
        pnlHeThongChiSoCanLamHenKiemTra.add(chkHeThongChiSoCanLamInOngHen);
        pnlHeThongChiSoCanLamHenKiemTra.add(chkHeThongChiSoCanLamKhongInOngHen);
        gc.gridx = 0; gc.gridwidth = 2; gc.weightx = 0.24;
        pnlHeThongChiSoCanLamR2.add(pnlHeThongChiSoCanLamHenKiemTra, gc);

        gc.gridwidth = 1;
        gc.gridx = 2; gc.weightx = 0.12;
        pnlHeThongChiSoCanLamR2.add(inlineLabeled("Tiền tố barcode", txtHeThongChiSoCanLamTienDenMaVach), gc);
        gc.gridx = 3; gc.weightx = 0.14;
        pnlHeThongChiSoCanLamR2.add(inlineLabeled("Phương pháp thử", txtHeThongChiSoCanLamKiemThuPhuongThuc), gc);
        gc.gridx = 4; gc.weightx = 0.50;
        chkHeThongChiSoCanLamInNghiengTenXetNghiem.setFont(UngDungPhongChu.NHO);
        chkHeThongChiSoCanLamInNghiengTenXetNghiem.setOpaque(false);
        pnlHeThongChiSoCanLamR2.add(chkHeThongChiSoCanLamInNghiengTenXetNghiem, gc);

        pnlHeThongChiSoCanLamTren2.add(pnlHeThongChiSoCanLamR2);
        pnlHeThongChiSoCanLamTren2.add(Box.createVerticalStrut(4));

        // Row 4: 3 TextAreas
        JPanel pnlHeThongChiSoCanLamR4 = new JPanel(new GridBagLayout());
        pnlHeThongChiSoCanLamR4.setOpaque(false);
        GridBagConstraints tc = new GridBagConstraints();
        tc.insets = new Insets(2, 0, 2, 8);
        tc.fill = GridBagConstraints.BOTH;
        tc.gridy = 0;

        tc.gridx = 0; tc.weightx = 0.30;
        pnlHeThongChiSoCanLamR4.add(areaBox("Chỉ số xét nghiệm bình thường", txaHeThongChiSoCanLamBinhThuongKhoangVung, false), tc);
        tc.gridx = 1; tc.weightx = 0.48;
        pnlHeThongChiSoCanLamR4.add(areaBox("Công thức tính tự động", txaHeThongChiSoCanLamVungCongThucTuDong, true), tc);
        tc.gridx = 2; tc.weightx = 0.22; tc.insets = new Insets(2, 0, 2, 0);
        pnlHeThongChiSoCanLamR4.add(areaBox("In kết quả xét nghiệm", txaHeThongChiSoCanLamInKetQuaVung, false), tc);

        pnlHeThongChiSoCanLamTren2.add(pnlHeThongChiSoCanLamR4);
        return pnlHeThongChiSoCanLamTren2;
    }

    // Dựng phụ các thẻ
    private JTabbedPane buildSubTabs() {
        JTabbedPane tabHeThongChiSoCanLamPhuThe = new JTabbedPane();
        tabHeThongChiSoCanLamPhuThe.setFont(UngDungPhongChu.THAN);

        // Tab 1: Chỉ Số Bình Thường/Bất Thường
        JPanel pnlHeThongChiSoCanLamKhoang = new JPanel(new BorderLayout(0, 4));
        pnlHeThongChiSoCanLamKhoang.setBackground(Color.WHITE);

        tblHeThongChiSoCanLamKhoang.setRowHeight(24);
        tblHeThongChiSoCanLamKhoang.setFont(UngDungPhongChu.THAN);
        tblHeThongChiSoCanLamKhoang.setGridColor(LUOI);
        tblHeThongChiSoCanLamKhoang.setShowGrid(true);
        tblHeThongChiSoCanLamKhoang.setFillsViewportHeight(true);
        tblHeThongChiSoCanLamKhoang.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblHeThongChiSoCanLamKhoang.getTableHeader().setBackground(new Color(250, 250, 250));
        JScrollPane scrHeThongChiSoCanLamCuon = new JScrollPane(tblHeThongChiSoCanLamKhoang);
        scrHeThongChiSoCanLamCuon.setBorder(BorderFactory.createLineBorder(LUOI));
        pnlHeThongChiSoCanLamKhoang.add(scrHeThongChiSoCanLamCuon, BorderLayout.CENTER);

        JPanel pnlHeThongChiSoCanLamKhoangHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        pnlHeThongChiSoCanLamKhoangHanhDong.setBackground(MAU_NEN_THANH_VIEN);
        JButton btnHeThongChiSoCanLamThemKhoang = new JButton("＋ Thêm Khoảng");
        btnHeThongChiSoCanLamThemKhoang.setFont(UngDungPhongChu.THAN);
        btnHeThongChiSoCanLamThemKhoang.setForeground(new Color(0, 95, 190));
        btnHeThongChiSoCanLamThemKhoang.setContentAreaFilled(false);
        btnHeThongChiSoCanLamThemKhoang.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnHeThongChiSoCanLamThemKhoang.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHeThongChiSoCanLamThemKhoang.addActionListener(e -> moHinhKhoang.addRow(new Object[]{"", "", "", "", "", "", "", "", "", "", "", ""}));

        JButton btnHeThongChiSoCanLamXoaKhoang = new JButton("✕ Xóa Khoảng");
        btnHeThongChiSoCanLamXoaKhoang.setFont(UngDungPhongChu.THAN);
        btnHeThongChiSoCanLamXoaKhoang.setForeground(new Color(200, 60, 20));
        btnHeThongChiSoCanLamXoaKhoang.setContentAreaFilled(false);
        btnHeThongChiSoCanLamXoaKhoang.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnHeThongChiSoCanLamXoaKhoang.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHeThongChiSoCanLamXoaKhoang.addActionListener(e -> {
            int dong = tblHeThongChiSoCanLamKhoang.getSelectedRow();
            if (dong >= 0) moHinhKhoang.removeRow(dong);
        });

        pnlHeThongChiSoCanLamKhoangHanhDong.add(btnHeThongChiSoCanLamThemKhoang);
        pnlHeThongChiSoCanLamKhoangHanhDong.add(btnHeThongChiSoCanLamXoaKhoang);
        pnlHeThongChiSoCanLamKhoang.add(pnlHeThongChiSoCanLamKhoangHanhDong, BorderLayout.SOUTH);

        tabHeThongChiSoCanLamPhuThe.addTab("Chỉ Số Bình Thường/Bất Thường", pnlHeThongChiSoCanLamKhoang);
        tabHeThongChiSoCanLamPhuThe.addTab("Quy Trình Xét Nghiệm", emptySubTab("Quy Trình Xét Nghiệm"));
        tabHeThongChiSoCanLamPhuThe.addTab("Công Thức Tính Tự Động", emptySubTab("Công Thức Tính Tự Động"));
        tabHeThongChiSoCanLamPhuThe.addTab("Thay Thế Kết Quả", emptySubTab("Thay Thế Kết Quả"));

        return tabHeThongChiSoCanLamPhuThe;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlHeThongChiSoCanLamChanTrang = new JPanel(new BorderLayout());
        pnlHeThongChiSoCanLamChanTrang.setBackground(MAU_NEN_THANH_VIEN);
        pnlHeThongChiSoCanLamChanTrang.setBorder(new MatteBorder(1, 0, 0, 0, new Color(160, 160, 160)));
        pnlHeThongChiSoCanLamChanTrang.setPreferredSize(new Dimension(100, 44));

        JButton btnHeThongChiSoCanLamLuu = new JButton("Lưu", CapNhatDichVuBieuMau.saveIcon());
        btnHeThongChiSoCanLamLuu.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongChiSoCanLamLuu.setContentAreaFilled(false);
        btnHeThongChiSoCanLamLuu.setBorder(new EmptyBorder(4, 12, 4, 18));
        btnHeThongChiSoCanLamLuu.setFocusPainted(false);
        btnHeThongChiSoCanLamLuu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHeThongChiSoCanLamLuu.addActionListener(e -> JOptionPane.showMessageDialog(
                this, "Đã lưu cấu hình Chỉ Số CLS.", "Lưu", JOptionPane.INFORMATION_MESSAGE));
        pnlHeThongChiSoCanLamChanTrang.add(btnHeThongChiSoCanLamLuu, BorderLayout.EAST);
        return pnlHeThongChiSoCanLamChanTrang;
    }

    // Xử lý trống phụ thẻ
    private static JPanel emptySubTab(String name) {
        JPanel pnlHeThongChiSoCanLamKhung = new JPanel(new GridBagLayout());
        pnlHeThongChiSoCanLamKhung.setBackground(Color.WHITE);
        JLabel lblHeThongChiSoCanLamNoiDungCoDuLieu = new JLabel("Chưa có dữ liệu " + name + ".");
        lblHeThongChiSoCanLamNoiDungCoDuLieu.setFont(UngDungPhongChu.THAN);
        lblHeThongChiSoCanLamNoiDungCoDuLieu.setForeground(Color.GRAY);
        pnlHeThongChiSoCanLamKhung.add(lblHeThongChiSoCanLamNoiDungCoDuLieu);
        return pnlHeThongChiSoCanLamKhung;
    }

    // Xử lý labeled
    private static JPanel labeled(String title, JComponent cmpHeThongChiSoCanLamTruong) {
        JPanel pnlHeThongChiSoCanLamKhung5 = new JPanel(new BorderLayout(0, 2));
        pnlHeThongChiSoCanLamKhung5.setOpaque(false);
        JLabel lblHeThongChiSoCanLamThongTin2 = new JLabel(title);
        lblHeThongChiSoCanLamThongTin2.setFont(UngDungPhongChu.NHO);
        cmpHeThongChiSoCanLamTruong.setFont(UngDungPhongChu.THAN);
        cmpHeThongChiSoCanLamTruong.setPreferredSize(new Dimension(100, 24));
        pnlHeThongChiSoCanLamKhung5.add(lblHeThongChiSoCanLamThongTin2, BorderLayout.NORTH);
        pnlHeThongChiSoCanLamKhung5.add(cmpHeThongChiSoCanLamTruong, BorderLayout.CENTER);
        return pnlHeThongChiSoCanLamKhung5;
    }

    // Xử lý nội tuyến labeled
    private static JPanel inlineLabeled(String title, JTextField txtHeThongChiSoCanLamTruong2) {
        JPanel pnlHeThongChiSoCanLamKhung3 = new JPanel(new BorderLayout(4, 0));
        pnlHeThongChiSoCanLamKhung3.setOpaque(false);
        JLabel lblHeThongChiSoCanLamThongTin3 = new JLabel(title);
        lblHeThongChiSoCanLamThongTin3.setFont(UngDungPhongChu.NHO);
        txtHeThongChiSoCanLamTruong2.setFont(UngDungPhongChu.THAN);
        txtHeThongChiSoCanLamTruong2.setPreferredSize(new Dimension(80, 24));
        pnlHeThongChiSoCanLamKhung3.add(lblHeThongChiSoCanLamThongTin3, BorderLayout.WEST);
        pnlHeThongChiSoCanLamKhung3.add(txtHeThongChiSoCanLamTruong2, BorderLayout.CENTER);
        return pnlHeThongChiSoCanLamKhung3;
    }

    // Xử lý labeled với picker
    private JPanel labeledWithPicker(String title, JTextField txtHeThongChiSoCanLamTruong) {
        JPanel pnlHeThongChiSoCanLamKhung2 = new JPanel(new BorderLayout(2, 0));
        pnlHeThongChiSoCanLamKhung2.setOpaque(false);
        txtHeThongChiSoCanLamTruong.setFont(UngDungPhongChu.THAN);
        txtHeThongChiSoCanLamTruong.setPreferredSize(new Dimension(100, 24));
        JButton btnHeThongChiSoCanLamThaoTac = new JButton("…");
        btnHeThongChiSoCanLamThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnHeThongChiSoCanLamThaoTac.setPreferredSize(new Dimension(24, 24));
        btnHeThongChiSoCanLamThaoTac.setMargin(new Insets(0, 0, 0, 0));
        btnHeThongChiSoCanLamThaoTac.addActionListener(e -> {
            String val = JOptionPane.showInputDialog(this, title + ":", txtHeThongChiSoCanLamTruong.getText());
            if (val != null) txtHeThongChiSoCanLamTruong.setText(val);
        });
        pnlHeThongChiSoCanLamKhung2.add(txtHeThongChiSoCanLamTruong, BorderLayout.CENTER);
        pnlHeThongChiSoCanLamKhung2.add(btnHeThongChiSoCanLamThaoTac, BorderLayout.EAST);
        return labeled(title, pnlHeThongChiSoCanLamKhung2);
    }

    // Xử lý area hộp
    private JPanel areaBox(String title, JTextArea txaHeThongChiSoCanLamArea, boolean withPicker) {
        JPanel pnlHeThongChiSoCanLamKhung4 = new JPanel(new BorderLayout(0, 2));
        pnlHeThongChiSoCanLamKhung4.setOpaque(false);
        JLabel lblHeThongChiSoCanLamThongTin = new JLabel(title);
        lblHeThongChiSoCanLamThongTin.setFont(UngDungPhongChu.NHO);
        txaHeThongChiSoCanLamArea.setFont(UngDungPhongChu.THAN);
        txaHeThongChiSoCanLamArea.setLineWrap(true);
        txaHeThongChiSoCanLamArea.setWrapStyleWord(true);
        JScrollPane scrHeThongChiSoCanLamVungCuon = new JScrollPane(txaHeThongChiSoCanLamArea);
        scrHeThongChiSoCanLamVungCuon.setBorder(new LineBorder(VIEN_THANH_VIEN));
        scrHeThongChiSoCanLamVungCuon.setPreferredSize(new Dimension(100, 56));
        pnlHeThongChiSoCanLamKhung4.add(lblHeThongChiSoCanLamThongTin, BorderLayout.NORTH);
        if (withPicker) {
            JPanel pnlHeThongChiSoCanLamBaoLai = new JPanel(new BorderLayout(2, 0));
            pnlHeThongChiSoCanLamBaoLai.setOpaque(false);
            JButton btnHeThongChiSoCanLamThaoTac2 = new JButton("…");
            btnHeThongChiSoCanLamThaoTac2.setFont(UngDungPhongChu.NHO_DAM);
            btnHeThongChiSoCanLamThaoTac2.setPreferredSize(new Dimension(24, 56));
            btnHeThongChiSoCanLamThaoTac2.setMargin(new Insets(0, 0, 0, 0));
            btnHeThongChiSoCanLamThaoTac2.addActionListener(e -> {
                String val = JOptionPane.showInputDialog(this, title + ":", txaHeThongChiSoCanLamArea.getText());
                if (val != null) txaHeThongChiSoCanLamArea.setText(val);
            });
            pnlHeThongChiSoCanLamBaoLai.add(scrHeThongChiSoCanLamVungCuon, BorderLayout.CENTER);
            pnlHeThongChiSoCanLamBaoLai.add(btnHeThongChiSoCanLamThaoTac2, BorderLayout.EAST);
            pnlHeThongChiSoCanLamKhung4.add(pnlHeThongChiSoCanLamBaoLai, BorderLayout.CENTER);
        } else {
            pnlHeThongChiSoCanLamKhung4.add(scrHeThongChiSoCanLamVungCuon, BorderLayout.CENTER);
        }
        return pnlHeThongChiSoCanLamKhung4;
    }
}
