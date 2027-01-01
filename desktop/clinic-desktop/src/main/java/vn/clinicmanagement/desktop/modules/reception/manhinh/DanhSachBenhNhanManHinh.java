package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.TiepDonThongTinRepository;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Màn hình Danh Sách Bệnh Nhân (Danh bạ hồ sơ bệnh nhân dùng chung tại quầy tiếp đón).
 */
public final class DanhSachBenhNhanManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Danh Sách Bệnh Nhân";

    private static final Color THANH_CONG_CU_MAU_NEN = new Color(235, 241, 247);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final Color LUOI = new Color(221, 227, 234);

    private final JTextField txtTiepDonDanhSachBenhNhanTimKiem = new JTextField();
    private final DefaultTableModel moHinhThanhVien;
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien;
    private final JTable tblTiepDonDanhSachBenhNhan;
    private final JLabel lblTiepDonDanhSachBenhNhanDangTaiDanhSachBenh = new JLabel("Đang tải danh sách bệnh nhân...");
    private final vn.clinicmanagement.desktop.core.components.ThanhPhanTrang thanhPhanTrang =
            new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50, false);
    private final Timer boHenGioTimKiem;

    public DanhSachBenhNhanManHinh() {
        super("reception-patients", TIEU_DE, "👥");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel pnlTiepDonDanhSachBenhNhanCongCu = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachBenhNhanCongCu.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlTiepDonDanhSachBenhNhanCongCu.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(8, 10, 8, 10)));

        JPanel pnlTiepDonDanhSachBenhNhanHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlTiepDonDanhSachBenhNhanHanhDong.setOpaque(false);
        JButton btnTiepDonDanhSachBenhNhanLamMoi = new JButton("Làm Mới");
        btnTiepDonDanhSachBenhNhanLamMoi.setFont(UngDungPhongChu.THAN_DAM);
        btnTiepDonDanhSachBenhNhanLamMoi.addActionListener(e -> loadTiepDonDanhSachBenhNhan());

        JButton btnTiepDonDanhSachBenhNhanCapNhatLienHe = new JButton("Cập Nhật Liên Hệ");
        btnTiepDonDanhSachBenhNhanCapNhatLienHe.setFont(UngDungPhongChu.THAN);
        btnTiepDonDanhSachBenhNhanCapNhatLienHe.addActionListener(e -> editSelectedPatient());

        pnlTiepDonDanhSachBenhNhanHanhDong.add(btnTiepDonDanhSachBenhNhanLamMoi);
        pnlTiepDonDanhSachBenhNhanHanhDong.add(btnTiepDonDanhSachBenhNhanCapNhatLienHe);

        JLabel lblTiepDonDanhSachBenhNhanTieuDe = new JLabel("DANH SÁCH BỆNH NHÂN", SwingConstants.RIGHT);
        lblTiepDonDanhSachBenhNhanTieuDe.setFont(UngDungPhongChu.MUC);
        lblTiepDonDanhSachBenhNhanTieuDe.setForeground(new Color(139, 20, 20));
        pnlTiepDonDanhSachBenhNhanCongCu.add(pnlTiepDonDanhSachBenhNhanHanhDong, BorderLayout.WEST);
        pnlTiepDonDanhSachBenhNhanCongCu.add(lblTiepDonDanhSachBenhNhanTieuDe, BorderLayout.EAST);
        add(pnlTiepDonDanhSachBenhNhanCongCu, BorderLayout.NORTH);

        JPanel pnlTiepDonDanhSachBenhNhanGiua = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachBenhNhanGiua.setBackground(Color.WHITE);

        JPanel pnlTiepDonDanhSachBenhNhanTimKiem = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachBenhNhanTimKiem.setBackground(new Color(255, 255, 204));
        pnlTiepDonDanhSachBenhNhanTimKiem.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlTiepDonDanhSachBenhNhanTimKiem.setPreferredSize(new Dimension(0, 28));
        txtTiepDonDanhSachBenhNhanTimKiem.setFont(UngDungPhongChu.THAN);
        txtTiepDonDanhSachBenhNhanTimKiem.setBackground(new Color(255, 255, 204));
        txtTiepDonDanhSachBenhNhanTimKiem.setBorder(new EmptyBorder(0, 10, 0, 8));
        txtTiepDonDanhSachBenhNhanTimKiem.putClientProperty("JTextField.placeholderText", "Tìm theo Mã BN, Họ tên, CCCD, SĐT, Thẻ BHYT...");
        pnlTiepDonDanhSachBenhNhanTimKiem.add(txtTiepDonDanhSachBenhNhanTimKiem, BorderLayout.CENTER);
        pnlTiepDonDanhSachBenhNhanGiua.add(pnlTiepDonDanhSachBenhNhanTimKiem, BorderLayout.NORTH);

        String[] cols = {"ID", "Mã BN", "Họ Tên", "Ngày Sinh", "Giới Tính", "CCCD", "Điện Thoại", "Số Thẻ BHYT", "Địa Chỉ", "Người Liên Hệ", "SĐT Liên Hệ", "Lượt Khám"};
        moHinhThanhVien = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTiepDonDanhSachBenhNhan = new JTable(moHinhThanhVien);
        tblTiepDonDanhSachBenhNhan.setFont(UngDungPhongChu.THAN);
        tblTiepDonDanhSachBenhNhan.setRowHeight(26);
        tblTiepDonDanhSachBenhNhan.setShowGrid(true);
        tblTiepDonDanhSachBenhNhan.setGridColor(LUOI);
        tblTiepDonDanhSachBenhNhan.setFillsViewportHeight(true);
        tblTiepDonDanhSachBenhNhan.setSelectionBackground(new Color(0, 142, 255));
        tblTiepDonDanhSachBenhNhan.setSelectionForeground(Color.WHITE);
        tblTiepDonDanhSachBenhNhan.getTableHeader().setPreferredSize(new Dimension(0, 26));
        tblTiepDonDanhSachBenhNhan.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblTiepDonDanhSachBenhNhanDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblTiepDonDanhSachBenhNhanDanhSach, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setBackground(TIEU_DE_MAU_NEN);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, LUOI), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
        tblTiepDonDanhSachBenhNhan.setRowSorter(boSapXepThanhVien);
        tblTiepDonDanhSachBenhNhan.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) editSelectedPatient();
            }
        });

        boHenGioTimKiem = new Timer(250, e -> {
            thanhPhanTrang.resetToFirstPage();
            loadTiepDonDanhSachBenhNhan();
        });
        boHenGioTimKiem.setRepeats(false);

        txtTiepDonDanhSachBenhNhanTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { boHenGioTimKiem.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { boHenGioTimKiem.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { boHenGioTimKiem.restart(); }
        });

        JScrollPane scrTiepDonDanhSachBenhNhanCuon = new JScrollPane(tblTiepDonDanhSachBenhNhan);
        scrTiepDonDanhSachBenhNhanCuon.setBorder(null);
        pnlTiepDonDanhSachBenhNhanGiua.add(scrTiepDonDanhSachBenhNhanCuon, BorderLayout.CENTER);
        add(pnlTiepDonDanhSachBenhNhanGiua, BorderLayout.CENTER);

        thanhPhanTrang.setOnPageChange((page, size) -> loadTiepDonDanhSachBenhNhan());

        JPanel pnlTiepDonDanhSachBenhNhanChanTrang = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachBenhNhanChanTrang.setBackground(new Color(246, 248, 251));
        pnlTiepDonDanhSachBenhNhanChanTrang.add(thanhPhanTrang, BorderLayout.NORTH);
        JPanel pnlTrangThai = new JPanel(new BorderLayout());
        pnlTrangThai.setOpaque(false);
        pnlTrangThai.setBorder(new EmptyBorder(3, 10, 4, 10));
        lblTiepDonDanhSachBenhNhanDangTaiDanhSachBenh.setFont(UngDungPhongChu.NHO);
        pnlTrangThai.add(lblTiepDonDanhSachBenhNhanDangTaiDanhSachBenh, BorderLayout.CENTER);
        pnlTiepDonDanhSachBenhNhanChanTrang.add(pnlTrangThai, BorderLayout.SOUTH);
        add(pnlTiepDonDanhSachBenhNhanChanTrang, BorderLayout.SOUTH);

        loadTiepDonDanhSachBenhNhan();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadTiepDonDanhSachBenhNhan();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locTiepDonDanhSachBenhNhanTheoBoLoc() {
        String vanBan = txtTiepDonDanhSachBenhNhanTimKiem.getText();
        if (vanBan == null || vanBan.trim().isEmpty()) {
            boSapXepThanhVien.setRowFilter(null);
        } else {
            boSapXepThanhVien.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(vanBan.trim())));
        }
    }

    // Tải danh sách bệnh nhân bất đồng bộ theo trang SQL (OFFSET / FETCH NEXT)
    private void loadTiepDonDanhSachBenhNhan() {
        int page = thanhPhanTrang.getPageIndex();
        int size = thanhPhanTrang.getPageSize();
        String kw = txtTiepDonDanhSachBenhNhanTimKiem.getText() == null ? "" : txtTiepDonDanhSachBenhNhanTimKiem.getText().trim();
        lblTiepDonDanhSachBenhNhanDangTaiDanhSachBenh.setText("Đang tải danh bạ bệnh nhân...");
        new SwingWorker<TiepDonThongTinRepository.PagedPatients, Void>() {
            @Override
            protected TiepDonThongTinRepository.PagedPatients doInBackground() throws Exception {
                var phien = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
                return TiepDonThongTinRepository.getDanhSachBenhNhanPhanTrang(kw, page, size, phien == null ? 0 : phien.idCoSo());
            }

            @Override
            protected void done() {
                try {
                    TiepDonThongTinRepository.PagedPatients kq = get();
                    moHinhThanhVien.setRowCount(0);
                    for (Object[] r : kq.rows()) moHinhThanhVien.addRow(r);
                    thanhPhanTrang.update(page, size, kq.total());
                    lblTiepDonDanhSachBenhNhanDangTaiDanhSachBenh.setText(
                            "Trang " + thanhPhanTrang.getPageIndex() + "/" + thanhPhanTrang.getTotalPages()
                                    + " — hiển thị " + kq.rows().size() + " / " + kq.total()
                                    + " hồ sơ bệnh nhân. Nhấp đúp dòng để cập nhật liên hệ.");
                } catch (Exception ex) {
                    lblTiepDonDanhSachBenhNhanDangTaiDanhSachBenh.setText("Không tải được danh sách bệnh nhân: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Sửa đang chọn bệnh nhân
    private void editSelectedPatient() {
        int dongHienThi = tblTiepDonDanhSachBenhNhan.getSelectedRow();
        if (dongHienThi < 0 || GraphicsEnvironment.isHeadless()) return;
        int dong = tblTiepDonDanhSachBenhNhan.convertRowIndexToModel(dongHienThi);
        int maBenhNhan = (int) moHinhThanhVien.getValueAt(dong, 0);
        String ten = Objects.toString(moHinhThanhVien.getValueAt(dong, 2), "");
        JTextField txtTiepDonDanhSachBenhNhanSoDienThoai = new JTextField(Objects.toString(moHinhThanhVien.getValueAt(dong, 6), ""));
        JTextField txtTiepDonDanhSachBenhNhanAddr = new JTextField(Objects.toString(moHinhThanhVien.getValueAt(dong, 8), ""));
        JTextField txtTiepDonDanhSachBenhNhanQuanHeTen = new JTextField(Objects.toString(moHinhThanhVien.getValueAt(dong, 9), ""));
        JTextField txtTiepDonDanhSachBenhNhanQuanHeSoDienThoai = new JTextField(Objects.toString(moHinhThanhVien.getValueAt(dong, 10), ""));

        JPanel pnlTiepDonDanhSachBenhNhanBieuMau = new JPanel(new GridLayout(4, 2, 8, 8));
        pnlTiepDonDanhSachBenhNhanBieuMau.add(new JLabel("Điện thoại BN:")); pnlTiepDonDanhSachBenhNhanBieuMau.add(txtTiepDonDanhSachBenhNhanSoDienThoai);
        pnlTiepDonDanhSachBenhNhanBieuMau.add(new JLabel("Địa chỉ:")); pnlTiepDonDanhSachBenhNhanBieuMau.add(txtTiepDonDanhSachBenhNhanAddr);
        pnlTiepDonDanhSachBenhNhanBieuMau.add(new JLabel("Người liên hệ:")); pnlTiepDonDanhSachBenhNhanBieuMau.add(txtTiepDonDanhSachBenhNhanQuanHeTen);
        pnlTiepDonDanhSachBenhNhanBieuMau.add(new JLabel("SĐT người liên hệ:")); pnlTiepDonDanhSachBenhNhanBieuMau.add(txtTiepDonDanhSachBenhNhanQuanHeSoDienThoai);

        if (JOptionPane.showConfirmDialog(this, pnlTiepDonDanhSachBenhNhanBieuMau, "Cập nhật liên hệ - " + ten, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() throws Exception {
                UngDungHandlerFactory.getTiepDonThongTinHandler().saveThongTinLienHe(maBenhNhan, txtTiepDonDanhSachBenhNhanSoDienThoai.getText().trim(), txtTiepDonDanhSachBenhNhanAddr.getText().trim(),
                        txtTiepDonDanhSachBenhNhanQuanHeTen.getText().trim(), txtTiepDonDanhSachBenhNhanQuanHeSoDienThoai.getText().trim());
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                loadTiepDonDanhSachBenhNhan();
            }
        }.execute();
    }
}
