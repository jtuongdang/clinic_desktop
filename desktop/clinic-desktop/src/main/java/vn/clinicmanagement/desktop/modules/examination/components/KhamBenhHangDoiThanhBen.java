package vn.clinicmanagement.desktop.modules.examination.components;

import static vn.clinicmanagement.desktop.modules.examination.components.KhamBenhBieuTuongVaHienThiBang.*;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Cột danh sách bệnh nhân hàng đợi bên trái của màn hình Khám Bệnh.
 */
public final class KhamBenhHangDoiThanhBen extends JPanel {

    @FunctionalInterface
    public interface ContextMenuHandler {
        void openKhamBenhHangDoiMenuNguCanh(Component invoker, int x, int y, int selectedRow, AdminPatientItem patient);
    }

    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAN_NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yy");
    private static final DateTimeFormatter DAU_VAO_NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final List<AdminPatientItem> tatCaDaTaiCacBenhNhan = new ArrayList<>();
    private final List<AdminPatientItem> danhSachBenhNhan = new ArrayList<>();
    private final DefaultTableModel moHinhHangDoiThanhVien;
    private final JTable tblKhamBenhHangDoiHangDoi;
    private final JLabel lblKhamBenhHangDoiTuyChon;
    private final JLabel lblKhamBenhHangDoiTabPatients;
    private final JLabel lblKhamBenhHangDoiBoLoc;
    private final JPanel pnlKhamBenhHangDoiTimKiem;
    private final JTextField txtKhamBenhHangDoiNhanhTimKiem;
    private final JLabel lblKhamBenhHangDoiPhongKhamLuaChon;
    private final JButton btnKhamBenhHangDoiKhoaDrop;
    private final JButton btnGoiLuotTiepTheo = new JButton("Gọi lượt tiếp theo");
    private final Consumer<AdminPatientItem> batBenhNhanDaChon;
    private LocalDate tuNgayThanhVien = LocalDate.now(NGHIEP_VU_MUI_GIO);
    private LocalDate denNgayThanhVien = LocalDate.now(NGHIEP_VU_MUI_GIO);
    private String trangThaiBoLocThanhVien = "ALL";
    private String benChiTraBoLoc = "ALL";
    private String timKiemTuKhoa = "";
    private Runnable batMoKhoaBoLoc;
    private Runnable batMoPhongBoLoc;
    private Runnable batNgayKhoangDaDoi;
    private boolean hienBoLocKhoa;
    private int khoaDangChon;
    private List<Khoa> cacKhoaBoLoc = List.of();
    private Runnable taiKhoaBoLoc;
    private Consumer<Integer> chonKhoaBoLoc;
    private JMenu menuKhoaDangMo;


    public KhamBenhHangDoiThanhBen(
            Consumer<AdminPatientItem> onPatientSelected,
            ContextMenuHandler onContextMenu) {
        this(onPatientSelected, onContextMenu, null, null);
    }

    public KhamBenhHangDoiThanhBen(
            Consumer<AdminPatientItem> onPatientSelected,
            ContextMenuHandler onContextMenu,
            Runnable onOpenDepartmentFilter,
            Runnable onOpenRoomFilter) {
        this.batBenhNhanDaChon = onPatientSelected;
        this.batMoKhoaBoLoc = onOpenDepartmentFilter;
        this.batMoPhongBoLoc = onOpenRoomFilter;
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(195, 204, 218)));
        setPreferredSize(new Dimension(300, 100));

        // Thanh tiêu đề con: [◀] Tùy Chọn | [Tất cả bệnh nhân (N)]
        JPanel pnlKhamBenhHangDoiTieuDeTraiPhu = new JPanel(new BorderLayout());
        pnlKhamBenhHangDoiTieuDeTraiPhu.setBackground(new Color(235, 241, 250));
        pnlKhamBenhHangDoiTieuDeTraiPhu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 210, 224)));
        pnlKhamBenhHangDoiTieuDeTraiPhu.setPreferredSize(new Dimension(300, 28));

        JPanel pnlKhamBenhHangDoiTraiTuyChonHop = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 3));
        pnlKhamBenhHangDoiTraiTuyChonHop.setOpaque(false);
        pnlKhamBenhHangDoiTraiTuyChonHop.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pnlKhamBenhHangDoiTraiTuyChonHop.setToolTipText("Lọc theo trạng thái khám và đối tượng");
        pnlKhamBenhHangDoiTraiTuyChonHop.add(new JLabel(new LeftTriangleIcon()));
        lblKhamBenhHangDoiTuyChon = new JLabel("Tùy Chọn");
        lblKhamBenhHangDoiTuyChon.setFont(UngDungPhongChu.NHO);
        lblKhamBenhHangDoiTuyChon.setForeground(new Color(30, 30, 30));
        pnlKhamBenhHangDoiTraiTuyChonHop.add(lblKhamBenhHangDoiTuyChon);
        pnlKhamBenhHangDoiTraiTuyChonHop.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                openKhamBenhHangDoiTuyChon(pnlKhamBenhHangDoiTraiTuyChonHop);
            }
        });

        JPanel pnlKhamBenhHangDoiTheBenhNhan = new JPanel(new BorderLayout());
        pnlKhamBenhHangDoiTheBenhNhan.setBackground(new Color(254, 240, 205));
        pnlKhamBenhHangDoiTheBenhNhan.setBorder(BorderFactory.createMatteBorder(1, 1, 0, 0, new Color(220, 185, 120)));
        lblKhamBenhHangDoiTabPatients = new JLabel("Tất cả bệnh nhân (0)", SwingConstants.CENTER);
        lblKhamBenhHangDoiTabPatients.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhHangDoiTabPatients.setForeground(new Color(20, 20, 20));
        pnlKhamBenhHangDoiTheBenhNhan.add(lblKhamBenhHangDoiTabPatients, BorderLayout.CENTER);

        pnlKhamBenhHangDoiTieuDeTraiPhu.add(pnlKhamBenhHangDoiTraiTuyChonHop, BorderLayout.WEST);
        pnlKhamBenhHangDoiTieuDeTraiPhu.add(pnlKhamBenhHangDoiTheBenhNhan, BorderLayout.CENTER);

        // Thanh bộ lọc ngày động (bấm để chọn khoảng ngày; bấm kính lúp để tìm nhanh)
        JPanel pnlKhamBenhHangDoiTieuDeBoLoc = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhHangDoiTieuDeBoLoc.setBackground(new Color(255, 255, 208));
        pnlKhamBenhHangDoiTieuDeBoLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 205, 185)),
                new EmptyBorder(2, 6, 2, 6)
        ));
        pnlKhamBenhHangDoiTieuDeBoLoc.setPreferredSize(new Dimension(300, 24));

        lblKhamBenhHangDoiBoLoc = new JLabel("", SwingConstants.LEFT);
        lblKhamBenhHangDoiBoLoc.setFont(UngDungPhongChu.NHO);
        lblKhamBenhHangDoiBoLoc.setForeground(new Color(20, 20, 20));
        lblKhamBenhHangDoiBoLoc.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblKhamBenhHangDoiBoLoc.setToolTipText("Bấm để chọn khoảng ngày khám (Hôm nay, Hôm qua, 7 ngày, 30 ngày, Tùy chọn...)");
        lblKhamBenhHangDoiBoLoc.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                openKhamBenhHangDoiChonKhoangNgay(pnlKhamBenhHangDoiTieuDeBoLoc);
            }
        });
        pnlKhamBenhHangDoiTieuDeBoLoc.add(lblKhamBenhHangDoiBoLoc, BorderLayout.CENTER);

        JLabel lblKhamBenhHangDoiKinhLup = new JLabel(new MiniMagnifierIcon());
        lblKhamBenhHangDoiKinhLup.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblKhamBenhHangDoiKinhLup.setToolTipText("Tìm nhanh theo tên, mã bệnh nhân hoặc số điện thoại");
        lblKhamBenhHangDoiKinhLup.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                toggleQuickSearchBar();
            }
        });
        pnlKhamBenhHangDoiTieuDeBoLoc.add(lblKhamBenhHangDoiKinhLup, BorderLayout.EAST);

        // Thanh tìm nhanh ẩn/hiện khi bấm kính lúp
        pnlKhamBenhHangDoiTimKiem = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhHangDoiTimKiem.setBackground(new Color(250, 252, 255));
        pnlKhamBenhHangDoiTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 205, 220)),
                new EmptyBorder(2, 6, 2, 4)
        ));
        pnlKhamBenhHangDoiTimKiem.setPreferredSize(new Dimension(300, 26));
        txtKhamBenhHangDoiNhanhTimKiem = new JTextField();
        txtKhamBenhHangDoiNhanhTimKiem.setFont(UngDungPhongChu.NHO);
        txtKhamBenhHangDoiNhanhTimKiem.setToolTipText("Nhập tên, mã BN hoặc SĐT để lọc nhanh");
        txtKhamBenhHangDoiNhanhTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { findKhamBenhHangDoiTheoTuKhoa(); }
            @Override public void removeUpdate(DocumentEvent e) { findKhamBenhHangDoiTheoTuKhoa(); }
            @Override public void changedUpdate(DocumentEvent e) { findKhamBenhHangDoiTheoTuKhoa(); }
        });
        JButton btnKhamBenhHangDoiXoaTimKiem = new JButton("✕");
        btnKhamBenhHangDoiXoaTimKiem.setFont(UngDungPhongChu.NHO);
        btnKhamBenhHangDoiXoaTimKiem.setMargin(new Insets(0, 4, 0, 4));
        btnKhamBenhHangDoiXoaTimKiem.setFocusable(false);
        btnKhamBenhHangDoiXoaTimKiem.setToolTipText("Đóng tìm nhanh");
        btnKhamBenhHangDoiXoaTimKiem.addActionListener(e -> {
            txtKhamBenhHangDoiNhanhTimKiem.setText("");
            pnlKhamBenhHangDoiTimKiem.setVisible(false);
            revalidate();
        });
        pnlKhamBenhHangDoiTimKiem.add(txtKhamBenhHangDoiNhanhTimKiem, BorderLayout.CENTER);
        pnlKhamBenhHangDoiTimKiem.add(btnKhamBenhHangDoiXoaTimKiem, BorderLayout.EAST);
        pnlKhamBenhHangDoiTimKiem.setVisible(false);

        JPanel pnlKhamBenhHangDoiTraiPhiaTren = new JPanel();
        pnlKhamBenhHangDoiTraiPhiaTren.setLayout(new BoxLayout(pnlKhamBenhHangDoiTraiPhiaTren, BoxLayout.Y_AXIS));
        pnlKhamBenhHangDoiTraiPhiaTren.add(pnlKhamBenhHangDoiTieuDeTraiPhu);
        pnlKhamBenhHangDoiTraiPhiaTren.add(pnlKhamBenhHangDoiTieuDeBoLoc);
        pnlKhamBenhHangDoiTraiPhiaTren.add(pnlKhamBenhHangDoiTimKiem);
        add(pnlKhamBenhHangDoiTraiPhiaTren, BorderLayout.NORTH);

        // Bảng danh sách hàng đợi
        moHinhHangDoiThanhVien = new DefaultTableModel(new String[]{"STT", "Tên Bệnh Nhân", "Tuổi"}, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        tblKhamBenhHangDoiHangDoi = new JTable(moHinhHangDoiThanhVien);
        tblKhamBenhHangDoiHangDoi.setRowHeight(62);
        tblKhamBenhHangDoiHangDoi.setShowHorizontalLines(true);
        tblKhamBenhHangDoiHangDoi.setShowVerticalLines(false);
        tblKhamBenhHangDoiHangDoi.setGridColor(new Color(238, 241, 246));
        tblKhamBenhHangDoiHangDoi.setIntercellSpacing(new Dimension(0, 1));
        tblKhamBenhHangDoiHangDoi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblKhamBenhHangDoiHangDoi.setBackground(Color.WHITE);

        JTableHeader thdKhamBenhHangDoiTieuDeHangDoi = tblKhamBenhHangDoiHangDoi.getTableHeader();
        thdKhamBenhHangDoiTieuDeHangDoi.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhHangDoiTieuDeHangDoi.setPreferredSize(new Dimension(300, 23));
        thdKhamBenhHangDoiTieuDeHangDoi.setBackground(new Color(242, 245, 250));
        thdKhamBenhHangDoiTieuDeHangDoi.setForeground(new Color(25, 25, 25));
        thdKhamBenhHangDoiTieuDeHangDoi.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 212, 222)));

        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(0).setPreferredWidth(54);
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(0).setMinWidth(48);
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(0).setMaxWidth(64);
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(1).setPreferredWidth(212);
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(2).setPreferredWidth(42);
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(2).setMaxWidth(46);

        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(0).setCellRenderer(new SttCellRenderer());
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(1).setCellRenderer(new PatientNameCellRenderer());

        DefaultTableCellRenderer rdrKhamBenhHangDoiTuoiBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhHangDoiBang, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lblKhamBenhHangDoiThongTin = (JLabel) super.getTableCellRendererComponent(tblKhamBenhHangDoiBang, value, isSelected, hasFocus, row, column);
                lblKhamBenhHangDoiThongTin.setHorizontalAlignment(SwingConstants.CENTER);
                lblKhamBenhHangDoiThongTin.setFont(UngDungPhongChu.NHO);
                lblKhamBenhHangDoiThongTin.setForeground(isSelected ? Color.WHITE : new Color(40, 40, 40));
                lblKhamBenhHangDoiThongTin.setBackground(isSelected ? new Color(0, 114, 198) : Color.WHITE);
                return lblKhamBenhHangDoiThongTin;
            }
        };
        tblKhamBenhHangDoiHangDoi.getColumnModel().getColumn(2).setCellRenderer(rdrKhamBenhHangDoiTuoiBoVe);

        tblKhamBenhHangDoiHangDoi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int dong = tblKhamBenhHangDoiHangDoi.getSelectedRow();
                if (dong >= 0 && dong < danhSachBenhNhan.size() && onPatientSelected != null) {
                    onPatientSelected.accept(danhSachBenhNhan.get(dong));
                }
            }
        });

        tblKhamBenhHangDoiHangDoi.addMouseListener(new MouseAdapter() {
            private boolean cuaSoBatLenDaHien;

            @Override
            public void mousePressed(MouseEvent event) {
                cuaSoBatLenDaHien = false;
                openKhamBenhHangDoiMenuTacVu(event);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                openKhamBenhHangDoiMenuTacVu(event);
            }

            private void openKhamBenhHangDoiMenuTacVu(MouseEvent event) {
                boolean nguCanhNhapChuot = event.isPopupTrigger() || SwingUtilities.isRightMouseButton(event)
                        || (SwingUtilities.isLeftMouseButton(event) && event.isControlDown());
                if (!nguCanhNhapChuot || cuaSoBatLenDaHien) return;
                int dong = tblKhamBenhHangDoiHangDoi.rowAtPoint(event.getPoint());
                if (dong < 0 || onContextMenu == null) return;
                int dongMoHinh = tblKhamBenhHangDoiHangDoi.convertRowIndexToModel(dong);
                if (dongMoHinh >= danhSachBenhNhan.size()) return;
                tblKhamBenhHangDoiHangDoi.setRowSelectionInterval(dong, dong);
                cuaSoBatLenDaHien = true;
                event.consume();
                onContextMenu.openKhamBenhHangDoiMenuNguCanh(tblKhamBenhHangDoiHangDoi, event.getX(), event.getY(),
                        dongMoHinh, danhSachBenhNhan.get(dongMoHinh));
            }
        });

        tblKhamBenhHangDoiHangDoi.getInputMap(JComponent.WHEN_FOCUSED).put(
                KeyStroke.getKeyStroke("shift F10"), "showPatientActions");
        tblKhamBenhHangDoiHangDoi.getInputMap(JComponent.WHEN_FOCUSED).put(
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_CONTEXT_MENU, 0), "showPatientActions");
        tblKhamBenhHangDoiHangDoi.getActionMap().put("showPatientActions", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                int dong = tblKhamBenhHangDoiHangDoi.getSelectedRow();
                if (dong < 0 || onContextMenu == null) return;
                int dongMoHinh = tblKhamBenhHangDoiHangDoi.convertRowIndexToModel(dong);
                if (dongMoHinh >= danhSachBenhNhan.size()) return;
                Rectangle o = tblKhamBenhHangDoiHangDoi.getCellRect(dong, 1, true);
                onContextMenu.openKhamBenhHangDoiMenuNguCanh(tblKhamBenhHangDoiHangDoi, o.x, o.y + o.height,
                        dongMoHinh, danhSachBenhNhan.get(dongMoHinh));
            }
        });

        JScrollPane scrKhamBenhHangDoiHangDoiKhungCuon = new JScrollPane(tblKhamBenhHangDoiHangDoi);
        scrKhamBenhHangDoiHangDoiKhungCuon.setColumnHeaderView(tblKhamBenhHangDoiHangDoi.getTableHeader());
        scrKhamBenhHangDoiHangDoiKhungCuon.getViewport().setBackground(Color.WHITE);
        scrKhamBenhHangDoiHangDoiKhungCuon.setBorder(BorderFactory.createEmptyBorder());
        add(scrKhamBenhHangDoiHangDoiKhungCuon, BorderLayout.CENTER);

        // Footer: Ô chọn phòng khám
        JPanel pnlKhamBenhHangDoiChanTrangTrai = new JPanel(new BorderLayout());
        pnlKhamBenhHangDoiChanTrangTrai.setBackground(Color.WHITE);
        pnlKhamBenhHangDoiChanTrangTrai.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(185, 192, 202)));
        pnlKhamBenhHangDoiChanTrangTrai.setPreferredSize(new Dimension(300, 24));

        lblKhamBenhHangDoiPhongKhamLuaChon = new JLabel("(Tất cả phòng khám)");
        lblKhamBenhHangDoiPhongKhamLuaChon.setFont(UngDungPhongChu.NHO);
        lblKhamBenhHangDoiPhongKhamLuaChon.setForeground(new Color(145, 35, 35));
        lblKhamBenhHangDoiPhongKhamLuaChon.setBorder(new EmptyBorder(0, 6, 0, 4));
        lblKhamBenhHangDoiPhongKhamLuaChon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblKhamBenhHangDoiPhongKhamLuaChon.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (onOpenRoomFilter != null) onOpenRoomFilter.run();
            }
        });

        btnKhamBenhHangDoiKhoaDrop = new JButton("▾");
        btnKhamBenhHangDoiKhoaDrop.setFont(UngDungPhongChu.NHO);
        btnKhamBenhHangDoiKhoaDrop.setForeground(new Color(90, 90, 90));
        btnKhamBenhHangDoiKhoaDrop.setOpaque(true);
        btnKhamBenhHangDoiKhoaDrop.setBackground(new Color(238, 240, 244));
        btnKhamBenhHangDoiKhoaDrop.setFocusPainted(false);
        btnKhamBenhHangDoiKhoaDrop.setPreferredSize(new Dimension(24, 22));
        btnKhamBenhHangDoiKhoaDrop.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(195, 200, 208)));
        btnKhamBenhHangDoiKhoaDrop.addActionListener(e -> {
            if (onOpenDepartmentFilter != null) onOpenDepartmentFilter.run();
        });

        pnlKhamBenhHangDoiChanTrangTrai.add(lblKhamBenhHangDoiPhongKhamLuaChon, BorderLayout.CENTER);
        pnlKhamBenhHangDoiChanTrangTrai.add(btnKhamBenhHangDoiKhoaDrop, BorderLayout.EAST);
        JPanel footer = new JPanel(new BorderLayout(0,4));
        footer.add(pnlKhamBenhHangDoiChanTrangTrai,BorderLayout.NORTH);
        btnGoiLuotTiepTheo.setName("callNextVisit");
        btnGoiLuotTiepTheo.setEnabled(false);
        btnGoiLuotTiepTheo.setToolTipText("Ưu tiên lịch hẹn đã đến giờ và bệnh nhân đã chờ lâu");
        footer.add(btnGoiLuotTiepTheo,BorderLayout.SOUTH);
        add(footer,BorderLayout.SOUTH);

        updateSummaryLabels();
    }

    public void setOnCallNext(Runnable callback) {
        btnGoiLuotTiepTheo.setEnabled(callback != null);
        btnGoiLuotTiepTheo.addActionListener(e -> { if (callback != null) callback.run(); });
    }
    public void setCallingNext(boolean busy) {
        btnGoiLuotTiepTheo.setEnabled(!busy);
        btnGoiLuotTiepTheo.setText(busy ? "Đang gọi…" : "Gọi lượt tiếp theo");
    }

    // Gán phòng khám bộ lọc handlers
    public void setClinicFilterHandlers(Runnable onOpenDepartmentFilter, Runnable onOpenRoomFilter) {
        this.batMoKhoaBoLoc = onOpenDepartmentFilter;
        this.batMoPhongBoLoc = onOpenRoomFilter;
    }

    public void setDepartmentOptions(boolean visible, int selected, List<Khoa> departments,
                                     Runnable reload, Consumer<Integer> onSelected) {
        hienBoLocKhoa = visible;
        khoaDangChon = selected;
        cacKhoaBoLoc = departments == null ? List.of() : List.copyOf(departments);
        taiKhoaBoLoc = reload;
        chonKhoaBoLoc = onSelected;
        if (menuKhoaDangMo != null && menuKhoaDangMo.isSelected()) {
            fillDepartmentOptions(menuKhoaDangMo);
        }
    }

    void fillDepartmentOptions(JMenu menu) {
        menu.removeAll();
        ButtonGroup group = new ButtonGroup();
        JRadioButtonMenuItem all = new JRadioButtonMenuItem("Tất cả khoa", khoaDangChon == 0);
        group.add(all);
        all.addActionListener(e -> selectDepartmentOption(0));
        menu.add(all);
        if (!cacKhoaBoLoc.isEmpty()) menu.addSeparator();
        for (Khoa khoa : cacKhoaBoLoc) {
            if (khoa.getId() == null) continue;
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(khoa.getTenKhoa(), khoa.getId() == khoaDangChon);
            group.add(item);
            item.addActionListener(e -> selectDepartmentOption(khoa.getId()));
            menu.add(item);
        }
        if (cacKhoaBoLoc.isEmpty()) {
            JMenuItem empty = new JMenuItem("Chưa có danh sách khoa");
            empty.setEnabled(false);
            menu.add(empty);
        }
    }

    private void selectDepartmentOption(int id) {
        khoaDangChon = id;
        if (chonKhoaBoLoc != null) chonKhoaBoLoc.accept(id);
    }

    // Gán phòng khám vùng chọn nhãn
    public void setClinicSelectionLabel(String text) {
        lblKhamBenhHangDoiPhongKhamLuaChon.setText(text == null || text.isBlank() ? "(Tất cả phòng khám)" : text);
    }

    // Hiển thị khoa phòng menu
    public void openKhamBenhHangDoiLocTheoKhoa(List<Khoa> departments, int selectedDepartmentId, boolean allowAllDepartments,
                                   Consumer<Integer> onDepartmentSelected) {
        JPopupMenu pumKhamBenhHangDoiTrinhDon5 = new JPopupMenu();
        if (allowAllDepartments) {
            JMenuItem mniKhamBenhHangDoiTatCaKhoaDuocPhan = new JMenuItem("Tất cả khoa được phân công");
            mniKhamBenhHangDoiTatCaKhoaDuocPhan.setSelected(selectedDepartmentId == 0);
            mniKhamBenhHangDoiTatCaKhoaDuocPhan.addActionListener(e -> onDepartmentSelected.accept(0));
            pumKhamBenhHangDoiTrinhDon5.add(mniKhamBenhHangDoiTatCaKhoaDuocPhan);
            pumKhamBenhHangDoiTrinhDon5.addSeparator();
        }
        if (departments != null) {
            departments.stream()
                    .filter(department -> department != null && department.getId() != null)
                    .forEach(department -> {
                        JMenuItem mniKhamBenhHangDoiPhanTu = new JMenuItem(department.getTenKhoa());
                        mniKhamBenhHangDoiPhanTu.setEnabled(department.getId() != selectedDepartmentId);
                        mniKhamBenhHangDoiPhanTu.addActionListener(e -> onDepartmentSelected.accept(department.getId()));
                        pumKhamBenhHangDoiTrinhDon5.add(mniKhamBenhHangDoiPhanTu);
                    });
        }
        pumKhamBenhHangDoiTrinhDon5.show(btnKhamBenhHangDoiKhoaDrop, 0, -pumKhamBenhHangDoiTrinhDon5.getPreferredSize().height);
    }

    // Hiển thị phòng khám menu
    public void openKhamBenhHangDoiLocTheoPhong(List<PhongKham> rooms, int selectedRoomId,
                             Consumer<Integer> onRoomSelected) {
        JPopupMenu pumKhamBenhHangDoiTrinhDon4 = new JPopupMenu();
        JMenuItem mniKhamBenhHangDoiTatCaPhongTrongKhoa = new JMenuItem("Tất cả phòng trong khoa");
        mniKhamBenhHangDoiTatCaPhongTrongKhoa.setEnabled(selectedRoomId != 0);
        mniKhamBenhHangDoiTatCaPhongTrongKhoa.addActionListener(e -> onRoomSelected.accept(0));
        pumKhamBenhHangDoiTrinhDon4.add(mniKhamBenhHangDoiTatCaPhongTrongKhoa);
        pumKhamBenhHangDoiTrinhDon4.addSeparator();
        if (rooms != null) {
            rooms.stream()
                    .filter(room -> room != null && room.getId() != null)
                    .forEach(room -> {
                        JMenuItem mniKhamBenhHangDoiPhanTu2 = new JMenuItem(room.getTenPhong());
                        mniKhamBenhHangDoiPhanTu2.setEnabled(room.getId() != selectedRoomId);
                        mniKhamBenhHangDoiPhanTu2.addActionListener(e -> onRoomSelected.accept(room.getId()));
                        pumKhamBenhHangDoiTrinhDon4.add(mniKhamBenhHangDoiPhanTu2);
                    });
        }
        pumKhamBenhHangDoiTrinhDon4.show(lblKhamBenhHangDoiPhongKhamLuaChon, 0, -pumKhamBenhHangDoiTrinhDon4.getPreferredSize().height);
    }

    // Gán khi ngày khoảng thời gian thay đổi
    public void setOnDateRangeChanged(Runnable onDateRangeChanged) {
        this.batNgayKhoangDaDoi = onDateRangeChanged;
    }

    // Lấy từ ngày
    public LocalDate getFromDate() {
        return tuNgayThanhVien;
    }

    // Lấy đến ngày
    public LocalDate getToDate() {
        return denNgayThanhVien;
    }

    // Gán ngày khoảng thời gian
    public void datKhamBenhHangDoiKhoangNgay(LocalDate from, LocalDate to) {
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        LocalDate batDau = from != null ? from : homNay;
        LocalDate ketThuc = to != null ? to : batDau;
        if (batDau.isAfter(ketThuc)) {
            LocalDate tmp = batDau;
            batDau = ketThuc;
            ketThuc = tmp;
        }
        this.tuNgayThanhVien = batDau;
        this.denNgayThanhVien = ketThuc;
        updateSummaryLabels();
        if (batNgayKhoangDaDoi != null) {
            batNgayKhoangDaDoi.run();
        }
    }

    // Hiển thị ngày khoảng thời gian menu
    private void openKhamBenhHangDoiChonKhoangNgay(Component invoker) {
        JPopupMenu pumKhamBenhHangDoiTrinhDon2 = new JPopupMenu();
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);

        JMenuItem mniKhamBenhHangDoiHomNay = new JMenuItem("Hôm nay (" + homNay.format(NGAN_NGAY_DINH_DANG) + ")");
        mniKhamBenhHangDoiHomNay.addActionListener(e -> datKhamBenhHangDoiKhoangNgay(homNay, homNay));
        pumKhamBenhHangDoiTrinhDon2.add(mniKhamBenhHangDoiHomNay);

        LocalDate homQua = homNay.minusDays(1);
        JMenuItem mniKhamBenhHangDoiHomQua = new JMenuItem("Hôm qua (" + homQua.format(NGAN_NGAY_DINH_DANG) + ")");
        mniKhamBenhHangDoiHomQua.addActionListener(e -> datKhamBenhHangDoiKhoangNgay(homQua, homQua));
        pumKhamBenhHangDoiTrinhDon2.add(mniKhamBenhHangDoiHomQua);

        JMenuItem mniKhamBenhHangDoi7NgayGanNgay = new JMenuItem("7 ngày gần đây");
        mniKhamBenhHangDoi7NgayGanNgay.addActionListener(e -> datKhamBenhHangDoiKhoangNgay(homNay.minusDays(6), homNay));
        pumKhamBenhHangDoiTrinhDon2.add(mniKhamBenhHangDoi7NgayGanNgay);

        JMenuItem mniKhamBenhHangDoi30NgayGanNgay = new JMenuItem("30 ngày gần đây");
        mniKhamBenhHangDoi30NgayGanNgay.addActionListener(e -> datKhamBenhHangDoiKhoangNgay(homNay.minusDays(29), homNay));
        pumKhamBenhHangDoiTrinhDon2.add(mniKhamBenhHangDoi30NgayGanNgay);

        pumKhamBenhHangDoiTrinhDon2.addSeparator();
        JMenuItem mniKhamBenhHangDoiChonKhoangNgay = new JMenuItem("Chọn khoảng ngày...");
        mniKhamBenhHangDoiChonKhoangNgay.addActionListener(e -> promptCustomDateRange());
        pumKhamBenhHangDoiTrinhDon2.add(mniKhamBenhHangDoiChonKhoangNgay);

        pumKhamBenhHangDoiTrinhDon2.show(invoker, 0, invoker.getHeight());
    }

    // Hỏi xác nhận tùy chỉnh ngày khoảng thời gian
    private void promptCustomDateRange() {
        if (GraphicsEnvironment.isHeadless()) return;
        JTextField txtKhamBenhHangDoiTu = new JTextField(tuNgayThanhVien.format(DAU_VAO_NGAY_DINH_DANG), 12);
        JTextField txtKhamBenhHangDoiDen = new JTextField(denNgayThanhVien.format(DAU_VAO_NGAY_DINH_DANG), 12);
        JPanel pnlKhamBenhHangDoiNoiDung = new JPanel(new GridLayout(2, 2, 6, 6));
        pnlKhamBenhHangDoiNoiDung.add(new JLabel("Từ ngày (dd/MM/yyyy):"));
        pnlKhamBenhHangDoiNoiDung.add(txtKhamBenhHangDoiTu);
        pnlKhamBenhHangDoiNoiDung.add(new JLabel("Đến ngày (dd/MM/yyyy):"));
        pnlKhamBenhHangDoiNoiDung.add(txtKhamBenhHangDoiDen);
        int opt = JOptionPane.showConfirmDialog(this, pnlKhamBenhHangDoiNoiDung, "Lọc Hàng Đợi Theo Ngày",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opt != JOptionPane.OK_OPTION) return;
        try {
            LocalDate batDau = LocalDate.parse(txtKhamBenhHangDoiTu.getText().trim(), DAU_VAO_NGAY_DINH_DANG);
            LocalDate ketThuc = LocalDate.parse(txtKhamBenhHangDoiDen.getText().trim(), DAU_VAO_NGAY_DINH_DANG);
            datKhamBenhHangDoiKhoangNgay(batDau, ketThuc);
        } catch (DateTimeException ex) {
            JOptionPane.showMessageDialog(this, "Ngày không hợp lệ. Vui lòng nhập theo định dạng dd/MM/yyyy.",
                    "Lọc Hàng Đợi", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Hiển thị các tùy chọn menu
    private void openKhamBenhHangDoiTuyChon(Component invoker) {
        JPopupMenu pumKhamBenhHangDoiTrinhDon3 = new JPopupMenu();

        JLabel lblKhamBenhHangDoiTrangThaiKham = new JLabel("  Trạng thái khám");
        lblKhamBenhHangDoiTrangThaiKham.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhHangDoiTrangThaiKham.setForeground(new Color(80, 95, 115));
        pumKhamBenhHangDoiTrinhDon3.add(lblKhamBenhHangDoiTrangThaiKham);

        ButtonGroup nhomTrangThai = new ButtonGroup();
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomTrangThai, "Tất cả trạng thái", "ALL".equals(trangThaiBoLocThanhVien), () -> {
            trangThaiBoLocThanhVien = "ALL";
            locKhamBenhHangDoiTaiCho();
        });
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomTrangThai, "Chờ khám", "CHO_KHAM".equals(trangThaiBoLocThanhVien), () -> {
            trangThaiBoLocThanhVien = "CHO_KHAM";
            locKhamBenhHangDoiTaiCho();
        });
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomTrangThai, "Đang khám", "DANG_KHAM".equals(trangThaiBoLocThanhVien), () -> {
            trangThaiBoLocThanhVien = "DANG_KHAM";
            locKhamBenhHangDoiTaiCho();
        });
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomTrangThai, "Đã khám / Hoàn thành", "DA_KHAM".equals(trangThaiBoLocThanhVien), () -> {
            trangThaiBoLocThanhVien = "DA_KHAM";
            locKhamBenhHangDoiTaiCho();
        });

        pumKhamBenhHangDoiTrinhDon3.addSeparator();
        JLabel lblKhamBenhHangDoiDoiTuong = new JLabel("  Đối tượng");
        lblKhamBenhHangDoiDoiTuong.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhHangDoiDoiTuong.setForeground(new Color(80, 95, 115));
        pumKhamBenhHangDoiTrinhDon3.add(lblKhamBenhHangDoiDoiTuong);

        ButtonGroup nhomBenChiTra = new ButtonGroup();
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomBenChiTra, "Tất cả đối tượng", "ALL".equals(benChiTraBoLoc), () -> {
            benChiTraBoLoc = "ALL";
            locKhamBenhHangDoiTaiCho();
        });
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomBenChiTra, "BHYT", "BHYT".equals(benChiTraBoLoc), () -> {
            benChiTraBoLoc = "BHYT";
            locKhamBenhHangDoiTaiCho();
        });
        addRadioOption(pumKhamBenhHangDoiTrinhDon3, nhomBenChiTra, "Viện phí / Yêu cầu", "VIEN_PHI".equals(benChiTraBoLoc), () -> {
            benChiTraBoLoc = "VIEN_PHI";
            locKhamBenhHangDoiTaiCho();
        });

        if (hienBoLocKhoa) {
            pumKhamBenhHangDoiTrinhDon3.addSeparator();
            JMenu menu = new JMenu("Khoa");
            menuKhoaDangMo = menu;
            fillDepartmentOptions(menu);
            menu.addMenuListener(new javax.swing.event.MenuListener() {
                @Override public void menuSelected(javax.swing.event.MenuEvent e) {
                    if (taiKhoaBoLoc != null) taiKhoaBoLoc.run();
                }
                @Override public void menuDeselected(javax.swing.event.MenuEvent e) {}
                @Override public void menuCanceled(javax.swing.event.MenuEvent e) {}
            });
            pumKhamBenhHangDoiTrinhDon3.add(menu);
        }

        pumKhamBenhHangDoiTrinhDon3.addSeparator();
        JMenuItem mniKhamBenhHangDoiDatLaiBoLocHom = new JMenuItem("Đặt lại bộ lọc (Hôm nay)");
        mniKhamBenhHangDoiDatLaiBoLocHom.addActionListener(e -> {
            trangThaiBoLocThanhVien = "ALL";
            benChiTraBoLoc = "ALL";
            if (hienBoLocKhoa && khoaDangChon != 0) selectDepartmentOption(0);
            timKiemTuKhoa = "";
            txtKhamBenhHangDoiNhanhTimKiem.setText("");
            pnlKhamBenhHangDoiTimKiem.setVisible(false);
            LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
            if (!homNay.equals(tuNgayThanhVien) || !homNay.equals(denNgayThanhVien)) {
                datKhamBenhHangDoiKhoangNgay(homNay, homNay);
            } else {
                locKhamBenhHangDoiTaiCho();
            }
        });
        pumKhamBenhHangDoiTrinhDon3.add(mniKhamBenhHangDoiDatLaiBoLocHom);

        pumKhamBenhHangDoiTrinhDon3.show(invoker, 0, invoker.getHeight());
    }

    // Thêm nút chọn tùy chọn
    private static void addRadioOption(JPopupMenu pumKhamBenhHangDoiTrinhDon, ButtonGroup group, String label,
                                       boolean selected, Runnable action) {
        JRadioButtonMenuItem mniKhamBenhHangDoiPhanTu3 = new JRadioButtonMenuItem(label, selected);
        mniKhamBenhHangDoiPhanTu3.addActionListener(e -> action.run());
        group.add(mniKhamBenhHangDoiPhanTu3);
        pumKhamBenhHangDoiTrinhDon.add(mniKhamBenhHangDoiPhanTu3);
    }

    // Bật tắt nhanh tìm kiếm thanh
    private void toggleQuickSearchBar() {
        boolean hienThi = !pnlKhamBenhHangDoiTimKiem.isVisible();
        pnlKhamBenhHangDoiTimKiem.setVisible(hienThi);
        if (hienThi) {
            txtKhamBenhHangDoiNhanhTimKiem.requestFocusInWindow();
        } else if (!timKiemTuKhoa.isEmpty()) {
            txtKhamBenhHangDoiNhanhTimKiem.setText("");
        }
        revalidate();
    }

    // Xử lý sự kiện nhanh tìm kiếm thay đổi
    private void findKhamBenhHangDoiTheoTuKhoa() {
        timKiemTuKhoa = txtKhamBenhHangDoiNhanhTimKiem.getText() == null ? "" : txtKhamBenhHangDoiNhanhTimKiem.getText().trim().toLowerCase(Locale.ROOT);
        locKhamBenhHangDoiTaiCho();
    }

    // Áp dụng cục bộ các bộ lọc
    private void locKhamBenhHangDoiTaiCho() {
        AdminPatientItem hienTai = getSelectedPatient();
        String uuTien = hienTai != null ? hienTai.maHoaDonThanhVien : null;
        int dich = rebuildVisibleList(uuTien);
        if (dich >= 0) {
            selectKhamBenhHangDoiTheoViTri(dich);
        } else if (!danhSachBenhNhan.isEmpty()) {
            selectKhamBenhHangDoiTheoViTri(0);
        } else if (batBenhNhanDaChon != null) {
            batBenhNhanDaChon.accept(null);
        }
    }

    // Xử lý matches cục bộ các bộ lọc
    private boolean matchesLocalFilters(AdminPatientItem item) {
        if (!"ALL".equals(trangThaiBoLocThanhVien)) {
            String st = item.trangThaiLuotKham == null ? "" : item.trangThaiLuotKham.trim().toUpperCase(Locale.ROOT);
            boolean ok = switch (trangThaiBoLocThanhVien) {
                case "CHO_KHAM" -> st.isEmpty() || "CHO_KHAM".equals(st) || "TIEP_NHAN".equals(st);
                case "DANG_KHAM" -> "DANG_KHAM".equals(st) || "CHO_CLS".equals(st);
                case "DA_KHAM" -> "DA_KHAM".equals(st) || "KET_LUAN".equals(st)
                        || "HOAN_THANH".equals(st) || "HOAN_TAT".equals(st);
                default -> true;
            };
            if (!ok) return false;
        }
        if (!"ALL".equals(benChiTraBoLoc)) {
            boolean isBhyt = item.loaiYeuCauThanhVien != null
                    && (item.loaiYeuCauThanhVien.contains("BHYT") || item.loaiYeuCauThanhVien.contains("hiểm"));
            if ("BHYT".equals(benChiTraBoLoc) && !isBhyt) return false;
            if ("VIEN_PHI".equals(benChiTraBoLoc) && isBhyt) return false;
        }
        if (!timKiemTuKhoa.isEmpty()) {
            String vanBanTimKiem = (safeLower(item.tenThanhVien) + " " + safeLower(item.maThanhVien) + " "
                    + safeLower(item.soDienThoaiThanhVien) + " " + safeLower(item.stt));
            if (!vanBanTimKiem.contains(timKiemTuKhoa)) return false;
        }
        return true;
    }

    // Lấy giá trị an toàn in thường
    private static String safeLower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }

    /** Cập nhật toàn bộ danh sách bệnh nhân và giữ nguyên lựa chọn theo mã phiếu nếu còn trong danh sách. */
    public int setPatients(List<AdminPatientItem> items, String preferredInvoiceCode) {
        tatCaDaTaiCacBenhNhan.clear();
        if (items != null) {
            tatCaDaTaiCacBenhNhan.addAll(items);
        }
        return rebuildVisibleList(preferredInvoiceCode);
    }

    // Dựng lại hiển thị danh sách
    private int rebuildVisibleList(String preferredInvoiceCode) {
        danhSachBenhNhan.clear();
        for (AdminPatientItem phanTu : tatCaDaTaiCacBenhNhan) {
            if (matchesLocalFilters(phanTu)) {
                danhSachBenhNhan.add(phanTu);
            }
        }
        moHinhHangDoiThanhVien.setRowCount(0);
        int dich = -1;
        for (int i = 0; i < danhSachBenhNhan.size(); i++) {
            AdminPatientItem phanTu = danhSachBenhNhan.get(i);
            moHinhHangDoiThanhVien.addRow(new Object[]{phanTu, phanTu, phanTu.hangDoiTuoi});
            if (preferredInvoiceCode != null && preferredInvoiceCode.equals(phanTu.maHoaDonThanhVien)) {
                dich = i;
            }
        }
        updateSummaryLabels();
        return dich;
    }

    // Cập nhật tóm tắt các nhãn
    public void updateSummaryLabels() {
        boolean coCucBoBoLoc = !"ALL".equals(trangThaiBoLocThanhVien) || !"ALL".equals(benChiTraBoLoc) || !timKiemTuKhoa.isEmpty();
        lblKhamBenhHangDoiTuyChon.setText(coCucBoBoLoc ? "Tùy Chọn •" : "Tùy Chọn");
        lblKhamBenhHangDoiTuyChon.setForeground(coCucBoBoLoc ? new Color(0, 95, 175) : new Color(30, 30, 30));
        lblKhamBenhHangDoiTabPatients.setText("Tất cả bệnh nhân (" + danhSachBenhNhan.size() + ")");
        long soLuotBaoHiem = danhSachBenhNhan.stream()
                .filter(item -> item.loaiYeuCauThanhVien != null
                        && (item.loaiYeuCauThanhVien.contains("BHYT") || item.loaiYeuCauThanhVien.contains("hiểm")))
                .count();
        long soLuotVienPhi = danhSachBenhNhan.size() - soLuotBaoHiem;
        String tuVanBan = tuNgayThanhVien.format(NGAN_NGAY_DINH_DANG);
        String toVanBan = denNgayThanhVien.format(NGAN_NGAY_DINH_DANG);
        lblKhamBenhHangDoiBoLoc.setText(tuVanBan + " >> " + toVanBan + " - BH(" + soLuotBaoHiem + ") VP(" + soLuotVienPhi + ")");
    }

    // Chọn theo vị trí
    public boolean selectKhamBenhHangDoiTheoViTri(int index) {
        if (index >= 0 && index < danhSachBenhNhan.size()) {
            tblKhamBenhHangDoiHangDoi.setRowSelectionInterval(index, index);
            return true;
        }
        return false;
    }

    // Lấy đang chọn bệnh nhân
    public AdminPatientItem getSelectedPatient() {
        int dong = tblKhamBenhHangDoiHangDoi.getSelectedRow();
        return dong >= 0 && dong < danhSachBenhNhan.size() ? danhSachBenhNhan.get(dong) : null;
    }

    // Lấy bệnh nhân danh sách
    public List<AdminPatientItem> getPatientList() {
        return List.copyOf(danhSachBenhNhan);
    }

    // Lấy hàng chờ khám bảng
    public JTable getQueueTable() {
        return tblKhamBenhHangDoiHangDoi;
    }

    // Lấy thẻ danh sách bệnh nhân nội dung chữ
    public String getTabPatientsText() {
        return lblKhamBenhHangDoiTabPatients.getText();
    }

    // Lấy bộ lọc tóm tắt nội dung chữ
    public String getFilterSummaryText() {
        return lblKhamBenhHangDoiBoLoc.getText();
    }
}
