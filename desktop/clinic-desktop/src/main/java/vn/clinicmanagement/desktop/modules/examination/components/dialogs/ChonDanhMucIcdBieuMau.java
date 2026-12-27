package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhXuTriThe;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.examination.ICD;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * Giao diện màn hình cửa sổ tra cứu danh mục bệnh ICD-10 (Bệnh lý / Bệnh truyền nhiễm).
 * Khớp 100% chi tiết trong ảnh chụp thực tế media_1793374103322_54623f7b.jpg:
 * - Thanh tìm kiếm màu vàng nhạt ở trên cùng (Fh: AdB - EH 2.c2) kèm nút kính lúp 🔍
 * - Bảng danh mục 2 cột: [Mã ICD] | [Tên Bệnh]
 * - Dòng đang chọn được bôi sáng màu xanh lam nhạt chuẩn EHC
 * - Góc phải dưới cùng có nút [💾 Lưu]
 */
public class ChonDanhMucIcdBieuMau extends JPanel {
    static final String TIEU_DE = "Danh mục bệnh ICD-10";

    private final BiConsumer<String, String> batDaChonHamGoiLai;
    private final Runnable batDongHamGoiLai;
    private JTextField txtKhamBenhChonDanhMucICDTimKiem;
    private JTable tblKhamBenhChonDanhMucICDICD;
    private DefaultTableModel moHinhBang;
    private TableRowSorter<DefaultTableModel> boSapXepThanhVien;

    public ChonDanhMucIcdBieuMau(String initialSearch, BiConsumer<String, String> onSelectedCallback, Runnable onCloseCallback) {
        this(initialSearch, null, onSelectedCallback, onCloseCallback);
    }

    public ChonDanhMucIcdBieuMau(String initialSearch, List<ICD> icdCatalog, BiConsumer<String, String> onSelectedCallback, Runnable onCloseCallback) {
        this.batDaChonHamGoiLai = onSelectedCallback;
        this.batDongHamGoiLai = onCloseCallback;

        initUI(initialSearch != null ? initialSearch : "", icdCatalog);
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI(String initialSearch, List<ICD> icdCatalog) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new LineBorder(new Color(175, 185, 200), 1));
        setPreferredSize(new Dimension(560, 480));

        // 1. THANH TIÊU ĐỀ CỬA SỔ CHUẨN WINDOWS EHC
        JPanel pnlKhamBenhChonDanhMucICDCuaSoTieuDe = new JPanel(new BorderLayout());
        pnlKhamBenhChonDanhMucICDCuaSoTieuDe.setBackground(new Color(240, 243, 248));
        pnlKhamBenhChonDanhMucICDCuaSoTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));
        pnlKhamBenhChonDanhMucICDCuaSoTieuDe.setPreferredSize(new Dimension(560, 26));

        JLabel lblKhamBenhChonDanhMucICDTieuDe = new JLabel("  📑 " + TIEU_DE);
        lblKhamBenhChonDanhMucICDTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChonDanhMucICDTieuDe.setForeground(new Color(30, 40, 55));
        pnlKhamBenhChonDanhMucICDCuaSoTieuDe.add(lblKhamBenhChonDanhMucICDTieuDe, BorderLayout.WEST);

        JPanel pnlKhamBenhChonDanhMucICDCuaSoNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        pnlKhamBenhChonDanhMucICDCuaSoNut.setOpaque(false);

        JLabel lblKhamBenhChonDanhMucICDDong = new JLabel("✕ ");
        lblKhamBenhChonDanhMucICDDong.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblKhamBenhChonDanhMucICDDong.setForeground(new Color(100, 110, 125));
        lblKhamBenhChonDanhMucICDDong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblKhamBenhChonDanhMucICDDong.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (batDongHamGoiLai != null) batDongHamGoiLai.run();
            }
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                lblKhamBenhChonDanhMucICDDong.setForeground(Color.RED);
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                lblKhamBenhChonDanhMucICDDong.setForeground(new Color(100, 110, 125));
            }
        });
        pnlKhamBenhChonDanhMucICDCuaSoNut.add(lblKhamBenhChonDanhMucICDDong);
        pnlKhamBenhChonDanhMucICDCuaSoTieuDe.add(pnlKhamBenhChonDanhMucICDCuaSoNut, BorderLayout.EAST);

        // Gom TitleBar + SearchBar lên NORTH
        JPanel pnlKhamBenhChonDanhMucICDTren = new JPanel();
        pnlKhamBenhChonDanhMucICDTren.setLayout(new BoxLayout(pnlKhamBenhChonDanhMucICDTren, BoxLayout.Y_AXIS));
        pnlKhamBenhChonDanhMucICDTren.add(pnlKhamBenhChonDanhMucICDCuaSoTieuDe);

        // 2. THANH TÌM KIẾM NỀN VÀNG NHẠT (Khớp 100% media_1793374103322_54623f7b.jpg)
        JPanel pnlKhamBenhChonDanhMucICDTimKiem = new JPanel(new BorderLayout(6, 0));
        pnlKhamBenhChonDanhMucICDTimKiem.setBackground(new Color(255, 253, 205)); // Màu vàng nhạt đặc trưng EHC
        pnlKhamBenhChonDanhMucICDTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)),
                new EmptyBorder(3, 8, 3, 8)
        ));
        pnlKhamBenhChonDanhMucICDTimKiem.setPreferredSize(new Dimension(560, 26));

        txtKhamBenhChonDanhMucICDTimKiem = new JTextField(initialSearch);
        txtKhamBenhChonDanhMucICDTimKiem.setFont(UngDungPhongChu.NHO_DAM);
        txtKhamBenhChonDanhMucICDTimKiem.setBackground(new Color(255, 253, 205));
        txtKhamBenhChonDanhMucICDTimKiem.setBorder(BorderFactory.createEmptyBorder());

        JLabel lblKhamBenhChonDanhMucICDTimKiemBieuTuong = new JLabel("🔍");
        lblKhamBenhChonDanhMucICDTimKiemBieuTuong.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblKhamBenhChonDanhMucICDTimKiemBieuTuong.setForeground(new Color(0, 102, 204));
        lblKhamBenhChonDanhMucICDTimKiemBieuTuong.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlKhamBenhChonDanhMucICDTimKiem.add(txtKhamBenhChonDanhMucICDTimKiem, BorderLayout.CENTER);
        pnlKhamBenhChonDanhMucICDTimKiem.add(lblKhamBenhChonDanhMucICDTimKiemBieuTuong, BorderLayout.EAST);
        pnlKhamBenhChonDanhMucICDTren.add(pnlKhamBenhChonDanhMucICDTimKiem);

        add(pnlKhamBenhChonDanhMucICDTren, BorderLayout.NORTH);

        // 3. BẢNG DANH MỤC ICD-10
        String[] cacCot = {"Mã ICD", "Tên Bệnh"};
        moHinhBang = new DefaultTableModel(cacCot, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        // Danh mục thật rỗng vẫn phải giữ rỗng, không thay bằng dữ liệu mẫu.
        if (icdCatalog != null) {
            for (ICD icd : icdCatalog) {
                if (icd != null) {
                    moHinhBang.addRow(new Object[]{icd.getMaICD(), icd.getTenBenh()});
                }
            }
        } else {
            Object[][] thoDuLieu = {
                    {"A00", "Bệnh tả (Cholera)"},
                    {"A01", "Bệnh thương hàn và phó thương hàn"},
                    {"A01.0", "Bệnh thương hàn (Typhoid fever)"},
                    {"A01.1", "Bệnh phó thương hàn A"},
                    {"A01.2", "Bệnh phó thương hàn B"},
                    {"A01.3", "Bệnh phó thương hàn C"},
                    {"A02", "Nhiễm salmonella khác"},
                    {"A02.0", "Viêm ruột do salmonella"},
                    {"A02.1", "Nhiễm khuẩn huyết do salmonella"},
                    {"A02.2", "Nhiễm salmonella khu trú"},
                    {"A02.8", "Nhiễm salmonella xác định khác"},
                    {"A02.9", "Nhiễm salmonella, không xác định"},
                    {"A03", "Nhiễm lỵ trực trùng (Shigellosis)"},
                    {"A04", "Nhiễm trùng đường ruột do vi khuẩn khác"},
                    {"A05", "Ngộ độc thức ăn do vi khuẩn khác"},
                    {"A06", "Bệnh do amip (Amoebiasis)"},
                    {"A07", "Bệnh đường ruột do động vật nguyên sinh khác"},
                    {"A08", "Nhiễm virus và các bệnh nhiễm trùng đường ruột khác"},
                    {"A09", "Tiêu chảy và viêm dạ dày ruột do nhiễm khuẩn"},
                    {"B01", "Bệnh thủy đậu [Varicella]"},
                    {"B05", "Bệnh sởi [Measles]"},
                    {"B15", "Viêm gan virus A cấp"},
                    {"B16", "Viêm gan virus B cấp"},
                    {"B18", "Viêm gan virus mạn tính"},
                    {"J00", "Viêm mũi họng cấp [Cảm thường]"},
                    {"J02", "Viêm họng cấp"},
                    {"J03", "Viêm amiđan cấp"},
                    {"J20", "Viêm phế quản cấp"},
                    {"K29", "Viêm dạ dày và tá tràng"}
            };

            for (Object[] dong : thoDuLieu) {
                moHinhBang.addRow(dong);
            }
        }

        tblKhamBenhChonDanhMucICDICD = new JTable(moHinhBang);
        tblKhamBenhChonDanhMucICDICD.setFont(UngDungPhongChu.NHO);
        tblKhamBenhChonDanhMucICDICD.setRowHeight(21);
        tblKhamBenhChonDanhMucICDICD.setShowGrid(true);
        tblKhamBenhChonDanhMucICDICD.setGridColor(new Color(238, 242, 248));
        tblKhamBenhChonDanhMucICDICD.setSelectionBackground(new Color(214, 232, 255)); // Màu xanh lam nhạt chuẩn ảnh chụp
        tblKhamBenhChonDanhMucICDICD.setSelectionForeground(new Color(15, 25, 40));

        JTableHeader thdKhamBenhChonDanhMucICDTieuDe = tblKhamBenhChonDanhMucICDICD.getTableHeader();
        thdKhamBenhChonDanhMucICDTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhChonDanhMucICDTieuDe.setBackground(new Color(242, 246, 252));
        thdKhamBenhChonDanhMucICDTieuDe.setForeground(new Color(30, 35, 45));
        thdKhamBenhChonDanhMucICDTieuDe.setPreferredSize(new Dimension(560, 24));
        thdKhamBenhChonDanhMucICDTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        tblKhamBenhChonDanhMucICDICD.getColumnModel().getColumn(0).setPreferredWidth(85);
        tblKhamBenhChonDanhMucICDICD.getColumnModel().getColumn(0).setMaxWidth(110);
        tblKhamBenhChonDanhMucICDICD.getColumnModel().getColumn(1).setPreferredWidth(450);

        // Renderer in đậm các nhóm chính
        DefaultTableCellRenderer rdrKhamBenhChonDanhMucICDOBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhChonDanhMucICDBang, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int col) {
                JLabel lblKhamBenhChonDanhMucICDThongTin = (JLabel) super.getTableCellRendererComponent(tblKhamBenhChonDanhMucICDBang, value, isSelected, hasFocus, row, col);

                Object maGiaTri = tblKhamBenhChonDanhMucICDBang.getValueAt(row, 0);
                boolean laChinhNhom = maGiaTri != null && !maGiaTri.toString().contains(".");

                if (laChinhNhom) {
                    lblKhamBenhChonDanhMucICDThongTin.setFont(UngDungPhongChu.NHO_DAM);
                } else {
                    lblKhamBenhChonDanhMucICDThongTin.setFont(UngDungPhongChu.NHO);
                }

                if (col == 0) {
                    lblKhamBenhChonDanhMucICDThongTin.setHorizontalAlignment(SwingConstants.CENTER);
                } else {
                    lblKhamBenhChonDanhMucICDThongTin.setHorizontalAlignment(SwingConstants.LEFT);
                }

                return lblKhamBenhChonDanhMucICDThongTin;
            }
        };

        tblKhamBenhChonDanhMucICDICD.getColumnModel().getColumn(0).setCellRenderer(rdrKhamBenhChonDanhMucICDOBoVe);
        tblKhamBenhChonDanhMucICDICD.getColumnModel().getColumn(1).setCellRenderer(rdrKhamBenhChonDanhMucICDOBoVe);

        // Tìm kiếm lọc thời gian thực
        boSapXepThanhVien = new TableRowSorter<>(moHinhBang);
        tblKhamBenhChonDanhMucICDICD.setRowSorter(boSapXepThanhVien);

        txtKhamBenhChonDanhMucICDTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Lọc
            @Override public void insertUpdate(DocumentEvent e) { locKhamBenhDanhMucIcdTheoTuKhoa(); }
            @Override public void removeUpdate(DocumentEvent e) { locKhamBenhDanhMucIcdTheoTuKhoa(); }
            @Override public void changedUpdate(DocumentEvent e) { locKhamBenhDanhMucIcdTheoTuKhoa(); }
            private void locKhamBenhDanhMucIcdTheoTuKhoa() {
                String vanBan = txtKhamBenhChonDanhMucICDTimKiem.getText().trim();
                if (vanBan.isEmpty()) {
                    boSapXepThanhVien.setRowFilter(null);
                } else {
                    boSapXepThanhVien.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(vanBan)));
                }
            }
        });

        // Bắt sự kiện chọn dòng
        tblKhamBenhChonDanhMucICDICD.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    confirmKhamBenhChonDanhMucIcd();
                }
            }
        });

        tblKhamBenhChonDanhMucICDICD.addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng nhấn phím
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    confirmKhamBenhChonDanhMucIcd();
                    e.consume();
                }
            }
        });

        txtKhamBenhChonDanhMucICDTimKiem.addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng nhấn phím
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && tblKhamBenhChonDanhMucICDICD.getRowCount() > 0) {
                    tblKhamBenhChonDanhMucICDICD.requestFocusInWindow();
                    tblKhamBenhChonDanhMucICDICD.setRowSelectionInterval(0, 0);
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    confirmKhamBenhChonDanhMucIcd();
                }
            }
        });

        selectInitialRow(initialSearch);

        JScrollPane scrKhamBenhChonDanhMucICDCuon = new JScrollPane(tblKhamBenhChonDanhMucICDICD);
        scrKhamBenhChonDanhMucICDCuon.setBorder(BorderFactory.createEmptyBorder());
        add(scrKhamBenhChonDanhMucICDCuon, BorderLayout.CENTER);

        // 4. CHÂN TRANG: NÚT [💾 Lưu] (Góc phải dưới)
        JPanel pnlKhamBenhChonDanhMucICDChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        pnlKhamBenhChonDanhMucICDChanTrang.setBackground(new Color(248, 250, 253));
        pnlKhamBenhChonDanhMucICDChanTrang.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 228)));

        JButton btnKhamBenhChonDanhMucICDLuu = new JButton("Lưu", new KhamBenhXuTriThe.SaveDiskIcon());
        btnKhamBenhChonDanhMucICDLuu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChonDanhMucICDLuu.setForeground(new Color(25, 30, 40));
        btnKhamBenhChonDanhMucICDLuu.setBackground(Color.WHITE);
        btnKhamBenhChonDanhMucICDLuu.setFocusPainted(false);
        btnKhamBenhChonDanhMucICDLuu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChonDanhMucICDLuu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 10, 3, 10)
        ));
        btnKhamBenhChonDanhMucICDLuu.addActionListener(e -> confirmKhamBenhChonDanhMucIcd());

        pnlKhamBenhChonDanhMucICDChanTrang.add(btnKhamBenhChonDanhMucICDLuu);
        add(pnlKhamBenhChonDanhMucICDChanTrang, BorderLayout.SOUTH);
    }

    // Chọn ban đầu dòng
    private void selectInitialRow(String code) {
        if (code == null || code.trim().isEmpty()) {
            if (tblKhamBenhChonDanhMucICDICD.getRowCount() > 0) {
                tblKhamBenhChonDanhMucICDICD.setRowSelectionInterval(0, 0);
            }
            return;
        }

        String timKiem = code.trim().toUpperCase();
        for (int i = 0; i < tblKhamBenhChonDanhMucICDICD.getRowCount(); i++) {
            Object val = tblKhamBenhChonDanhMucICDICD.getValueAt(i, 0);
            if (val != null && val.toString().toUpperCase().contains(timKiem)) {
                tblKhamBenhChonDanhMucICDICD.setRowSelectionInterval(i, i);
                tblKhamBenhChonDanhMucICDICD.scrollRectToVisible(tblKhamBenhChonDanhMucICDICD.getCellRect(i, 0, true));
                return;
            }
        }

        if (tblKhamBenhChonDanhMucICDICD.getRowCount() > 0) {
            tblKhamBenhChonDanhMucICDICD.setRowSelectionInterval(0, 0);
        }
    }

    // Xác nhận vùng chọn
    private void confirmKhamBenhChonDanhMucIcd() {
        int r = tblKhamBenhChonDanhMucICDICD.getSelectedRow();
        if (r >= 0) {
            String ma = tblKhamBenhChonDanhMucICDICD.getValueAt(r, 0).toString();
            String ten = tblKhamBenhChonDanhMucICDICD.getValueAt(r, 1).toString();
            if (batDaChonHamGoiLai != null) {
                batDaChonHamGoiLai.accept(ma, ten);
            }
            if (batDongHamGoiLai != null) {
                batDongHamGoiLai.run();
            }
        }
    }

    // Lấy mã bệnh ICD bảng
    public JTable getIcdTable() {
        return tblKhamBenhChonDanhMucICDICD;
    }

    // Lấy txt tìm kiếm
    public JTextField getTxtSearch() {
        return txtKhamBenhChonDanhMucICDTimKiem;
    }
}
