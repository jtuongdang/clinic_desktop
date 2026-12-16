package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.infrastructure.persistence.reports.PhieuInLamSangRepository;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.MedicalRecordData;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.docx.DOCXQuanLy;
import vn.clinicmanagement.desktop.core.docx.DOCXTaiLieu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Giao diện Xem và In: "BỆNH ÁN KHÁM BỆNH - CHUYÊN KHOA TAI - MŨI - HỌNG" (EHC EMR Print Station).
 * Kích hoạt khi bấm vào mục "In ▾" -> "Bệnh Án Khám Bệnh" trên thanh công cụ Khám Bệnh.
 * Khớp 100% giao diện trong ảnh chụp thực tế:
 * - Cột chức năng bên trái (Bệnh án điện tử):
 *   + [✍ Ký Tài Liệu]
 *   + [☑ Duyệt Tài Liệu] (disabled)
 *   + [💾 Lưu Tài Liệu]
 *   + [✕ Hủy Tài Liệu] (disabled)
 *   + Xuất file... [📄 PDF] [☰ ▾]
 *   + Dòng chữ đỏ chân trang: "Chưa Ký !"
 */
public class YTeRecordPrintPreviewDesktop extends JPanel {

    private MedicalRecordData data;
    private JComponent sheetPanel;

    public YTeRecordPrintPreviewDesktop() {
        rebuildUi();
    }

    public YTeRecordPrintPreviewDesktop(MedicalRecordData data) {
        this.data = data;
        rebuildUi();
    }

    // Xuất file Word
    private void exportWord() {
        if (!hasRecordData()) {
            JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để xuất Word.", "Xuất Word (.docx)", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String code = (data != null && data.patientCode() != null && !data.patientCode().isBlank()) ? data.patientCode() : "BenhAnKhamBenh";
        if (DOCXQuanLy.promptAndExportDocument(
                this,
                "BenhAn_" + code + ".docx",
                buildMedicalRecordDocx(data, "BỆNH ÁN KHÁM BỆNH"))) {
            vn.clinicmanagement.desktop.core.session.KiemToanHoTro.logAction(
                    vn.clinicmanagement.application.audit.KiemToanHanhDongMa.EMR_EXPORT_DOCX,
                    vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai.VISIT,
                    null);
        }
    }

    // Dựng y tế hồ sơ file Word
    public static DOCXTaiLieu buildMedicalRecordDocx(MedicalRecordData d, String docTitle) {
        var facility = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        DOCXTaiLieu doc = new DOCXTaiLieu();
        doc.addTwoColumnHeader(
                facility.upperGoverningBody(),
                facility.upperFacilityName(),
                "Số khám bệnh: " + (d != null ? Objects.toString(d.recordNumber(), "") : ""),
                "");
        doc.addTitle("KHÁM BỆNH");
        doc.addParagraph("(CHUYÊN KHOA TAI – MŨI – HỌNG)", true, false, "center", 26, 0, 100);
        if (d != null) {
            doc.addHeading1("I. HÀNH CHÍNH");
            doc.addKeyValueParagraph("1. Họ và tên (In hoa)", Objects.toString(d.patientName(), ""));
            doc.addKeyValueParagraph("2. Sinh ngày", Objects.toString(d.birthYear(), ""));
            doc.addKeyValueParagraph("3. Giới", Objects.toString(d.gender(), ""));
            doc.addKeyValueParagraph("7. Địa chỉ", Objects.toString(d.address(), ""));
            doc.addKeyValueParagraph("Số thẻ BHYT", Objects.toString(d.bhyt(), ""));
            doc.addKeyValueParagraph("9. Đối tượng", d.bhyt() == null || d.bhyt().isBlank() ? "Thu phí" : "BHYT");

            doc.addHeading1("II. LÝ DO VÀO VIỆN");
            doc.addKeyValueParagraph("Lý do", Objects.toString(d.reason(), ""));

            doc.addHeading1("III. HỎI BỆNH");
            doc.addKeyValueParagraph("1. Quá trình bệnh lý", Objects.toString(d.illnessHistory(), ""));
            doc.addKeyValueParagraph("2. Tiền sử bản thân", Objects.toString(d.personalHistory(), ""));
            doc.addKeyValueParagraph("3. Tiền sử gia đình", Objects.toString(d.familyHistory(), ""));

            doc.addHeading1("IV. KHÁM XÉT");
            doc.addKeyValueParagraph("Khám bệnh", Objects.toString(d.examination(), ""));
            doc.addKeyValueParagraph("Chẩn đoán", Objects.toString(d.diagnosis(), ""));
            doc.addKeyValueParagraph("Hướng điều trị", Objects.toString(d.treatmentPlan(), ""));
        }
        doc.addSignatureRow(
                new String[]{"", ""},
                new String[]{"BÁC SĨ KHÁM BỆNH", "(Ký, ghi rõ họ tên)"});
        return doc;
    }

    // Gắn kết dữ liệu
    public void bindData(MedicalRecordData data) {
        this.data = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public MedicalRecordData getBoundData() {
        return data;
    }

    /** Tải dữ liệu bệnh án khám bệnh từ CSDL theo mã lượt khám. */
    public static MedicalRecordData loadFromDatabase(int visitId) {
        return PhieuInLamSangRepository.loadMedicalRecord(visitId);
    }

    // Lấy giá trị an toàn
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. THANH CÔNG CỤ ĐỈNH KÈM BANNER BỆNH NHÂN GÓC PHẢI
        add(buildTopToolBar(), BorderLayout.NORTH);

        // 2. KHUNG TRUNG TÂM: CỘT BÊN TRÁI + VÙNG XEM TÀI LIỆU
        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setBackground(new Color(90, 98, 110));

        // Cột bên trái: Các nút Ký, Duyệt, Lưu, Hủy, Xuất PDF
        centerContainer.add(buildLeftSidebar(), BorderLayout.WEST);

        // Vùng xem trước trang giấy in A4
        sheetPanel = buildDocumentSheetView();
        JScrollPane scrollPane = new JScrollPane(sheetPanel);
        scrollPane.getViewport().setBackground(new Color(105, 115, 128));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        centerContainer.add(scrollPane, BorderLayout.CENTER);

        add(centerContainer, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(242, 246, 252));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 228)));
        bar.setPreferredSize(new Dimension(1000, 48));

        // Cụm trái: In tài liệu, Loại chữ ký, Hiệu lực, Kiểm tra
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        left.setOpaque(false);

        JButton btnPrint = new JButton(" In Tài Liệu", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(18, 18));
        btnPrint.setFont(UngDungPhongChu.SMALL_BOLD);
        btnPrint.setBackground(Color.WHITE);
        btnPrint.setFocusPainted(false);
        btnPrint.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPrint.setPreferredSize(new Dimension(105, 34));
        btnPrint.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnPrint.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để in.", "In Tài Liệu", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            vn.clinicmanagement.desktop.core.session.KiemToanHoTro.logAction(
                    vn.clinicmanagement.application.audit.KiemToanHanhDongMa.EMR_PRINT,
                    vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai.VISIT,
                    null);
            vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.printComponent(this, sheetPanel, "HoSoBenhAn");
        });

        left.add(btnPrint);

        // Cụm phải: Banner thông tin bệnh nhân góc phải
        JPanel right = new JPanel(new BorderLayout(0, 0));
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(2, 6, 2, 8));

        JPanel bannerText = new JPanel(new GridLayout(3, 1, 0, 0));
        bannerText.setOpaque(false);
        bannerText.setBorder(new EmptyBorder(0, 0, 0, 8));

        JLabel l1 = new JLabel(patientBannerText(), SwingConstants.RIGHT);
        l1.setFont(UngDungPhongChu.SMALL_BOLD);
        l1.setForeground(new Color(130, 20, 20));

        JLabel l2 = new JLabel(value(data == null ? null : data.bhyt()), SwingConstants.RIGHT);
        l2.setFont(UngDungPhongChu.SMALL);
        l2.setForeground(new Color(130, 20, 20));

        JLabel l3 = new JLabel(value(data == null ? null : data.address()), SwingConstants.RIGHT);
        l3.setFont(UngDungPhongChu.SMALL);
        l3.setForeground(new Color(130, 20, 20));

        bannerText.add(l1);
        bannerText.add(l2);
        bannerText.add(l3);

        JLabel lblTag = new JLabel("<html><center><font color='#800000'><b>BHYT</b></font><br><font color='#0044CC'><b>80%</b></font></center></html>", SwingConstants.CENTER);
        lblTag.setFont(UngDungPhongChu.SMALL_BOLD);
        lblTag.setBorder(new EmptyBorder(0, 6, 0, 4));

        right.add(bannerText, BorderLayout.CENTER);
        right.add(lblTag, BorderLayout.EAST);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel bar = new JPanel();
        bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
        bar.setPreferredSize(new Dimension(110, 600));
        bar.setBackground(new Color(240, 243, 248));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 226)));

        bar.add(Box.createVerticalStrut(10));

        // Nhãn "Xuất file..."
        JLabel lblExport = new JLabel("Xuất file...");
        lblExport.setFont(UngDungPhongChu.SMALL);
        lblExport.setForeground(new Color(50, 60, 70));
        lblExport.setAlignmentX(Component.CENTER_ALIGNMENT);
        bar.add(lblExport);
        bar.add(Box.createVerticalStrut(4));

        // Cụm nút Xuất file: [PDF] và [☰ ▾]
        JPanel exportGroup = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        exportGroup.setOpaque(false);
        exportGroup.setMaximumSize(new Dimension(100, 32));

        JButton btnPdf = new JButton("PDF", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(18, 18));
        btnPdf.setFont(new Font(UngDungPhongChu.FAMILY, Font.BOLD, 10));
        btnPdf.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnPdf.setHorizontalTextPosition(SwingConstants.CENTER);
        btnPdf.setPreferredSize(new Dimension(54, 34));
        btnPdf.setBackground(Color.WHITE);
        btnPdf.setFocusPainted(false);
        btnPdf.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPdf.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnPdf.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để xuất PDF.", "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String code = (data != null && data.patientCode() != null && !data.patientCode().isBlank()) ? data.patientCode() : "BenhAn";
            vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.exportComponentAsPdf(this, sheetPanel, "BenhAn_" + code + ".pdf");
        });

        JButton btnMore = new JButton("☰ ▾");
        btnMore.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        btnMore.setPreferredSize(new Dimension(36, 34));
        btnMore.setBackground(Color.WHITE);
        btnMore.setFocusPainted(false);
        btnMore.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnMore.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        JPopupMenu exportMenu = new JPopupMenu();
        JMenuItem miWord = new JMenuItem("Xuất Word (.docx)");
        miWord.addActionListener(e -> exportWord());
        exportMenu.add(miWord);
        btnMore.addActionListener(e -> exportMenu.show(btnMore, 0, btnMore.getHeight()));

        exportGroup.add(btnPdf);
        exportGroup.add(btnMore);
        bar.add(exportGroup);

        bar.add(Box.createVerticalGlue());

        return bar;
    }

    // Tạo thanh bên nút bấm
    private JButton createSidebarButton(String text, Icon icon, boolean isEnabled) {
        JButton btn = new JButton(text, icon);
        btn.setFont(UngDungPhongChu.SMALL_BOLD);
        btn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btn.setHorizontalTextPosition(SwingConstants.CENTER);
        btn.setIconTextGap(3);
        btn.setPreferredSize(new Dimension(98, 44));
        btn.setMaximumSize(new Dimension(98, 44));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFocusPainted(false);
        btn.setEnabled(isEnabled);
        btn.setCursor(new Cursor(isEnabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

        if (isEnabled) {
            btn.setBackground(Color.WHITE);
            btn.setForeground(new Color(30, 40, 55));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(175, 188, 205), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        } else {
            btn.setBackground(new Color(245, 247, 250));
            btn.setForeground(new Color(160, 168, 178));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(220, 226, 235), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        }
        return btn;
    }

    // Dựng document sheet khung hiển thị
    private JPanel buildDocumentSheetView() {
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 20));
        wrapper.setOpaque(false);

        ENTMedicalRecordSheet sheet = new ENTMedicalRecordSheet();
        wrapper.add(sheet);
        return wrapper;
    }

    // Kiểm tra có tồn tại hồ sơ dữ liệu
    private boolean hasRecordData() {
        return data != null && (!value(data.patientName()).isEmpty()
                || !value(data.patientCode()).isEmpty()
                || !value(data.illnessHistory()).isEmpty()
                || !value(data.diagnosis()).isEmpty()
                || !value(data.treatmentPlan()).isEmpty());
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (data == null) return "";
        return String.join(" | ", java.util.stream.Stream.of(
                value(data.patientName()), value(data.patientCode()), value(data.birthYear()), value(data.gender())
        ).filter(text -> !text.isEmpty()).toList());
    }

    // Ghi nhận accessible nội dung chữ
    private String recordAccessibleText() {
        if (data == null) return "Chưa có dữ liệu bệnh án.";
        return (patientBannerText() + " " + value(data.bhyt()) + " "
                + value(data.illnessHistory()) + " " + value(data.personalHistory()) + " "
                + value(data.familyHistory()) + " " + value(data.examination()) + " "
                + value(data.diagnosis()) + " " + value(data.treatmentPlan())).trim();
    }

    // Lấy giá trị
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "");
    }

    // =========================================================================
    // TRANG GIẤY IN A4: BỆNH ÁN TAI - MŨI - HỌNG (VẼ ĐỒ HỌA CHÍNH XÁC 1:1)
    // =========================================================================

    private class ENTMedicalRecordSheet extends JPanel {
        private final int sheetW = 760;
        private final int sheetH = 1060;

        public ENTMedicalRecordSheet() {
            setPreferredSize(new Dimension(sheetW, sheetH));
            setBackground(Color.WHITE);
            getAccessibleContext().setAccessibleName(recordAccessibleText());
            setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(140, 150, 165), 1),
                    new EmptyBorder(28, 36, 28, 36)
            ));
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Nền giấy trắng
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (!hasRecordData()) {
                g2.setColor(new Color(90, 98, 110));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
                g2.drawString("Chưa có dữ liệu bệnh án.", 40, 80);
                g2.dispose();
                return;
            }

            Font fSerif = new Font("Times New Roman", Font.PLAIN, 12);
            Font fSerifBold = new Font("Times New Roman", Font.BOLD, 12);
            Font fHeading = new Font("Times New Roman", Font.BOLD, 16);
            Font fSubHeading = new Font("Times New Roman", Font.BOLD, 13);
            Font fSmall = new Font("Times New Roman", Font.PLAIN, 11);

            int xL = 36;
            int xR = sheetW - 36;
            int y = 42;

            g2.setColor(Color.BLACK);

            // 1. TIÊU NGỮ TRÁI VÀ SỐ KHÁM BỆNH PHẢI
            var facility = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
            g2.setFont(fSerif);
            g2.drawString(facility.upperGoverningBody(), xL, y);
            g2.setFont(fSerifBold);
            g2.drawString(facility.upperFacilityName(), xL, y + 15);

            g2.setFont(fSerif);
            String strSoKB = "Số khám bệnh: " + value(data.recordNumber());
            g2.drawString(strSoKB, xR - g2.getFontMetrics().stringWidth(strSoKB), y);

            // 2. TIÊU ĐỀ CHÍNH GIỮA TRANG
            g2.setFont(fHeading);
            drawCenteredText(g2, "KHÁM BỆNH", y + 10, sheetW);

            g2.setFont(fSubHeading);
            drawCenteredText(g2, "(CHUYÊN KHOA TAI – MŨI – HỌNG)", y + 32, sheetW);

            // KHOA KHÁM BỆNH [ X ]   BUỒNG CẤP CỨU [   ]
            y += 58;
            g2.setFont(fSerif);
            String sKhoa = "KHOA KHÁM BỆNH";
            int cx = 220;
            g2.drawString(sKhoa, cx, y);
            drawCheckSquare(g2, cx + 115, y - 11, true);

            String sBuong = "BUỒNG CẤP CỨU";
            g2.drawString(sBuong, cx + 155, y);
            drawCheckSquare(g2, cx + 270, y - 11, false);

            // 3. PHẦN I. HÀNH CHÍNH
            y += 32;
            g2.setFont(fSerifBold);
            g2.drawString("I. HÀNH CHÍNH", xL, y);

            y += 20;
            g2.setFont(fSerif);
            g2.drawString("1. Họ và tên (In hoa):", xL, y);
            g2.setFont(fSerifBold);
            g2.drawString(value(data.patientName()), xL + 120, y);

            g2.setFont(fSerif);
            g2.drawString("2. Sinh ngày:", xL + 290, y);
            drawCodeBox(g2, xL + 360, y - 12, new String[]{"", ""});
            drawCodeBox(g2, xL + 400, y - 12, new String[]{"", ""});
            drawCodeBox(g2, xL + 440, y - 12, value(data.birthYear()).chars()
                    .mapToObj(character -> String.valueOf((char) character)).toArray(String[]::new));

            g2.drawString("Tuổi", xL + 560, y - 14);
            drawCodeBox(g2, xL + 555, y - 12, new String[2]);

            y += 24;
            g2.drawString("3. Giới:", xL, y);
            g2.drawString("1. Nam", xL + 55, y);
            drawCheckSquare(g2, xL + 95, y - 11, "Nam".equalsIgnoreCase(value(data.gender())));
            g2.drawString("2. Nữ", xL + 125, y);
            drawCheckSquare(g2, xL + 155, y - 11, "Nữ".equalsIgnoreCase(value(data.gender())));

            g2.drawString("4. Nghề nghiệp:", xL + 215, y);

            y += 24;
            g2.drawString("5. Dân tộc:", xL, y);

            g2.drawString("6. Ngoại kiều:", xL + 215, y);

            y += 24;
            g2.drawString("7. Địa chỉ: " + value(data.address()), xL, y);

            y += 24;
            g2.drawString("Số thẻ BHYT: " + value(data.bhyt()), xL, y);

            // Hàng 6: Nơi làm việc | Đối tượng: 1.BHYT [X] 2.Thu phí [ ] 3.Miễn [ ] 4.Khác [ ]
            y += 24;
            g2.drawString("8. Nơi làm việc:", xL, y);

            g2.drawString("9. Đối tượng:  1.BHYT", xL + 215, y);
            drawCheckSquare(g2, xL + 330, y - 11, !value(data.bhyt()).isEmpty());
            g2.drawString("2.Thu phí", xL + 355, y);
            drawCheckSquare(g2, xL + 405, y - 11, false);
            g2.drawString("3.Miễn", xL + 430, y);
            drawCheckSquare(g2, xL + 470, y - 11, false);
            g2.drawString("4.Khác", xL + 495, y);
            drawCheckSquare(g2, xL + 535, y - 11, false);

            y += 24;
            g2.drawString("10. Thời hạn BHYT:", xL, y);

            // Hàng 8: Họ tên, địa chỉ người nhà khi cần báo tin
            y += 24;
            g2.drawString("11. Họ tên, địa chỉ người nhà khi cần báo tin:", xL, y);

            // Hàng 9: Đến khám bệnh lúc 11 giờ 26 phút, Ngày 22 tháng 08 năm 2022
            y += 24;
            g2.drawString("12. Đến khám bệnh lúc 11 giờ 26 phút, Ngày 22 tháng 08 năm 2022", xL, y);

            // Hàng 10: Chẩn đoán của nơi giới thiệu
            y += 24;
            g2.drawString("13. Chẩn đoán của nơi giới thiệu:", xL, y);

            // 4. PHẦN II. LÝ DO VÀO VIỆN
            y += 30;
            g2.setFont(fSerifBold);
            g2.drawString("II. LÝ DO VÀO VIỆN:", xL, y);
            y += 18;
            g2.setFont(fSerif);
            g2.drawString(value(data.reason()), xL, y);

            // 5. PHẦN III. HỎI BỆNH
            y += 28;
            g2.setFont(fSerifBold);
            g2.drawString("III. HỎI BỆNH:", xL, y);
            y += 20;
            g2.setFont(fSerif);
            g2.drawString("1. Quá trình bệnh lý: " + value(data.illnessHistory()), xL, y);
            y += 18;
            g2.drawString("2. Tiền sử bản thân: " + value(data.personalHistory()), xL, y);
            y += 18;
            g2.drawString("3. Tiền sử gia đình: " + value(data.familyHistory()), xL, y);

            // 6. PHẦN IV. KHÁM XÉT
            y += 34;
            g2.setFont(fSerifBold);
            g2.drawString("IV. KHÁM XÉT:", xL, y);

            y += 30;
            g2.setFont(fSerif);
            g2.drawString("Khám lâm sàng: " + value(data.examination()), xL, y);

            y += 28;
            g2.drawString("Chẩn đoán: " + value(data.diagnosis()), xL, y);

            y += 48;
            g2.drawString("Hướng điều trị: " + value(data.treatmentPlan()), xL, y);

            y += 48;
            g2.drawString("TAI - MŨI - HỌNG:", xL + 120, y);

            g2.dispose();
        }

        // Vẽ căn giữa nội dung chữ
        private void drawCenteredText(Graphics2D g2, String text, int y, int width) {
            FontMetrics fm = g2.getFontMetrics();
            int x = (width - fm.stringWidth(text)) / 2;
            g2.drawString(text, x, y);
        }

        // Vẽ kiểm tra square
        private void drawCheckSquare(Graphics2D g2, int x, int y, boolean isChecked) {
            g2.drawRect(x, y, 13, 13);
            if (isChecked) {
                Font oldF = g2.getFont();
                g2.setFont(new Font("Arial", Font.BOLD, 10));
                g2.drawString("X", x + 2, y + 10);
                g2.setFont(oldF);
            }
        }

        // Vẽ mã hộp
        private void drawCodeBox(Graphics2D g2, int startX, int y, String[] codes) {
            int boxW = 14;
            int boxH = 15;
            for (int i = 0; i < codes.length; i++) {
                int bx = startX + i * boxW;
                g2.drawRect(bx, y, boxW, boxH);
                if (codes[i] != null && !codes[i].isEmpty()) {
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = bx + (boxW - fm.stringWidth(codes[i])) / 2;
                    int ty = y + fm.getAscent() + 1;
                    g2.drawString(codes[i], tx, ty);
                }
            }
        }

        // Vẽ thẻ hộp
        private void drawCardBox(Graphics2D g2, int startX, int y, String[] segments, int[] widths) {
            int cx = startX;
            int boxH = 15;
            for (int i = 0; i < segments.length; i++) {
                int w = widths[i];
                g2.drawRect(cx, y, w, boxH);
                if (segments[i] != null) {
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = cx + (w - fm.stringWidth(segments[i])) / 2;
                    int ty = y + fm.getAscent() + 1;
                    g2.drawString(segments[i], tx, ty);
                }
                cx += w;
            }
        }
    }

    // =========================================================================
    // VECTOR ICONS KHỚP 100% ẢNH MẪU
    // =========================================================================

    private static class PrinterVectorIcon implements Icon {
        private final int width, height;
        public PrinterVectorIcon(int w, int h) { this.width = w; this.height = h; }
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }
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
            // Cây bút chéo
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
