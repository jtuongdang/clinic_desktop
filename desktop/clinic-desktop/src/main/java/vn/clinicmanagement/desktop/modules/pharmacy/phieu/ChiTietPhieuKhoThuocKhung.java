package vn.clinicmanagement.desktop.modules.pharmacy.phieu;

import vn.clinicmanagement.application.inventory.handler.DanhSachNhaThuocHandler;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import vn.clinicmanagement.application.inventory.dispense.CapPhatDonThuocHandler;


import vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.PhieuKhoNhaThuocXemTruocKhung;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.PhieuChiTietDayDu;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocBienNhan;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocCompositionRoot;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

/** Màn hình chi tiết phiếu nhà thuốc (mở khi nhấp đúp dòng phiếu hoặc đơn thuốc). */
public final class ChiTietPhieuKhoThuocKhung extends JPanel {
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_NGAY_THANH_VIEN = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat TIEN_DINH_DANG = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private static final Color MAU_LUOI_THANH_VIEN = new Color(220, 224, 230);
    private static final Color XANH_DUONG_GIA_TRI = new Color(20, 65, 165);
    private static final Color TIEU_DE_DO_RUOU = new Color(155, 20, 20);

    private final DanhSachPhieuKhoThuocKhung.TicketRow dongThanhVien;
    private final INhaThuocDanhSachRepository docThanhVien;
    private final NhaThuocCompositionRoot.Services cacDichVuThanhVien;
    private final Runnable khiThayDoi;

    private final JLabel lblNhaThuocChiTietPhieuKhoTieuDeHuyHieu = new JLabel();
    private final JLabel lblNhaThuocChiTietPhieuKhoThoiDiemTao = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoNguoiTao = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoKho = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoThoiDiemDuyet = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoNguoiDuyet = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoHoaDonTong = valLabel(true);
    private final JLabel lblNhaThuocChiTietPhieuKhoThoiDiemToan = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoNguoiToan = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoDaThuTien = valLabel(true);
    private final JLabel lblNhaThuocChiTietPhieuKhoThoiDiemXuat = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoNguoiXuat = valLabel(false);
    private final JLabel lblNhaThuocChiTietPhieuKhoDebtTien = valLabel(true);

    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblNhaThuocChiTietPhieuKho;
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien;
    private final JTextField txtNhaThuocChiTietPhieuKhoTimKiem = new JTextField();
    private final JButton btnNhaThuocChiTietPhieuKhoHuyDuyet = new JButton("✕  Hủy Duyệt");
    private final JButton btnNhaThuocChiTietPhieuKhoXuatKho = new JButton("✓  Xuất Kho");
    private final JButton btnNhaThuocChiTietPhieuKhoXuatKhoIn = new JButton("✓  Xuất Kho + In");
    private final JLabel lblNhaThuocChiTietPhieuKhoTrangThaiVien2 = new JLabel(" ");

    private PhieuChiTietDayDu daTaiThanhVien;
    private boolean dangBanThanhVien;

    public ChiTietPhieuKhoThuocKhung(
            DanhSachPhieuKhoThuocKhung.TicketRow row,
            INhaThuocDanhSachRepository read,
            NhaThuocCompositionRoot.Services services,
            Runnable onChanged) {
        super(new BorderLayout());
        this.dongThanhVien = Objects.requireNonNull(row, "row");
        this.docThanhVien = read;
        this.cacDichVuThanhVien = services;
        this.khiThayDoi = onChanged;
        setPreferredSize(new Dimension(1160, 660));
        setBackground(Color.WHITE);

        JPanel pnlNhaThuocChiTietPhieuKhoPhiaTren = new JPanel();
        pnlNhaThuocChiTietPhieuKhoPhiaTren.setLayout(new BoxLayout(pnlNhaThuocChiTietPhieuKhoPhiaTren, BoxLayout.Y_AXIS));
        pnlNhaThuocChiTietPhieuKhoPhiaTren.setBackground(Color.WHITE);
        pnlNhaThuocChiTietPhieuKhoPhiaTren.add(buildToolbar());
        pnlNhaThuocChiTietPhieuKhoPhiaTren.add(buildInfoGrid());
        add(pnlNhaThuocChiTietPhieuKhoPhiaTren, BorderLayout.NORTH);

        String[] cols = {"STT", "Mã Thuốc", "Tên Thuốc", "Hoạt Chất", "Đơn Vị",
                "SL Tồn", "SL YC", "SL Duyệt", "Đơn Giá", "Thành Tiền", "SĐK", "Số Lô", "Hạn Sử Dụng"};
        moHinhThanhVien = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblNhaThuocChiTietPhieuKho = new JTable(moHinhThanhVien);
        boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
        tblNhaThuocChiTietPhieuKho.setRowSorter(boSapXepThanhVien);
        configureTable();
        JScrollPane scrNhaThuocChiTietPhieuKhoCuon = new JScrollPane(tblNhaThuocChiTietPhieuKho, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrNhaThuocChiTietPhieuKhoCuon.setBorder(new MatteBorder(1, 0, 1, 0, new Color(185, 190, 198)));
        scrNhaThuocChiTietPhieuKhoCuon.getViewport().setBackground(Color.WHITE);
        add(scrNhaThuocChiTietPhieuKhoCuon, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        bindShortcuts();
        loadNhaThuocChiTietPhieuKho();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        JPanel pnlNhaThuocChiTietPhieuKhoKhung3 = new JPanel(new BorderLayout());
        pnlNhaThuocChiTietPhieuKhoKhung3.setBackground(Color.WHITE);
        pnlNhaThuocChiTietPhieuKhoKhung3.setPreferredSize(new Dimension(100, 54));
        pnlNhaThuocChiTietPhieuKhoKhung3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        pnlNhaThuocChiTietPhieuKhoKhung3.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(195, 200, 208)), new EmptyBorder(2, 8, 2, 12)));

        JPanel pnlNhaThuocChiTietPhieuKhoTrai2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnlNhaThuocChiTietPhieuKhoTrai2.setOpaque(false);
        JButton btnNhaThuocChiTietPhieuKhoTrinhDon = topButton("☰", "Menu", 40);
        JButton btnNhaThuocChiTietPhieuKhoIn = topButton("🖨", "In Phiếu", 68);
        JButton btnNhaThuocChiTietPhieuKhoLamMoi = topButton("↻", "Làm Mới", 68);

        JPopupMenu pumNhaThuocChiTietPhieuKhoCuaSoBatLen = new JPopupMenu();
        JMenuItem mniNhaThuocChiTietPhieuKhoInPhieu = new JMenuItem("In Phiếu");
        mniNhaThuocChiTietPhieuKhoInPhieu.addActionListener(e -> printNhaThuocChiTietPhieuKho());
        JMenuItem mniNhaThuocChiTietPhieuKhoLamMoi = new JMenuItem("Làm Mới");
        mniNhaThuocChiTietPhieuKhoLamMoi.addActionListener(e -> loadNhaThuocChiTietPhieuKho());
        JMenuItem mniNhaThuocChiTietPhieuKhoDong = new JMenuItem("Đóng");
        mniNhaThuocChiTietPhieuKhoDong.addActionListener(e -> closeDialog());
        pumNhaThuocChiTietPhieuKhoCuaSoBatLen.add(mniNhaThuocChiTietPhieuKhoInPhieu);
        pumNhaThuocChiTietPhieuKhoCuaSoBatLen.add(mniNhaThuocChiTietPhieuKhoLamMoi);
        pumNhaThuocChiTietPhieuKhoCuaSoBatLen.addSeparator();
        pumNhaThuocChiTietPhieuKhoCuaSoBatLen.add(mniNhaThuocChiTietPhieuKhoDong);

        btnNhaThuocChiTietPhieuKhoTrinhDon.addActionListener(e -> pumNhaThuocChiTietPhieuKhoCuaSoBatLen.show(btnNhaThuocChiTietPhieuKhoTrinhDon, 0, btnNhaThuocChiTietPhieuKhoTrinhDon.getHeight()));
        btnNhaThuocChiTietPhieuKhoIn.addActionListener(e -> printNhaThuocChiTietPhieuKho());
        btnNhaThuocChiTietPhieuKhoLamMoi.addActionListener(e -> loadNhaThuocChiTietPhieuKho());

        pnlNhaThuocChiTietPhieuKhoTrai2.add(btnNhaThuocChiTietPhieuKhoTrinhDon);
        pnlNhaThuocChiTietPhieuKhoTrai2.add(btnNhaThuocChiTietPhieuKhoIn);
        pnlNhaThuocChiTietPhieuKhoTrai2.add(btnNhaThuocChiTietPhieuKhoLamMoi);
        pnlNhaThuocChiTietPhieuKhoKhung3.add(pnlNhaThuocChiTietPhieuKhoTrai2, BorderLayout.WEST);

        String dich = dongThanhVien.dichBenhNhan != null && !dongThanhVien.dichBenhNhan.isBlank() ? dongThanhVien.dichBenhNhan : dongThanhVien.phieuLoaiHienThi;
        lblNhaThuocChiTietPhieuKhoTieuDeHuyHieu.setText(dongThanhVien.maThanhVien + " | " + dich.toUpperCase(Locale.ROOT));
        lblNhaThuocChiTietPhieuKhoTieuDeHuyHieu.setFont(UngDungPhongChu.MUC);
        lblNhaThuocChiTietPhieuKhoTieuDeHuyHieu.setForeground(TIEU_DE_DO_RUOU);
        pnlNhaThuocChiTietPhieuKhoKhung3.add(lblNhaThuocChiTietPhieuKhoTieuDeHuyHieu, BorderLayout.EAST);
        return pnlNhaThuocChiTietPhieuKhoKhung3;
    }

    // Xử lý nổi bật nút bấm
    private JButton topButton(String glyph, String text, int width) {
        JButton btnNhaThuocChiTietPhieuKhoThaoTac = new JButton("<html><center><span style='font-size:14px;color:#0078D7'>" + glyph + "</span><br>"
                + ("Menu".equals(text) ? "" : text) + "</center></html>");
        btnNhaThuocChiTietPhieuKhoThaoTac.setFont(UngDungPhongChu.NHO);
        btnNhaThuocChiTietPhieuKhoThaoTac.setPreferredSize(new Dimension(width, 46));
        btnNhaThuocChiTietPhieuKhoThaoTac.setFocusPainted(false);
        btnNhaThuocChiTietPhieuKhoThaoTac.setContentAreaFilled(false);
        btnNhaThuocChiTietPhieuKhoThaoTac.setBorder(new EmptyBorder(2, 4, 2, 4));
        btnNhaThuocChiTietPhieuKhoThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btnNhaThuocChiTietPhieuKhoThaoTac;
    }

    // Dựng thông tin lưới
    private JPanel buildInfoGrid() {
        JPanel pnlNhaThuocChiTietPhieuKhoKhung4 = new JPanel(new GridLayout(4, 3, 18, 2));
        pnlNhaThuocChiTietPhieuKhoKhung4.setBackground(Color.WHITE);
        pnlNhaThuocChiTietPhieuKhoKhung4.setBorder(new EmptyBorder(6, 10, 6, 12));
        pnlNhaThuocChiTietPhieuKhoKhung4.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Ngày tạo:", lblNhaThuocChiTietPhieuKhoThoiDiemTao));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Người tạo:", lblNhaThuocChiTietPhieuKhoNguoiTao));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Kho thuốc:", lblNhaThuocChiTietPhieuKhoKho));

        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Ngày duyệt:", lblNhaThuocChiTietPhieuKhoThoiDiemDuyet));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Người duyệt:", lblNhaThuocChiTietPhieuKhoNguoiDuyet));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Tiền hóa đơn:", lblNhaThuocChiTietPhieuKhoHoaDonTong));

        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Ngày thu tiền:", lblNhaThuocChiTietPhieuKhoThoiDiemToan));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Người thu tiền:", lblNhaThuocChiTietPhieuKhoNguoiToan));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Đã thu:", lblNhaThuocChiTietPhieuKhoDaThuTien));

        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Ngày xuất:", lblNhaThuocChiTietPhieuKhoThoiDiemXuat));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Người xuất:", lblNhaThuocChiTietPhieuKhoNguoiXuat));
        pnlNhaThuocChiTietPhieuKhoKhung4.add(infoCell("Còn nợ:", lblNhaThuocChiTietPhieuKhoDebtTien));
        return pnlNhaThuocChiTietPhieuKhoKhung4;
    }

    // Hiển thị thông báo thông tin ô
    private static JPanel infoCell(String label, JLabel lblNhaThuocChiTietPhieuKhoGiaTri) {
        JPanel pnlNhaThuocChiTietPhieuKhoKhung = new JPanel(new BorderLayout(8, 0));
        pnlNhaThuocChiTietPhieuKhoKhung.setOpaque(false);
        JLabel lblNhaThuocChiTietPhieuKhoThongTin = new JLabel(label);
        lblNhaThuocChiTietPhieuKhoThongTin.setFont(UngDungPhongChu.THAN);
        lblNhaThuocChiTietPhieuKhoThongTin.setPreferredSize(new Dimension(92, 20));
        pnlNhaThuocChiTietPhieuKhoKhung.add(lblNhaThuocChiTietPhieuKhoThongTin, BorderLayout.WEST);
        lblNhaThuocChiTietPhieuKhoGiaTri.setBorder(new MatteBorder(0, 0, 1, 0, new Color(195, 200, 212)));
        pnlNhaThuocChiTietPhieuKhoKhung.add(lblNhaThuocChiTietPhieuKhoGiaTri, BorderLayout.CENTER);
        return pnlNhaThuocChiTietPhieuKhoKhung;
    }

    // Xử lý val nhãn
    private static JLabel valLabel(boolean right) {
        JLabel lblNhaThuocChiTietPhieuKhoThongTin2 = new JLabel(" ");
        lblNhaThuocChiTietPhieuKhoThongTin2.setFont(UngDungPhongChu.THAN);
        lblNhaThuocChiTietPhieuKhoThongTin2.setForeground(XANH_DUONG_GIA_TRI);
        if (right) lblNhaThuocChiTietPhieuKhoThongTin2.setHorizontalAlignment(SwingConstants.RIGHT);
        return lblNhaThuocChiTietPhieuKhoThongTin2;
    }

    // Cấu hình bảng
    private void configureTable() {
        tblNhaThuocChiTietPhieuKho.setFont(UngDungPhongChu.THAN);
        tblNhaThuocChiTietPhieuKho.setRowHeight(24);
        tblNhaThuocChiTietPhieuKho.setFillsViewportHeight(true);
        tblNhaThuocChiTietPhieuKho.setShowGrid(true);
        tblNhaThuocChiTietPhieuKho.setGridColor(MAU_LUOI_THANH_VIEN);
        tblNhaThuocChiTietPhieuKho.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblNhaThuocChiTietPhieuKho.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JTableHeader thdNhaThuocChiTietPhieuKhoTieuDe = tblNhaThuocChiTietPhieuKho.getTableHeader();
        thdNhaThuocChiTietPhieuKhoTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        thdNhaThuocChiTietPhieuKhoTieuDe.setPreferredSize(new Dimension(100, 26));
        thdNhaThuocChiTietPhieuKhoTieuDe.setReorderingAllowed(false);

        int[] cacDoRong = {40, 82, 210, 140, 62, 62, 62, 65, 82, 92, 78, 80, 92};
        for (int i = 0; i < cacDoRong.length; i++) {
            tblNhaThuocChiTietPhieuKho.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        }

        DefaultTableCellRenderer rdrNhaThuocChiTietPhieuKhoGiua = new DefaultTableCellRenderer();
        rdrNhaThuocChiTietPhieuKhoGiua.setHorizontalAlignment(SwingConstants.CENTER);
        DefaultTableCellRenderer rdrNhaThuocChiTietPhieuKhoPhai = new DefaultTableCellRenderer();
        rdrNhaThuocChiTietPhieuKhoPhai.setHorizontalAlignment(SwingConstants.RIGHT);

        tblNhaThuocChiTietPhieuKho.getColumnModel().getColumn(0).setCellRenderer(rdrNhaThuocChiTietPhieuKhoGiua);
        tblNhaThuocChiTietPhieuKho.getColumnModel().getColumn(4).setCellRenderer(rdrNhaThuocChiTietPhieuKhoGiua);
        for (int c : new int[]{5, 6, 7, 8, 9}) {
            tblNhaThuocChiTietPhieuKho.getColumnModel().getColumn(c).setCellRenderer(rdrNhaThuocChiTietPhieuKhoPhai);
        }
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlNhaThuocChiTietPhieuKhoKhung2 = new JPanel(new BorderLayout(10, 0));
        pnlNhaThuocChiTietPhieuKhoKhung2.setBackground(new Color(246, 247, 249));
        pnlNhaThuocChiTietPhieuKhoKhung2.setPreferredSize(new Dimension(100, 42));
        pnlNhaThuocChiTietPhieuKhoKhung2.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, new Color(195, 200, 208)), new EmptyBorder(5, 8, 5, 10)));

        JPanel pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai = new JPanel(new BorderLayout());
        pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai.setPreferredSize(new Dimension(250, 28));
        pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai.setBackground(new Color(255, 255, 204));
        pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai.setBorder(new LineBorder(new Color(170, 175, 185)));
        txtNhaThuocChiTietPhieuKhoTimKiem.setFont(UngDungPhongChu.THAN);
        txtNhaThuocChiTietPhieuKhoTimKiem.setOpaque(false);
        txtNhaThuocChiTietPhieuKhoTimKiem.setBorder(new EmptyBorder(0, 6, 0, 4));
        txtNhaThuocChiTietPhieuKhoTimKiem.setToolTipText("Tìm kiếm (Ctrl+F)");
        txtNhaThuocChiTietPhieuKhoTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            // Cập nhật giao diện khi thêm chữ vào ô nhập
            public void insertUpdate(DocumentEvent e) { locNhaThuocChiTietPhieuKhoTheoTuKhoa(); }
            // Cập nhật giao diện khi xóa chữ trong ô nhập
            public void removeUpdate(DocumentEvent e) { locNhaThuocChiTietPhieuKhoTheoTuKhoa(); }
            // Cập nhật giao diện khi nội dung ô nhập thay đổi
            public void changedUpdate(DocumentEvent e) { locNhaThuocChiTietPhieuKhoTheoTuKhoa(); }
        });
        JButton btnNhaThuocChiTietPhieuKhoTim = new JButton(NhaThuocBieuTuong.createSearchIcon());
        btnNhaThuocChiTietPhieuKhoTim.setPreferredSize(new Dimension(28, 26));
        btnNhaThuocChiTietPhieuKhoTim.setFocusPainted(false);
        btnNhaThuocChiTietPhieuKhoTim.setContentAreaFilled(false);
        btnNhaThuocChiTietPhieuKhoTim.setBorder(new MatteBorder(0, 1, 0, 0, new Color(185, 190, 200)));
        btnNhaThuocChiTietPhieuKhoTim.addActionListener(e -> locNhaThuocChiTietPhieuKhoTheoTuKhoa());
        pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai.add(txtNhaThuocChiTietPhieuKhoTimKiem, BorderLayout.CENTER);
        pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai.add(btnNhaThuocChiTietPhieuKhoTim, BorderLayout.EAST);

        JPanel pnlNhaThuocChiTietPhieuKhoTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        pnlNhaThuocChiTietPhieuKhoTrai.setOpaque(false);
        pnlNhaThuocChiTietPhieuKhoTrai.add(pnlNhaThuocChiTietPhieuKhoTimKiemBaoLai);
        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setFont(UngDungPhongChu.NHO);
        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setForeground(new Color(45, 95, 165));
        pnlNhaThuocChiTietPhieuKhoTrai.add(lblNhaThuocChiTietPhieuKhoTrangThaiVien2);
        pnlNhaThuocChiTietPhieuKhoKhung2.add(pnlNhaThuocChiTietPhieuKhoTrai, BorderLayout.WEST);

        JPanel pnlNhaThuocChiTietPhieuKhoPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlNhaThuocChiTietPhieuKhoPhai.setOpaque(false);
        styleFooterBtn(btnNhaThuocChiTietPhieuKhoHuyDuyet, false);
        styleFooterBtn(btnNhaThuocChiTietPhieuKhoXuatKho, true);
        styleFooterBtn(btnNhaThuocChiTietPhieuKhoXuatKhoIn, false);
        btnNhaThuocChiTietPhieuKhoHuyDuyet.addActionListener(e -> closeDialog());
        btnNhaThuocChiTietPhieuKhoXuatKho.addActionListener(e -> dispenseFromDetail(false));
        btnNhaThuocChiTietPhieuKhoXuatKhoIn.addActionListener(e -> dispenseFromDetail(true));

        pnlNhaThuocChiTietPhieuKhoPhai.add(btnNhaThuocChiTietPhieuKhoHuyDuyet);
        pnlNhaThuocChiTietPhieuKhoPhai.add(btnNhaThuocChiTietPhieuKhoXuatKho);
        pnlNhaThuocChiTietPhieuKhoPhai.add(btnNhaThuocChiTietPhieuKhoXuatKhoIn);
        pnlNhaThuocChiTietPhieuKhoKhung2.add(pnlNhaThuocChiTietPhieuKhoPhai, BorderLayout.EAST);
        return pnlNhaThuocChiTietPhieuKhoKhung2;
    }

    // Định kiểu giao diện phần chân nút
    private static void styleFooterBtn(JButton btnNhaThuocChiTietPhieuKhoThaoTac2, boolean highlight) {
        btnNhaThuocChiTietPhieuKhoThaoTac2.setFont(UngDungPhongChu.THAN_DAM);
        btnNhaThuocChiTietPhieuKhoThaoTac2.setFocusPainted(false);
        btnNhaThuocChiTietPhieuKhoThaoTac2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnNhaThuocChiTietPhieuKhoThaoTac2.setPreferredSize(new Dimension(highlight ? 118 : 138, 28));
        if (highlight) {
            btnNhaThuocChiTietPhieuKhoThaoTac2.setBackground(new Color(255, 224, 102));
            btnNhaThuocChiTietPhieuKhoThaoTac2.setOpaque(true);
            btnNhaThuocChiTietPhieuKhoThaoTac2.setBorder(new LineBorder(new Color(210, 160, 40)));
        }
    }

    // Gắn kết các phím tắt
    private void bindShortcuts() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control F"), "focusSearch");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("meta F"), "focusSearch");
        getActionMap().put("focusSearch", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtNhaThuocChiTietPhieuKhoTimKiem.requestFocusInWindow();
                txtNhaThuocChiTietPhieuKhoTimKiem.selectAll();
            }
        });
    }

    // Áp dụng tìm kiếm
    private void locNhaThuocChiTietPhieuKhoTheoTuKhoa() {
        String kw = txtNhaThuocChiTietPhieuKhoTimKiem.getText().trim();
        if (kw.isEmpty()) boSapXepThanhVien.setRowFilter(null);
        else boSapXepThanhVien.setRowFilter(RowFilter.regexFilter("(?iu)" + Pattern.quote(kw)));
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    public void loadNhaThuocChiTietPhieuKho() {
        var auth = KhamBenhPhienNguCanh.current();
        if (docThanhVien == null || auth == null || !auth.isValid()) {
            lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Không có kết nối CSDL hoặc phiên đăng nhập.");
            updateActionButtons();
            return;
        }
        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Đang tải chi tiết phiếu...");
        new SwingWorker<Optional<PhieuChiTietDayDu>, Void>() {
            @Override protected Optional<PhieuChiTietDayDu> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(docThanhVien)).getChiTietDayDuPhieu(dongThanhVien.loaiThanhVien, dongThanhVien.id, auth.idCoSo());
            }

            @Override protected void done() {
                try {
                    daTaiThanhVien = get().orElse(null);
                    if (daTaiThanhVien == null) {
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Không tìm thấy dữ liệu chi tiết.");
                        updateActionButtons();
                        return;
                    }
                    renderDetail(daTaiThanhVien);
                    boolean chuaThanhToanDonThuoc = dongThanhVien.laDonThuoc && daTaiThanhVien.soTienNo() != null
                            && daTaiThanhVien.soTienNo().signum() > 0
                            && !"DA_XUAT_HET".equals(daTaiThanhVien.trangThai()) && !"HUY".equals(daTaiThanhVien.trangThai());
                    if (chuaThanhToanDonThuoc) {
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setForeground(TIEU_DE_DO_RUOU);
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Chưa thanh toán đủ tại Thu Ngân (còn nợ "
                                + TIEN_DINH_DANG.format(daTaiThanhVien.soTienNo()) + "đ) — không thể xuất kho.");
                    } else {
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setForeground(new Color(0, 95, 175));
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Số dòng: " + daTaiThanhVien.cacDong().size() + " | Trạng thái: " + formatStatus(daTaiThanhVien.trangThai()));
                    }
                    updateActionButtons();
                } catch (Exception ex) {
                    lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Lỗi tải chi tiết: " + ex.getMessage());
                    updateActionButtons();
                }
            }
        }.execute();
    }

    // Hiển thị chi tiết
    private void renderDetail(PhieuChiTietDayDu d) {
        String dich = d.tieuDeDichDen() != null && !d.tieuDeDichDen().isBlank() ? d.tieuDeDichDen() : dongThanhVien.phieuLoaiHienThi;
        lblNhaThuocChiTietPhieuKhoTieuDeHuyHieu.setText(d.ma() + " | " + dich.toUpperCase(Locale.ROOT));
        lblNhaThuocChiTietPhieuKhoThoiDiemTao.setText(d.thoiDiemTao() != null ? d.thoiDiemTao().format(DINH_DANG_NGAY_GIO) : " ");
        lblNhaThuocChiTietPhieuKhoNguoiTao.setText(blankSpace(d.tenNguoiTao()));
        lblNhaThuocChiTietPhieuKhoKho.setText(blankSpace(d.tenKho()));
        lblNhaThuocChiTietPhieuKhoThoiDiemDuyet.setText(d.thoiDiemDuyet() != null ? d.thoiDiemDuyet().format(DINH_DANG_NGAY_GIO) : " ");
        lblNhaThuocChiTietPhieuKhoNguoiDuyet.setText(blankSpace(d.tenNguoiDuyet()));
        lblNhaThuocChiTietPhieuKhoHoaDonTong.setText(TIEN_DINH_DANG.format(d.tongSoTienHoaDon()));
        lblNhaThuocChiTietPhieuKhoThoiDiemToan.setText(d.thoiDiemThanhToan() != null ? d.thoiDiemThanhToan().format(DINH_DANG_NGAY_GIO) : " ");
        lblNhaThuocChiTietPhieuKhoNguoiToan.setText(blankSpace(d.tenNguoiThanhToan()));
        lblNhaThuocChiTietPhieuKhoDaThuTien.setText(TIEN_DINH_DANG.format(d.soTienDaThanhToan()));
        lblNhaThuocChiTietPhieuKhoThoiDiemXuat.setText(d.thoiDiemXuat() != null ? d.thoiDiemXuat().format(DINH_DANG_NGAY_GIO) : " ");
        lblNhaThuocChiTietPhieuKhoNguoiXuat.setText(blankSpace(d.tenNguoiXuat()));
        lblNhaThuocChiTietPhieuKhoDebtTien.setText(TIEN_DINH_DANG.format(d.soTienNo()));

        moHinhThanhVien.setRowCount(0);
        List<INhaThuocDanhSachRepository.PhieuChiTietDongDayDu> cacDongChiTiet = d.cacDong();
        for (int i = 0; i < cacDongChiTiet.size(); i++) {
            var l = cacDongChiTiet.get(i);
            moHinhThanhVien.addRow(new Object[]{
                    i + 1,
                    l.maMatHang(),
                    l.tenMatHang(),
                    l.hoatChat(),
                    l.donVi(),
                    fmtQty(l.soLuongTonKhaDung()),
                    fmtQty(l.soLuongYeuCau()),
                    fmtQty(l.soLuongDaDuyet()),
                    TIEN_DINH_DANG.format(l.donGia()),
                    TIEN_DINH_DANG.format(l.soTien()),
                    l.soDangKy(),
                    l.lo(),
                    l.hanSuDung() != null ? l.hanSuDung().format(DINH_DANG_NGAY_THANH_VIEN) : ""
            });
        }
    }

    // Cập nhật thao tác các nút bấm
    private void updateActionButtons() {
        boolean laDangChoDonThuoc = dongThanhVien.laDonThuoc && dongThanhVien.maDonThuocThanhVien != null
                && daTaiThanhVien != null && !"DA_XUAT_HET".equals(daTaiThanhVien.trangThai()) && !"HUY".equals(daTaiThanhVien.trangThai());
        btnNhaThuocChiTietPhieuKhoHuyDuyet.setText(laDangChoDonThuoc ? "✕  Đóng" : "✕  Đóng");
        btnNhaThuocChiTietPhieuKhoXuatKho.setEnabled(!dangBanThanhVien && laDangChoDonThuoc && cacDichVuThanhVien != null);
        btnNhaThuocChiTietPhieuKhoXuatKhoIn.setEnabled(!dangBanThanhVien && laDangChoDonThuoc && cacDichVuThanhVien != null);
    }

    // Cấp phát từ chi tiết
    private void dispenseFromDetail(boolean printAfter) {
        if (dangBanThanhVien || !dongThanhVien.laDonThuoc || dongThanhVien.maDonThuocThanhVien == null || cacDichVuThanhVien == null) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) return;

        if (daTaiThanhVien != null && daTaiThanhVien.soTienNo() != null && daTaiThanhVien.soTienNo().signum() > 0) {
            JOptionPane.showMessageDialog(this,
                    "Bệnh nhân còn nợ " + TIEN_DINH_DANG.format(daTaiThanhVien.soTienNo())
                            + "đ tại Thu Ngân.\nVui lòng hướng dẫn bệnh nhân quay lại quầy Thu Ngân thanh toán trước khi xuất kho.",
                    "Chưa thanh toán viện phí", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean laBanNhap = daTaiThanhVien != null && "TAM".equals(daTaiThanhVien.trangThai());
        boolean canDuyet = laBanNhap && cacDichVuThanhVien.approvePrescription() != null
                && ("ADMIN".equalsIgnoreCase(auth.maVaiTro()) || "DOCTOR".equalsIgnoreCase(auth.maVaiTro()));
        if (laBanNhap && !canDuyet) {
            JOptionPane.showMessageDialog(this,
                    "Đơn thuốc đang ở trạng thái Lưu tạm. Cần Bác sĩ hoặc Quản trị viên duyệt trước khi xuất kho.",
                    "Chưa thể xuất kho", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (dongThanhVien.maKhoThanhVien <= 0) {
            JOptionPane.showMessageDialog(this, "Cơ sở chưa có Kho Tổng khả dụng.", "Chưa thể xuất kho", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int xacNhan = JOptionPane.showConfirmDialog(this,
                (canDuyet ? "Duyệt đơn và xuất kho FEFO cho phiếu " : "Xác nhận xuất kho FEFO cho phiếu ") + dongThanhVien.maThanhVien + "?" + dongThanhVien.loiNhacGhiChu(),
                "Xác nhận xuất kho", JOptionPane.YES_NO_OPTION);
        if (xacNhan != JOptionPane.YES_OPTION) return;

        dangBanThanhVien = true;
        updateActionButtons();
        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Đang xuất kho theo FEFO...");
        int whId = dongThanhVien.maKhoThanhVien;
        var nguoiThucHien = new KiemToanTacNhanNguCanh(auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                auth.idCoSo(), auth.idKhoa(), "DESKTOP", auth.idPhien());
        var cmd = new DispenseDonThuocCommand(dongThanhVien.maDonThuocThanhVien, auth.idNhanVien(), whId, auth, nguoiThucHien);

        new SwingWorker<KetQua<DispenseDonThuocBienNhan>, Void>() {
            @Override protected KetQua<DispenseDonThuocBienNhan> doInBackground() {
                var pheDuyet = canDuyet
                        ? new ApproveDonThuocCommand(dongThanhVien.maDonThuocThanhVien, auth.idNhanVien(), auth) : null;
                return CapPhatDonThuocHandler.dispense(cacDichVuThanhVien.approvePrescription(), cacDichVuThanhVien.dispensePrescription(),
                        pheDuyet, cmd);
            }

            @Override protected void done() {
                dangBanThanhVien = false;
                try {
                    var res = get();
                    if (res.isFailure()) {
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Không thể xuất kho: " + res.getError().orElseThrow().thongDiep());
                        JOptionPane.showMessageDialog(ChiTietPhieuKhoThuocKhung.this,
                                res.getError().orElseThrow().thongDiep(), "Lỗi xuất kho", JOptionPane.ERROR_MESSAGE);
                        updateActionButtons();
                    } else {
                        var rc = res.valueOrThrow();
                        lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Đã xuất kho: " + rc.soPhieuXuat());
                        if (khiThayDoi != null) khiThayDoi.run();
                        if (printAfter) printNhaThuocChiTietPhieuKho();
                        JOptionPane.showMessageDialog(ChiTietPhieuKhoThuocKhung.this,
                                "Xuất kho thành công! Số phiếu xuất: " + rc.soPhieuXuat(),
                                "Xuất Kho", JOptionPane.INFORMATION_MESSAGE);
                        closeDialog();
                    }
                } catch (Exception ex) {
                    lblNhaThuocChiTietPhieuKhoTrangThaiVien2.setText("Lỗi hệ thống: " + ex.getMessage());
                    updateActionButtons();
                }
            }
        }.execute();
    }

    // In phiếu
    private void printNhaThuocChiTietPhieuKho() {
        if (GraphicsEnvironment.isHeadless()) return;
        if (daTaiThanhVien == null) {
            JOptionPane.showMessageDialog(this, "Dữ liệu phiếu đang tải hoặc chưa sẵn sàng để in.", "In Phiếu", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<PhieuKhoNhaThuocXemTruocKhung.LineData> cacDongChiTietIn = new ArrayList<>();
        for (var l : daTaiThanhVien.cacDong()) {
            cacDongChiTietIn.add(new PhieuKhoNhaThuocXemTruocKhung.LineData(
                    l.tenMatHang(),
                    l.donVi(),
                    "",
                    l.lo(),
                    l.hanSuDung(),
                    l.soLuongDaDuyet(),
                    l.donGia(),
                    l.soTien()));
        }
        java.time.LocalDate ngayDoc = daTaiThanhVien.thoiDiemTao() != null
                ? daTaiThanhVien.thoiDiemTao().toLocalDate()
                : (daTaiThanhVien.thoiDiemXuat() != null ? daTaiThanhVien.thoiDiemXuat().toLocalDate() : java.time.LocalDate.now());
        var duLieu = new PhieuKhoNhaThuocXemTruocKhung.ReceiptPrintData(
                daTaiThanhVien.tenKho(),
                daTaiThanhVien.ma(),
                ngayDoc,
                daTaiThanhVien.tieuDeDichDen(),
                "",
                ngayDoc,
                daTaiThanhVien.tenNguoiTao(),
                cacDongChiTietIn,
                daTaiThanhVien.tongSoTienHoaDon());
        if ("NHAP_KHO".equals(dongThanhVien.loaiThanhVien)) {
            PhieuKhoNhaThuocXemTruocKhung.openXemTruocPhieuKhoNhaThuoc(this, duLieu);
        } else {
            boolean chuyen = "Chuyển kho".equals(dongThanhVien.phieuLoaiHienThi);
            String tieuDeDoc = chuyen ? "PHIẾU CHUYỂN KHO" : switch (Objects.toString(dongThanhVien.loaiThanhVien, "")) {
                case "XUAT_LE" -> "PHIẾU XUẤT LẺ";
                case "XUAT_BENH_NHAN" -> "PHIẾU XUẤT BỆNH NHÂN";
                default -> "PHIẾU XUẤT KHO";
            };
            PhieuKhoNhaThuocXemTruocKhung.openXemTruocPhieuKhoNhaThuoc(
                    this, duLieu, tieuDeDoc, chuyen ? "Kho nhận: " : "Đối tượng: ", "In — " + tieuDeDoc + " — " + daTaiThanhVien.ma());
        }
    }

    // Đóng hộp thoại
    private void closeDialog() {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof JDialog d) d.dispose();
    }

    // Định dạng trạng thái
    private static String formatStatus(String s) {
        return switch (Objects.toString(s, "")) {
            case "TAM" -> "Lưu tạm";
            case "DA_DUYET" -> "Đã duyệt";
            case "DA_XUAT_HET", "DA_XUAT" -> "Đã xuất kho";
            case "DA_NHAP", "HOAN_THANH" -> "Đã nhập kho";
            case "HUY", "DA_HUY" -> "Đã hủy";
            default -> Objects.toString(s, "");
        };
    }

    // Định dạng số lượng
    private static String fmtQty(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    // Xử lý trống space
    private static String blankSpace(String s) {
        return s == null || s.isBlank() ? " " : s;
    }

    // Lấy bảng
    public JTable getTable() { return tblNhaThuocChiTietPhieuKho; }
    // Lấy tìm kiếm ô nhập
    public JTextField getSearchField() { return txtNhaThuocChiTietPhieuKhoTimKiem; }
}
