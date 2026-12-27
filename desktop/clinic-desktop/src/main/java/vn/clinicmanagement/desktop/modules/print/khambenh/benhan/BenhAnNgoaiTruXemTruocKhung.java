package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.reports.interfaces.IDocBenhAnDienTu.RecordData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;
import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.List;

/**
 * Giao diện xem và in bệnh án ngoại trú.
 */
public class BenhAnNgoaiTruXemTruocKhung extends JPanel {

    private MedicalRecordData duLieuThanhVien;
    private List<JComponent> cacTrangThanhVien = List.of();

    public BenhAnNgoaiTruXemTruocKhung() {
        rebuildUi();
    }

    public BenhAnNgoaiTruXemTruocKhung(MedicalRecordData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Gắn kết dữ liệu
    public void bindData(MedicalRecordData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public MedicalRecordData getBoundData() {
        return duLieuThanhVien;
    }

    /** Trả về danh sách trang giấy chuẩn cho KhungXemTruocInChuan. */
    public List<JComponent> getPrintablePages() {
        return cacTrangThanhVien == null ? List.of() : cacTrangThanhVien;
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. THANH CÔNG CỤ ĐỈNH KÈM BANNER BỆNH NHÂN GÓC PHẢI
        add(buildTopToolBar(), BorderLayout.NORTH);

        // 2. KHUNG TRUNG TÂM: CỘT BÊN TRÁI + VÙNG XEM TÀI LIỆU
        JPanel pnlInKhamBenhBenhAnNgoaiTruGiua = new JPanel(new BorderLayout());
        pnlInKhamBenhBenhAnNgoaiTruGiua.setBackground(new Color(90, 98, 110));

        // Cột bên trái: Các nút Ký, Duyệt, Lưu, Hủy, Xuất PDF
        pnlInKhamBenhBenhAnNgoaiTruGiua.add(buildLeftSidebar(), BorderLayout.WEST);

        // Vùng xem trước trang giấy in A4 Bệnh án ngoại trú
        var pnlInKhamBenhBenhAnNgoaiTruGiayNganXep = new JPanel();
        pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.setLayout(new BoxLayout(pnlInKhamBenhBenhAnNgoaiTruGiayNganXep, BoxLayout.Y_AXIS));
        pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.setBackground(PhieuInUi.XEM_TRUOC_MAU_NEN);
        pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.setBorder(new EmptyBorder(12, 16, 12, 16));
        cacTrangThanhVien = hasRecordData() ? BenhAnNgoaiTruTrangIn.pages(
                new RecordData(duLieuThanhVien, "", false, true, ThongTinCoSoIn.current().upperFacilityName())) : List.of();
        for (JComponent cmpInKhamBenhBenhAnNgoaiTruTuoiBenhNhan : cacTrangThanhVien) {
            if (pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.getComponentCount() > 0) pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.add(Box.createVerticalStrut(12));
            cmpInKhamBenhBenhAnNgoaiTruTuoiBenhNhan.setAlignmentX(Component.CENTER_ALIGNMENT);
            pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.add(cmpInKhamBenhBenhAnNgoaiTruTuoiBenhNhan);
        }
        if (cacTrangThanhVien.isEmpty()) pnlInKhamBenhBenhAnNgoaiTruGiayNganXep.add(new JLabel("Chưa có dữ liệu bệnh án."));
        JScrollPane scrInKhamBenhBenhAnNgoaiTruCuon = new JScrollPane(pnlInKhamBenhBenhAnNgoaiTruGiayNganXep);
        scrInKhamBenhBenhAnNgoaiTruCuon.getViewport().setBackground(new Color(105, 115, 128));
        scrInKhamBenhBenhAnNgoaiTruCuon.setBorder(BorderFactory.createEmptyBorder());
        scrInKhamBenhBenhAnNgoaiTruCuon.getVerticalScrollBar().setUnitIncrement(16);
        scrInKhamBenhBenhAnNgoaiTruCuon.getHorizontalScrollBar().setUnitIncrement(16);

        pnlInKhamBenhBenhAnNgoaiTruGiua.add(scrInKhamBenhBenhAnNgoaiTruCuon, BorderLayout.CENTER);

        add(pnlInKhamBenhBenhAnNgoaiTruGiua, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel pnlInKhamBenhBenhAnNgoaiTruKhung2 = new JPanel(new BorderLayout());
        pnlInKhamBenhBenhAnNgoaiTruKhung2.setBackground(new Color(242, 246, 252));
        pnlInKhamBenhBenhAnNgoaiTruKhung2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 228)));
        pnlInKhamBenhBenhAnNgoaiTruKhung2.setPreferredSize(new Dimension(1000, 48));

        // Cụm trái: In tài liệu, Loại chữ ký, Hiển thị, Kiểm tra
        JPanel pnlInKhamBenhBenhAnNgoaiTruTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        pnlInKhamBenhBenhAnNgoaiTruTrai.setOpaque(false);

        JButton btnInKhamBenhBenhAnNgoaiTruInTaiLieu = new JButton(" In Tài Liệu", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(18, 18));
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.setBackground(Color.WHITE);
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.setFocusPainted(false);
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.setPreferredSize(new Dimension(105, 34));
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnInKhamBenhBenhAnNgoaiTruInTaiLieu.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để in.", "In Tài Liệu", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                    vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.EMR_PRINT,
                    vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.VISIT,
                    null);
            PhieuInUi.printPages(this, cacTrangThanhVien, "BenhAnNgoaiTru", this::isShowing);
        });

        pnlInKhamBenhBenhAnNgoaiTruTrai.add(btnInKhamBenhBenhAnNgoaiTruInTaiLieu);

        // Cụm phải: Banner thông tin bệnh nhân góc phải khớp 100% media_1793381212647_7bcb9750.jpg
        JPanel pnlInKhamBenhBenhAnNgoaiTruPhai = new JPanel(new BorderLayout(0, 0));
        pnlInKhamBenhBenhAnNgoaiTruPhai.setOpaque(false);
        pnlInKhamBenhBenhAnNgoaiTruPhai.setBorder(new EmptyBorder(2, 6, 2, 8));

        JPanel pnlInKhamBenhBenhAnNgoaiTruDongChiTiet1 = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        pnlInKhamBenhBenhAnNgoaiTruDongChiTiet1.setOpaque(false);
        JLabel lblInKhamBenhBenhAnNgoaiTruTenBenhNhan = new JLabel(patientBannerText());
        lblInKhamBenhBenhAnNgoaiTruTenBenhNhan.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhBenhAnNgoaiTruTenBenhNhan.setForeground(new Color(140, 20, 20));

        JLabel lblInKhamBenhBenhAnNgoaiTruBHYT = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.bhyt()));
        lblInKhamBenhBenhAnNgoaiTruBHYT.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhBenhAnNgoaiTruBHYT.setForeground(new Color(180, 20, 20));

        pnlInKhamBenhBenhAnNgoaiTruDongChiTiet1.add(lblInKhamBenhBenhAnNgoaiTruTenBenhNhan);
        pnlInKhamBenhBenhAnNgoaiTruDongChiTiet1.add(lblInKhamBenhBenhAnNgoaiTruBHYT);

        JLabel lblInKhamBenhBenhAnNgoaiTruDongChiTiet2 = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.soBenhAn()), SwingConstants.RIGHT);
        lblInKhamBenhBenhAnNgoaiTruDongChiTiet2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblInKhamBenhBenhAnNgoaiTruDongChiTiet2.setForeground(new Color(60, 65, 75));

        JLabel lblInKhamBenhBenhAnNgoaiTruDongChiTiet3 = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.diaChi()), SwingConstants.RIGHT);
        lblInKhamBenhBenhAnNgoaiTruDongChiTiet3.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblInKhamBenhBenhAnNgoaiTruDongChiTiet3.setForeground(new Color(60, 65, 75));

        JPanel pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet = new JPanel();
        pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet.setLayout(new BoxLayout(pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet, BoxLayout.Y_AXIS));
        pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet.setOpaque(false);
        pnlInKhamBenhBenhAnNgoaiTruDongChiTiet1.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblInKhamBenhBenhAnNgoaiTruDongChiTiet2.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblInKhamBenhBenhAnNgoaiTruDongChiTiet3.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet.add(pnlInKhamBenhBenhAnNgoaiTruDongChiTiet1);
        pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet.add(lblInKhamBenhBenhAnNgoaiTruDongChiTiet2);
        pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet.add(lblInKhamBenhBenhAnNgoaiTruDongChiTiet3);

        pnlInKhamBenhBenhAnNgoaiTruPhai.add(pnlInKhamBenhBenhAnNgoaiTruPhaiDongChiTiet, BorderLayout.CENTER);

        pnlInKhamBenhBenhAnNgoaiTruKhung2.add(pnlInKhamBenhBenhAnNgoaiTruTrai, BorderLayout.WEST);
        pnlInKhamBenhBenhAnNgoaiTruKhung2.add(pnlInKhamBenhBenhAnNgoaiTruPhai, BorderLayout.EAST);
        return pnlInKhamBenhBenhAnNgoaiTruKhung2;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInKhamBenhBenhAnNgoaiTruKhung = new JPanel();
        pnlInKhamBenhBenhAnNgoaiTruKhung.setLayout(new BoxLayout(pnlInKhamBenhBenhAnNgoaiTruKhung, BoxLayout.Y_AXIS));
        pnlInKhamBenhBenhAnNgoaiTruKhung.setPreferredSize(new Dimension(110, 600));
        pnlInKhamBenhBenhAnNgoaiTruKhung.setBackground(new Color(240, 243, 248));
        pnlInKhamBenhBenhAnNgoaiTruKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 226)));

        pnlInKhamBenhBenhAnNgoaiTruKhung.add(Box.createVerticalStrut(10));

        // Nhãn "Xuất file..."
        JLabel lblInKhamBenhBenhAnNgoaiTruXuatFile = new JLabel("Xuất file...");
        lblInKhamBenhBenhAnNgoaiTruXuatFile.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhBenhAnNgoaiTruXuatFile.setForeground(new Color(50, 60, 70));
        lblInKhamBenhBenhAnNgoaiTruXuatFile.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhamBenhBenhAnNgoaiTruKhung.add(lblInKhamBenhBenhAnNgoaiTruXuatFile);
        pnlInKhamBenhBenhAnNgoaiTruKhung.add(Box.createVerticalStrut(4));

        // Cụm nút Xuất file: [PDF] và [☰ ▾]
        JPanel pnlInKhamBenhBenhAnNgoaiTruNhomXuat = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        pnlInKhamBenhBenhAnNgoaiTruNhomXuat.setOpaque(false);
        pnlInKhamBenhBenhAnNgoaiTruNhomXuat.setMaximumSize(new Dimension(100, 32));

        JButton btnInKhamBenhBenhAnNgoaiTruPDF = new JButton("PDF", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(18, 18));
        btnInKhamBenhBenhAnNgoaiTruPDF.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 10));
        btnInKhamBenhBenhAnNgoaiTruPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhBenhAnNgoaiTruPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhBenhAnNgoaiTruPDF.setPreferredSize(new Dimension(54, 34));
        btnInKhamBenhBenhAnNgoaiTruPDF.setBackground(Color.WHITE);
        btnInKhamBenhBenhAnNgoaiTruPDF.setFocusPainted(false);
        btnInKhamBenhBenhAnNgoaiTruPDF.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhBenhAnNgoaiTruPDF.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnInKhamBenhBenhAnNgoaiTruPDF.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để xuất PDF.", "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String ma = (duLieuThanhVien != null && duLieuThanhVien.maBenhNhan() != null && !duLieuThanhVien.maBenhNhan().isBlank()) ? duLieuThanhVien.maBenhNhan() : "BenhAnNgoaiTru";
            if (PhieuInUi.exportPagesAsPdf(this, cacTrangThanhVien, "BenhAnNgoaiTru_" + ma + ".pdf")) {
                vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                        vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.EMR_EXPORT_PDF,
                        vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.VISIT,
                        null);
            }
        });


        pnlInKhamBenhBenhAnNgoaiTruNhomXuat.add(btnInKhamBenhBenhAnNgoaiTruPDF);
        pnlInKhamBenhBenhAnNgoaiTruKhung.add(pnlInKhamBenhBenhAnNgoaiTruNhomXuat);

        pnlInKhamBenhBenhAnNgoaiTruKhung.add(Box.createVerticalGlue());

        return pnlInKhamBenhBenhAnNgoaiTruKhung;
    }

    // Tạo thanh bên nút bấm
    private JButton createSidebarButton(String text, Icon icon, boolean isEnabled) {
        JButton btnInKhamBenhBenhAnNgoaiTruThaoTac = new JButton(text, icon);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setIconTextGap(3);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setPreferredSize(new Dimension(98, 44));
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setMaximumSize(new Dimension(98, 44));
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setFocusPainted(false);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setEnabled(isEnabled);
        btnInKhamBenhBenhAnNgoaiTruThaoTac.setCursor(new Cursor(isEnabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

        if (isEnabled) {
            btnInKhamBenhBenhAnNgoaiTruThaoTac.setBackground(Color.WHITE);
            btnInKhamBenhBenhAnNgoaiTruThaoTac.setForeground(new Color(30, 35, 45));
            btnInKhamBenhBenhAnNgoaiTruThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(185, 195, 210), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        } else {
            btnInKhamBenhBenhAnNgoaiTruThaoTac.setBackground(new Color(245, 247, 250));
            btnInKhamBenhBenhAnNgoaiTruThaoTac.setForeground(new Color(155, 165, 175));
            btnInKhamBenhBenhAnNgoaiTruThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(215, 222, 230), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        }
        return btnInKhamBenhBenhAnNgoaiTruThaoTac;
    }

    // Kiểm tra có tồn tại hồ sơ dữ liệu
    private boolean hasRecordData() {
        return duLieuThanhVien != null && (!value(duLieuThanhVien.tenBenhNhan()).isEmpty()
                || !value(duLieuThanhVien.maBenhNhan()).isEmpty()
                || !value(duLieuThanhVien.tienSuBenh()).isEmpty()
                || !value(duLieuThanhVien.chanDoan()).isEmpty()
                || !value(duLieuThanhVien.keHoachDieuTri()).isEmpty());
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (duLieuThanhVien == null) return "";
        return String.join(" | ", java.util.stream.Stream.of(
                value(duLieuThanhVien.tenBenhNhan()), value(duLieuThanhVien.maBenhNhan()), value(duLieuThanhVien.namSinh()), value(duLieuThanhVien.gioiTinh())
        ).filter(text -> !text.isEmpty()).toList());
    }

    // =========================================================================
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "");
    }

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
