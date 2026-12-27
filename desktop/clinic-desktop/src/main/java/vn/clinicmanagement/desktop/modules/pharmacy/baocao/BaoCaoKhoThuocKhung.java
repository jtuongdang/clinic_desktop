package vn.clinicmanagement.desktop.modules.pharmacy.baocao;

import vn.clinicmanagement.application.inventory.handler.BaoCaoNhaThuocHandler;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonOptions;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Màn hình xem trước, in và xuất CSV cho các báo cáo phân hệ Nhà Thuốc. */
public final class BaoCaoKhoThuocKhung extends JPanel {

    private static final DateTimeFormatter KHOANG_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("ADMIN", "PHARMACIST", "WAREHOUSE_MANAGER");

    private final INhaThuocBaoCaoRepository baoCaoDoc;
    private final LoaiBaoCao loaiBaoCao;
    private final Integer maKhoThanhVien;
    private final LocalDateTime tuThanhVien;
    private final LocalDateTime denThanhVien;
    private final XuatNhapTonOptions tuyChonXuatNhapTon;

    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblNhaThuocBaoCaoKhoThuoc;
    private final JLabel lblNhaThuocBaoCaoKhoThuocTongHop;
    private final JLabel lblNhaThuocBaoCaoKhoThuocTrangThai;

    public BaoCaoKhoThuocKhung(
            INhaThuocBaoCaoRepository reportRead,
            LoaiBaoCao reportType,
            Integer warehouseId,
            LocalDateTime from,
            LocalDateTime to
    ) {
        this(reportRead, reportType, warehouseId, from, to, null);
    }

    public BaoCaoKhoThuocKhung(
            INhaThuocBaoCaoRepository reportRead,
            LoaiBaoCao reportType,
            Integer warehouseId,
            LocalDateTime from,
            LocalDateTime to,
            XuatNhapTonOptions xuatNhapTonOptions
    ) {
        this.baoCaoDoc = reportRead;
        this.loaiBaoCao = Objects.requireNonNull(reportType, "reportType");
        this.maKhoThanhVien = warehouseId;
        this.tuThanhVien = Objects.requireNonNull(from, "from");
        this.denThanhVien = Objects.requireNonNull(to, "to");
        this.tuyChonXuatNhapTon = xuatNhapTonOptions;

        setLayout(new BorderLayout(0, 8));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(10, 12, 10, 12));
        setPreferredSize(new Dimension(1120, 640));

        // Header
        JPanel pnlNhaThuocBaoCaoKhoThuocTieuDe = new JPanel(new BorderLayout(0, 4));
        pnlNhaThuocBaoCaoKhoThuocTieuDe.setOpaque(false);

        JLabel lblNhaThuocBaoCaoKhoThuocTieuDe = new JLabel(reportType.title().toUpperCase(Locale.ROOT));
        lblNhaThuocBaoCaoKhoThuocTieuDe.setFont(UngDungPhongChu.THAN_DAM.deriveFont(16f));
        lblNhaThuocBaoCaoKhoThuocTieuDe.setForeground(new Color(10, 86, 179));

        JLabel lblNhaThuocBaoCaoKhoThuocThoiGianTu = new JLabel("Thời gian: Từ " + from.format(KHOANG_DINH_DANG) + " đến " + to.format(KHOANG_DINH_DANG));
        lblNhaThuocBaoCaoKhoThuocThoiGianTu.setFont(UngDungPhongChu.THAN);
        lblNhaThuocBaoCaoKhoThuocThoiGianTu.setForeground(new Color(65, 80, 96));

        JPanel pnlNhaThuocBaoCaoKhoThuocTieuDe2 = new JPanel();
        pnlNhaThuocBaoCaoKhoThuocTieuDe2.setLayout(new BoxLayout(pnlNhaThuocBaoCaoKhoThuocTieuDe2, BoxLayout.Y_AXIS));
        pnlNhaThuocBaoCaoKhoThuocTieuDe2.setOpaque(false);
        pnlNhaThuocBaoCaoKhoThuocTieuDe2.add(lblNhaThuocBaoCaoKhoThuocTieuDe);
        pnlNhaThuocBaoCaoKhoThuocTieuDe2.add(lblNhaThuocBaoCaoKhoThuocThoiGianTu);
        pnlNhaThuocBaoCaoKhoThuocTieuDe.add(pnlNhaThuocBaoCaoKhoThuocTieuDe2, BorderLayout.WEST);

        JPanel pnlNhaThuocBaoCaoKhoThuocHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlNhaThuocBaoCaoKhoThuocHanhDong.setOpaque(false);
        JButton btnNhaThuocBaoCaoKhoThuocTaiLai = createActionButton("Tải lại");
        JButton btnNhaThuocBaoCaoKhoThuocInBaoCao = createActionButton("In Báo Cáo");
        JButton btnNhaThuocBaoCaoKhoThuocXuatCSV = createActionButton("Xuất CSV");
        btnNhaThuocBaoCaoKhoThuocTaiLai.addActionListener(e -> loadNhaThuocBaoCaoKho());
        btnNhaThuocBaoCaoKhoThuocInBaoCao.addActionListener(e -> printNhaThuocBaoCaoKho());
        btnNhaThuocBaoCaoKhoThuocXuatCSV.addActionListener(e -> issueNhaThuocBaoCaoKhoCsv());
        pnlNhaThuocBaoCaoKhoThuocHanhDong.add(btnNhaThuocBaoCaoKhoThuocTaiLai);
        pnlNhaThuocBaoCaoKhoThuocHanhDong.add(btnNhaThuocBaoCaoKhoThuocInBaoCao);
        pnlNhaThuocBaoCaoKhoThuocHanhDong.add(btnNhaThuocBaoCaoKhoThuocXuatCSV);
        pnlNhaThuocBaoCaoKhoThuocTieuDe.add(pnlNhaThuocBaoCaoKhoThuocHanhDong, BorderLayout.EAST);

        add(pnlNhaThuocBaoCaoKhoThuocTieuDe, BorderLayout.NORTH);

        // Table
        moHinhThanhVien = new DefaultTableModel() {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblNhaThuocBaoCaoKhoThuoc = new JTable(moHinhThanhVien);
        tblNhaThuocBaoCaoKhoThuoc.setFont(UngDungPhongChu.THAN);
        tblNhaThuocBaoCaoKhoThuoc.setRowHeight(24);
        tblNhaThuocBaoCaoKhoThuoc.setAutoCreateRowSorter(true);
        tblNhaThuocBaoCaoKhoThuoc.setGridColor(new Color(224, 230, 236));
        tblNhaThuocBaoCaoKhoThuoc.setSelectionBackground(new Color(214, 234, 255));
        tblNhaThuocBaoCaoKhoThuoc.setSelectionForeground(Color.BLACK);
        tblNhaThuocBaoCaoKhoThuoc.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblNhaThuocBaoCaoKhoThuoc.getTableHeader().setBackground(new Color(238, 243, 249));
        tblNhaThuocBaoCaoKhoThuoc.setDefaultRenderer(Object.class, new NumberAwareRenderer());

        JScrollPane scrNhaThuocBaoCaoKhoThuocCuon = new JScrollPane(tblNhaThuocBaoCaoKhoThuoc);
        scrNhaThuocBaoCaoKhoThuocCuon.setBorder(new LineBorder(new Color(189, 202, 215)));
        add(scrNhaThuocBaoCaoKhoThuocCuon, BorderLayout.CENTER);

        // Footer
        JPanel pnlNhaThuocBaoCaoKhoThuocChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlNhaThuocBaoCaoKhoThuocChanTrang.setOpaque(false);
        pnlNhaThuocBaoCaoKhoThuocChanTrang.setBorder(new EmptyBorder(4, 2, 0, 2));
        lblNhaThuocBaoCaoKhoThuocTrangThai = new JLabel("Đang tải dữ liệu...");
        lblNhaThuocBaoCaoKhoThuocTrangThai.setFont(UngDungPhongChu.THAN);
        lblNhaThuocBaoCaoKhoThuocTrangThai.setForeground(new Color(75, 90, 106));
        lblNhaThuocBaoCaoKhoThuocTongHop = new JLabel("");
        lblNhaThuocBaoCaoKhoThuocTongHop.setFont(UngDungPhongChu.THAN_DAM);
        lblNhaThuocBaoCaoKhoThuocTongHop.setForeground(new Color(10, 86, 179));
        pnlNhaThuocBaoCaoKhoThuocChanTrang.add(lblNhaThuocBaoCaoKhoThuocTrangThai, BorderLayout.WEST);
        pnlNhaThuocBaoCaoKhoThuocChanTrang.add(lblNhaThuocBaoCaoKhoThuocTongHop, BorderLayout.EAST);
        add(pnlNhaThuocBaoCaoKhoThuocChanTrang, BorderLayout.SOUTH);

        loadNhaThuocBaoCaoKho();
    }

    // Lấy bảng
    public JTable getTable() {
        return tblNhaThuocBaoCaoKhoThuoc;
    }

    // Lấy lbl tóm tắt
    public JLabel getLblSummary() {
        return lblNhaThuocBaoCaoKhoThuocTongHop;
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    public void loadNhaThuocBaoCaoKho() {
        var auth = KhamBenhPhienNguCanh.current();
        if (baoCaoDoc == null || auth == null || !DUOC_PHEP_CAC_VAI_TRO.contains(auth.maVaiTro())) {
            lblNhaThuocBaoCaoKhoThuocTrangThai.setText("Cần phiên đăng nhập có quyền kho để tải dữ liệu báo cáo.");
            return;
        }
        lblNhaThuocBaoCaoKhoThuocTrangThai.setText("Đang tải dữ liệu từ CSDL...");
        lblNhaThuocBaoCaoKhoThuocTongHop.setText("");
        new SwingWorker<BaoCaoKetQua, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected BaoCaoKetQua doInBackground() {
                if (loaiBaoCao == LoaiBaoCao.XUAT_NHAP_TON && tuyChonXuatNhapTon != null) {
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(baoCaoDoc)).getBaoCaoXuatNhapTon(auth.idCoSo(), maKhoThanhVien, tuThanhVien, denThanhVien, tuyChonXuatNhapTon);
                }
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(baoCaoDoc)).getBaoCaoNhaThuoc(loaiBaoCao, auth.idCoSo(), maKhoThanhVien, tuThanhVien, denThanhVien);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                var hienTai = KhamBenhPhienNguCanh.current();
                if (hienTai == null || !hienTai.idPhien().equals(auth.idPhien())) {
                    lblNhaThuocBaoCaoKhoThuocTrangThai.setText("Phiên làm việc đã thay đổi.");
                    return;
                }
                try {
                    BaoCaoKetQua ketQua = get();
                    moHinhThanhVien.setRowCount(0);
                    moHinhThanhVien.setColumnIdentifiers(ketQua.cacCot().toArray());
                    for (var dong : ketQua.cacDong()) {
                        moHinhThanhVien.addRow(dong.toArray());
                    }
                    lblNhaThuocBaoCaoKhoThuocTrangThai.setText("Đã tải xong (" + ketQua.cacDong().size() + " dòng).");
                    lblNhaThuocBaoCaoKhoThuocTongHop.setText(ketQua.tomTatDangChu());
                } catch (Exception ex) {
                    lblNhaThuocBaoCaoKhoThuocTrangThai.setText("Không thể tải dữ liệu báo cáo: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // In báo cáo
    private void printNhaThuocBaoCaoKho() {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        try {
            boolean daXong = vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.InBangKhoNhaThuoc.printBangKhoNhaThuoc(
                    tblNhaThuocBaoCaoKhoThuoc, loaiBaoCao.title(), "Trang {0}");
            lblNhaThuocBaoCaoKhoThuocTrangThai.setText(daXong ? "Đã gửi lệnh in." : "Đã hủy lệnh in.");
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Không thể in báo cáo: " + ex.getMessage(), "Lỗi In", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xuất file CSV
    private void issueNhaThuocBaoCaoKhoCsv() {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        JFileChooser fchNhaThuocBaoCaoKhoThuocBoChon = new JFileChooser();
        fchNhaThuocBaoCaoKhoThuocBoChon.setSelectedFile(new File(loaiBaoCao.name().toLowerCase(Locale.ROOT) + ".csv"));
        if (fchNhaThuocBaoCaoKhoThuocBoChon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (var boGhi = Files.newBufferedWriter(fchNhaThuocBaoCaoKhoThuocBoChon.getSelectedFile().toPath(), StandardCharsets.UTF_8)) {
            boGhi.write('\ufeff');
            for (int dong = -1; dong < tblNhaThuocBaoCaoKhoThuoc.getRowCount(); dong++) {
                for (int col = 0; col < tblNhaThuocBaoCaoKhoThuoc.getColumnCount(); col++) {
                    if (col > 0) {
                        boGhi.write(',');
                    }
                    String giaTri = Objects.toString(
                            dong < 0 ? tblNhaThuocBaoCaoKhoThuoc.getColumnModel().getColumn(col).getHeaderValue() : tblNhaThuocBaoCaoKhoThuoc.getValueAt(dong, col),
                            ""
                    );
                    if (giaTri.startsWith("=") || giaTri.startsWith("+") || giaTri.startsWith("-") || giaTri.startsWith("@")) {
                        giaTri = "'" + giaTri;
                    }
                    boGhi.write("\"" + giaTri.replace("\"", "\"\"") + "\"");
                }
                boGhi.newLine();
            }
            lblNhaThuocBaoCaoKhoThuocTrangThai.setText("Đã xuất CSV thành công.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Không thể xuất CSV: " + ex.getMessage(), "Lỗi Xuất File", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Tạo thao tác nút bấm
    private static JButton createActionButton(String text) {
        JButton btnNhaThuocBaoCaoKhoThuocThaoTac = new JButton(text);
        btnNhaThuocBaoCaoKhoThuocThaoTac.setFont(UngDungPhongChu.THAN_DAM);
        btnNhaThuocBaoCaoKhoThuocThaoTac.setBackground(new Color(242, 246, 250));
        btnNhaThuocBaoCaoKhoThuocThaoTac.setForeground(new Color(20, 40, 68));
        btnNhaThuocBaoCaoKhoThuocThaoTac.setFocusPainted(false);
        btnNhaThuocBaoCaoKhoThuocThaoTac.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(175, 192, 210)),
                new EmptyBorder(4, 10, 4, 10)
        ));
        return btnNhaThuocBaoCaoKhoThuocThaoTac;
    }

    private static final class NumberAwareRenderer extends DefaultTableCellRenderer {
        private final NumberFormat dinhDangSo = NumberFormat.getNumberInstance(Locale.US);

        // Hiển thị nội dung từng ô trong bảng
        @Override
        public Component getTableCellRendererComponent(JTable tblNhaThuocBaoCaoKhoThuocBang, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component comp = super.getTableCellRendererComponent(tblNhaThuocBaoCaoKhoThuocBang, value, isSelected, hasFocus, row, column);
            if (value instanceof BigDecimal || value instanceof Number) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setText(dinhDangSo.format(value));
            } else {
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            setBorder(new EmptyBorder(0, 6, 0, 6));
            return comp;
        }
    }
}
