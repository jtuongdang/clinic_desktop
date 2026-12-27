package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhXuTriThe;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.examination.ICD;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Biểu mẫu chẩn đoán bệnh kèm theo.
 * Mở khi bấm vào nút "Bệnh kèm Theo" bên phải danh sách ICD-10 trong tab Xử Trí.
 * Khớp 100% ảnh chụp thực tế media_1793374319612_82cb38e3.jpg:
 * - Hàng 1:
 *   + [Mã bệnh - ICD10]: Ô nhập mã bệnh kèm nút [...]
 *   + [Tên bệnh - ICD10]: Ô nhập tên bệnh kèm nút [...]
 * - Hàng 2:
 *   + [Tên bệnh]: Ô nhập chi tiết tên bệnh trải rộng toàn chiều ngang
 * - Bảng danh mục bệnh kèm theo:
 *   + Cột: [STT] | [Mã bệnh - ICD10] | [Tên bệnh - ICD10]
 *   + Các dòng kẻ ô lưới chuẩn EHC
 * - Góc phải dưới cùng: Nút [💾 Lưu]
 */
public class ChanDoanBenhKemTheoBieuMau extends JPanel {
    static final String TIEU_DE = "Chẩn đoán bệnh kèm theo";

    private final Consumer<List<String>> batLuuHamGoiLai;
    private final Runnable batDongHamGoiLai;
    private final List<ICD> danhMucIcd;

    private JTextField txtKhamBenhChanDoanBenhKemMaICD;
    private JTextField txtKhamBenhChanDoanBenhKemTenICD;
    private JTextField txtKhamBenhChanDoanBenhKemTenBenhChiTiet;
    private JTable tblKhamBenhChanDoanBenhKemChanDoan;
    private DefaultTableModel moHinhBang;

    public ChanDoanBenhKemTheoBieuMau(List<String> initialDiagnoses, Consumer<List<String>> onSaveCallback, Runnable onCloseCallback) {
        this(initialDiagnoses, List.of(), onSaveCallback, onCloseCallback);
    }

    public ChanDoanBenhKemTheoBieuMau(List<String> initialDiagnoses, List<ICD> icdCatalog,
                                 Consumer<List<String>> onSaveCallback, Runnable onCloseCallback) {
        this.batLuuHamGoiLai = onSaveCallback;
        this.batDongHamGoiLai = onCloseCallback;
        this.danhMucIcd = icdCatalog == null ? List.of() : List.copyOf(icdCatalog);

        initUI(initialDiagnoses);
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI(List<String> initialDiagnoses) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new LineBorder(new Color(175, 185, 200), 1));
        setPreferredSize(new Dimension(640, 520));

        // 1. THANH TIÊU ĐỀ CỬA SỔ CHUẨN WINDOWS EHC
        JPanel pnlKhamBenhChanDoanBenhKemCuaSoTieuDe = new JPanel(new BorderLayout());
        pnlKhamBenhChanDoanBenhKemCuaSoTieuDe.setBackground(new Color(240, 243, 248));
        pnlKhamBenhChanDoanBenhKemCuaSoTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));
        pnlKhamBenhChanDoanBenhKemCuaSoTieuDe.setPreferredSize(new Dimension(640, 26));

        JPanel pnlKhamBenhChanDoanBenhKemTieuDeTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlKhamBenhChanDoanBenhKemTieuDeTrai.setOpaque(false);

        JLabel lblKhamBenhChanDoanBenhKemDoCheo = new JLabel("✚");
        lblKhamBenhChanDoanBenhKemDoCheo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblKhamBenhChanDoanBenhKemDoCheo.setForeground(new Color(180, 30, 30));

        JLabel lblKhamBenhChanDoanBenhKemTieuDe = new JLabel(TIEU_DE);
        lblKhamBenhChanDoanBenhKemTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChanDoanBenhKemTieuDe.setForeground(new Color(30, 40, 55));

        pnlKhamBenhChanDoanBenhKemTieuDeTrai.add(lblKhamBenhChanDoanBenhKemDoCheo);
        pnlKhamBenhChanDoanBenhKemTieuDeTrai.add(lblKhamBenhChanDoanBenhKemTieuDe);
        pnlKhamBenhChanDoanBenhKemCuaSoTieuDe.add(pnlKhamBenhChanDoanBenhKemTieuDeTrai, BorderLayout.WEST);

        JPanel pnlKhamBenhChanDoanBenhKemCuaSoNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        pnlKhamBenhChanDoanBenhKemCuaSoNut.setOpaque(false);

        JLabel lblKhamBenhChanDoanBenhKemDong = new JLabel("✕ ");
        lblKhamBenhChanDoanBenhKemDong.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblKhamBenhChanDoanBenhKemDong.setForeground(new Color(100, 110, 125));
        lblKhamBenhChanDoanBenhKemDong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblKhamBenhChanDoanBenhKemDong.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (batDongHamGoiLai != null) batDongHamGoiLai.run();
            }
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                lblKhamBenhChanDoanBenhKemDong.setForeground(Color.RED);
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                lblKhamBenhChanDoanBenhKemDong.setForeground(new Color(100, 110, 125));
            }
        });
        pnlKhamBenhChanDoanBenhKemCuaSoNut.add(lblKhamBenhChanDoanBenhKemDong);
        pnlKhamBenhChanDoanBenhKemCuaSoTieuDe.add(pnlKhamBenhChanDoanBenhKemCuaSoNut, BorderLayout.EAST);

        add(pnlKhamBenhChanDoanBenhKemCuaSoTieuDe, BorderLayout.NORTH);

        // 2. KHUNG NỘI DUNG CHÍNH (FORM NHẬP + BẢNG)
        JPanel pnlKhamBenhChanDoanBenhKemNoiDung = new JPanel(new BorderLayout(0, 6));
        pnlKhamBenhChanDoanBenhKemNoiDung.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanBenhKemNoiDung.setBorder(new EmptyBorder(8, 10, 8, 10));

        // Form nhập thông tin chẩn đoán bên trên
        JPanel pnlKhamBenhChanDoanBenhKemBieuMau = new JPanel();
        pnlKhamBenhChanDoanBenhKemBieuMau.setLayout(new BoxLayout(pnlKhamBenhChanDoanBenhKemBieuMau, BoxLayout.Y_AXIS));
        pnlKhamBenhChanDoanBenhKemBieuMau.setBackground(Color.WHITE);

        // Hàng 1: Mã bệnh - ICD10 (kèm nút ...) & Tên bệnh - ICD10 (kèm nút ...)
        JPanel pnlKhamBenhChanDoanBenhKemDong1 = new JPanel(new GridBagLayout());
        pnlKhamBenhChanDoanBenhKemDong1.setBackground(Color.WHITE);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 4, 6);

        // Cột 1: Mã bệnh - ICD10
        JPanel pnlKhamBenhChanDoanBenhKemMa = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhChanDoanBenhKemMa.setBackground(Color.WHITE);
        JLabel lblKhamBenhChanDoanBenhKemMaBenh10 = new JLabel("Mã bệnh - ICD10");
        lblKhamBenhChanDoanBenhKemMaBenh10.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChanDoanBenhKemMaBenh10.setForeground(new Color(30, 35, 45));

        JPanel pnlKhamBenhChanDoanBenhKemMaHop = new JPanel(new BorderLayout());
        pnlKhamBenhChanDoanBenhKemMaHop.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanBenhKemMaHop.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhChanDoanBenhKemMaHop.setPreferredSize(new Dimension(100, 24));

        txtKhamBenhChanDoanBenhKemMaICD = new JTextField();
        txtKhamBenhChanDoanBenhKemMaICD.setFont(UngDungPhongChu.NHO_DAM);
        txtKhamBenhChanDoanBenhKemMaICD.setBorder(new EmptyBorder(2, 4, 2, 2));
        txtKhamBenhChanDoanBenhKemMaICD.addActionListener(e -> openKhamBenhChanDoanKemTheoTraCuuIcd());

        JButton btnKhamBenhChanDoanBenhKemDauChamMa = new JButton("...");
        btnKhamBenhChanDoanBenhKemDauChamMa.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnKhamBenhChanDoanBenhKemDauChamMa.setPreferredSize(new Dimension(20, 22));
        btnKhamBenhChanDoanBenhKemDauChamMa.setBackground(new Color(245, 247, 250));
        btnKhamBenhChanDoanBenhKemDauChamMa.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhChanDoanBenhKemDauChamMa.setFocusPainted(false);
        btnKhamBenhChanDoanBenhKemDauChamMa.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChanDoanBenhKemDauChamMa.addActionListener(e -> openKhamBenhChanDoanKemTheoTraCuuIcd());

        pnlKhamBenhChanDoanBenhKemMaHop.add(txtKhamBenhChanDoanBenhKemMaICD, BorderLayout.CENTER);
        pnlKhamBenhChanDoanBenhKemMaHop.add(btnKhamBenhChanDoanBenhKemDauChamMa, BorderLayout.EAST);

        pnlKhamBenhChanDoanBenhKemMa.add(lblKhamBenhChanDoanBenhKemMaBenh10, BorderLayout.NORTH);
        pnlKhamBenhChanDoanBenhKemMa.add(pnlKhamBenhChanDoanBenhKemMaHop, BorderLayout.CENTER);

        c.gridx = 0; c.gridy = 0; c.weightx = 0.22;
        pnlKhamBenhChanDoanBenhKemDong1.add(pnlKhamBenhChanDoanBenhKemMa, c);

        // Cột 2: Tên bệnh - ICD10
        JPanel pnlKhamBenhChanDoanBenhKemTen = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhChanDoanBenhKemTen.setBackground(Color.WHITE);
        JLabel lblKhamBenhChanDoanBenhKemTenBenh10 = new JLabel("Tên bệnh - ICD10");
        lblKhamBenhChanDoanBenhKemTenBenh10.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChanDoanBenhKemTenBenh10.setForeground(new Color(30, 35, 45));

        JPanel pnlKhamBenhChanDoanBenhKemTenHop = new JPanel(new BorderLayout());
        pnlKhamBenhChanDoanBenhKemTenHop.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanBenhKemTenHop.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhChanDoanBenhKemTenHop.setPreferredSize(new Dimension(480, 24));

        txtKhamBenhChanDoanBenhKemTenICD = new JTextField();
        txtKhamBenhChanDoanBenhKemTenICD.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChanDoanBenhKemTenICD.setBorder(new EmptyBorder(2, 4, 2, 2));
        txtKhamBenhChanDoanBenhKemTenICD.addActionListener(e -> addDiagnosisToTable());

        JButton btnKhamBenhChanDoanBenhKemDauChamTen = new JButton("...");
        btnKhamBenhChanDoanBenhKemDauChamTen.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnKhamBenhChanDoanBenhKemDauChamTen.setPreferredSize(new Dimension(20, 22));
        btnKhamBenhChanDoanBenhKemDauChamTen.setBackground(new Color(245, 247, 250));
        btnKhamBenhChanDoanBenhKemDauChamTen.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhChanDoanBenhKemDauChamTen.setFocusPainted(false);
        btnKhamBenhChanDoanBenhKemDauChamTen.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChanDoanBenhKemDauChamTen.addActionListener(e -> openKhamBenhChanDoanKemTheoTraCuuIcd());

        pnlKhamBenhChanDoanBenhKemTenHop.add(txtKhamBenhChanDoanBenhKemTenICD, BorderLayout.CENTER);
        pnlKhamBenhChanDoanBenhKemTenHop.add(btnKhamBenhChanDoanBenhKemDauChamTen, BorderLayout.EAST);

        pnlKhamBenhChanDoanBenhKemTen.add(lblKhamBenhChanDoanBenhKemTenBenh10, BorderLayout.NORTH);
        pnlKhamBenhChanDoanBenhKemTen.add(pnlKhamBenhChanDoanBenhKemTenHop, BorderLayout.CENTER);

        c.gridx = 1; c.gridy = 0; c.weightx = 0.78; c.insets = new Insets(0, 0, 4, 0);
        pnlKhamBenhChanDoanBenhKemDong1.add(pnlKhamBenhChanDoanBenhKemTen, c);

        pnlKhamBenhChanDoanBenhKemBieuMau.add(pnlKhamBenhChanDoanBenhKemDong1);

        // Hàng 2: Tên bệnh (trải rộng)
        JPanel pnlKhamBenhChanDoanBenhKemDong2 = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhChanDoanBenhKemDong2.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanBenhKemDong2.setBorder(new EmptyBorder(0, 0, 6, 0));

        JLabel lblKhamBenhChanDoanBenhKemTenBenh = new JLabel("Tên bệnh");
        lblKhamBenhChanDoanBenhKemTenBenh.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChanDoanBenhKemTenBenh.setForeground(new Color(30, 35, 45));

        txtKhamBenhChanDoanBenhKemTenBenhChiTiet = new JTextField();
        txtKhamBenhChanDoanBenhKemTenBenhChiTiet.setFont(UngDungPhongChu.NHO);
        txtKhamBenhChanDoanBenhKemTenBenhChiTiet.setPreferredSize(new Dimension(600, 24));
        txtKhamBenhChanDoanBenhKemTenBenhChiTiet.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        txtKhamBenhChanDoanBenhKemTenBenhChiTiet.addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng nhấn phím
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    addDiagnosisToTable();
                }
            }
        });

        pnlKhamBenhChanDoanBenhKemDong2.add(lblKhamBenhChanDoanBenhKemTenBenh, BorderLayout.NORTH);
        pnlKhamBenhChanDoanBenhKemDong2.add(txtKhamBenhChanDoanBenhKemTenBenhChiTiet, BorderLayout.CENTER);

        pnlKhamBenhChanDoanBenhKemBieuMau.add(pnlKhamBenhChanDoanBenhKemDong2);
        pnlKhamBenhChanDoanBenhKemNoiDung.add(pnlKhamBenhChanDoanBenhKemBieuMau, BorderLayout.NORTH);

        // Bảng danh mục bệnh kèm theo khớp ảnh mẫu
        String[] cols = {"STT", "Mã bệnh - ICD10", "Tên bệnh - ICD10"};
        moHinhBang = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        // Nạp dữ liệu ban đầu nếu có (ví dụ A02 - Nhiễm salmonella khác)
        if (initialDiagnoses != null && !initialDiagnoses.isEmpty()) {
            int stt = 1;
            for (String diag : initialDiagnoses) {
                String ma = "";
                String ten = diag;
                if (diag.contains(" - ")) {
                    String[] cacPhan = diag.split(" - ", 2);
                    ma = cacPhan[0].trim();
                    ten = cacPhan[1].trim();
                }
                moHinhBang.addRow(new Object[]{String.valueOf(stt++), ma, ten});
            }
        }

        tblKhamBenhChanDoanBenhKemChanDoan = new JTable(moHinhBang);
        tblKhamBenhChanDoanBenhKemChanDoan.setFont(UngDungPhongChu.NHO);
        tblKhamBenhChanDoanBenhKemChanDoan.setRowHeight(21);
        tblKhamBenhChanDoanBenhKemChanDoan.setShowGrid(true);
        tblKhamBenhChanDoanBenhKemChanDoan.setGridColor(new Color(230, 235, 243));
        tblKhamBenhChanDoanBenhKemChanDoan.setSelectionBackground(new Color(214, 232, 255));
        tblKhamBenhChanDoanBenhKemChanDoan.setSelectionForeground(new Color(15, 25, 40));

        JTableHeader thdKhamBenhChanDoanBenhKemTieuDe = tblKhamBenhChanDoanBenhKemChanDoan.getTableHeader();
        thdKhamBenhChanDoanBenhKemTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhChanDoanBenhKemTieuDe.setBackground(new Color(242, 246, 252));
        thdKhamBenhChanDoanBenhKemTieuDe.setForeground(new Color(30, 35, 45));
        thdKhamBenhChanDoanBenhKemTieuDe.setPreferredSize(new Dimension(600, 24));
        thdKhamBenhChanDoanBenhKemTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(0).setPreferredWidth(45);
        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(0).setMaxWidth(60);
        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(1).setPreferredWidth(120);
        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(1).setMaxWidth(150);
        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(2).setPreferredWidth(440);

        DefaultTableCellRenderer rdrKhamBenhChanDoanBenhKemGiuaVe = new DefaultTableCellRenderer();
        rdrKhamBenhChanDoanBenhKemGiuaVe.setHorizontalAlignment(SwingConstants.CENTER);
        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(0).setCellRenderer(rdrKhamBenhChanDoanBenhKemGiuaVe);
        tblKhamBenhChanDoanBenhKemChanDoan.getColumnModel().getColumn(1).setCellRenderer(rdrKhamBenhChanDoanBenhKemGiuaVe);

        JScrollPane scrKhamBenhChanDoanBenhKemCuon = new JScrollPane(tblKhamBenhChanDoanBenhKemChanDoan);
        scrKhamBenhChanDoanBenhKemCuon.setBorder(new LineBorder(new Color(195, 205, 220), 1));
        pnlKhamBenhChanDoanBenhKemNoiDung.add(scrKhamBenhChanDoanBenhKemCuon, BorderLayout.CENTER);

        add(pnlKhamBenhChanDoanBenhKemNoiDung, BorderLayout.CENTER);

        // 3. CHÂN TRANG: NÚT [💾 Lưu]
        JPanel pnlKhamBenhChanDoanBenhKemChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        pnlKhamBenhChanDoanBenhKemChanTrang.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChanDoanBenhKemChanTrang.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 228)));

        JButton btnKhamBenhChanDoanBenhKemLuu = new JButton("Lưu", new KhamBenhXuTriThe.SaveDiskIcon());
        btnKhamBenhChanDoanBenhKemLuu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChanDoanBenhKemLuu.setForeground(new Color(25, 30, 40));
        btnKhamBenhChanDoanBenhKemLuu.setBackground(Color.WHITE);
        btnKhamBenhChanDoanBenhKemLuu.setFocusPainted(false);
        btnKhamBenhChanDoanBenhKemLuu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChanDoanBenhKemLuu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 10, 3, 10)
        ));
        btnKhamBenhChanDoanBenhKemLuu.addActionListener(e -> saveKhamBenhChanDoanKemTheo());

        pnlKhamBenhChanDoanBenhKemChanTrang.add(btnKhamBenhChanDoanBenhKemLuu);
        add(pnlKhamBenhChanDoanBenhKemChanTrang, BorderLayout.SOUTH);
    }

    // Mở mã bệnh ICD lookup
    private void openKhamBenhChanDoanKemTheoTraCuuIcd() {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        String timKiem = txtKhamBenhChanDoanBenhKemMaICD.getText().trim();
        if (timKiem.isEmpty()) {
            timKiem = txtKhamBenhChanDoanBenhKemTenICD.getText().trim();
        }

        ChonDanhMucIcdHopThoai dlg = new ChonDanhMucIcdHopThoai(chuSoHuu, timKiem, danhMucIcd, (code, name) -> {
            txtKhamBenhChanDoanBenhKemMaICD.setText(code);
            txtKhamBenhChanDoanBenhKemTenICD.setText(name);
            txtKhamBenhChanDoanBenhKemTenBenhChiTiet.setText(name);
            addDiagnosisToTable();
        });
        dlg.setVisible(true);
    }

    // Thêm chẩn đoán đến bảng
    private void addDiagnosisToTable() {
        String ma = txtKhamBenhChanDoanBenhKemMaICD.getText().trim();
        String ten = txtKhamBenhChanDoanBenhKemTenBenhChiTiet.getText().trim();
        if (ten.isEmpty()) {
            ten = txtKhamBenhChanDoanBenhKemTenICD.getText().trim();
        }

        if (ma.isEmpty() && ten.isEmpty()) {
            return;
        }

        // Kiểm tra xem đã tồn tại chưa
        for (int r = 0; r < moHinhBang.getRowCount(); r++) {
            Object c = moHinhBang.getValueAt(r, 1);
            if (ma.equalsIgnoreCase(c != null ? c.toString() : "")) {
                tblKhamBenhChanDoanBenhKemChanDoan.setRowSelectionInterval(r, r);
                return;
            }
        }

        int soThuTuTiepTheo = moHinhBang.getRowCount() + 1;
        moHinhBang.addRow(new Object[]{String.valueOf(soThuTuTiepTheo), ma, ten});

        // Xóa các ô nhập để sẵn sàng nhập mã tiếp theo
        txtKhamBenhChanDoanBenhKemMaICD.setText("");
        txtKhamBenhChanDoanBenhKemTenICD.setText("");
        txtKhamBenhChanDoanBenhKemTenBenhChiTiet.setText("");
        txtKhamBenhChanDoanBenhKemMaICD.requestFocusInWindow();
    }

    // Xử lý lưu
    private void saveKhamBenhChanDoanKemTheo() {
        List<String> danhSach = new ArrayList<>();
        for (int r = 0; r < moHinhBang.getRowCount(); r++) {
            String ma = moHinhBang.getValueAt(r, 1).toString();
            String ten = moHinhBang.getValueAt(r, 2).toString();
            if (!ma.isEmpty()) {
                danhSach.add(ma + " - " + ten);
            } else {
                danhSach.add(ten);
            }
        }

        if (batLuuHamGoiLai != null) {
            batLuuHamGoiLai.accept(danhSach);
        }

        if (batDongHamGoiLai != null) {
            batDongHamGoiLai.run();
        }
    }

    // Lấy diag bảng
    public JTable getDiagTable() {
        return tblKhamBenhChanDoanBenhKemChanDoan;
    }
}
