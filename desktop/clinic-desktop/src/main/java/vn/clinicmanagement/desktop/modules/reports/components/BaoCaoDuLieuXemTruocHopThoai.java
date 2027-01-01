package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.baocao.BaoCaoXemTruocRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;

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

    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final BaoCaoMau baoCaoThanhVien;
    private final JTextField txtBaoCaoDuLieuTu = new JTextField(LocalDate.now().minusDays(30).format(NGAY_DINH_DANG), 10);
    private final JTextField txtBaoCaoDuLieuDen = new JTextField(LocalDate.now().format(NGAY_DINH_DANG), 10);
    private final JLabel lblBaoCaoDuLieuDangTaiDuLieu = new JLabel("Đang tải dữ liệu...");
    private final DefaultTableModel moHinhThanhVien = new DefaultTableModel() {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tblBaoCaoDuLieu = new JTable(moHinhThanhVien);

    public BaoCaoDuLieuXemTruocHopThoai(Window owner, BaoCaoMau report) {
        super(owner, "Dữ Liệu Báo Cáo: " + report.ten(), ModalityType.APPLICATION_MODAL);
        this.baoCaoThanhVien = report;
        initUI();
        loadBaoCaoXemTruocDuLieu();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setSize(980, 620);
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(Color.WHITE);

        JPanel pnlBaoCaoDuLieuTren = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        pnlBaoCaoDuLieuTren.setBackground(new Color(246, 248, 252));
        pnlBaoCaoDuLieuTren.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        JLabel lblBaoCaoDuLieuTieuDe = new JLabel(baoCaoThanhVien.ten() + (baoCaoThanhVien.maBaoCao().isBlank() ? "" : " (ID: " + baoCaoThanhVien.maBaoCao() + ")"));
        lblBaoCaoDuLieuTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        lblBaoCaoDuLieuTieuDe.setForeground(new Color(20, 75, 145));

        JButton btnBaoCaoDuLieuXemDuLieu = new JButton("Xem Dữ Liệu");
        btnBaoCaoDuLieuXemDuLieu.setFont(UngDungPhongChu.NHO_DAM);
        btnBaoCaoDuLieuXemDuLieu.addActionListener(e -> loadBaoCaoXemTruocDuLieu());

        JButton btnBaoCaoDuLieuXuatExcelCSV = new JButton("Xuất CSV");
        btnBaoCaoDuLieuXuatExcelCSV.setFont(UngDungPhongChu.NHO_DAM);
        btnBaoCaoDuLieuXuatExcelCSV.setForeground(new Color(20, 120, 55));
        btnBaoCaoDuLieuXuatExcelCSV.addActionListener(e -> issueBaoCaoXemTruocCsv());

        pnlBaoCaoDuLieuTren.add(lblBaoCaoDuLieuTieuDe);
        pnlBaoCaoDuLieuTren.add(new JLabel("   Từ ngày:"));
        pnlBaoCaoDuLieuTren.add(txtBaoCaoDuLieuTu);
        pnlBaoCaoDuLieuTren.add(new JLabel("Đến ngày:"));
        pnlBaoCaoDuLieuTren.add(txtBaoCaoDuLieuDen);
        pnlBaoCaoDuLieuTren.add(btnBaoCaoDuLieuXemDuLieu);
        JButton btnBaoCaoDuLieuXuatExcel = new JButton("Xuất Excel");
        btnBaoCaoDuLieuXuatExcel.setFont(UngDungPhongChu.NHO_DAM);
        btnBaoCaoDuLieuXuatExcel.setForeground(new Color(20, 120, 55));
        btnBaoCaoDuLieuXuatExcel.addActionListener(e -> vn.clinicmanagement.desktop.core.print.PhieuInUi.exportTableAsExcel(this, tblBaoCaoDuLieu,
                baoCaoThanhVien.ten(), "Từ ngày " + txtBaoCaoDuLieuTu.getText().trim() + " đến ngày " + txtBaoCaoDuLieuDen.getText().trim(), baoCaoThanhVien.ten()));
        pnlBaoCaoDuLieuTren.add(btnBaoCaoDuLieuXuatExcel);
        pnlBaoCaoDuLieuTren.add(btnBaoCaoDuLieuXuatExcelCSV);
        add(pnlBaoCaoDuLieuTren, BorderLayout.NORTH);

        tblBaoCaoDuLieu.setRowHeight(24);
        tblBaoCaoDuLieu.setFont(UngDungPhongChu.THAN);
        tblBaoCaoDuLieu.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblBaoCaoDuLieu.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        add(new JScrollPane(tblBaoCaoDuLieu), BorderLayout.CENTER);

        JPanel pnlBaoCaoDuLieuDuoi = new JPanel(new BorderLayout());
        pnlBaoCaoDuLieuDuoi.setBackground(Color.WHITE);
        pnlBaoCaoDuLieuDuoi.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 228)),
                new EmptyBorder(6, 12, 6, 12)));
        lblBaoCaoDuLieuDangTaiDuLieu.setFont(UngDungPhongChu.NHO);
        pnlBaoCaoDuLieuDuoi.add(lblBaoCaoDuLieuDangTaiDuLieu, BorderLayout.WEST);

        JButton btnBaoCaoDuLieuDong = new JButton("Đóng");
        btnBaoCaoDuLieuDong.setFont(UngDungPhongChu.NHO);
        btnBaoCaoDuLieuDong.addActionListener(e -> dispose());
        pnlBaoCaoDuLieuDuoi.add(btnBaoCaoDuLieuDong, BorderLayout.EAST);
        add(pnlBaoCaoDuLieuDuoi, BorderLayout.SOUTH);
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    private void loadBaoCaoXemTruocDuLieu() {
        LocalDate tuNgay;
        LocalDate denNgay;
        try {
            tuNgay = LocalDate.parse(txtBaoCaoDuLieuTu.getText().trim(), NGAY_DINH_DANG);
            denNgay = LocalDate.parse(txtBaoCaoDuLieuDen.getText().trim(), NGAY_DINH_DANG);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ngày phải có định dạng yyyy-MM-dd.", "Lỗi định dạng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        lblBaoCaoDuLieuDangTaiDuLieu.setText("Đang truy vấn CSDL...");

        new SwingWorker<Void, Void>() {
            private String[] cacCotThanhVien = {};
            private java.util.List<Object[]> cacDongThanhVien = new java.util.ArrayList<>();
            private String loiThanhVien;

            @Override protected Void doInBackground() {
                try {
                    var duLieu = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getBaoCaoXemTruocHandler()).getDuLieuXemTruoc(baoCaoThanhVien, tuNgay, denNgay);
                    cacCotThanhVien = duLieu.columns();
                    cacDongThanhVien = duLieu.rows();
                } catch (Exception ex) {
                    loiThanhVien = ex.getMessage();
                }
                return null;
            }

            @Override protected void done() {
                if (loiThanhVien != null) {
                    lblBaoCaoDuLieuDangTaiDuLieu.setText("Lỗi truy vấn: " + loiThanhVien);
                    return;
                }
                moHinhThanhVien.setDataVector(cacDongThanhVien.toArray(new Object[0][]), cacCotThanhVien);
                lblBaoCaoDuLieuDangTaiDuLieu.setText("Tổng số dòng từ CSDL: " + cacDongThanhVien.size());
            }
        }.execute();
    }

    // Xuất file CSV
    private void issueBaoCaoXemTruocCsv() {
        if (moHinhThanhVien.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Không có dữ liệu để xuất.", "Xuất Báo Cáo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser fchBaoCaoDuLieuBoChon = new JFileChooser();
        fchBaoCaoDuLieuBoChon.setSelectedFile(new File("baocao-" + baoCaoThanhVien.maBaoCao() + ".csv"));
        if (fchBaoCaoDuLieuBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (var w = Files.newBufferedWriter(fchBaoCaoDuLieuBoChon.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            w.write('\ufeff');
            for (int c = 0; c < moHinhThanhVien.getColumnCount(); c++) {
                if (c > 0) w.write(',');
                w.write(csvCell(moHinhThanhVien.getColumnName(c)));
            }
            w.newLine();
            for (int r = 0; r < moHinhThanhVien.getRowCount(); r++) {
                for (int c = 0; c < moHinhThanhVien.getColumnCount(); c++) {
                    if (c > 0) w.write(',');
                    w.write(csvCell(Objects.toString(moHinhThanhVien.getValueAt(r, c), "")));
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
