package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Giao diện Xem trước & In: "PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ" — đồng bộ mẫu với {@link DonThuocXemTruocKhung},
 * chừa phần ký tay trực tiếp (không ký điện tử), hỗ trợ In, Xuất PDF.
 */
public class PhieuChiDinhVatTuYTeXemTruocKhung extends JPanel {

    public record SupplyItem(
            String code,
            String name,
            String unit,
            String quantity,
            String note) {}

    public record SupplySlipData(
            String ticketCode,
            String patientCode,
            String patientName,
            String birthYear,
            String age,
            String gender,
            String subject,
            String bhytNumber,
            String address,
            String departmentName,
            String clinicRoomName,
            String doctorName,
            String diagnosis,
            String orderedAtText,
            List<SupplyItem> items) {}

    private SupplySlipData duLieuThanhVien;
    private SupplySheet cmpInKhamBenhPhieuChiDinhVatTrangTinh;

    public PhieuChiDinhVatTuYTeXemTruocKhung(SupplySlipData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Gắn kết dữ liệu
    public void bindData(SupplySlipData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public SupplySlipData getBoundData() {
        return duLieuThanhVien;
    }

    // Lấy sheet khung
    public SupplySheet getSheetPanel() {
        return cmpInKhamBenhPhieuChiDinhVatTrangTinh;
    }

    // Kiểm tra có tồn tại vật tư dữ liệu
    public boolean hasSupplyData() {
        return duLieuThanhVien != null && duLieuThanhVien.items() != null && !duLieuThanhVien.items().isEmpty();
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        add(buildTopToolBar(), BorderLayout.NORTH);

        JPanel pnlInKhamBenhPhieuChiDinhVatGiua = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChiDinhVatGiua.setBackground(new Color(56, 56, 56));
        pnlInKhamBenhPhieuChiDinhVatGiua.add(buildLeftSidebar(), BorderLayout.WEST);

        cmpInKhamBenhPhieuChiDinhVatTrangTinh = new SupplySheet();
        JScrollPane scrInKhamBenhPhieuChiDinhVatCuon = new JScrollPane(cmpInKhamBenhPhieuChiDinhVatTrangTinh);
        scrInKhamBenhPhieuChiDinhVatCuon.getViewport().setBackground(new Color(56, 56, 56));
        scrInKhamBenhPhieuChiDinhVatCuon.setBorder(BorderFactory.createEmptyBorder());
        scrInKhamBenhPhieuChiDinhVatCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhPhieuChiDinhVatCuon.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhPhieuChiDinhVatCuon.getVerticalScrollBar().setUnitIncrement(16);
        scrInKhamBenhPhieuChiDinhVatCuon.getHorizontalScrollBar().setUnitIncrement(16);

        pnlInKhamBenhPhieuChiDinhVatGiua.add(scrInKhamBenhPhieuChiDinhVatCuon, BorderLayout.CENTER);
        add(pnlInKhamBenhPhieuChiDinhVatGiua, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel pnlInKhamBenhPhieuChiDinhVatKhung = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChiDinhVatKhung.setBackground(new Color(242, 246, 252));
        pnlInKhamBenhPhieuChiDinhVatKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 228)));
        pnlInKhamBenhPhieuChiDinhVatKhung.setPreferredSize(new Dimension(1000, 88));

        JPanel pnlInKhamBenhPhieuChiDinhVatTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 14));
        pnlInKhamBenhPhieuChiDinhVatTrai.setOpaque(false);

        JButton btnInKhamBenhPhieuChiDinhVatInTaiLieu = toolbarButton(" In Tài Liệu", PhieuInBieuTuong.printer(18, 18), 108);
        btnInKhamBenhPhieuChiDinhVatInTaiLieu.setEnabled(hasSupplyData());
        btnInKhamBenhPhieuChiDinhVatInTaiLieu.addActionListener(e -> inPhieuChiDinhVatTuYTe());
        pnlInKhamBenhPhieuChiDinhVatTrai.add(btnInKhamBenhPhieuChiDinhVatInTaiLieu);

        JButton btnInKhamBenhPhieuChiDinhVatXuatPDF2 = toolbarButton(" Xuất PDF", new ToDieuTriBieuTuong(ToDieuTriBieuTuong.Kind.PDF, 18), 104);
        btnInKhamBenhPhieuChiDinhVatXuatPDF2.setEnabled(hasSupplyData());
        btnInKhamBenhPhieuChiDinhVatXuatPDF2.addActionListener(e -> xuatPdfPhieuChiDinhVatTuYTe());
        pnlInKhamBenhPhieuChiDinhVatTrai.add(btnInKhamBenhPhieuChiDinhVatXuatPDF2);


        JPanel pnlInKhamBenhPhieuChiDinhVatPhai = new JPanel(new BorderLayout(0, 2));
        pnlInKhamBenhPhieuChiDinhVatPhai.setOpaque(false);
        pnlInKhamBenhPhieuChiDinhVatPhai.setBorder(new EmptyBorder(6, 6, 6, 12));

        JLabel lblInKhamBenhPhieuChiDinhVatTenBenhNhan = new JLabel(patientBannerText(), SwingConstants.RIGHT);
        lblInKhamBenhPhieuChiDinhVatTenBenhNhan.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuChiDinhVatTenBenhNhan.setForeground(new Color(140, 20, 20));

        String phieuThongTin = duLieuThanhVien == null ? ""
                : "Mã phiếu: " + value(duLieuThanhVien.ticketCode()) + " | "
                + (value(duLieuThanhVien.subject()).isEmpty() ? "Viện phí" : value(duLieuThanhVien.subject()));
        JLabel lblInKhamBenhPhieuChiDinhVatPhu = new JLabel(phieuThongTin, SwingConstants.RIGHT);
        lblInKhamBenhPhieuChiDinhVatPhu.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhPhieuChiDinhVatPhu.setForeground(new Color(140, 20, 20));

        JLabel lblInKhamBenhPhieuChiDinhVatAddr = new JLabel(duLieuThanhVien == null ? "" : value(duLieuThanhVien.address()), SwingConstants.RIGHT);
        lblInKhamBenhPhieuChiDinhVatAddr.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhPhieuChiDinhVatAddr.setForeground(new Color(90, 90, 90));

        pnlInKhamBenhPhieuChiDinhVatPhai.add(lblInKhamBenhPhieuChiDinhVatTenBenhNhan, BorderLayout.NORTH);
        pnlInKhamBenhPhieuChiDinhVatPhai.add(lblInKhamBenhPhieuChiDinhVatPhu, BorderLayout.CENTER);
        pnlInKhamBenhPhieuChiDinhVatPhai.add(lblInKhamBenhPhieuChiDinhVatAddr, BorderLayout.SOUTH);

        pnlInKhamBenhPhieuChiDinhVatKhung.add(pnlInKhamBenhPhieuChiDinhVatTrai, BorderLayout.WEST);
        pnlInKhamBenhPhieuChiDinhVatKhung.add(pnlInKhamBenhPhieuChiDinhVatPhai, BorderLayout.EAST);
        return pnlInKhamBenhPhieuChiDinhVatKhung;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInKhamBenhPhieuChiDinhVatBen = new JPanel();
        pnlInKhamBenhPhieuChiDinhVatBen.setLayout(new BoxLayout(pnlInKhamBenhPhieuChiDinhVatBen, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChiDinhVatBen.setBackground(new Color(246, 248, 252));
        pnlInKhamBenhPhieuChiDinhVatBen.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 228)),
                new EmptyBorder(12, 10, 12, 10)));
        pnlInKhamBenhPhieuChiDinhVatBen.setPreferredSize(new Dimension(178, 500));

        JLabel lblInKhamBenhPhieuChiDinhVatInXuatPhieu = new JLabel("In & Xuất phiếu");
        lblInKhamBenhPhieuChiDinhVatInXuatPhieu.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuChiDinhVatInXuatPhieu.setForeground(new Color(35, 55, 95));
        lblInKhamBenhPhieuChiDinhVatInXuatPhieu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhamBenhPhieuChiDinhVatBen.add(lblInKhamBenhPhieuChiDinhVatInXuatPhieu);
        pnlInKhamBenhPhieuChiDinhVatBen.add(Box.createVerticalStrut(10));

        JButton btnInKhamBenhPhieuChiDinhVatInPhieu = sidebarButton("In Phiếu", ToDieuTriBieuTuong.Kind.PRINT);
        btnInKhamBenhPhieuChiDinhVatInPhieu.setEnabled(hasSupplyData());
        btnInKhamBenhPhieuChiDinhVatInPhieu.addActionListener(e -> inPhieuChiDinhVatTuYTe());
        pnlInKhamBenhPhieuChiDinhVatBen.add(btnInKhamBenhPhieuChiDinhVatInPhieu);
        pnlInKhamBenhPhieuChiDinhVatBen.add(Box.createVerticalStrut(8));

        JButton btnInKhamBenhPhieuChiDinhVatXuatPDF = sidebarButton("Xuất PDF", ToDieuTriBieuTuong.Kind.PDF);
        btnInKhamBenhPhieuChiDinhVatXuatPDF.setEnabled(hasSupplyData());
        btnInKhamBenhPhieuChiDinhVatXuatPDF.addActionListener(e -> xuatPdfPhieuChiDinhVatTuYTe());
        pnlInKhamBenhPhieuChiDinhVatBen.add(btnInKhamBenhPhieuChiDinhVatXuatPDF);
        pnlInKhamBenhPhieuChiDinhVatBen.add(Box.createVerticalStrut(8));

        pnlInKhamBenhPhieuChiDinhVatBen.add(Box.createVerticalStrut(8));

        JButton btnInKhamBenhPhieuChiDinhVatDong = sidebarButton("Đóng", ToDieuTriBieuTuong.Kind.CANCEL);
        btnInKhamBenhPhieuChiDinhVatDong.addActionListener(e -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            if (w instanceof PhieuChiDinhVatTuYTeInHopThoai) w.dispose();
        });
        pnlInKhamBenhPhieuChiDinhVatBen.add(btnInKhamBenhPhieuChiDinhVatDong);
        pnlInKhamBenhPhieuChiDinhVatBen.add(Box.createVerticalGlue());
        return pnlInKhamBenhPhieuChiDinhVatBen;
    }

    // Xử lý thanh công cụ nút bấm
    private static JButton toolbarButton(String text, Icon icon, int width) {
        JButton btnInKhamBenhPhieuChiDinhVatThaoTac = new JButton(text, icon);
        btnInKhamBenhPhieuChiDinhVatThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhPhieuChiDinhVatThaoTac.setBackground(Color.WHITE);
        btnInKhamBenhPhieuChiDinhVatThaoTac.setFocusPainted(false);
        btnInKhamBenhPhieuChiDinhVatThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhPhieuChiDinhVatThaoTac.setPreferredSize(new Dimension(width, 54));
        btnInKhamBenhPhieuChiDinhVatThaoTac.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)));
        return btnInKhamBenhPhieuChiDinhVatThaoTac;
    }

    // Xử lý thanh bên nút bấm
    private static JButton sidebarButton(String text, ToDieuTriBieuTuong.Kind kind) {
        JButton btnInKhamBenhPhieuChiDinhVatThaoTac2 = new JButton(text, new ToDieuTriBieuTuong(kind, 28));
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setIconTextGap(4);
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setFocusPainted(false);
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setBackground(Color.WHITE);
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setBorder(new LineBorder(new Color(175, 190, 215), 1));
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setMaximumSize(new Dimension(156, 66));
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setPreferredSize(new Dimension(156, 66));
        btnInKhamBenhPhieuChiDinhVatThaoTac2.setAlignmentX(Component.CENTER_ALIGNMENT);
        return btnInKhamBenhPhieuChiDinhVatThaoTac2;
    }

    // In document
    public void inPhieuChiDinhVatTuYTe() {
        if (!hasSupplyData()) {
            JOptionPane.showMessageDialog(this, "Chưa có dữ liệu vật tư để in.", "In Phiếu Chỉ Định Vật Tư", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String nhan = !value(duLieuThanhVien.ticketCode()).isEmpty() ? value(duLieuThanhVien.ticketCode()) : value(duLieuThanhVien.patientCode());
        PhieuInKhungHoTro.printComponent(this, cmpInKhamBenhPhieuChiDinhVatTrangTinh, "PhieuVatTu_" + nhan);
    }

    // Xuất file PDF
    private void xuatPdfPhieuChiDinhVatTuYTe() {
        if (!hasSupplyData() || GraphicsEnvironment.isHeadless()) return;
        JFileChooser fchInKhamBenhPhieuChiDinhVatBoChon = new JFileChooser();
        fchInKhamBenhPhieuChiDinhVatBoChon.setDialogTitle("Xuất phiếu chỉ định vật tư ra PDF");
        String nhan = (!value(duLieuThanhVien.ticketCode()).isEmpty() ? value(duLieuThanhVien.ticketCode()) : value(duLieuThanhVien.patientCode()))
                .replaceAll("[^a-zA-Z0-9_-]", "_");
        fchInKhamBenhPhieuChiDinhVatBoChon.setSelectedFile(new java.io.File("PhieuVatTu_" + nhan + ".pdf"));
        if (fchInKhamBenhPhieuChiDinhVatBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path daChon = fchInKhamBenhPhieuChiDinhVatBoChon.getSelectedFile().toPath();
        Path dich = daChon.toString().toLowerCase(Locale.ROOT).endsWith(".pdf") ? daChon : Path.of(daChon + ".pdf");
        if (Files.exists(dich)
                && JOptionPane.showConfirmDialog(this, "Thay thế tệp PDF đã tồn tại?", "Lưu PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        SupplySheet cmpInKhamBenhPhieuChiDinhVatAnhChup = cmpInKhamBenhPhieuChiDinhVatTrangTinh;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() throws Exception {
                PhieuDangKyKhamPdf.write(cmpInKhamBenhPhieuChiDinhVatAnhChup, 1, dich, new int[]{0}, cmpInKhamBenhPhieuChiDinhVatAnhChup.pageFormat());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(PhieuChiDinhVatTuYTeXemTruocKhung.this,
                            "Đã lưu PDF: " + dich, "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PhieuChiDinhVatTuYTeXemTruocKhung.this,
                            "Không thể lưu PDF. Kiểm tra đường dẫn và thử lại.", "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (duLieuThanhVien == null) return "";
        String vanBanTuoi = !value(duLieuThanhVien.age()).isEmpty() ? " (" + value(duLieuThanhVien.age()) + " tuổi)" : "";
        return value(duLieuThanhVien.patientName()) + " | " + value(duLieuThanhVien.patientCode())
                + " | " + value(duLieuThanhVien.birthYear()) + vanBanTuoi + " | " + value(duLieuThanhVien.gender());
    }

    // Lấy giá trị
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "").trim();
    }

    // Xử lý join không trống
    private static String joinNonEmpty(String a, String b, String sep) {
        String sa = value(a), sb = value(b);
        if (sa.isEmpty()) return sb;
        if (sb.isEmpty()) return sa;
        return sa.equalsIgnoreCase(sb) ? sa : sa + sep + sb;
    }

    /**
     * Tờ giấy A4 mô phỏng "PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ" (đồng bộ kiểu dáng với Đơn Thuốc).
     */
    public class SupplySheet extends JPanel implements Scrollable, Printable {
        public static final int TUOI_BENH_NHAN_CHIEU_RONG = 614;
        public static final int TUOI_BENH_NHAN_CHIEU_CAO = 875;

        SupplySheet() {
            setOpaque(true);
            setBackground(new Color(56, 56, 56));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(TUOI_BENH_NHAN_CHIEU_RONG * 2, TUOI_BENH_NHAN_CHIEU_CAO); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 100; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return true; }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            double tyLe = Math.min((double) getWidth() / TUOI_BENH_NHAN_CHIEU_RONG, (double) getHeight() / TUOI_BENH_NHAN_CHIEU_CAO);
            int tuoiBenhNhanChieuRong = (int) Math.round(TUOI_BENH_NHAN_CHIEU_RONG * tyLe);
            int tuoiBenhNhanChieuCao = (int) Math.round(TUOI_BENH_NHAN_CHIEU_CAO * tyLe);
            int x = (getWidth() - tuoiBenhNhanChieuRong) / 2;
            int y = (getHeight() - tuoiBenhNhanChieuCao) / 2;
            g2.setColor(new Color(30, 30, 30, 100));
            g2.fillRect(x + 3, y + 3, tuoiBenhNhanChieuRong, tuoiBenhNhanChieuCao);
            g2.translate(x, y);
            g2.scale(tyLe, tyLe);
            renderPage(g2);
            g2.dispose();
        }

        // Hiển thị trang
        private void renderPage(Graphics2D g2) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, TUOI_BENH_NHAN_CHIEU_RONG, TUOI_BENH_NHAN_CHIEU_CAO);
            g2.setColor(new Color(205, 205, 205));
            g2.drawRect(0, 0, TUOI_BENH_NHAN_CHIEU_RONG - 1, TUOI_BENH_NHAN_CHIEU_CAO - 1);

            g2.setColor(Color.BLACK);
            if (!hasSupplyData()) {
                g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
                g2.drawString("Chưa có dữ liệu phiếu chỉ định vật tư.", 24, 54);
                return;
            }

            var coSo = ThongTinCoSoIn.current();
            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            g2.drawString(coSo.upperFacilityName(), 24, 44);
            drawRight(g2, "Mã BN: " + value(duLieuThanhVien.patientCode()), TUOI_BENH_NHAN_CHIEU_RONG - 24, 44);
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 15));
            String viTri = joinNonEmpty(duLieuThanhVien.departmentName(), duLieuThanhVien.clinicRoomName(), " - ");
            g2.drawString(viTri.isEmpty() ? "Khoa Khám bệnh" : viTri, 24, 66);
            drawRight(g2, "Mã phiếu: " + value(duLieuThanhVien.ticketCode()), TUOI_BENH_NHAN_CHIEU_RONG - 24, 66);

            g2.setFont(new Font("Times New Roman", Font.BOLD, 21));
            drawCentered(g2, "PHIẾU CHỈ ĐỊNH VẬT TƯ Y TẾ", TUOI_BENH_NHAN_CHIEU_RONG, 114);

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));
            int yDongChiTiet = 150;
            g2.drawString("- Họ tên: " + value(duLieuThanhVien.patientName()), 24, yDongChiTiet);
            g2.drawString("Tuổi: " + resolveAge(), 325, yDongChiTiet);
            g2.drawString("Giới tính: ", 442, yDongChiTiet);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            g2.drawString(value(duLieuThanhVien.gender()), 512, yDongChiTiet);
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));

            yDongChiTiet += 24;
            String subj = value(duLieuThanhVien.subject()).isEmpty() ? "Viện phí" : value(duLieuThanhVien.subject());
            g2.drawString("- Đối tượng: " + subj, 24, yDongChiTiet);
            if (!value(duLieuThanhVien.bhytNumber()).isEmpty()) {
                g2.drawString("Số thẻ BHYT: " + value(duLieuThanhVien.bhytNumber()), 260, yDongChiTiet);
            }
            yDongChiTiet += 24;
            drawClipped(g2, "- Địa chỉ: " + (value(duLieuThanhVien.address()).isEmpty() ? "-" : value(duLieuThanhVien.address())), 24, yDongChiTiet, TUOI_BENH_NHAN_CHIEU_RONG - 48);
            yDongChiTiet += 24;
            drawClipped(g2, "- Chẩn đoán: " + value(duLieuThanhVien.diagnosis()), 24, yDongChiTiet, TUOI_BENH_NHAN_CHIEU_RONG - 48);
            yDongChiTiet += 24;
            if (!value(duLieuThanhVien.orderedAtText()).isEmpty()) {
                g2.drawString("- Ngày chỉ định: " + value(duLieuThanhVien.orderedAtText()), 24, yDongChiTiet);
                yDongChiTiet += 24;
            }

            // Bảng danh sách vật tư y tế
            yDongChiTiet += 10;
            int bangX = 24, bangChieuRong = TUOI_BENH_NHAN_CHIEU_RONG - 48;
            int[] cols = {40, 86, 304, 68, 68}; // tổng 566
            String[] cacTieuDe = {"STT", "Mã VT", "Tên vật tư y tế", "ĐVT", "SL"};
            g2.setStroke(new BasicStroke(1.0f));
            g2.setColor(new Color(240, 244, 250));
            g2.fillRect(bangX, yDongChiTiet, bangChieuRong, 28);
            g2.setColor(Color.BLACK);
            int cx = bangX;
            g2.setFont(new Font("Times New Roman", Font.BOLD, 15));
            for (int c = 0; c < cols.length; c++) {
                g2.drawRect(cx, yDongChiTiet, cols[c], 28);
                drawCenteredIn(g2, cacTieuDe[c], cx, yDongChiTiet + 19, cols[c]);
                cx += cols[c];
            }
            yDongChiTiet += 28;

            List<SupplyItem> cacPhanTu = duLieuThanhVien.items();
            for (int i = 0; i < cacPhanTu.size(); i++) {
                SupplyItem phanTu = cacPhanTu.get(i);
                int dongChieuCao = 26;
                cx = bangX;
                String[] vals = {String.valueOf(i + 1), value(phanTu.code()), value(phanTu.name()), value(phanTu.unit()), value(phanTu.quantity())};
                for (int c = 0; c < cols.length; c++) {
                    g2.drawRect(cx, yDongChiTiet, cols[c], dongChieuCao);
                    g2.setFont(new Font("Times New Roman", c == 2 ? Font.BOLD : Font.PLAIN, 15));
                    if (c == 2) {
                        drawClipped(g2, vals[c], cx + 6, yDongChiTiet + 18, cols[c] - 10);
                    } else {
                        drawCenteredIn(g2, vals[c], cx, yDongChiTiet + 18, cols[c]);
                    }
                    cx += cols[c];
                }
                yDongChiTiet += dongChieuCao;
            }

            yDongChiTiet += 24;
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));
            g2.drawString("* Tổng số khoản vật tư: " + String.format("%02d", cacPhanTu.size()), 24, yDongChiTiet);

            int chuKyY = Math.max(yDongChiTiet + 44, 540);
            g2.setFont(new Font("Times New Roman", Font.ITALIC, 15));
            String daInTai = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy"));
            drawCenteredIn(g2, daInTai, 320, chuKyY, 270);

            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            drawCenteredIn(g2, "NGƯỜI LĨNH / NGƯỜI BỆNH", 24, chuKyY + 26, 260);
            drawCenteredIn(g2, "BÁC SĨ CHỈ ĐỊNH", 320, chuKyY + 26, 270);

            g2.setFont(new Font("Times New Roman", Font.ITALIC, 15));
            drawCenteredIn(g2, "(Ký, ghi rõ họ tên)", 24, chuKyY + 48, 260);
            drawCenteredIn(g2, "(Ký, ghi rõ họ tên)", 320, chuKyY + 48, 270);

            String tenDoc = value(duLieuThanhVien.doctorName());
            if (!tenDoc.isEmpty() && !"Chưa phân công".equalsIgnoreCase(tenDoc)) {
                g2.setFont(new Font("Times New Roman", Font.BOLD, 15));
                drawCenteredIn(g2, tenDoc, 320, chuKyY + 128, 270);
            }
        }

        // Xác định tuổi
        private String resolveAge() {
            return PhieuChiDinhVatTuYTeXemTruocKhung.resolveAge(duLieuThanhVien);
        }

        // Vẽ căn giữa
        private void drawCentered(Graphics2D g, String text, int width, int y) {
            g.drawString(text, (width - g.getFontMetrics().stringWidth(text)) / 2, y);
        }

        // Vẽ căn giữa trong
        private void drawCenteredIn(Graphics2D g, String text, int x, int y, int width) {
            g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, y);
        }

        // Vẽ bên phải
        private void drawRight(Graphics2D g, String text, int x, int y) {
            g.drawString(text, x - g.getFontMetrics().stringWidth(text), y);
        }

        // Vẽ clipped
        private void drawClipped(Graphics2D g, String text, int x, int y, int width) {
            String s = text;
            FontMetrics m = g.getFontMetrics();
            while (!s.isEmpty() && m.stringWidth(s) > width) s = s.substring(0, s.length() - 1);
            g.drawString(s, x, y);
        }

        // Xử lý trang format
        public PageFormat pageFormat() {
            Paper giay = new Paper();
            giay.setSize(595.28, 841.89);
            giay.setImageableArea(0, 0, 595.28, 841.89);
            PageFormat dinhDang = new PageFormat();
            dinhDang.setPaper(giay);
            return dinhDang;
        }

        // Vẽ nội dung trang khi thực hiện in
        @Override
        public int print(Graphics graphics, PageFormat format, int index) {
            if (index != 0) return NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(format.getImageableX(), format.getImageableY());
            double vuaKhung = Math.min(format.getImageableWidth() / TUOI_BENH_NHAN_CHIEU_RONG, format.getImageableHeight() / TUOI_BENH_NHAN_CHIEU_CAO);
            g2.scale(vuaKhung, vuaKhung);
            renderPage(g2);
            g2.dispose();
            return PAGE_EXISTS;
        }
    }

    private static String resolveAge(SupplySlipData data) {
        if (data == null) return "";
        if (!value(data.age()).isEmpty()) return value(data.age());
        try {
            int nam = Integer.parseInt(value(data.birthYear()));
            return Integer.toString(nam > 1900 ? Year.now().getValue() - nam : nam);
        } catch (NumberFormatException ignored) {
            return value(data.birthYear());
        }
    }
}
