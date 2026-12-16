package vn.clinicmanagement.desktop.modules.print.billing;

import vn.clinicmanagement.infrastructure.persistence.billing.PhieuInVienPhiRepository;

import vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu;

import vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.CostRow;

import vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.BillingSlipData;


import vn.clinicmanagement.desktop.modules.print.examination.*;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;
import vn.clinicmanagement.desktop.core.docx.DOCXBang;
import vn.clinicmanagement.desktop.core.docx.DOCXQuanLy;
import vn.clinicmanagement.desktop.core.docx.DOCXTaiLieu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.application.billing.HoaDonDongDuLieu;
import vn.clinicmanagement.application.billing.HoaDonDuLieu;
import vn.clinicmanagement.application.billing.VienPhiManHinhReadConnection;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Giao diện xem trước và in: "BẢNG KÊ CHI PHÍ KHÁM BỆNH" (Mẫu 01/KCCB chuẩn Bộ Y Tế).
 * Nối trực tiếp dữ liệu thật từ SQL Server (`LuotKham`, `BenhNhan`, `BaoHiem`, `ChanDoan`,
 * `HoaDon`, `ChiTietHoaDon`, `ChiDinhDichVu`, `DonThuoc`).
 */
public class YTeVienPhiPhieuDesktop extends JPanel {

    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FULL_FMT = DateTimeFormatter.ofPattern("HH 'giờ' mm 'phút, ngày' dd / MM / yyyy");

    private BillingSlipData boundData;
    private String patientName = "";
    private String patientCode = "";
    private String patientBirthYear = "";
    private String patientAge = "";
    private String patientGender = "";
    private String feeCode = "";
    private String bhytCode = "";
    private String daysLeft = "";
    private String address = "";
    private String bhytPercent = "0%";
    private String departmentName = "Khoa khám bệnh";
    private String departmentCode = "K01";
    private String bhytValidRange = "";
    private String bhytFacilityName = "";
    private String bhytFacilityCode = "";
    private String arrivalTimeText = "";
    private String endTimeText = "";
    private String diagnosisCode = "";
    private String diagnosisText = "";
    private boolean inRoute = true;
    private List<CostRow> costRows = List.of();
    private JPanel page1Ref;
    private JPanel page2Ref;

    public YTeVienPhiPhieuDesktop() {
        this(null);
    }

    public YTeVienPhiPhieuDesktop(BillingSlipData data) {
        bindData(data);
    }

    /** Nạp toàn bộ dữ liệu bảng kê chi phí thật từ SQL Server theo `visitId`. */
    public static BillingSlipData loadFromDatabase(int visitId) {
        if (visitId <= 0 || GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null) {
            return null;
        }
        return PhieuInVienPhiRepository.load(visitId);
    }

    /** Tạo BillingSlipData trực tiếp từ `HoaDonDuLieu` tại màn hình Thu Ngân (nếu DB trả thêm chi tiết thì tự bổ sung). */
    public static BillingSlipData fromInvoice(HoaDonDuLieu invoice, VienPhiManHinhReadConnection.ThongTin info) {
        if (invoice == null) return null;
        BillingSlipData dbData = loadFromDatabase(invoice.visitId());
        if (dbData != null && !dbData.costRows().isEmpty()) {
            return dbData;
        }
        return PhieuInVienPhiDuLieu.fromInvoice(invoice, info);
    }

    // Gắn kết dữ liệu
    public void bindData(BillingSlipData data) {
        this.boundData = data;
        if (data != null) {
            this.patientName = safe(data.patientName());
            this.patientCode = safe(data.patientCode());
            this.patientBirthYear = safe(data.birthYear());
            this.patientAge = safe(data.age());
            this.patientGender = safe(data.gender());
            this.feeCode = safe(data.feeCode());
            this.bhytCode = safe(data.bhytCode());
            this.daysLeft = safe(data.daysLeft());
            this.address = safe(data.address());
            this.bhytPercent = safe(data.bhytPercent()).isEmpty() ? "0%" : data.bhytPercent();
            this.departmentName = safe(data.departmentName()).isEmpty() ? "Khoa khám bệnh" : data.departmentName();
            this.departmentCode = safe(data.departmentCode()).isEmpty() ? "K01" : data.departmentCode();
            this.bhytValidRange = safe(data.bhytValidRange());
            this.bhytFacilityName = safe(data.bhytFacilityName());
            this.bhytFacilityCode = safe(data.bhytFacilityCode());
            this.arrivalTimeText = safe(data.arrivalTimeText());
            this.endTimeText = safe(data.endTimeText());
            this.diagnosisCode = safe(data.diagnosisCode());
            this.diagnosisText = safe(data.diagnosisText());
            this.inRoute = data.inRoute();
            this.costRows = data.costRows() != null ? data.costRows() : List.of();
        }
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public BillingSlipData getBoundData() {
        return boundData;
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(new Color(245, 245, 245));
        add(buildTopToolBar(), BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(buildMultiPageDocumentView());
        scrollPane.getViewport().setBackground(new Color(105, 110, 115));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(20);
        add(scrollPane, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(new Color(244, 246, 249));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(195, 205, 218)));
        bar.setPreferredSize(new Dimension(1000, 64));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 14));
        left.setOpaque(false);

        JButton btnPrintTop = createToolbarActionButton(
                "In Bảng Kê", new ToolbarActionIcon(ToolbarActionIcon.Kind.PRINT), "In bảng kê chi phí (01/KCCB)");
        btnPrintTop.setName("billingSlip.print");
        btnPrintTop.addActionListener(e -> printPages());

        JButton btnPdf = createToolbarActionButton(
                "Xuất PDF", new ToolbarActionIcon(ToolbarActionIcon.Kind.PDF), "Lưu bảng kê chi phí ra tệp PDF");
        btnPdf.setName("billingSlip.exportPdf");
        btnPdf.addActionListener(e -> exportPdf());

        JButton btnWord = createToolbarActionButton(
                "Xuất Word (.docx)", new ToolbarActionIcon(ToolbarActionIcon.Kind.WORD), "Lưu bảng kê chi phí ra tệp Word (.docx)");
        btnWord.setName("billingSlip.exportWord");
        btnWord.addActionListener(e -> exportWord());

        left.add(btnPrintTop);
        left.add(btnPdf);
        left.add(btnWord);

        JPanel right = new JPanel(new BorderLayout(10, 0));
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(4, 6, 4, 14));

        JPanel textPanel = new JPanel(new GridLayout(3, 1, 0, 1));
        textPanel.setOpaque(false);
        String line1 = (patientName.isBlank() ? "---" : patientName) + " | "
                + (patientCode.isBlank() ? "---" : patientCode) + " | "
                + (patientBirthYear.isBlank() ? "---" : patientBirthYear)
                + (patientAge.isBlank() ? "" : " (" + patientAge + " tuổi)") + " | "
                + (patientGender.isBlank() ? "---" : patientGender);
        JLabel l1 = new JLabel(line1, SwingConstants.RIGHT);
        l1.setFont(UngDungPhongChu.BODY_BOLD);
        l1.setForeground(new Color(145, 22, 22));

        String line2 = "Mã VP: " + (feeCode.isBlank() ? "---" : feeCode) + " | "
                + (bhytCode.isBlank() ? "Viện phí" : bhytCode)
                + (daysLeft.isBlank() ? "" : " | " + daysLeft);
        JLabel l2 = new JLabel(line2, SwingConstants.RIGHT);
        l2.setFont(UngDungPhongChu.SMALL);
        l2.setForeground(new Color(125, 20, 20));

        JLabel l3 = new JLabel(address.isBlank() ? "---" : address, SwingConstants.RIGHT);
        l3.setFont(UngDungPhongChu.SMALL);
        l3.setForeground(new Color(125, 20, 20));

        textPanel.add(l1);
        textPanel.add(l2);
        textPanel.add(l3);

        boolean hasBhyt = !bhytCode.isBlank() && !"0%".equals(bhytPercent);
        String badgeHtml = hasBhyt
                ? "<html><center><font color='#800000'><b>BHYT</b></font><br><font color='#0044CC'><b>" + bhytPercent + "</b></font></center></html>"
                : "<html><center><font color='#800000'><b>Viện phí</b></font></center></html>";
        JLabel lblBhyt = new JLabel(badgeHtml, SwingConstants.CENTER);
        lblBhyt.setFont(UngDungPhongChu.BODY_BOLD);
        lblBhyt.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(210, 218, 228)),
                new EmptyBorder(0, 12, 0, 4)));
        right.add(textPanel, BorderLayout.CENTER);
        right.add(lblBhyt, BorderLayout.EAST);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // Tạo nút thao tác trên thanh công cụ in/xuất file
    private JButton createToolbarActionButton(String text, Icon icon, String tooltip) {
        JButton btn = new JButton(text, icon);
        btn.setFont(UngDungPhongChu.BODY_BOLD);
        btn.setForeground(new Color(30, 45, 70));
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(6);
        btn.setToolTipText(tooltip);
        btn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(175, 188, 204), 1),
                new EmptyBorder(6, 12, 6, 12)));
        return btn;
    }

    // Lấy danh sách trang hiện có để in hoặc xuất PDF
    private List<JPanel> currentPages() {
        List<JPanel> pages = new ArrayList<>();
        if (page1Ref != null) pages.add(page1Ref);
        if (page2Ref != null) pages.add(page2Ref);
        return pages;
    }

    // Tạo Printable dùng chung cho in giấy và xuất PDF
    private Printable buildPrintable(List<JPanel> pages) {
        return (graphics, pageFormat, pageIndex) -> {
            if (pageIndex >= pages.size()) return Printable.NO_SUCH_PAGE;
            JPanel target = pages.get(pageIndex);
            Dimension pref = target.getPreferredSize();
            int targetW = target.getWidth() > 0 ? target.getWidth() : Math.max(1, pref.width);
            int targetH = target.getHeight() > 0 ? target.getHeight() : Math.max(1, pref.height);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double scale = Math.min(pageFormat.getImageableWidth() / targetW,
                    pageFormat.getImageableHeight() / targetH);
            g2.scale(scale, scale);
            target.printAll(g2);
            g2.dispose();
            return Printable.PAGE_EXISTS;
        };
    }

    // In các trang
    private void printPages() {
        if (GraphicsEnvironment.isHeadless()) return;
        List<JPanel> pages = currentPages();
        if (pages.isEmpty()) return;
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("BangKeChiPhi_" + (patientCode.isBlank() ? feeCode : patientCode));
        job.setPrintable(buildPrintable(pages));
        if (job.printDialog()) {
            try { job.print(); }
            catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Không thể in bảng kê: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Xuất bảng kê chi phí ra file PDF
    private void exportPdf() {
        if (GraphicsEnvironment.isHeadless()) return;
        List<JPanel> pages = currentPages();
        if (pages.isEmpty()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Xuất Bảng Kê Chi Phí (01/KCCB) ra PDF");
        String tag = (patientCode.isBlank() ? feeCode : patientCode).replaceAll("[^a-zA-Z0-9_-]", "_");
        if (tag.isBlank()) tag = "01KCCB";
        chooser.setSelectedFile(new java.io.File("BangKeChiPhi_" + tag + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path chosen = chooser.getSelectedFile().toPath();
        Path destination = chosen.toString().toLowerCase(Locale.ROOT).endsWith(".pdf") ? chosen : Path.of(chosen + ".pdf");
        if (Files.exists(destination)
                && JOptionPane.showConfirmDialog(this, "Thay thế tệp PDF đã tồn tại?", "Lưu PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        Paper paper = new Paper();
        paper.setSize(595.28, 841.89);
        paper.setImageableArea(20, 20, 595.28 - 40, 841.89 - 40);
        PageFormat format = new PageFormat();
        format.setPaper(paper);
        int[] indices = new int[pages.size()];
        for (int i = 0; i < pages.size(); i++) indices[i] = i;
        Printable printable = buildPrintable(pages);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                PhieuDangKyKhamPdf.write(printable, pages.size(), destination, indices, format);
                return null;
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(YTeVienPhiPhieuDesktop.this,
                            "Đã lưu PDF: " + destination, "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(YTeVienPhiPhieuDesktop.this,
                            "Không thể lưu PDF: " + ex.getMessage(), "Lỗi Xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xuất bảng kê chi phí ra file Word (.docx)
    private void exportWord() {
        String tag = (patientCode.isBlank() ? feeCode : patientCode).replaceAll("[^a-zA-Z0-9_-]", "_");
        if (tag.isBlank()) tag = "01KCCB";
        DOCXQuanLy.promptAndExportDocument(this, "BangKeChiPhi_" + tag + ".docx", buildBillingSlipDocx());
    }

    // Dựng nội dung tài liệu Word cho Bảng kê chi phí (Mẫu 01/KCCB)
    public DOCXTaiLieu buildBillingSlipDocx() {
        var facility = ThongTinCoSoIn.current();
        DOCXTaiLieu doc = new DOCXTaiLieu().setPageSizeMm(297, 210);
        doc.addTwoColumnHeader(
                facility.upperFacilityName(),
                "Khoa: " + departmentName + " (" + departmentCode + ")",
                "Mẫu số: 01/KCCB",
                "Mã BN: " + patientCode + " | Số KB: " + feeCode);
        doc.addTitle("BẢNG KÊ CHI PHÍ KHÁM BỆNH");
        doc.addKeyValueParagraph("Họ tên người bệnh", (patientName.isBlank() ? "---" : patientName)
                + "    |    Ngày sinh: " + (patientBirthYear.isBlank() ? "---" : patientBirthYear)
                + "    |    Giới tính: " + (patientGender.isBlank() ? "---" : patientGender));
        doc.addKeyValueParagraph("Địa chỉ", address.isBlank() ? "---" : address);
        if (!bhytCode.isBlank()) {
            doc.addKeyValueParagraph("Mã thẻ BHYT", bhytCode
                    + (bhytValidRange.isBlank() ? "" : "    |    " + bhytValidRange)
                    + "    |    Mức hưởng: " + bhytPercent);
        }
        doc.addKeyValueParagraph("Đến khám", (arrivalTimeText.isBlank() ? "---" : arrivalTimeText)
                + "    |    Kết thúc: " + (endTimeText.isBlank() ? "---" : endTimeText));
        doc.addKeyValueParagraph("Chẩn đoán xác định",
                (diagnosisCode.isBlank() ? "" : "[" + diagnosisCode + "] ") + (diagnosisText.isBlank() ? "---" : diagnosisText));

        DOCXBang table = new DOCXBang(true);
        table.setColumnWidthsPercent(28, 7, 5, 10, 10, 10, 10, 10, 10);
        table.setColumnAlignments("left", "center", "center", "right", "right", "right", "right", "right", "right");
        table.addRow("Nội dung", "ĐVT", "SL", "Đơn giá BV", "Đơn giá BH", "Thành tiền BV", "Quỹ BHYT", "Cùng chi trả", "BN tự trả");
        if (costRows.isEmpty()) {
            table.addRow("(Chưa phát sinh chi phí)", "", "", "", "", "", "", "", "");
        } else {
            for (CostRow r : costRows) {
                table.addRow(
                        safe(r.content()),
                        safe(r.unit()),
                        safe(r.quantity()),
                        safe(r.unitPriceBv()),
                        safe(r.unitPriceBh()),
                        safe(r.totalBv()),
                        safe(r.bhytFundPaid()),
                        safe(r.patientCoPay()),
                        safe(r.patientSelfPay()));
            }
        }
        doc.addTable(table);
        doc.addSignatureRow(
                new String[]{"NGƯỜI LẬP BẢNG KÊ", "(Ký, ghi rõ họ tên)", ""},
                new String[]{"NGƯỜI BỆNH / ĐẠI DIỆN", "(Ký, ghi rõ họ tên)", patientName});
        return doc;
    }

    // Dựng nhiều trang document khung hiển thị
    private JPanel buildMultiPageDocumentView() {
        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(16, 20, 28, 20));

        List<CostRow> allRows = costRows;
        int splitAt = Math.min(allRows.size(), 12);
        List<CostRow> page1Rows = allRows.subList(0, splitAt);
        List<CostRow> page2Rows = splitAt < allRows.size() ? allRows.subList(splitAt, allRows.size()) : List.of();

        JPanel p1Content = buildPage1Content(page1Rows);
        page1Ref = createPaperContainer(p1Content);
        wrapper.add(wrapInCenter(page1Ref));

        if (!page2Rows.isEmpty()) {
            JPanel p2Content = buildPage2Content(page2Rows);
            page2Ref = createPaperContainer(p2Content);
            wrapper.add(Box.createVerticalStrut(22));
            wrapper.add(wrapInCenter(page2Ref));
        } else {
            page2Ref = null;
        }
        return wrapper;
    }

    // Bọc giao diện trong ở giữa
    private JPanel wrapInCenter(JComponent comp) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        p.setOpaque(false);
        p.add(comp);
        return p;
    }

    // Tạo paper khung chứa co giãn theo nội dung thực tế
    private JPanel createPaperContainer(JPanel innerContent) {
        JPanel paper = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(30, 30, 30, 110));
                g2.fillRect(3, 3, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth() - 3, getHeight() - 3);
                g2.setColor(new Color(195, 195, 195));
                g2.drawRect(0, 0, getWidth() - 3, getHeight() - 3);
                g2.dispose();
            }
        };
        paper.setOpaque(false);
        paper.setBorder(new EmptyBorder(18, 22, 22, 22));
        paper.add(innerContent, BorderLayout.CENTER);
        Dimension contentPref = innerContent.getPreferredSize();
        int paperHeight = Math.max(560, contentPref.height + 44);
        paper.setPreferredSize(new Dimension(904, paperHeight));
        return paper;
    }

    // Dựng trang 1 nội dung
    private JPanel buildPage1Content(List<CostRow> rows) {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JPanel header = buildPaperHeader();
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(header);
        content.add(Box.createVerticalStrut(8));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblDocTitle = new JLabel("BẢNG KÊ CHI PHÍ KHÁM BỆNH", SwingConstants.CENTER);
        lblDocTitle.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 20));
        titleRow.add(lblDocTitle, BorderLayout.CENTER);
        titleRow.setMaximumSize(new Dimension(860, 32));
        content.add(titleRow);
        content.add(Box.createVerticalStrut(8));

        JPanel admin = buildAdminSection();
        admin.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(admin);
        content.add(Box.createVerticalStrut(8));

        JPanel costHeader = buildCostSectionHeader();
        costHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(costHeader);
        content.add(Box.createVerticalStrut(6));

        CostTableCustomView table = new CostTableCustomView(rows);
        table.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(table);
        return content;
    }

    // Dựng trang 2 nội dung
    private JPanel buildPage2Content(List<CostRow> rows) {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(6, 0, 0, 0));
        CostTableCustomView table = new CostTableCustomView(rows);
        table.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(table);
        return content;
    }

    // Dựng paper phần đầu
    private JPanel buildPaperHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);
        var facility = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        left.add(createDocText("Bộ Y tế/Sở Y tế/ Y tế ngành: " + facility.upperGoverningBody(), true));
        left.add(createDocText("Cơ sở khám, chữa bệnh: " + facility.upperFacilityName(), true));
        left.add(createDocText("Khoa: " + departmentName, false));
        left.add(createDocText("Mã khoa: " + departmentCode, false));

        JPanel right = new JPanel(new BorderLayout(10, 0));
        right.setOpaque(false);
        JPanel rightText = new JPanel();
        rightText.setLayout(new BoxLayout(rightText, BoxLayout.Y_AXIS));
        rightText.setOpaque(false);
        rightText.add(createDocText("Mẫu số: 01/KCCB", true));
        rightText.add(createDocText("Mã số người bệnh: " + patientCode, false));
        rightText.add(createDocText("Số khám bệnh: " + feeCode, false));
        rightText.add(Box.createVerticalStrut(3));
        rightText.add(new JLabel(new BarcodeVectorIcon(96, 24)));

        JLabel box1 = new JLabel("1", SwingConstants.CENTER);
        box1.setFont(new Font("Times New Roman", Font.BOLD, 16));
        box1.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        box1.setPreferredSize(new Dimension(32, 52));
        right.add(rightText, BorderLayout.CENTER);
        right.add(box1, BorderLayout.EAST);

        p.add(left, BorderLayout.WEST);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    // Dựng admin mục
    private JPanel buildAdminSection() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel sec1 = createDocText("I. Phần hành chính:", true);
        sec1.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(sec1);

        JPanel r1 = leftRow();
        r1.setOpaque(false);
        r1.add(createDocText("(1) Họ tên người bệnh: ", false));
        r1.add(createDocText(patientName.isBlank() ? "---" : patientName, true));
        r1.add(Box.createHorizontalStrut(20));
        r1.add(createDocText("Ngày, tháng, năm sinh: " + patientBirthYear, false));
        r1.add(Box.createHorizontalStrut(20));
        r1.add(createDocText("Giới tính: " + patientGender, false));
        r1.add(Box.createHorizontalStrut(20));
        r1.add(createNumberedBox("2"));
        p.add(r1);

        JPanel r2 = leftRow();
        r2.setOpaque(false);
        r2.add(createDocText("(2) Địa chỉ hiện tại: " + address, false));
        r2.add(Box.createHorizontalStrut(25));
        r2.add(createDocText("(3) Mã khu vực (K1/K2/K3):", false));
        r2.add(createBoxText("", 40));
        p.add(r2);

        JPanel r3 = leftRow();
        r3.setOpaque(false);
        r3.add(createDocText("(4) Mã thẻ BHYT: ", false));
        r3.add(createBoxText(bhytCode, 170));
        r3.add(Box.createHorizontalStrut(10));
        r3.add(createDocText(bhytValidRange, false));
        p.add(r3);

        JPanel r4 = leftRow();
        r4.setOpaque(false);
        r4.add(createDocText("(5) Cơ sở ĐK KCB ban đầu: " + bhytFacilityName, false));
        r4.add(Box.createHorizontalStrut(20));
        r4.add(createDocText("(6) Mã:", false));
        r4.add(createBoxText(bhytFacilityCode, 66));
        p.add(r4);

        JPanel r5 = leftRow();
        r5.setOpaque(false);
        r5.add(createDocText("(7) Đến khám: " + (arrivalTimeText.isBlank() ? "---" : arrivalTimeText), false));
        p.add(r5);

        JPanel r6 = leftRow();
        r6.setOpaque(false);
        r6.add(createDocText("(8) Điều trị ngoại trú/nội trú từ: " + (arrivalTimeText.isBlank() ? "---" : arrivalTimeText), false));
        r6.add(Box.createHorizontalStrut(12));
        r6.add(createDocText("Tổng số ngày điều trị: 1", false));
        r6.add(Box.createHorizontalStrut(16));
        r6.add(createDocText("(10) Tình trạng ra viện:", false));
        r6.add(createBoxText("", 40));
        p.add(r6);

        JPanel r7 = leftRow();
        r7.setOpaque(false);
        r7.add(createDocText("(9) Kết thúc khám/điều trị: " + (endTimeText.isBlank() ? "---" : endTimeText), false));
        r7.add(Box.createHorizontalStrut(10));
        r7.add(createDocText("(13) Thông tuyến ☐  (14) Trái tuyến", false));
        r7.add(createBoxText(inRoute ? "" : "X", 24));
        p.add(r7);

        JPanel r8 = leftRow();
        r8.setOpaque(false);
        r8.add(createDocText("(11) Cấp cứu ☐   (12) Đúng tuyến", false));
        r8.add(createBoxText(inRoute ? "X" : "", 20));
        r8.add(Box.createHorizontalStrut(20));
        r8.add(createDocText("(16) Mã bệnh (ICD-10):", false));
        r8.add(createBoxText(diagnosisCode, 70));
        p.add(r8);

        JPanel r9 = leftRow();
        r9.setOpaque(false);
        r9.add(createDocText("(15) Chẩn đoán xác định: " + diagnosisText, false));
        p.add(r9);

        return p;
    }

    // Dựng dòng hành chính căn trái
    private JPanel leftRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 1));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    // Dựng chi phí mục phần đầu
    private JPanel buildCostSectionHeader() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel sec2 = createDocText("II. Phần chi phí khám bệnh, chữa bệnh:", true);
        sec2.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(sec2);

        JPanel r1 = leftRow();
        r1.setOpaque(false);
        r1.add(createDocText("Mã thẻ BHYT: ", false));
        r1.add(createBoxText(bhytCode, 170));
        r1.add(Box.createHorizontalStrut(10));
        r1.add(createDocText(bhytValidRange, false));
        r1.add(Box.createHorizontalStrut(25));
        r1.add(createDocText("Mức hưởng", false));
        r1.add(createBoxText(bhytPercent, 56));
        p.add(r1);
        return p;
    }

    private static class CostTableCustomView extends JComponent {
        private static final Font FONT_REGULAR = new Font("Times New Roman", Font.PLAIN, 12);
        private static final Font FONT_BOLD = new Font("Times New Roman", Font.BOLD, 12);
        private static final Font FONT_HEADER = new Font("Times New Roman", Font.BOLD, 11);
        private static final Font FONT_COL_NUM = new Font("Times New Roman", Font.PLAIN, 11);

        private final int[] colWidths = {220, 38, 28, 58, 58, 46, 68, 44, 68, 58, 64, 34, 76};
        private final int totalWidth = 860;
        private final int tier1H = 22;
        private final int tier2H = 48;
        private final int headerHeight = tier1H + tier2H;
        private final int colNumRowHeight = 18;
        private final int baseRowHeight = 24;
        private final List<CostRow> rows;
        private final List<List<String>> wrappedContents;
        private final int[] rowHeights;

        CostTableCustomView(List<CostRow> rows) {
            this.rows = rows != null ? rows : List.of();
            this.wrappedContents = new ArrayList<>(this.rows.size());
            this.rowHeights = new int[this.rows.size()];
            FontMetrics fmRegular = getFontMetrics(FONT_REGULAR);
            FontMetrics fmBold = getFontMetrics(FONT_BOLD);
            int bodyH = 0;
            if (this.rows.isEmpty()) {
                bodyH = baseRowHeight;
            } else {
                for (int i = 0; i < this.rows.size(); i++) {
                    CostRow r = this.rows.get(i);
                    int pad = r.indent() > 0 ? 12 : 4;
                    int maxW = Math.max(40, colWidths[0] - pad - 6);
                    List<String> lines = wrapText(r.content(), r.bold() ? fmBold : fmRegular, maxW);
                    wrappedContents.add(lines);
                    int h = Math.max(baseRowHeight, lines.size() * 15 + 8);
                    rowHeights[i] = h;
                    bodyH += h;
                }
            }
            int totalH = headerHeight + colNumRowHeight + bodyH + 1;
            setPreferredSize(new Dimension(totalWidth, totalH));
            setMinimumSize(new Dimension(totalWidth, totalH));
            setMaximumSize(new Dimension(totalWidth, totalH));
        }

        private static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
            if (text == null || text.isBlank()) return List.of("");
            List<String> lines = new ArrayList<>();
            String[] words = text.trim().split("\\s+");
            StringBuilder current = new StringBuilder();
            for (String word : words) {
                if (current.length() == 0) {
                    current.append(word);
                } else if (fm.stringWidth(current + " " + word) <= maxWidth) {
                    current.append(' ').append(word);
                } else {
                    lines.add(current.toString());
                    current.setLength(0);
                    current.append(word);
                }
            }
            if (current.length() > 0) lines.add(current.toString());
            return lines.isEmpty() ? List.of("") : lines;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, totalWidth, getHeight());
            g2.setColor(Color.BLACK);

            int[] colX = new int[colWidths.length + 1];
            for (int i = 0; i < colWidths.length; i++) colX[i + 1] = colX[i] + colWidths[i];

            String[] topTitles = {
                    "Nội dung", "Đơn\nvị\ntính", "Số\nlượng",
                    "Đơn giá\nBV\n(đồng)", "Đơn giá\nBH\n(đồng)",
                    "Tỷ lệ\nthanh\ntoán\ndịch vụ %", "Thành\ntiền\nBV\n(đồng)",
                    "Tỷ lệ\nBHYT\n%", "Thành\ntiền\nBH\n(đồng)"
            };
            for (int i = 0; i <= 8; i++) {
                g2.drawRect(colX[i], 0, colWidths[i], headerHeight);
                drawCenteredMultiLineText(g2, topTitles[i], colX[i], 0, colWidths[i], headerHeight, FONT_HEADER);
            }

            int sourceX = colX[9], sourceW = colX[13] - colX[9];
            g2.drawRect(sourceX, 0, sourceW, tier1H);
            drawCenteredMultiLineText(g2, "Nguồn thanh toán (đồng)", sourceX, 0, sourceW, tier1H, FONT_HEADER);

            String[] subTitles = {"Quỹ\nBHYT", "Người\nbệnh cùng\nchi trả", "Khác", "Người\nbệnh tự\ntrả"};
            for (int i = 0; i < 4; i++) {
                int cIdx = 9 + i;
                g2.drawRect(colX[cIdx], tier1H, colWidths[cIdx], tier2H);
                drawCenteredMultiLineText(g2, subTitles[i], colX[cIdx], tier1H, colWidths[cIdx], tier2H, FONT_HEADER);
            }

            int colNumY = headerHeight;
            g2.setFont(FONT_COL_NUM);
            for (int c = 0; c < colWidths.length; c++) {
                g2.drawRect(colX[c], colNumY, colWidths[c], colNumRowHeight);
                String numStr = "(" + (c + 1) + ")";
                FontMetrics fm = g2.getFontMetrics();
                int tw = fm.stringWidth(numStr);
                g2.drawString(numStr, colX[c] + (colWidths[c] - tw) / 2, colNumY + ((colNumRowHeight - fm.getHeight()) / 2) + fm.getAscent());
            }

            int curY = headerHeight + colNumRowHeight;
            Shape origClip = g2.getClip();
            if (rows.isEmpty()) {
                g2.setFont(FONT_REGULAR);
                for (int c = 0; c < colWidths.length; c++) g2.drawRect(colX[c], curY, colWidths[c], baseRowHeight);
                g2.drawString("(Chưa phát sinh chi phí)", colX[0] + 8, curY + 16);
                g2.dispose();
                return;
            }

            for (int rIdx = 0; rIdx < rows.size(); rIdx++) {
                CostRow row = rows.get(rIdx);
                int rHeight = rowHeights[rIdx];
                g2.setFont(row.bold() ? FONT_BOLD : FONT_REGULAR);
                String[] cells = {
                        row.content(), row.unit(), row.quantity(), row.unitPriceBv(), row.unitPriceBh(),
                        row.servicePayRate(), row.totalBv(), row.bhPayRate(), row.totalBh(),
                        row.bhytFundPaid(), row.patientCoPay(), row.otherPaid(), row.patientSelfPay()
                };
                for (int c = 0; c < colWidths.length; c++) {
                    g2.drawRect(colX[c], curY, colWidths[c], rHeight);
                    String val = cells[c];
                    if (val == null || val.isEmpty()) continue;
                    g2.setClip(colX[c] + 1, curY + 1, colWidths[c] - 2, rHeight - 2);
                    FontMetrics fm = g2.getFontMetrics();
                    if (c == 0) {
                        int pad = row.indent() > 0 ? 12 : 4;
                        List<String> lines = wrappedContents.get(rIdx);
                        int lineH = 15;
                        int blockH = lines.size() * lineH;
                        int startY = curY + (rHeight - blockH) / 2 + fm.getAscent() - 1;
                        for (int li = 0; li < lines.size(); li++) {
                            g2.drawString(lines.get(li), colX[c] + pad, startY + li * lineH);
                        }
                    } else {
                        int textY = curY + ((rHeight - fm.getHeight()) / 2) + fm.getAscent();
                        if (c == 1 || c == 2) {
                            g2.drawString(val, colX[c] + (colWidths[c] - fm.stringWidth(val)) / 2, textY);
                        } else {
                            g2.drawString(val, colX[c] + colWidths[c] - fm.stringWidth(val) - 4, textY);
                        }
                    }
                    g2.setClip(origClip);
                }
                curY += rHeight;
            }
            g2.dispose();
        }

        // Vẽ căn giữa nhiều dòng nội dung chữ
        private void drawCenteredMultiLineText(Graphics2D g2, String text, int x, int y, int w, int h, Font font) {
            Shape orig = g2.getClip();
            g2.setClip(x + 1, y + 1, w - 2, h - 2);
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            String[] lines = text.split("\n");
            int lineStep = Math.max(11, fm.getHeight() - 2);
            int totalH = lines.length * lineStep;
            int startY = y + (h - totalH) / 2 + fm.getAscent() - 1;
            for (int i = 0; i < lines.length; i++) {
                g2.drawString(lines[i], x + (w - fm.stringWidth(lines[i])) / 2, startY + i * lineStep);
            }
            g2.setClip(orig);
        }
    }

    // Xử lý nz
    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    // Định dạng
    private static String fmt(BigDecimal v) { return MONEY_FMT.format(nz(v)); }
    // Lấy giá trị an toàn
    private static String safe(String s) { return s == null ? "" : s.trim(); }

    // Tạo doc nội dung chữ
    private JLabel createDocText(String text, boolean isBold) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Times New Roman", isBold ? Font.BOLD : Font.PLAIN, 13));
        l.setForeground(Color.BLACK);
        return l;
    }

    // Tạo numbered hộp
    private JLabel createNumberedBox(String num) {
        JLabel l = new JLabel(num, SwingConstants.CENTER);
        l.setFont(new Font("Times New Roman", Font.BOLD, 13));
        l.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        l.setPreferredSize(new Dimension(38, 18));
        return l;
    }

    // Tạo hộp nội dung chữ
    private JLabel createBoxText(String text, int width) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Times New Roman", Font.BOLD, 12));
        l.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        l.setPreferredSize(new Dimension(width, 18));
        return l;
    }

    private static class CheckmarkIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 165, 70));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 11);
            g2.drawLine(x + 5, y + 11, x + 12, y + 2);
            g2.dispose();
        }
    }

    private static class BarcodeVectorIcon implements Icon {
        private final int width, height;
        BarcodeVectorIcon(int w, int h) { this.width = w; this.height = h; }
        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.BLACK);
            int[] barWidths = {2, 1, 3, 1, 2, 4, 1, 2, 1, 3, 2, 1, 4, 1, 2, 3, 1, 2, 4, 1, 2, 1, 3, 2, 1, 4, 2, 1, 3, 1, 2};
            int curX = x;
            for (int i = 0; i < barWidths.length && curX < x + width; i++) {
                int w = barWidths[i];
                if (i % 2 == 0) g2.fillRect(curX, y, Math.min(w, x + width - curX), height);
                curX += w;
            }
            g2.dispose();
        }
    }

    private static class ToolbarActionIcon implements Icon {
        enum Kind { PRINT, PDF, WORD }
        private final Kind kind;
        ToolbarActionIcon(Kind kind) { this.kind = kind; }
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (kind == Kind.PRINT) {
                g2.setColor(new Color(55, 72, 96));
                g2.drawRect(x + 4, y + 1, 10, 5);
                g2.fillRoundRect(x + 1, y + 5, 16, 8, 3, 3);
                g2.setColor(Color.WHITE);
                g2.fillRect(x + 4, y + 9, 10, 7);
                g2.setColor(new Color(55, 72, 96));
                g2.drawRect(x + 4, y + 9, 10, 7);
                g2.drawLine(x + 6, y + 12, x + 12, y + 12);
                g2.drawLine(x + 6, y + 14, x + 11, y + 14);
            } else {
                Color accent = kind == Kind.PDF ? new Color(190, 42, 42) : new Color(33, 94, 178);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(x + 2, y + 1, 14, 16, 3, 3);
                g2.setColor(accent);
                g2.drawRoundRect(x + 2, y + 1, 14, 16, 3, 3);
                g2.fillRect(x + 2, y + 9, 15, 7);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 7));
                String tag = kind == Kind.PDF ? "PDF" : "DOC";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(tag, x + 2 + (15 - fm.stringWidth(tag)) / 2, y + 15);
            }
            g2.dispose();
        }
    }
}
