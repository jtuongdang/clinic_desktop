package vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionItem;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Objects;

/**
 * Giao diện Xem và In: "ĐƠN THUỐC" (BC505 DONTHUOC2614 - Đơn Thuốc).
 * Kích hoạt khi người dùng nhấn nút [🖨 Đơn Thuốc (F3)] trên tab Thuốc.
 */
public class DonThuocXemTruocKhung extends JPanel {

    private PrescriptionData duLieuThanhVien;
    private PrescriptionSheet cmpInKhamBenhDonThuocXemTruocTrangTinh;

    public DonThuocXemTruocKhung() {
        rebuildUi();
    }

    public DonThuocXemTruocKhung(PrescriptionData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Gắn kết dữ liệu
    public void bindData(PrescriptionData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public PrescriptionData getBoundData() {
        return duLieuThanhVien;
    }

    private static String ageFromBirthYear(String birthYear) {
        try {
            int parsed = Integer.parseInt(birthYear.trim());
            return Integer.toString(parsed > 1900 ? java.time.Year.now().getValue() - parsed : parsed);
        } catch (NumberFormatException ignored) {
            return birthYear;
        }
    }

    private static String payerCategory(String bhyt) {
        return bhyt == null || bhyt.isBlank() ? "Viện phí" : "Bảo hiểm";
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. THANH CÔNG CỤ ĐỈNH KÈM BANNER BỆNH NHÂN GÓC PHẢI
        add(buildTopToolBar(), BorderLayout.NORTH);

        // 2. KHUNG TRUNG TÂM: CỘT BÊN TRÁI + VÙNG XEM TÀI LIỆU
        JPanel pnlInKhamBenhDonThuocXemTruocGiua = new JPanel(new BorderLayout());
        pnlInKhamBenhDonThuocXemTruocGiua.setBackground(new Color(56, 56, 56));

        // Cột bên trái: Các nút Ký, Duyệt, Lưu, Hủy, Xuất PDF
        pnlInKhamBenhDonThuocXemTruocGiua.add(buildLeftSidebar(), BorderLayout.WEST);

        // Vùng xem trước trang giấy in A4 Đơn Thuốc
        cmpInKhamBenhDonThuocXemTruocTrangTinh = new PrescriptionSheet();
        JScrollPane scrInKhamBenhDonThuocXemTruocCuon = new JScrollPane(cmpInKhamBenhDonThuocXemTruocTrangTinh);
        scrInKhamBenhDonThuocXemTruocCuon.getViewport().setBackground(new Color(56, 56, 56));
        scrInKhamBenhDonThuocXemTruocCuon.setBorder(BorderFactory.createEmptyBorder());
        scrInKhamBenhDonThuocXemTruocCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhDonThuocXemTruocCuon.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhDonThuocXemTruocCuon.getVerticalScrollBar().setUnitIncrement(16);
        scrInKhamBenhDonThuocXemTruocCuon.getHorizontalScrollBar().setUnitIncrement(16);

        pnlInKhamBenhDonThuocXemTruocGiua.add(scrInKhamBenhDonThuocXemTruocCuon, BorderLayout.CENTER);

        add(pnlInKhamBenhDonThuocXemTruocGiua, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel pnlInKhamBenhDonThuocXemTruocKhung2 = new JPanel(new BorderLayout());
        pnlInKhamBenhDonThuocXemTruocKhung2.setBackground(new Color(242, 246, 252));
        pnlInKhamBenhDonThuocXemTruocKhung2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 228)));
        pnlInKhamBenhDonThuocXemTruocKhung2.setPreferredSize(new Dimension(1000, 95));

        // Cụm trái: In tài liệu, Loại chữ ký, Hiệu lực, Kiểm tra
        JPanel pnlInKhamBenhDonThuocXemTruocTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 18));
        pnlInKhamBenhDonThuocXemTruocTrai.setOpaque(false);

        JButton btnInKhamBenhDonThuocXemTruocInTaiLieu = new JButton(" In Tài Liệu", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(18, 18));
        btnInKhamBenhDonThuocXemTruocInTaiLieu.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhDonThuocXemTruocInTaiLieu.setBackground(Color.WHITE);
        btnInKhamBenhDonThuocXemTruocInTaiLieu.setFocusPainted(false);
        btnInKhamBenhDonThuocXemTruocInTaiLieu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhDonThuocXemTruocInTaiLieu.setPreferredSize(new Dimension(94, 58));
        btnInKhamBenhDonThuocXemTruocInTaiLieu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnInKhamBenhDonThuocXemTruocInTaiLieu.addActionListener(e -> {
            if (!hasPrescriptionData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu đơn thuốc để in.", "In Đơn Thuốc", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                    vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.PRESCRIPTION_PRINT,
                    vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.PRESCRIPTION,
                    null);
            vn.clinicmanagement.desktop.core.print.PhieuInUi.printComponent(this, cmpInKhamBenhDonThuocXemTruocTrangTinh, "DonThuoc");
        });

        pnlInKhamBenhDonThuocXemTruocTrai.add(btnInKhamBenhDonThuocXemTruocInTaiLieu);

        // Cụm phải: Banner thông tin bệnh nhân góc phải khớp 100% media_1793381314310_56e47612.jpg
        JPanel pnlInKhamBenhDonThuocXemTruocPhai = new JPanel(new BorderLayout(0, 0));
        pnlInKhamBenhDonThuocXemTruocPhai.setOpaque(false);
        pnlInKhamBenhDonThuocXemTruocPhai.setBorder(new EmptyBorder(2, 6, 2, 8));

        JPanel pnlInKhamBenhDonThuocXemTruocDongChiTiet1 = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        pnlInKhamBenhDonThuocXemTruocDongChiTiet1.setOpaque(false);
        JLabel lblInKhamBenhDonThuocXemTruocTenBenhNhan = new JLabel(patientBannerText());
        lblInKhamBenhDonThuocXemTruocTenBenhNhan.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhDonThuocXemTruocTenBenhNhan.setForeground(new Color(140, 20, 20));

        JLabel lblInKhamBenhDonThuocXemTruocBHYT = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.bhyt()));
        lblInKhamBenhDonThuocXemTruocBHYT.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhDonThuocXemTruocBHYT.setForeground(new Color(180, 20, 20));

        pnlInKhamBenhDonThuocXemTruocDongChiTiet1.add(lblInKhamBenhDonThuocXemTruocTenBenhNhan);
        pnlInKhamBenhDonThuocXemTruocDongChiTiet1.add(lblInKhamBenhDonThuocXemTruocBHYT);

        JLabel lblInKhamBenhDonThuocXemTruocDongChiTiet2 = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.maBenhNhan()), SwingConstants.RIGHT);
        lblInKhamBenhDonThuocXemTruocDongChiTiet2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblInKhamBenhDonThuocXemTruocDongChiTiet2.setForeground(new Color(60, 65, 75));

        JLabel lblInKhamBenhDonThuocXemTruocDongChiTiet3 = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.namSinh()), SwingConstants.RIGHT);
        lblInKhamBenhDonThuocXemTruocDongChiTiet3.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblInKhamBenhDonThuocXemTruocDongChiTiet3.setForeground(new Color(60, 65, 75));

        JPanel pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet = new JPanel();
        pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet.setLayout(new BoxLayout(pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet, BoxLayout.Y_AXIS));
        pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet.setOpaque(false);
        pnlInKhamBenhDonThuocXemTruocDongChiTiet1.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblInKhamBenhDonThuocXemTruocDongChiTiet2.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblInKhamBenhDonThuocXemTruocDongChiTiet3.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet.add(pnlInKhamBenhDonThuocXemTruocDongChiTiet1);
        pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet.add(lblInKhamBenhDonThuocXemTruocDongChiTiet2);
        pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet.add(lblInKhamBenhDonThuocXemTruocDongChiTiet3);

        pnlInKhamBenhDonThuocXemTruocPhai.add(pnlInKhamBenhDonThuocXemTruocPhaiDongChiTiet, BorderLayout.CENTER);

        pnlInKhamBenhDonThuocXemTruocKhung2.add(pnlInKhamBenhDonThuocXemTruocTrai, BorderLayout.WEST);
        pnlInKhamBenhDonThuocXemTruocKhung2.add(pnlInKhamBenhDonThuocXemTruocPhai, BorderLayout.EAST);
        return pnlInKhamBenhDonThuocXemTruocKhung2;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInKhamBenhDonThuocXemTruocKhung = new JPanel();
        pnlInKhamBenhDonThuocXemTruocKhung.setLayout(new BoxLayout(pnlInKhamBenhDonThuocXemTruocKhung, BoxLayout.Y_AXIS));
        pnlInKhamBenhDonThuocXemTruocKhung.setPreferredSize(new Dimension(188, 600));
        pnlInKhamBenhDonThuocXemTruocKhung.setBackground(new Color(240, 243, 248));
        pnlInKhamBenhDonThuocXemTruocKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 226)));

        pnlInKhamBenhDonThuocXemTruocKhung.add(Box.createVerticalStrut(10));

        // Nhãn "Xuất file..."
        JLabel lblInKhamBenhDonThuocXemTruocXuatFile = new JLabel("Xuất file...");
        lblInKhamBenhDonThuocXemTruocXuatFile.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhDonThuocXemTruocXuatFile.setForeground(new Color(50, 60, 70));
        lblInKhamBenhDonThuocXemTruocXuatFile.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhamBenhDonThuocXemTruocKhung.add(lblInKhamBenhDonThuocXemTruocXuatFile);
        pnlInKhamBenhDonThuocXemTruocKhung.add(Box.createVerticalStrut(4));

        // Cụm nút Xuất file: [PDF] và [☰ ▾]
        JPanel pnlInKhamBenhDonThuocXemTruocNhomXuat = new JPanel();
        pnlInKhamBenhDonThuocXemTruocNhomXuat.setLayout(new BoxLayout(pnlInKhamBenhDonThuocXemTruocNhomXuat, BoxLayout.Y_AXIS));
        pnlInKhamBenhDonThuocXemTruocNhomXuat.setOpaque(false);
        pnlInKhamBenhDonThuocXemTruocNhomXuat.setMaximumSize(new Dimension(172, 124));

        JButton btnInKhamBenhDonThuocXemTruocPDF = new JButton("PDF", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(18, 18));
        btnInKhamBenhDonThuocXemTruocPDF.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 10));
        btnInKhamBenhDonThuocXemTruocPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhDonThuocXemTruocPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhDonThuocXemTruocPDF.setPreferredSize(new Dimension(168, 74));
        btnInKhamBenhDonThuocXemTruocPDF.setBackground(Color.WHITE);
        btnInKhamBenhDonThuocXemTruocPDF.setFocusPainted(false);
        btnInKhamBenhDonThuocXemTruocPDF.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhDonThuocXemTruocPDF.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnInKhamBenhDonThuocXemTruocPDF.addActionListener(e -> {
            if (!hasPrescriptionData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu đơn thuốc để xuất PDF.", "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String ma = (duLieuThanhVien != null && duLieuThanhVien.maBenhNhan() != null && !duLieuThanhVien.maBenhNhan().isBlank()) ? duLieuThanhVien.maBenhNhan() : "DonThuoc";
            if (vn.clinicmanagement.desktop.core.print.PhieuInUi.exportComponentAsPdf(this, cmpInKhamBenhDonThuocXemTruocTrangTinh, "DonThuoc_" + ma + ".pdf")) {
                vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                        vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.PRESCRIPTION_EXPORT_PDF,
                        vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.PRESCRIPTION,
                        null);
            }
        });


        btnInKhamBenhDonThuocXemTruocPDF.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhamBenhDonThuocXemTruocNhomXuat.add(btnInKhamBenhDonThuocXemTruocPDF);
        pnlInKhamBenhDonThuocXemTruocNhomXuat.add(Box.createVerticalStrut(4));
        pnlInKhamBenhDonThuocXemTruocKhung.add(pnlInKhamBenhDonThuocXemTruocNhomXuat);

        pnlInKhamBenhDonThuocXemTruocKhung.add(Box.createVerticalGlue());

        return pnlInKhamBenhDonThuocXemTruocKhung;
    }

    // Tạo thanh bên nút bấm
    private JButton createSidebarButton(String text, Icon icon, boolean isEnabled) {
        JButton btnInKhamBenhDonThuocXemTruocThaoTac = new JButton(text, icon);
        btnInKhamBenhDonThuocXemTruocThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhDonThuocXemTruocThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhDonThuocXemTruocThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhDonThuocXemTruocThaoTac.setIconTextGap(3);
        btnInKhamBenhDonThuocXemTruocThaoTac.setPreferredSize(new Dimension(168, 74));
        btnInKhamBenhDonThuocXemTruocThaoTac.setMaximumSize(new Dimension(168, 74));
        btnInKhamBenhDonThuocXemTruocThaoTac.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnInKhamBenhDonThuocXemTruocThaoTac.setFocusPainted(false);
        btnInKhamBenhDonThuocXemTruocThaoTac.setEnabled(isEnabled);
        btnInKhamBenhDonThuocXemTruocThaoTac.setCursor(new Cursor(isEnabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

        if (isEnabled) {
            btnInKhamBenhDonThuocXemTruocThaoTac.setBackground(Color.WHITE);
            btnInKhamBenhDonThuocXemTruocThaoTac.setForeground(new Color(30, 35, 45));
            btnInKhamBenhDonThuocXemTruocThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(185, 195, 210), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        } else {
            btnInKhamBenhDonThuocXemTruocThaoTac.setBackground(new Color(245, 247, 250));
            btnInKhamBenhDonThuocXemTruocThaoTac.setForeground(new Color(155, 165, 175));
            btnInKhamBenhDonThuocXemTruocThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(215, 222, 230), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        }
        return btnInKhamBenhDonThuocXemTruocThaoTac;
    }

    // Kiểm tra có tồn tại đơn thuốc dữ liệu
    private boolean hasPrescriptionData() {
        return duLieuThanhVien != null && (!value(duLieuThanhVien.tenBenhNhan()).isEmpty()
                || !value(duLieuThanhVien.maBenhNhan()).isEmpty() || !duLieuThanhVien.thuoc().isEmpty());
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (duLieuThanhVien == null) return "";
        return String.join(" | ", List.of(
                value(duLieuThanhVien.tenBenhNhan()),
                value(duLieuThanhVien.maBenhNhan()),
                birthYearAndAge(),
                value(duLieuThanhVien.gioiTinh())
        ).stream().filter(text -> !text.isEmpty()).toList());
    }

    // Xử lý ngày sinh năm và tuổi
    private String birthYearAndAge() {
        if (duLieuThanhVien == null || value(duLieuThanhVien.namSinh()).isBlank()) return "";
        String namSinh = value(duLieuThanhVien.namSinh()).trim();
        try {
            int nam = Integer.parseInt(namSinh);
            int tuoi = nam > 1900 ? java.time.Year.now().getValue() - nam : nam;
            return namSinh + " (" + tuoi + " Tuổi)";
        } catch (NumberFormatException ignored) {
            return namSinh;
        }
    }

    // Xử lý đơn thuốc accessible nội dung chữ
    private String prescriptionAccessibleText() {
        if (duLieuThanhVien == null) return "Chưa có dữ liệu đơn thuốc.";
        String cacThuoc = duLieuThanhVien.thuoc().stream()
                .map(item -> value(item.ten()) + " " + value(item.soLuong()) + " " + value(item.donVi())
                        + " " + value(item.huongDan()))
                .reduce("", (all, item) -> all + " " + item);
        return (patientBannerText() + " " + value(duLieuThanhVien.bhyt()) + " "
                + value(duLieuThanhVien.chanDoan()) + cacThuoc).trim();
    }

    // Lấy giá trị
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "");
    }

    /** Trả về Printable sạch cho KhungXemTruocInChuan (không có khung xám/bóng đổ lồng nhau). */
    public java.awt.print.Printable toPrintable() {
        return (graphics, format, pageIndex) -> {
            if (pageIndex != 0) return java.awt.print.Printable.NO_SUCH_PAGE;
            PrescriptionSheet sheet = cmpInKhamBenhDonThuocXemTruocTrangTinh != null
                    ? cmpInKhamBenhDonThuocXemTruocTrangTinh
                    : new PrescriptionSheet();
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                double scale = Math.min(
                        format.getImageableWidth() / PrescriptionSheet.TUOI_BENH_NHAN_CHIEU_RONG,
                        format.getImageableHeight() / PrescriptionSheet.TUOI_BENH_NHAN_CHIEU_CAO);
                double ox = format.getImageableX()
                        + (format.getImageableWidth() - PrescriptionSheet.TUOI_BENH_NHAN_CHIEU_RONG * scale) / 2.0;
                double oy = format.getImageableY();
                g2.translate(ox, oy);
                g2.scale(scale, scale);
                sheet.renderContent(g2);
            } finally {
                g2.dispose();
            }
            return java.awt.print.Printable.PAGE_EXISTS;
        };
    }

    /**
     * Tờ giấy A4 mô phỏng "ĐƠN THUỐC"
     */
    private class PrescriptionSheet extends JPanel implements Scrollable {
        private static final int TUOI_BENH_NHAN_CHIEU_RONG = 614;
        private static final int TUOI_BENH_NHAN_CHIEU_CAO = 875;

        PrescriptionSheet() {
            setOpaque(true);
            setBackground(new Color(56, 56, 56));
            getAccessibleContext().setAccessibleName(prescriptionAccessibleText());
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
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            double tyLe = Math.min((double) getWidth() / TUOI_BENH_NHAN_CHIEU_RONG, (double) getHeight() / TUOI_BENH_NHAN_CHIEU_CAO);
            int tuoiBenhNhanChieuRong = (int) Math.round(TUOI_BENH_NHAN_CHIEU_RONG * tyLe);
            int tuoiBenhNhanChieuCao = (int) Math.round(TUOI_BENH_NHAN_CHIEU_CAO * tyLe);
            int x = (getWidth() - tuoiBenhNhanChieuRong) / 2;
            int y = (getHeight() - tuoiBenhNhanChieuCao) / 2;
            g2.setColor(new Color(30, 30, 30, 100));
            g2.fillRect(x + 3, y + 3, tuoiBenhNhanChieuRong, tuoiBenhNhanChieuCao);
            g2.translate(x, y);
            g2.scale(tyLe, tyLe);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, TUOI_BENH_NHAN_CHIEU_RONG, TUOI_BENH_NHAN_CHIEU_CAO);
            g2.setColor(new Color(205, 205, 205));
            g2.drawRect(0, 0, TUOI_BENH_NHAN_CHIEU_RONG - 1, TUOI_BENH_NHAN_CHIEU_CAO - 1);
            renderContent(g2);
            g2.dispose();
        }

        private void renderContent(Graphics2D g2) {
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, TUOI_BENH_NHAN_CHIEU_RONG, TUOI_BENH_NHAN_CHIEU_CAO);
            g2.setColor(Color.BLACK);
            if (!hasPrescriptionData()) {
                g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
                g2.drawString("Chưa có dữ liệu đơn thuốc.", 24, 54);
                return;
            }

            var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
            g2.setFont(new Font("Times New Roman", Font.BOLD, 17));
            g2.drawString(coSo.upperFacilityName(), 24, 48);
            drawRight(g2, "Mã BN: " + value(duLieuThanhVien.maBenhNhan()), TUOI_BENH_NHAN_CHIEU_RONG - 24, 48);
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
            g2.drawString("PK Số: 1", 24, 70);
            g2.drawString("Khoa thuốc ngoại trú", 24, 94);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 22));
            drawCentered(g2, "ĐƠN THUỐC", TUOI_BENH_NHAN_CHIEU_RONG, 124);

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
            int yDongChiTiet = 162;
            drawClipped(g2, "- Họ tên: " + value(duLieuThanhVien.tenBenhNhan()), 24, yDongChiTiet, 270);
            g2.drawString("Tuổi: " + ageFromBirthYear(), 310, yDongChiTiet);
            g2.drawString("Giới tính:", 426, yDongChiTiet);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 17));
            g2.drawString(value(duLieuThanhVien.gioiTinh()), 538, yDongChiTiet);
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
            yDongChiTiet += 24;
            g2.drawString("- Đối tượng: " + payerCategory(duLieuThanhVien.bhyt()), 24, yDongChiTiet);
            yDongChiTiet += 24;
            g2.drawString("- Số thẻ BHYT: " + value(duLieuThanhVien.bhyt()), 24, yDongChiTiet);
            g2.drawString("- Hạn thẻ đến: -", 360, yDongChiTiet);
            yDongChiTiet += 24;
            drawClipped(g2, "- Địa chỉ: -", 24, yDongChiTiet, TUOI_BENH_NHAN_CHIEU_RONG - 48);
            yDongChiTiet += 24;
            drawClipped(g2, "- Chẩn đoán: " + value(duLieuThanhVien.chanDoan()), 24, yDongChiTiet, TUOI_BENH_NHAN_CHIEU_RONG - 48);
            yDongChiTiet += 24;
            g2.drawString("- Chẩn đoán kèm theo: -", 24, yDongChiTiet);

            yDongChiTiet += 32;
            for (int i = 0; i < duLieuThanhVien.thuoc().size(); i++) {
                PrescriptionItem phanTu = duLieuThanhVien.thuoc().get(i);
                g2.setFont(new Font("Times New Roman", Font.BOLD, 17));
                drawClipped(g2, (i + 1) + ".    " + value(phanTu.ten()), 24, yDongChiTiet, 420);
                drawRight(g2, value(phanTu.soLuong()), 525, yDongChiTiet);
                drawRight(g2, value(phanTu.donVi()), 590, yDongChiTiet);
                yDongChiTiet += 23;
                g2.setFont(new Font("Times New Roman", Font.ITALIC, 16));
                drawClipped(g2, value(phanTu.huongDan()), 57, yDongChiTiet, 475);
                yDongChiTiet += 27;
            }
            yDongChiTiet += 7;
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 17));
            g2.drawString("* Tổng thuốc: " + String.format("%02d", duLieuThanhVien.thuoc().size()), 24, yDongChiTiet);
            yDongChiTiet += 24;
            g2.setFont(new Font("Times New Roman", Font.BOLD, 17));
            g2.drawString("Lời dặn:", 24, yDongChiTiet);

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 16));
            String daInTai = java.time.LocalDateTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("HH:mm 'Ngày' dd 'tháng' MM 'năm' yyyy"));
            drawRight(g2, daInTai, 590, 504);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 17));
            drawRight(g2, "BÁC SỸ KHÁM", 590, 529);
            g2.setFont(new Font("Times New Roman", Font.ITALIC, 16));
            drawRight(g2, "(Ký, họ tên)", 590, 551);
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            String tenDoc = value(duLieuThanhVien.tenBacSi());
            if (!tenDoc.isBlank()) {
                drawRight(g2, tenDoc, 590, 635);
            }

            g2.setFont(new Font("Times New Roman", Font.ITALIC, 15));
            g2.drawString("* Khám lại xin mang theo đơn này.", 24, 675);
            g2.drawString("- Trẻ bé hoặc mẹ cho trẻ bú: người đưa trẻ đến khám bệnh, chữa bệnh:", 24, 699);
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
            String giaTri = text;
            FontMetrics cacChiSo = g.getFontMetrics();
            while (!giaTri.isEmpty() && cacChiSo.stringWidth(giaTri) > width) giaTri = giaTri.substring(0, giaTri.length() - 1);
            g.drawString(giaTri, x, y);
        }

        // Xử lý tuổi từ ngày sinh năm
        private String ageFromBirthYear() {
            try {
                int giaTri = Integer.parseInt(value(duLieuThanhVien.namSinh()).trim());
                return Integer.toString(giaTri > 1900 ? java.time.Year.now().getValue() - giaTri : giaTri);
            } catch (NumberFormatException ignored) {
                return value(duLieuThanhVien.namSinh());
            }
        }
    }

    // =========================================================================
    // ICONS CHO SIDEBAR & TOOLBAR
    // =========================================================================

    private static class PrinterVectorIcon implements Icon {
        private final int chieuRongThanhVien, chieuCaoThanhVien;
        public PrinterVectorIcon(int w, int h) { this.chieuRongThanhVien = w; this.chieuCaoThanhVien = h; }
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return chieuRongThanhVien; }
        @Override public int getIconHeight() { return chieuCaoThanhVien; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 65, 75));
            g2.fillRect(x + 3, y + 1, 12, 4);
            g2.fillRoundRect(x + 1, y + 5, 16, 8, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 3, y + 9, 12, 6);
            g2.setColor(new Color(90, 95, 105));
            g2.drawRect(x + 3, y + 9, 12, 6);
            g2.dispose();
        }
    }

    private static class CheckmarkMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 160, 75));
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 11);
            g2.drawLine(x + 5, y + 11, x + 12, y + 3);
            g2.dispose();
        }
    }

    private static class PenSignatureIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(235, 180, 50));
            g2.fillRect(x + 2, y + 2, 10, 14);
            g2.setColor(new Color(60, 70, 85));
            g2.drawRect(x + 2, y + 2, 10, 14);
            g2.setColor(new Color(65, 115, 215));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawLine(x + 15, y + 3, x + 8, y + 13);
            g2.dispose();
        }
    }

    private static class ApproveCheckIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(175, 185, 195));
            g2.drawRect(x + 2, y + 2, 14, 14);
            g2.drawLine(x + 4, y + 9, x + 8, y + 13);
            g2.drawLine(x + 8, y + 13, x + 14, y + 5);
            g2.dispose();
        }
    }

    private static class FloppyDiskMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(125, 45, 140));
            g2.fillRoundRect(x + 2, y + 2, 14, 14, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 5, y + 3, 8, 5);
            g2.fillRect(x + 4, y + 10, 10, 5);
            g2.dispose();
        }
    }

    private static class GreyCrossIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(170, 180, 190));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(x + 4, y + 4, x + 14, y + 14);
            g2.drawLine(x + 14, y + 4, x + 4, y + 14);
            g2.dispose();
        }
    }
}
