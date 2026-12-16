package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.infrastructure.persistence.reports.BaoCaoXemTruocRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.application.reports.BaoCaoMau;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Hộp thoại xem trước & xuất dữ liệu báo cáo thật từ SQL Server
 * cho các mẫu trong Danh Sách Báo Cáo.
 */
public class BaoCaoDuLieuXemTruocHopThoai extends JDialog {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final BaoCaoMau report;
    private final JTextField txtFrom = new JTextField(LocalDate.now().minusDays(30).format(DATE_FMT), 10);
    private final JTextField txtTo = new JTextField(LocalDate.now().format(DATE_FMT), 10);
    private final JLabel lblCount = new JLabel("Đang tải dữ liệu...");
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);

    public BaoCaoDuLieuXemTruocHopThoai(Window owner, BaoCaoMau report) {
        super(owner, "Dữ Liệu Báo Cáo: " + report.name(), ModalityType.APPLICATION_MODAL);
        this.report = report;
        initUI();
        loadData();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setSize(980, 620);
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(Color.WHITE);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        top.setBackground(new Color(246, 248, 252));
        top.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        JLabel title = new JLabel(report.name() + (report.reportId().isBlank() ? "" : " (ID: " + report.reportId() + ")"));
        title.setFont(UngDungPhongChu.BODY_BOLD);
        title.setForeground(new Color(20, 75, 145));

        JButton btnReload = new JButton("Xem Dữ Liệu");
        btnReload.setFont(UngDungPhongChu.SMALL_BOLD);
        btnReload.addActionListener(e -> loadData());

        JButton btnExport = new JButton("Xuất Excel / CSV");
        btnExport.setFont(UngDungPhongChu.SMALL_BOLD);
        btnExport.setForeground(new Color(20, 120, 55));
        btnExport.addActionListener(e -> exportCsv());

        top.add(title);
        top.add(new JLabel("   Từ ngày:"));
        top.add(txtFrom);
        top.add(new JLabel("Đến ngày:"));
        top.add(txtTo);
        top.add(btnReload);
        top.add(btnExport);
        add(top, BorderLayout.NORTH);

        table.setRowHeight(24);
        table.setFont(UngDungPhongChu.BODY);
        table.getTableHeader().setFont(UngDungPhongChu.BODY_BOLD);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 228)),
                new EmptyBorder(6, 12, 6, 12)));
        lblCount.setFont(UngDungPhongChu.SMALL);
        bottom.add(lblCount, BorderLayout.WEST);

        JButton btnClose = new JButton("Đóng");
        btnClose.setFont(UngDungPhongChu.SMALL);
        btnClose.addActionListener(e -> dispose());
        bottom.add(btnClose, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    private void loadData() {
        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = LocalDate.parse(txtFrom.getText().trim(), DATE_FMT);
            toDate = LocalDate.parse(txtTo.getText().trim(), DATE_FMT);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ngày phải có định dạng yyyy-MM-dd.", "Lỗi định dạng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        lblCount.setText("Đang truy vấn CSDL...");

        new SwingWorker<Void, Void>() {
            private String[] columns = {};
            private java.util.List<Object[]> rows = new java.util.ArrayList<>();
            private String error;

            @Override protected Void doInBackground() {
                try {
                    var data = BaoCaoXemTruocRepository.load(report, fromDate, toDate);
                    columns = data.columns();
                    rows = data.rows();
                } catch (Exception ex) {
                    error = ex.getMessage();
                }
                return null;
            }

            @Override protected void done() {
                if (error != null) {
                    lblCount.setText("Lỗi truy vấn: " + error);
                    return;
                }
                model.setDataVector(rows.toArray(new Object[0][]), columns);
                lblCount.setText("Tổng số dòng từ CSDL: " + rows.size());
            }
        }.execute();
    }

    // Xuất file CSV
    private void exportCsv() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có dữ liệu để xuất.", "Xuất Báo Cáo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("baocao-" + report.reportId() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (var w = Files.newBufferedWriter(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            w.write('\ufeff');
            for (int c = 0; c < model.getColumnCount(); c++) {
                if (c > 0) w.write(',');
                w.write(csvCell(model.getColumnName(c)));
            }
            w.newLine();
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    if (c > 0) w.write(',');
                    w.write(csvCell(Objects.toString(model.getValueAt(r, c), "")));
                }
                w.newLine();
            }
            JOptionPane.showMessageDialog(this, "Đã xuất báo cáo thành công!", "Xuất Báo Cáo", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không thể xuất file: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xử lý file CSV ô
    private static String csvCell(String v) {
        if (v.startsWith("=") || v.startsWith("+") || v.startsWith("-") || v.startsWith("@")) v = "'" + v;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
