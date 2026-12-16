package vn.clinicmanagement.desktop.modules.print.examination;

import vn.clinicmanagement.application.cls.DichVuYeuCauDuLieu;
import vn.clinicmanagement.application.cls.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.XetNghiemKetQuaDuLieu;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.print.examination.KetQuaXetNghiemPhieuTrang.LabResultRow;
import vn.clinicmanagement.desktop.modules.print.examination.KetQuaXetNghiemPhieuTrang.LabResultSlipData;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static vn.clinicmanagement.desktop.modules.print.examination.LamSangYeuCauPrintPreviewDesktop.safeStr;
import static vn.clinicmanagement.desktop.modules.print.examination.ToDieuTriBieuTuong.Kind.*;

/**
 * Màn hình xem trước & in Phiếu Kết Quả Xét Nghiệm (đồng bộ 100% bố cục với {@link LamSangYeuCauPrintPreviewDesktop}).
 */
public class KetQuaXetNghiemPrintPreviewDesktop extends JPanel {
    private static final DateTimeFormatter VIETNAMESE_TIME =
            DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy");
    private static final DateTimeFormatter SHORT_TIME =
            DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    // Tạo từ lượt khám các chỉ định
    public static LabResultSlipData fromVisitOrders(
            AdminPatientItem patient,
            List<DichVuYeuCauDuLieu> orders,
            String orderCode,
            String doctorName,
            String clinicName,
            String diagnosis) {
        String pCode = patient != null ? safeStr(patient.code) : "";
        String pName = patient != null ? safeStr(patient.name) : "";
        String pBirthYear = patient != null ? safeStr(patient.birthYear) : "";
        String pAge = patient != null ? safeStr(patient.queueAge) : "";
        String pGender = patient != null ? safeStr(patient.gender) : "";
        String requestType = patient != null && !safeStr(patient.requestType).isEmpty()
                ? patient.requestType.trim() : "Viện phí";
        boolean hasBhyt = requestType.toUpperCase(Locale.ROOT).contains("BH")
                || (patient != null && !safeStr(patient.bhytNumber).isEmpty());
        String pBhyt = hasBhyt && patient != null ? safeStr(patient.bhytNumber) : "";
        String subjectBadge = hasBhyt
                ? (patient != null && patient.bhytRate > 0 ? "BHYT " + patient.bhytRate + "%" : requestType)
                : "Viện phí";
        String pAddress = patient != null
                ? (!safeStr(patient.bannerAddress).isEmpty() ? patient.bannerAddress : safeStr(patient.address))
                : "";
        String pDept = !safeStr(clinicName).isEmpty() ? safeStr(clinicName)
                : (patient != null && !safeStr(patient.clinicRoomName).isEmpty() ? patient.clinicRoomName
                : (patient != null ? safeStr(patient.departmentName) : ""));
        String pDiag = !safeStr(diagnosis).isEmpty() ? safeStr(diagnosis)
                : (patient != null ? safeStr(patient.diagnosis) : "");
        String pMedRecord = patient != null ? safeStr(patient.medicalRecordCode) : "";
        String pInvoice = patient != null ? safeStr(patient.invoiceCode) : "";

        List<LabResultRow> rows = new ArrayList<>();
        LocalDateTime orderedAt = null;
        LocalDateTime returnedAt = null;
        StringBuilder conclusions = new StringBuilder();
        String resolvedCode = safeStr(orderCode);

        if (orders != null) {
            for (DichVuYeuCauDuLieu o : orders) {
                if (o == null || "DA_HUY".equalsIgnoreCase(safeStr(o.status()))) continue;
                if (resolvedCode.isEmpty() && o.orderId() > 0) resolvedCode = "XN-" + o.orderId();
                if (o.orderedAt() != null && (orderedAt == null || o.orderedAt().isBefore(orderedAt))) {
                    orderedAt = o.orderedAt();
                }
                LocalDateTime doneTime = o.returnedAt() != null ? o.returnedAt() : o.performedAt();
                if (doneTime != null && (returnedAt == null || doneTime.isAfter(returnedAt))) {
                    returnedAt = doneTime;
                }
                if (!safeStr(o.conclusion()).isEmpty()) {
                    if (!conclusions.isEmpty()) conclusions.append("; ");
                    conclusions.append(safeStr(o.conclusion()));
                }
                String group = !safeStr(o.serviceName()).isEmpty() ? safeStr(o.serviceName()) : safeStr(o.serviceCode());
                List<XetNghiemKetQuaDuLieu> details = o.testResults();
                if (details != null && !details.isEmpty()) {
                    for (XetNghiemKetQuaDuLieu line : details) {
                        String eval = safeStr(line.evaluation());
                        rows.add(new LabResultRow(
                                group,
                                safeStr(line.indicatorName()),
                                !safeStr(line.value()).isEmpty() ? safeStr(line.value()) : "(Chưa có kết quả)",
                                safeStr(line.unit()),
                                safeStr(line.referenceRange()),
                                eval,
                                isAbnormalText(eval)));
                    }
                } else {
                    String val = !safeStr(o.resultSummary()).isEmpty()
                            ? safeStr(o.resultSummary()) : "(Chưa trả kết quả)";
                    rows.add(new LabResultRow(group, group, val, "", "", safeStr(o.conclusion()), false));
                }
            }
        }

        return new LabResultSlipData(
                resolvedCode,
                pCode,
                pCode,
                pName,
                pBirthYear,
                pAge,
                pGender,
                pBhyt,
                subjectBadge,
                pAddress,
                pDept,
                safeStr(doctorName),
                pDiag,
                pMedRecord,
                pInvoice,
                orderedAt != null ? orderedAt.format(SHORT_TIME) : "",
                (returnedAt != null ? returnedAt : (orderedAt != null ? orderedAt : LocalDateTime.now())).format(VIETNAMESE_TIME),
                "",
                conclusions.toString(),
                rows);
    }

    // Tạo từ phieu xet nghiem
    public static LabResultSlipData fromPhieuXetNghiem(
            PhieuXetNghiem item,
            Map<Integer, List<ChiTietKetQuaXetNghiem>> detailsByOrder) {
        if (item == null) return null;
        String birthYear = item.birthDate() != null ? String.valueOf(item.birthDate().getYear()) : "";
        String age = item.birthDate() != null
                ? String.valueOf(Math.max(0, Period.between(item.birthDate(), LocalDate.now()).getYears()))
                : "";
        String subjectBadge = item.isBhyt()
                ? (item.bhytRate() > 0 ? "BHYT " + item.bhytRate() + "%" : "BHYT")
                : "Viện phí";
        String dept = !safeStr(item.roomName()).isEmpty() ? safeStr(item.roomName()) : safeStr(item.departmentName());

        List<PhieuXetNghiem.DongXetNghiem> tests = item.tests() != null && !item.tests().isEmpty()
                ? item.tests()
                : List.of(new PhieuXetNghiem.DongXetNghiem(
                item.orderId(), "", item.serviceName(), item.quantity(), item.specimenType(),
                item.note(), item.statusEnum(), item.resultText(), item.conclusionText(),
                item.resultAt(), item.performerName()));

        List<LabResultRow> rows = new ArrayList<>();
        String performer = safeStr(item.performerName());
        for (var t : tests) {
            if (performer.isEmpty() && !safeStr(t.performerName()).isEmpty()) performer = safeStr(t.performerName());
            List<ChiTietKetQuaXetNghiem> lines = detailsByOrder != null
                    ? detailsByOrder.getOrDefault(t.orderId(), List.of()) : List.of();
            String group = !safeStr(t.serviceName()).isEmpty() ? safeStr(t.serviceName()) : safeStr(item.testGroupName());
            if (lines.isEmpty()) {
                String val = !safeStr(t.resultText()).isEmpty() ? safeStr(t.resultText()) : "(Chưa có kết quả)";
                String note = !safeStr(t.conclusionText()).isEmpty() ? safeStr(t.conclusionText()) : safeStr(t.note());
                rows.add(new LabResultRow(group, group, val, "", "", note, false));
            } else {
                for (ChiTietKetQuaXetNghiem line : lines) {
                    String name = !safeStr(line.getTenChiSo()).isEmpty() ? safeStr(line.getTenChiSo()) : group;
                    String eval = safeStr(line.getDanhGia());
                    rows.add(new LabResultRow(
                            group,
                            name,
                            !safeStr(line.getGiaTri()).isEmpty() ? safeStr(line.getGiaTri()) : "(Chưa có kết quả)",
                            safeStr(line.getDonViDo()),
                            safeStr(line.getKhoangThamChieu()),
                            eval,
                            isAbnormalText(eval)));
                }
            }
        }

        LocalDateTime signDate = item.resultAt() != null ? item.resultAt()
                : (item.orderedAt() != null ? item.orderedAt() : LocalDateTime.now());

        return new LabResultSlipData(
                safeStr(item.orderCode()),
                safeStr(item.barcode()),
                safeStr(item.patientCode()),
                safeStr(item.patientName()),
                birthYear,
                age,
                safeStr(item.gender()),
                safeStr(item.bhytNumber()),
                subjectBadge,
                safeStr(item.address()),
                dept,
                safeStr(item.orderedByName()),
                safeStr(item.diagnosis()),
                "",
                "",
                item.orderedAt() != null ? item.orderedAt().format(SHORT_TIME) : "",
                signDate.format(VIETNAMESE_TIME),
                performer,
                safeStr(item.conclusionText()),
                rows);
    }

    // Kiểm tra xem có phải bất thường nội dung chữ
    private static boolean isAbnormalText(String eval) {
        String lower = safeStr(eval).toLowerCase(Locale.ROOT);
        if (lower.isEmpty() || lower.contains("bình thường") || lower.equals("normal")) return false;
        return lower.contains("cao") || lower.contains("thấp") || lower.contains("bất thường")
                || lower.contains("nguy hiểm") || lower.contains("dương tính") || lower.contains("high") || lower.contains("low");
    }

    private LabResultSlipData boundData;
    private KetQuaXetNghiemPhieuTrang document;
    private JPanel sidebar, toolbar, actions, holder, bottom;
    private JScrollPane scroll;
    private final Map<JButton, ToDieuTriBieuTuong.Kind> buttons = new LinkedHashMap<>();
    private double scale = 1;

    public KetQuaXetNghiemPrintPreviewDesktop(LabResultSlipData data) {
        bindData(data);
    }

    // Lấy bound dữ liệu
    public LabResultSlipData getBoundData() { return boundData; }

    // Lấy document
    public KetQuaXetNghiemPhieuTrang getDocument() { return document; }

    // Gắn kết dữ liệu
    public final void bindData(LabResultSlipData data) {
        boundData = data;
        removeAll();
        buttons.clear();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1586, 964));

        document = new KetQuaXetNghiemPhieuTrang(data);
        sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(new Color(250, 250, 250));
        sidebar.setBorder(new MatteBorder(0, 0, 0, 1, new Color(160, 160, 160)));
        sidebar.setName("labResult.sidebar");

        boolean available = data != null && data.rows() != null && !data.rows().isEmpty();

        ReferencePanel left = new ReferencePanel(198, 320);
        actions = left;
        left.place(label("In & Xuất phiếu", UngDungPhongChu.TO_DIEU_TRI_BANNER), 8, 7, 182, 24);
        JButton sidePrint = button("In Phiếu", PRINT, true);
        sidePrint.setEnabled(available);
        sidePrint.addActionListener(e -> printDocument());
        left.place(sidePrint, 9, 40, 178, 78);

        JButton pdf = button("Xuất PDF", PDF, true);
        pdf.setEnabled(available);
        pdf.addActionListener(e -> exportPdf());
        left.place(pdf, 9, 128, 178, 78);

        JButton closeBtn = button("Đóng", CANCEL, true);
        closeBtn.addActionListener(e -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            if (w instanceof KetQuaXetNghiemPrintPreviewHopThoai) w.dispose();
        });
        left.place(closeBtn, 9, 216, 178, 78);

        sidebar.add(left, BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);

        toolbar = buildToolbar();
        toolbar.setName("labResult.toolbar");

        holder = new JPanel(null) {
            // Trả về kích thước hiển thị mặc định
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(document.getPreferredSize().width + 48, document.getPreferredSize().height);
            }

            // Thực hiện bố cục
            @Override
            public void doLayout() {
                Dimension d = document.getPreferredSize();
                document.setBounds(Math.max(0, (getWidth() - d.width) / 2 - px(24)), 0, d.width, d.height);
            }
        };
        holder.setBackground(new Color(85, 85, 85));
        holder.add(document);

        scroll = new JScrollPane(holder);
        scroll.setName("labResult.scroll");
        scroll.setBorder(null);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scroll.getVerticalScrollBar().setUnitIncrement(24);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.add(toolbar, BorderLayout.NORTH);
        workspace.add(scroll);
        add(workspace);

        bottom = new JPanel();
        bottom.setBackground(new Color(0, 198, 211));
        add(bottom, BorderLayout.SOUTH);

        revalidate();
        repaint();
    }

    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        ReferencePanel bar = new ReferencePanel(1388, 68);
        bar.setOpaque(true);
        bar.setBackground(new Color(250, 250, 250));
        bar.setBorder(new MatteBorder(0, 0, 1, 0, Color.GRAY));

        boolean available = boundData != null && boundData.rows() != null && !boundData.rows().isEmpty();
        JButton print = button("In Tài Liệu", PRINT, false);
        print.addActionListener(e -> printDocument());
        print.setEnabled(available);
        bar.place(print, 1, 0, 96, 67);
        bar.place(divider(), 97, 0, 1, 68);

        JButton pdf = button("Xuất PDF", PDF, false);
        pdf.addActionListener(e -> exportPdf());
        pdf.setEnabled(available);
        bar.place(pdf, 99, 0, 96, 67);
        bar.place(divider(), 196, 0, 1, 68);

        LabResultSlipData d = boundData;
        String patient = d == null ? "" : safeStr(d.patientName()) + " | " + safeStr(d.patientCode())
                + " | " + safeStr(d.birthYear()) + " (" + safeStr(d.age()) + " tuổi) | " + safeStr(d.gender());
        bar.place(right(patient, true), 210, 0, 1096, 24);
        String secondLine = d == null ? "" : "Mã phiếu : " + safeStr(d.orderCode()) + " | " + document.subject();
        bar.place(right(secondLine, false), 210, 24, 1096, 22);
        bar.place(right(d == null ? "" : safeStr(d.address()), false), 210, 46, 1096, 20);
        bar.place(divider(), 1312, 0, 1, 68);

        JLabel badge = label("<html><center>"
                + (d == null ? "" : document.subject().startsWith("BHYT") ? document.subject().replace(" ", "<br>") : "Viện<br>phí")
                + "</center></html>", UngDungPhongChu.TO_DIEU_TRI_BANNER);
        badge.setForeground(Color.RED);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        bar.place(badge, 1314, 0, 74, 68);
        return bar;
    }

    // Thực hiện bố cục
    @Override
    public void doLayout() {
        scale = Math.max(.45, getWidth() / 1586.0);
        sidebar.setPreferredSize(new Dimension(px(198), 0));
        actions.setPreferredSize(new Dimension(0, px(320)));
        toolbar.setPreferredSize(new Dimension(0, px(68)));
        bottom.setPreferredSize(new Dimension(0, px(13)));
        scaleFonts(this);
        buttons.forEach((b, k) -> b.setIcon(new ToDieuTriBieuTuong(k, px(k == PRINT ? 32 : 36))));
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(px(19), 0));
        scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, px(17)));
        document.setDisplayScale(scale);
        super.doLayout();
    }

    // Xử lý px
    private int px(int n) { return Math.max(1, (int) Math.round(n * scale)); }

    // Tạo nút
    private JButton button(String text, ToDieuTriBieuTuong.Kind kind, boolean border) {
        JButton b = new JButton(text);
        buttons.put(b, kind);
        b.setIcon(new ToDieuTriBieuTuong(kind, 36));
        b.setFont(border ? UngDungPhongChu.TO_DIEU_TRI_BUTTON : UngDungPhongChu.TO_DIEU_TRI_TOOL);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setIconTextGap(2);
        b.setFocusPainted(false);
        b.setContentAreaFilled(border);
        b.setBackground(new Color(247, 247, 247));
        b.setBorder(border ? new LineBorder(new Color(0, 0, 160)) : new EmptyBorder(0, 0, 0, 0));
        return b;
    }

    // Xử lý scale fonts
    private void scaleFonts(Component c) {
        if (c instanceof JComponent jc) {
            Font f = (Font) jc.getClientProperty("labResult.font");
            if (f == null && jc.getFont() != null) {
                f = jc.getFont();
                jc.putClientProperty("labResult.font", f);
            }
            if (f != null) jc.setFont(f.deriveFont((float) (f.getSize2D() * scale)));
        }
        if (c instanceof Container ct) {
            for (Component child : ct.getComponents()) scaleFonts(child);
        }
    }

    // Xử lý divider
    private static JPanel divider() {
        JPanel p = new JPanel();
        p.setBackground(new Color(165, 165, 165));
        return p;
    }

    // Tạo nhãn
    private static JLabel label(String text, Font font) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        return l;
    }

    // Xử lý bên phải
    private static JLabel right(String text, boolean bold) {
        JLabel l = label(text, bold ? UngDungPhongChu.TO_DIEU_TRI_BANNER : UngDungPhongChu.TO_DIEU_TRI_TOOL);
        l.setForeground(new Color(135, 0, 0));
        l.setHorizontalAlignment(SwingConstants.RIGHT);
        return l;
    }

    // In document
    public void printDocument() {
        if (boundData == null || boundData.rows() == null || boundData.rows().isEmpty() || GraphicsEnvironment.isHeadless()) return;
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("PhieuKetQuaXetNghiem_" + safeStr(boundData.orderCode()));
        job.setPrintable(document, document.pageFormat());
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Không thể in phiếu kết quả xét nghiệm: " + ex.getMessage(),
                        "Lỗi in", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Xuất file PDF
    private void exportPdf() {
        if (boundData == null || boundData.rows() == null || boundData.rows().isEmpty() || GraphicsEnvironment.isHeadless()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Xuất phiếu kết quả xét nghiệm ra PDF");
        String fileTag = (!safeStr(boundData.orderCode()).isEmpty() ? safeStr(boundData.orderCode()) : safeStr(boundData.patientCode()))
                .replaceAll("[^a-zA-Z0-9_-]", "_");
        chooser.setSelectedFile(new java.io.File("PhieuKetQuaXetNghiem_" + fileTag + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path chosen = chooser.getSelectedFile().toPath();
        Path destination = chosen.toString().toLowerCase(Locale.ROOT).endsWith(".pdf") ? chosen : Path.of(chosen + ".pdf");
        if (Files.exists(destination)
                && JOptionPane.showConfirmDialog(this, "Thay thế tệp PDF đã tồn tại?", "Lưu PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        KetQuaXetNghiemPhieuTrang snapshot = document;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() throws Exception {
                int[] pages = java.util.stream.IntStream.range(0, snapshot.pageCount()).toArray();
                PhieuDangKyKhamPdf.write(snapshot, snapshot.pageCount(), destination, pages, snapshot.pageFormat());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    JOptionPane.showMessageDialog(KetQuaXetNghiemPrintPreviewDesktop.this,
                            "Đã lưu PDF: " + destination, "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KetQuaXetNghiemPrintPreviewDesktop.this,
                            "Không thể lưu PDF. Kiểm tra đường dẫn và thử lại.", "Lỗi xuất PDF", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static final class ReferencePanel extends JPanel {
        private final int width, height;
        private final Map<Component, Rectangle> positions = new LinkedHashMap<>();

        ReferencePanel(int w, int h) {
            super(null);
            width = w;
            height = h;
            setOpaque(false);
        }

        // Đặt vị trí
        void place(Component c, int x, int y, int w, int h) {
            positions.put(c, new Rectangle(x, y, w, h));
            add(c);
        }

        // Thực hiện bố cục
        @Override
        public void doLayout() {
            double sx = getWidth() / (double) width, sy = getHeight() / (double) height;
            positions.forEach((c, r) -> c.setBounds(
                    (int) Math.round(r.x * sx), (int) Math.round(r.y * sy),
                    (int) Math.round(r.width * sx), (int) Math.round(r.height * sy)));
        }
    }
}
