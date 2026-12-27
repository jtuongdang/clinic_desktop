package vn.clinicmanagement.desktop.modules.system.components;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.kho.QuyDoiDonViRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Khung quản lý Quy Đổi Đơn Vị Tính (dbo.DonViTinhQuyDoi) hiển thị nội tuyến trong Quản Lý Hệ Thống,
 * đồng bộ 100% phong cách giao diện với HeThongDanhMucDuLieuKhung.
 */
public final class QuyDoiDonViKhung extends JPanel {

    private static final Color LUOI = new Color(221, 227, 234);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final Color XANH_DUONG = new Color(0, 142, 255);
    private static final DecimalFormat DINH_DANG_SO = new DecimalFormat("#,##0.##");

    private final DefaultTableModel moHinhThanhVien;
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien;
    private final JTable tblHeThongQuyDoiDonVi;
    private final JTextField txtHeThongQuyDoiDonViTimKiem = new JTextField(18);
    private final JLabel lblHeThongQuyDoiDonViDangTaiQuyDoiDon = new JLabel("Đang tải quy đổi đơn vị tính...");
    private final List<Integer> dongCacMa = new ArrayList<>();

    private record ItemOption(int id, String label) { @Override public String toString() { return label; } }

    public QuyDoiDonViKhung(Runnable onClose) {
        super(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel pnlHeThongQuyDoiDonViTren = new JPanel(new BorderLayout(8, 0));
        pnlHeThongQuyDoiDonViTren.setBackground(new Color(235, 241, 247));
        pnlHeThongQuyDoiDonViTren.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));

        JLabel lblHeThongQuyDoiDonViTinh = new JLabel("Quy Đổi Đơn Vị Tính (Thuốc & Vật Tư)");
        lblHeThongQuyDoiDonViTinh.setFont(UngDungPhongChu.THAN_DAM);
        lblHeThongQuyDoiDonViTinh.setForeground(new Color(35, 43, 53));

        JPanel pnlHeThongQuyDoiDonViPhaiHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlHeThongQuyDoiDonViPhaiHanhDong.setOpaque(false);
        txtHeThongQuyDoiDonViTimKiem.setFont(UngDungPhongChu.NHO);
        txtHeThongQuyDoiDonViTimKiem.putClientProperty("JTextField.placeholderText", "Lọc theo tên thuốc / đơn vị...");

        JButton btnHeThongQuyDoiDonViThemQuyDoi = new JButton("+ Thêm Quy Đổi");
        btnHeThongQuyDoiDonViThemQuyDoi.setFont(UngDungPhongChu.NHO);
        btnHeThongQuyDoiDonViThemQuyDoi.addActionListener(e -> addConversionDialog());

        JButton btnHeThongQuyDoiDonViXoa = new JButton("Xóa");
        btnHeThongQuyDoiDonViXoa.setFont(UngDungPhongChu.NHO);
        btnHeThongQuyDoiDonViXoa.setForeground(new Color(175, 30, 20));
        btnHeThongQuyDoiDonViXoa.addActionListener(e -> deleteHeThongQuyDoiDonViDaChon());

        JButton btnHeThongQuyDoiDonViLamMoi = new JButton("Làm mới");
        btnHeThongQuyDoiDonViLamMoi.setFont(UngDungPhongChu.NHO);
        btnHeThongQuyDoiDonViLamMoi.addActionListener(e -> loadHeThongQuyDoiDonVi());

        JButton btnHeThongQuyDoiDonViDong = new JButton("✕ Đóng");
        btnHeThongQuyDoiDonViDong.setFont(UngDungPhongChu.NHO);
        btnHeThongQuyDoiDonViDong.addActionListener(e -> onClose.run());

        pnlHeThongQuyDoiDonViPhaiHanhDong.add(new JLabel("Tìm:"));
        pnlHeThongQuyDoiDonViPhaiHanhDong.add(txtHeThongQuyDoiDonViTimKiem);
        pnlHeThongQuyDoiDonViPhaiHanhDong.add(btnHeThongQuyDoiDonViThemQuyDoi);
        pnlHeThongQuyDoiDonViPhaiHanhDong.add(btnHeThongQuyDoiDonViXoa);
        pnlHeThongQuyDoiDonViPhaiHanhDong.add(btnHeThongQuyDoiDonViLamMoi);
        pnlHeThongQuyDoiDonViPhaiHanhDong.add(btnHeThongQuyDoiDonViDong);
        pnlHeThongQuyDoiDonViTren.add(lblHeThongQuyDoiDonViTinh, BorderLayout.WEST);
        pnlHeThongQuyDoiDonViTren.add(pnlHeThongQuyDoiDonViPhaiHanhDong, BorderLayout.EAST);
        add(pnlHeThongQuyDoiDonViTren, BorderLayout.NORTH);

        String[] cols = {"STT", "Mã Hàng", "Tên Thuốc / Vật Tư", "ĐV Cơ Bản", "ĐV Quy Đổi", "Tỷ Lệ Quy Đổi", "Giá Bán Quy Đổi (VNĐ)"};
        moHinhThanhVien = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblHeThongQuyDoiDonVi = new JTable(moHinhThanhVien);
        tblHeThongQuyDoiDonVi.setFont(UngDungPhongChu.THAN);
        tblHeThongQuyDoiDonVi.setRowHeight(24);
        tblHeThongQuyDoiDonVi.setShowGrid(true);
        tblHeThongQuyDoiDonVi.setGridColor(LUOI);
        tblHeThongQuyDoiDonVi.setSelectionBackground(XANH_DUONG);
        tblHeThongQuyDoiDonVi.setSelectionForeground(Color.WHITE);
        tblHeThongQuyDoiDonVi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHeThongQuyDoiDonVi.setFillsViewportHeight(true);
        tblHeThongQuyDoiDonVi.getTableHeader().setReorderingAllowed(false);
        tblHeThongQuyDoiDonVi.getTableHeader().setPreferredSize(new Dimension(0, 26));
        tblHeThongQuyDoiDonVi.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblHeThongQuyDoiDonViDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblHeThongQuyDoiDonViDanhSach, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBackground(TIEU_DE_MAU_NEN);
                setBorder(new MatteBorder(0, 0, 1, 1, LUOI));
                return this;
            }
        });
        tblHeThongQuyDoiDonVi.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblHeThongQuyDoiDonViDanhSach2, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblHeThongQuyDoiDonViDanhSach2, v, s, false, r, c);
                setFont(UngDungPhongChu.THAN);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                setHorizontalAlignment(c == 0 ? SwingConstants.CENTER : (c >= 5 ? SwingConstants.RIGHT : SwingConstants.LEFT));
                if (!s) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    setForeground(Color.BLACK);
                }
                return this;
            }
        });

        boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
        tblHeThongQuyDoiDonVi.setRowSorter(boSapXepThanhVien);
        txtHeThongQuyDoiDonViTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locHeThongQuyDoiDonViTheoTuKhoa(); }
            @Override public void removeUpdate(DocumentEvent e) { locHeThongQuyDoiDonViTheoTuKhoa(); }
            @Override public void changedUpdate(DocumentEvent e) { locHeThongQuyDoiDonViTheoTuKhoa(); }
        });

        JScrollPane scrHeThongQuyDoiDonViCuon = new JScrollPane(tblHeThongQuyDoiDonVi);
        scrHeThongQuyDoiDonViCuon.setBorder(null);
        add(scrHeThongQuyDoiDonViCuon, BorderLayout.CENTER);

        JPanel pnlHeThongQuyDoiDonViChanTrang = new JPanel(new BorderLayout());
        pnlHeThongQuyDoiDonViChanTrang.setBackground(new Color(246, 248, 251));
        pnlHeThongQuyDoiDonViChanTrang.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(3, 10, 3, 10)));
        lblHeThongQuyDoiDonViDangTaiQuyDoiDon.setFont(UngDungPhongChu.NHO);
        lblHeThongQuyDoiDonViDangTaiQuyDoiDon.setForeground(new Color(35, 70, 110));
        pnlHeThongQuyDoiDonViChanTrang.add(lblHeThongQuyDoiDonViDangTaiQuyDoiDon, BorderLayout.WEST);
        add(pnlHeThongQuyDoiDonViChanTrang, BorderLayout.SOUTH);

        loadHeThongQuyDoiDonVi();
    }

    // Lọc
    private void locHeThongQuyDoiDonViTheoTuKhoa() {
        String kw = txtHeThongQuyDoiDonViTimKiem.getText() == null ? "" : txtHeThongQuyDoiDonViTimKiem.getText().trim();
        boSapXepThanhVien.setRowFilter(kw.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(kw)));
    }

    // Tải dữ liệu bất đồng bộ
    private void loadHeThongQuyDoiDonVi() {
        lblHeThongQuyDoiDonViDangTaiQuyDoiDon.setText("Đang tải quy đổi đơn vị tính...");
        new SwingWorker<List<Object[]>, Void>() {
            final List<Integer> daTaiCacMa = new ArrayList<>();
            @Override protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> cacDong = new ArrayList<>();
                int stt = 1;
                for (var dong : UngDungHandlerFactory.getQuyDoiDonViHandler().getDanhSachQuyDoiDonVi()) {
                    daTaiCacMa.add(dong.id());
                    cacDong.add(new Object[]{stt++, dong.code(), dong.name(), dong.baseUnit(), dong.unit(),
                            dong.ratio() != null ? DINH_DANG_SO.format(dong.ratio()) : "1",
                            dong.price() != null ? DINH_DANG_SO.format(dong.price()) : "0"});
                }
                return cacDong;
            }
            @Override protected void done() {
                try {
                    List<Object[]> cacDong = get();
                    dongCacMa.clear();
                    dongCacMa.addAll(daTaiCacMa);
                    moHinhThanhVien.setRowCount(0);
                    for (Object[] r : cacDong) moHinhThanhVien.addRow(r);
                    lblHeThongQuyDoiDonViDangTaiQuyDoiDon.setText("Tổng số cấu hình quy đổi: " + cacDong.size());
                } catch (Exception ex) {
                    lblHeThongQuyDoiDonViDangTaiQuyDoiDon.setText("Lỗi tải dữ liệu quy đổi: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Thêm quy đổi đơn vị hộp thoại
    private void addConversionDialog() {
        List<ItemOption> cacPhanTu;
        try {
            cacPhanTu = UngDungHandlerFactory.getQuyDoiDonViHandler().getDanhSachMatHang().stream()
                    .map(item -> new ItemOption(item.id(), item.code() + " - " + item.name() + " (" + item.baseUnit() + ")"))
                    .toList();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không tải được danh mục thuốc/vật tư: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (cacPhanTu.isEmpty()) return;

        JComboBox<ItemOption> cmpHeThongQuyDoiDonViPhanTu = new JComboBox<>(cacPhanTu.toArray(new ItemOption[0]));
        JTextField txtHeThongQuyDoiDonViDonVi = new JTextField("Hộp");
        JTextField txtHeThongQuyDoiDonViTyLe = new JTextField("10");
        JTextField txtHeThongQuyDoiDonViGia = new JTextField("0");

        JPanel pnlHeThongQuyDoiDonViBieuMau = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlHeThongQuyDoiDonViBieuMau.add(new JLabel("Thuốc / Vật tư (*):")); pnlHeThongQuyDoiDonViBieuMau.add(cmpHeThongQuyDoiDonViPhanTu);
        pnlHeThongQuyDoiDonViBieuMau.add(new JLabel("Tên đơn vị quy đổi (*):")); pnlHeThongQuyDoiDonViBieuMau.add(txtHeThongQuyDoiDonViDonVi);
        pnlHeThongQuyDoiDonViBieuMau.add(new JLabel("Tỷ lệ (= ? ĐV cơ bản):")); pnlHeThongQuyDoiDonViBieuMau.add(txtHeThongQuyDoiDonViTyLe);
        pnlHeThongQuyDoiDonViBieuMau.add(new JLabel("Giá bán theo ĐV quy đổi:")); pnlHeThongQuyDoiDonViBieuMau.add(txtHeThongQuyDoiDonViGia);

        if (JOptionPane.showConfirmDialog(this, pnlHeThongQuyDoiDonViBieuMau, "Thêm Quy Đổi Đơn Vị Tính", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
            return;

        try {
            ItemOption opt = (ItemOption) cmpHeThongQuyDoiDonViPhanTu.getSelectedItem();
            String donVi = txtHeThongQuyDoiDonViDonVi.getText().trim();
            BigDecimal tyLe = new BigDecimal(txtHeThongQuyDoiDonViTyLe.getText().trim().replace(",", ""));
            BigDecimal gia = new BigDecimal(txtHeThongQuyDoiDonViGia.getText().trim().replace(",", ""));
            if (donVi.isEmpty() || tyLe.signum() <= 0) throw new IllegalArgumentException("Đơn vị hoặc tỷ lệ quy đổi không hợp lệ.");
            var auth = KhamBenhPhienNguCanh.current();
            int empId = auth != null ? auth.idNhanVien() : 1;

            UngDungHandlerFactory.getQuyDoiDonViHandler().addQuyDoiDonVi(opt.id(), donVi, tyLe, gia, empId);
            loadHeThongQuyDoiDonVi();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không thêm được quy đổi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Xóa đang chọn
    private void deleteHeThongQuyDoiDonViDaChon() {
        int dongHienThi = tblHeThongQuyDoiDonVi.getSelectedRow();
        if (dongHienThi < 0) { JOptionPane.showMessageDialog(this, "Chọn một dòng quy đổi để xóa."); return; }
        int id = dongCacMa.get(tblHeThongQuyDoiDonVi.convertRowIndexToModel(dongHienThi));
        if (JOptionPane.showConfirmDialog(this, "Xác nhận xóa cấu hình quy đổi này?", "Xóa Quy Đổi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        try {
            UngDungHandlerFactory.getQuyDoiDonViHandler().deleteQuyDoiDonVi(id);
            loadHeThongQuyDoiDonVi();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không xóa được quy đổi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
