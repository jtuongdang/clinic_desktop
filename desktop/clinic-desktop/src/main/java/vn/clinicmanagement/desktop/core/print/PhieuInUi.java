package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.print.attribute.standard.MediaSizeName;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Khung tiện ích dùng chung cho các cửa sổ xem trước và in phiếu (khổ giấy đổ bóng, thanh công cụ chuẩn, PrinterJob).
 */
public final class PhieuInUi {
    public static final Color XEM_TRUOC_MAU_NEN = new Color(105, 110, 115);
    public static final Color THANH_CONG_CU_MAU_NEN = new Color(238, 241, 245);
    public static final Color THANH_CONG_CU_VIEN = new Color(195, 205, 218);

    private static final Font TIEU_DE_CO_CHAN = UngDungPhongChu.printFont(Font.BOLD, 18);
    private static final Font CO_CHAN_PHU = UngDungPhongChu.printFont(Font.BOLD, 12);
    private static final Font CO_CHAN_THAN = UngDungPhongChu.printFont(Font.PLAIN, 12);
    private static final Font CO_CHAN_DAM = UngDungPhongChu.printFont(Font.BOLD, 12);

    private PhieuInUi() {}

    // Tạo báo cáo chữ ký khung
    public static JPanel createReportSignaturePanel(String leftRole, String centerRole, String rightRole) {
        JPanel pnlInPhieuInKy = new JPanel(new GridLayout(1, 3, 24, 0));
        pnlInPhieuInKy.setOpaque(false);
        pnlInPhieuInKy.setBorder(new EmptyBorder(16, 16, 8, 16));

        String nguoiDungDayDu = vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().getFullName();
        if (nguoiDungDayDu == null || nguoiDungDayDu.isBlank()) {
            nguoiDungDayDu = vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().getUsername();
        }
        LocalDate hienTai = LocalDate.now();
        String ngayDongChiTiet = String.format("Ngày %02d tháng %02d năm %d", hienTai.getDayOfMonth(), hienTai.getMonthValue(), hienTai.getYear());

        pnlInPhieuInKy.add(createReportSignColumn(" ", leftRole, "(Ký, ghi rõ họ tên)", nguoiDungDayDu));
        pnlInPhieuInKy.add(createReportSignColumn(" ", centerRole, "(Ký, ghi rõ họ tên)", ""));
        pnlInPhieuInKy.add(createReportSignColumn(ngayDongChiTiet, rightRole, "(Ký, đóng dấu)", ""));
        return pnlInPhieuInKy;
    }

    // Tạo báo cáo ký tên cột
    private static JPanel createReportSignColumn(String topLine, String role, String hint, String signerName) {
        JPanel pnlInPhieuInCol = new JPanel(new GridLayout(0, 1, 0, 3));
        pnlInPhieuInCol.setOpaque(false);
        JLabel lblInPhieuInDongDau = new JLabel(topLine, SwingConstants.CENTER);
        lblInPhieuInDongDau.setFont(CO_CHAN_THAN);
        JLabel lblInPhieuInVaiTro = new JLabel(role, SwingConstants.CENTER);
        lblInPhieuInVaiTro.setFont(CO_CHAN_DAM);
        JLabel lblInPhieuInGoiY2 = new JLabel(hint, SwingConstants.CENTER);
        lblInPhieuInGoiY2.setFont(CO_CHAN_THAN);
        JLabel lblInPhieuInKhoangTrang = new JLabel(" ", SwingConstants.CENTER);
        lblInPhieuInKhoangTrang.setPreferredSize(new Dimension(10, 40));
        JLabel lblInPhieuInTen = new JLabel(signerName == null ? "" : signerName, SwingConstants.CENTER);
        lblInPhieuInTen.setFont(CO_CHAN_DAM);
        pnlInPhieuInCol.add(lblInPhieuInDongDau);
        pnlInPhieuInCol.add(lblInPhieuInVaiTro);
        pnlInPhieuInCol.add(lblInPhieuInGoiY2);
        pnlInPhieuInCol.add(lblInPhieuInKhoangTrang);
        pnlInPhieuInCol.add(lblInPhieuInTen);
        return pnlInPhieuInCol;
    }

    // Xử lý phóng to đến màn hình
    public static void maximizeToScreen(Window window, Window owner) {
        if (!GraphicsEnvironment.isHeadless()) {
            window.setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        } else {
            window.setLocationRelativeTo(owner);
        }
    }

    // Tạo xem trước thanh công cụ
    public static JPanel createPreviewToolbar(String hintText, String printButtonText, Runnable onPrint, Runnable onClose) {
        return createPreviewToolbar(hintText, printButtonText, onPrint, null, onClose);
    }

    // Tạo xem trước thanh công cụ
    public static JPanel createPreviewToolbar(
            String hintText,
            String printButtonText,
            Runnable onPrint,
            Runnable onExportPdf,
            Runnable onClose) {
        JPanel pnlInPhieuInCongCu = new JPanel(new BorderLayout());
        pnlInPhieuInCongCu.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlInPhieuInCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, THANH_CONG_CU_VIEN));
        pnlInPhieuInCongCu.setPreferredSize(new Dimension(100, 42));

        JLabel lblInPhieuInGoiY = new JLabel(hintText);
        lblInPhieuInGoiY.setFont(new Font("Tahoma", Font.BOLD, 12));
        lblInPhieuInGoiY.setForeground(new Color(40, 55, 75));
        pnlInPhieuInCongCu.add(lblInPhieuInGoiY, BorderLayout.WEST);

        JPanel pnlInPhieuInNhom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        pnlInPhieuInNhom.setOpaque(false);

        JButton btnInPhieuInIn = new JButton(printButtonText);
        btnInPhieuInIn.setFont(new Font("Tahoma", Font.BOLD, 12));
        btnInPhieuInIn.setForeground(new Color(18, 92, 166));
        btnInPhieuInIn.setFocusPainted(false);
        btnInPhieuInIn.addActionListener(e -> { if (onPrint != null) onPrint.run(); });
        pnlInPhieuInNhom.add(btnInPhieuInIn);

        if (onExportPdf != null) {
            JButton btnInPhieuInXuatPDF = new JButton("Xuất PDF");
            btnInPhieuInXuatPDF.setFont(new Font("Tahoma", Font.BOLD, 12));
            btnInPhieuInXuatPDF.setForeground(new Color(21, 101, 61));
            btnInPhieuInXuatPDF.setFocusPainted(false);
            btnInPhieuInXuatPDF.addActionListener(e -> onExportPdf.run());
            pnlInPhieuInNhom.add(btnInPhieuInXuatPDF);
        }

        JButton btnInPhieuInDong = new JButton("Đóng");
        btnInPhieuInDong.setFont(new Font("Tahoma", Font.PLAIN, 12));
        btnInPhieuInDong.setFocusPainted(false);
        btnInPhieuInDong.addActionListener(e -> { if (onClose != null) onClose.run(); });

        pnlInPhieuInNhom.add(btnInPhieuInDong);
        pnlInPhieuInCongCu.add(pnlInPhieuInNhom, BorderLayout.EAST);
        return pnlInPhieuInCongCu;
    }

    // Bọc giao diện paper viewport
    public static JScrollPane wrapPaperViewport(JComponent cmpInPhieuInGiay6) {
        JPanel pnlInPhieuInTrangTinhMayChu = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 24));
        pnlInPhieuInTrangTinhMayChu.setBackground(XEM_TRUOC_MAU_NEN);
        pnlInPhieuInTrangTinhMayChu.add(cmpInPhieuInGiay6);

        JScrollPane scrInPhieuInCuon = new JScrollPane(pnlInPhieuInTrangTinhMayChu);
        scrInPhieuInCuon.getViewport().setBackground(XEM_TRUOC_MAU_NEN);
        scrInPhieuInCuon.getVerticalScrollBar().setUnitIncrement(16);
        scrInPhieuInCuon.setBorder(null);
        return scrInPhieuInCuon;
    }

    // Tạo shadow paper
    public static JPanel createShadowPaper(int width, int height, Insets padding) {
        JPanel pnlInPhieuInTrangTinh = new JPanel(new BorderLayout(0, 12)) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(30, 30, 30, 90));
                g2.fillRect(4, 4, getWidth() - 4, getHeight() - 4);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth() - 4, getHeight() - 4);
                g2.setColor(new Color(195, 195, 195));
                g2.drawRect(0, 0, getWidth() - 5, getHeight() - 5);
                g2.dispose();
            }
        };
        pnlInPhieuInTrangTinh.setOpaque(false);
        pnlInPhieuInTrangTinh.setPreferredSize(new Dimension(width, height));
        pnlInPhieuInTrangTinh.setBorder(new EmptyBorder(padding));
        return pnlInPhieuInTrangTinh;
    }

    // Tạo hospital phần đầu
    public static JPanel createHospitalHeader(String titleText, String subtitleText, String deptSubline) {
        JPanel pnlInPhieuInTren = new JPanel(new BorderLayout(0, 8));
        pnlInPhieuInTren.setOpaque(false);

        JPanel pnlInPhieuInDongDenChuc = new JPanel(new GridLayout(1, 2, 16, 0));
        pnlInPhieuInDongDenChuc.setOpaque(false);

        JPanel pnlInPhieuInDenChucTrai = new JPanel();
        pnlInPhieuInDenChucTrai.setLayout(new BoxLayout(pnlInPhieuInDenChucTrai, BoxLayout.Y_AXIS));
        pnlInPhieuInDenChucTrai.setOpaque(false);
        ThongTinCoSoIn.FacilityInfo coSo = ThongTinCoSoIn.current();
        JLabel lblInPhieuInLKhoa = new JLabel(coSo.upperGoverningBody());
        lblInPhieuInLKhoa.setFont(CO_CHAN_THAN);
        JLabel lblInPhieuInLHosp = new JLabel(coSo.upperFacilityName());
        lblInPhieuInLHosp.setFont(CO_CHAN_PHU);
        pnlInPhieuInDenChucTrai.add(lblInPhieuInLKhoa);
        pnlInPhieuInDenChucTrai.add(lblInPhieuInLHosp);
        String dongPhuHieuLuc = (deptSubline != null && !deptSubline.isBlank()) ? deptSubline : coSo.subHeader();
        if (dongPhuHieuLuc != null && !dongPhuHieuLuc.isBlank()) {
            JLabel lblInPhieuInLAddr = new JLabel(dongPhuHieuLuc);
            lblInPhieuInLAddr.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC, 11f));
            pnlInPhieuInDenChucTrai.add(lblInPhieuInLAddr);
        }

        JPanel pnlInPhieuInDenChucPhai = new JPanel();
        pnlInPhieuInDenChucPhai.setLayout(new BoxLayout(pnlInPhieuInDenChucPhai, BoxLayout.Y_AXIS));
        pnlInPhieuInDenChucPhai.setOpaque(false);
        JLabel lblInPhieuInNam = new JLabel("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM");
        lblInPhieuInNam.setFont(CO_CHAN_PHU);
        lblInPhieuInNam.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel lblInPhieuInDocLapTuDoHanh = new JLabel("Độc lập - Tự do - Hạnh phúc");
        lblInPhieuInDocLapTuDoHanh.setFont(CO_CHAN_THAN.deriveFont(Font.BOLD | Font.ITALIC, 12f));
        lblInPhieuInDocLapTuDoHanh.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pnlInPhieuInDenChucPhai.add(lblInPhieuInNam);
        pnlInPhieuInDenChucPhai.add(lblInPhieuInDocLapTuDoHanh);

        pnlInPhieuInDongDenChuc.add(pnlInPhieuInDenChucTrai);
        pnlInPhieuInDongDenChuc.add(pnlInPhieuInDenChucPhai);
        pnlInPhieuInTren.add(pnlInPhieuInDongDenChuc, BorderLayout.NORTH);

        JPanel pnlInPhieuInTieuDe = new JPanel();
        pnlInPhieuInTieuDe.setLayout(new BoxLayout(pnlInPhieuInTieuDe, BoxLayout.Y_AXIS));
        pnlInPhieuInTieuDe.setOpaque(false);
        pnlInPhieuInTieuDe.setBorder(new EmptyBorder(4, 0, 2, 0));
        JLabel lblInPhieuInTieuDe = new JLabel(titleText);
        lblInPhieuInTieuDe.setFont(TIEU_DE_CO_CHAN);
        lblInPhieuInTieuDe.setForeground(new Color(125, 20, 20));
        lblInPhieuInTieuDe.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInPhieuInTieuDePhu = new JLabel(subtitleText);
        lblInPhieuInTieuDePhu.setFont(CO_CHAN_DAM.deriveFont(12.5f));
        lblInPhieuInTieuDePhu.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInPhieuInTieuDe.add(lblInPhieuInTieuDe);
        pnlInPhieuInTieuDe.add(Box.createVerticalStrut(3));
        pnlInPhieuInTieuDe.add(lblInPhieuInTieuDePhu);
        pnlInPhieuInTren.add(pnlInPhieuInTieuDe, BorderLayout.CENTER);
        return pnlInPhieuInTren;
    }

    // Tạo chữ ký phần chân
    public static JPanel createSignatureFooter(String leftTitle, String leftSub, String midTitle, String midSub, String rightTitle, String rightSub) {
        LocalDate hienTai = LocalDate.now();
        JPanel pnlInPhieuInChanTrang = new JPanel(new BorderLayout(0, 8));
        pnlInPhieuInChanTrang.setOpaque(false);
        JLabel lblInPhieuInNgay = new JLabel("Ngày " + hienTai.getDayOfMonth() + " tháng " + hienTai.getMonthValue() + " năm " + hienTai.getYear(), SwingConstants.RIGHT);
        lblInPhieuInNgay.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC));
        pnlInPhieuInChanTrang.add(lblInPhieuInNgay, BorderLayout.NORTH);

        JPanel pnlInPhieuInDauHieu = new JPanel(new GridLayout(1, 3, 12, 0));
        pnlInPhieuInDauHieu.setOpaque(false);
        pnlInPhieuInDauHieu.add(signBox(leftTitle, leftSub));
        pnlInPhieuInDauHieu.add(signBox(midTitle, midSub));
        pnlInPhieuInDauHieu.add(signBox(rightTitle, rightSub));
        pnlInPhieuInChanTrang.add(pnlInPhieuInDauHieu, BorderLayout.CENTER);
        return pnlInPhieuInChanTrang;
    }

    // Tạo vùng ký tên hộp
    private static JPanel signBox(String title, String sub) {
        JPanel pnlInPhieuInKhung = new JPanel();
        pnlInPhieuInKhung.setLayout(new BoxLayout(pnlInPhieuInKhung, BoxLayout.Y_AXIS));
        pnlInPhieuInKhung.setOpaque(false);
        JLabel lblInPhieuInThongTin = new JLabel(title);
        lblInPhieuInThongTin.setFont(CO_CHAN_DAM);
        lblInPhieuInThongTin.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblInPhieuInThongTin2 = new JLabel(sub);
        lblInPhieuInThongTin2.setFont(CO_CHAN_THAN.deriveFont(Font.ITALIC, 11f));
        lblInPhieuInThongTin2.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInPhieuInKhung.add(lblInPhieuInThongTin);
        pnlInPhieuInKhung.add(lblInPhieuInThongTin2);
        pnlInPhieuInKhung.add(Box.createVerticalStrut(48));
        return pnlInPhieuInKhung;
    }

    // In thành phần giao diện
    public static void printComponent(Component parent, JComponent cmpInPhieuInGiay3, String jobName) {
        PrinterJob congViec = PrinterJob.getPrinterJob();
        congViec.setJobName(jobName);
        congViec.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double tyLeX = pageFormat.getImageableWidth() / cmpInPhieuInGiay3.getWidth();
            double tyLeY = pageFormat.getImageableHeight() / cmpInPhieuInGiay3.getHeight();
            double tyLe = Math.min(1.0, Math.min(tyLeX, tyLeY));
            g2.scale(tyLe, tyLe);
            cmpInPhieuInGiay3.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (congViec.printDialog()) {
            try {
                congViec.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Lỗi khi in: " + ex.getMessage(), "Lỗi in", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // In các trang
    public static void printPages(Component parent, List<? extends JComponent> pages, String jobName,
                                  java.util.function.BooleanSupplier stillCurrent) {
        if (GraphicsEnvironment.isHeadless() || pages.isEmpty() || !stillCurrent.getAsBoolean()) return;
        PrinterJob congViec = PrinterJob.getPrinterJob();
        congViec.setJobName(jobName);
        congViec.setPrintable((graphics, format, pageIndex) -> {
            if (pageIndex >= pages.size()) return Printable.NO_SUCH_PAGE;
            JComponent cmpInPhieuInGiay4 = pages.get(pageIndex);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(format.getImageableX(), format.getImageableY());
                double tyLe = Math.min(format.getImageableWidth() / cmpInPhieuInGiay4.getWidth(),
                        format.getImageableHeight() / cmpInPhieuInGiay4.getHeight());
                g.scale(tyLe, tyLe);
                cmpInPhieuInGiay4.printAll(g);
                return Printable.PAGE_EXISTS;
            } finally {
                g.dispose();
            }
        });
        if (congViec.printDialog() && stillCurrent.getAsBoolean()) {
            try {
                congViec.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Không thể in bệnh án. Kiểm tra máy in và thử lại.",
                        "Lỗi in", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Xuất thành phần giao diện dạng file PDF
    public static boolean exportComponentAsPdf(Component parent, JComponent cmpInPhieuInGiay2, String defaultFileName) {
        return cmpInPhieuInGiay2 != null && choosePdfTarget(parent, defaultFileName, target -> writeComponentPdf(cmpInPhieuInGiay2, target));
    }

    // Xuất các trang dạng file PDF
    public static boolean exportPagesAsPdf(Component parent, List<? extends JComponent> pages, String defaultFileName) {
        return exportPagesAsPdf(parent, pages, defaultFileName, false, false);
    }

    public static boolean exportPagesAsPdf(Component parent, List<? extends JComponent> pages, String defaultFileName,
                                           boolean landscape, boolean a5) {
        return !pages.isEmpty() && choosePdfTarget(parent, defaultFileName,
                target -> writePagesPdf(pages, landscape, a5, target));
    }

    /** Dùng cho các khung có lần lượt các lựa chọn A4, A5 và Letter. */
    public static boolean exportPagesAsPdf(Component parent, List<? extends JComponent> pages, String defaultFileName,
                                           boolean landscape, int paperIndex) {
        MediaSizeName paper = switch (paperIndex) {
            case 1 -> MediaSizeName.ISO_A5;
            case 2 -> MediaSizeName.NA_LETTER;
            default -> MediaSizeName.ISO_A4;
        };
        return !pages.isEmpty() && choosePdfTarget(parent, defaultFileName,
                target -> XuatPdfDichVu.recordTrangSwing(pages, landscape, paper, target));
    }

    public static boolean exportPrintableAsPdf(Component parent, Printable document, PageFormat format,
                                               String defaultFileName) {
        return choosePdfTarget(parent, defaultFileName,
                target -> XuatPdfDichVu.recordToanBoTrangIn(document, format, target));
    }

    public static boolean exportReportAsPdf(Component parent, JTable table, String defaultFileName,
                                            boolean landscape, boolean a5) {
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
        JComponent sheet = (JComponent) scroll.getParent();
        return choosePdfTarget(parent, defaultFileName,
                target -> XuatPdfDichVu.recordBaoCaoCoBang(sheet, scroll, table, landscape, a5, target));
    }

    public static boolean exportTableAsPdf(Component parent, JTable table, String title, String defaultFileName) {
        Paper paper = new Paper();
        paper.setSize(595.28, 841.89);
        paper.setImageableArea(18, 18, paper.getWidth() - 36, paper.getHeight() - 36);
        PageFormat format = new PageFormat();
        format.setPaper(paper);
        format.setOrientation(PageFormat.LANDSCAPE);
        Printable printable = table.getPrintable(JTable.PrintMode.FIT_WIDTH,
                new java.text.MessageFormat(title), new java.text.MessageFormat("{0}"));
        return exportPrintableAsPdf(parent, printable, format, defaultFileName);
    }

    /** Xuất đúng các dòng, cột đang hiện trên bảng ra tệp Excel. */
    public static boolean exportTableAsExcel(Component parent, JTable table, String title, String subtitle, String defaultFileName) {
        List<String> cacCot = new java.util.ArrayList<>();
        for (int c = 0; c < table.getColumnCount(); c++) cacCot.add(table.getColumnName(c));
        List<Object[]> cacDong = new java.util.ArrayList<>();
        for (int r = 0; r < table.getRowCount(); r++) {
            Object[] dong = new Object[cacCot.size()];
            for (int c = 0; c < dong.length; c++) dong[c] = table.getValueAt(r, c);
            cacDong.add(dong);
        }
        return exportRowsAsExcel(parent, cacCot, cacDong, title, subtitle, defaultFileName);
    }

    public static boolean exportRowsAsExcel(Component parent, List<String> cacCot, List<Object[]> cacDong,
                                            String title, String subtitle, String defaultFileName) {
        if (cacDong.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "Không có dữ liệu để xuất.", "Xuất Excel", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        String coSo = ThongTinCoSoIn.current().upperFacilityName();
        return chooseTarget(parent, defaultFileName, "xlsx", "Excel", target -> XuatExcel.ghi(coSo, title, subtitle, cacCot, cacDong, target));
    }

    @FunctionalInterface
    private interface FileWriter {
        void write(Path file) throws IOException;
    }

    private static boolean choosePdfTarget(Component parent, String defaultFileName, FileWriter writer) {
        return chooseTarget(parent, defaultFileName, "pdf", "PDF", writer);
    }

    // Chọn nơi lưu, hỏi trước khi ghi đè rồi ghi tệp
    private static boolean chooseTarget(Component parent, String defaultFileName, String duoi, String loai, FileWriter writer) {
        String ten = (defaultFileName == null || defaultFileName.isBlank()) ? "PhieuIn" : defaultFileName.trim();
        ten = ten.replaceFirst("(?i)\\.(pdf|xlsx)$", "").replaceAll("[\\\\/:*?\"<>|]", "_") + "." + duoi;
        JFileChooser fchInPhieuInBoChon = new JFileChooser();
        fchInPhieuInBoChon.setDialogTitle("Chọn nơi lưu tệp " + loai);
        fchInPhieuInBoChon.setSelectedFile(new java.io.File(ten));
        fchInPhieuInBoChon.setFileFilter(new FileNameExtensionFilter(loai + " (*." + duoi + ")", duoi));
        if (fchInPhieuInBoChon.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return false;

        Path dich = fchInPhieuInBoChon.getSelectedFile().toPath();
        if (!dich.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith("." + duoi)) {
            dich = dich.resolveSibling(dich.getFileName() + "." + duoi);
        }
        if (Files.exists(dich) && JOptionPane.showConfirmDialog(parent, "Thay thế tệp " + loai + " đã tồn tại?",
                "Xuất " + loai, JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return false;

        try {
            writer.write(dich);
            JOptionPane.showMessageDialog(parent,
                    "Đã xuất tệp " + loai + " thành công:\n" + dich.toAbsolutePath(),
                    "Xuất " + loai, JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent,
                    "Không thể xuất tệp " + loai + ". Vui lòng kiểm tra quyền ghi thư mục và thử lại.",
                    "Lỗi xuất " + loai, JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public static void writeComponentPdf(JComponent trang, Path target) throws IOException {
        writePagesPdf(List.of(trang), false, false, target);
    }

    /** Xuất các trang xem trước ra một tệp PDF. */
    public static void writePagesPdf(List<? extends JComponent> pages, boolean landscape, boolean a5, Path target)
            throws IOException {
        XuatPdfDichVu.recordTrangSwing(pages, landscape, a5, target);
    }
}
