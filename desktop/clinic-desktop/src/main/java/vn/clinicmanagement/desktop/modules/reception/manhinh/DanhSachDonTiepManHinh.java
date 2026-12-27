package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonBangTheoDoiRepository;

import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChonPhongKhamChuyenDenHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuChuyenPhongKhamInHopThoai;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.PhongKham;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Màn hình Danh Sách Đón Tiếp: tra cứu lượt tiếp đón theo ngày, phòng khám, trạng thái và từ khóa.
 */
public final class DanhSachDonTiepManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Danh Sách Đón Tiếp";

    private static final Color THANH_CONG_CU_MAU_NEN = new Color(235, 241, 247);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final Color LUOI = new Color(221, 227, 234);
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final JTextField txtTiepDonDanhSachDonTiepTuNgay = new JTextField(10);
    private final JTextField txtTiepDonDanhSachDonTiepDenNgay = new JTextField(10);
    private final JComboBox<String> cmpTiepDonDanhSachDonTiepTrangThai = new JComboBox<>(new String[]{
            "Tất cả", "CHO_KHAM", "DANG_KHAM", "HOAN_THANH", "HUY"
    });
    private final JTextField txtTiepDonDanhSachDonTiepTimKiem = new JTextField();
    private final DefaultTableModel moHinhThanhVien;
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien;
    private final JTable tblTiepDonDanhSachDonTiep;
    private final List<Integer> dongLuotKhamCacMa = new ArrayList<>();
    private final JLabel lblTiepDonDanhSachDonTiepDangTaiDanhSachDon = new JLabel("Đang tải danh sách đón tiếp...");

    public DanhSachDonTiepManHinh() {
        super("reception-list", TIEU_DE, "📋");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        LocalDate homNay = LocalDate.now();
        txtTiepDonDanhSachDonTiepTuNgay.setText(homNay.minusDays(7).format(NGAY_DINH_DANG));
        txtTiepDonDanhSachDonTiepDenNgay.setText(homNay.format(NGAY_DINH_DANG));

        JPanel pnlTiepDonDanhSachDonTiepCongCu = new JPanel(new BorderLayout(8, 0));
        pnlTiepDonDanhSachDonTiepCongCu.setBackground(THANH_CONG_CU_MAU_NEN);
        pnlTiepDonDanhSachDonTiepCongCu.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(8, 10, 8, 10)));

        JPanel pnlTiepDonDanhSachDonTiepBoLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlTiepDonDanhSachDonTiepBoLoc.setOpaque(false);
        pnlTiepDonDanhSachDonTiepBoLoc.add(new JLabel("Từ ngày:"));
        pnlTiepDonDanhSachDonTiepBoLoc.add(txtTiepDonDanhSachDonTiepTuNgay);
        pnlTiepDonDanhSachDonTiepBoLoc.add(new JLabel("Đến ngày:"));
        pnlTiepDonDanhSachDonTiepBoLoc.add(txtTiepDonDanhSachDonTiepDenNgay);
        pnlTiepDonDanhSachDonTiepBoLoc.add(new JLabel("Trạng thái:"));
        pnlTiepDonDanhSachDonTiepBoLoc.add(cmpTiepDonDanhSachDonTiepTrangThai);

        JButton btnTiepDonDanhSachDonTiepTaiDuLieu = new JButton("Tải Dữ Liệu");
        btnTiepDonDanhSachDonTiepTaiDuLieu.setFont(UngDungPhongChu.THAN_DAM);
        btnTiepDonDanhSachDonTiepTaiDuLieu.addActionListener(e -> loadTiepDonDanhSachLuotTiepDon());
        pnlTiepDonDanhSachDonTiepBoLoc.add(btnTiepDonDanhSachDonTiepTaiDuLieu);

        JButton btnTiepDonDanhSachDonTiepChuyenPhong = new JButton("Chuyển Phòng");
        btnTiepDonDanhSachDonTiepChuyenPhong.setFont(UngDungPhongChu.THAN);
        btnTiepDonDanhSachDonTiepChuyenPhong.addActionListener(e -> chuyenTiepDonDanhSachLuotDaChon());
        pnlTiepDonDanhSachDonTiepBoLoc.add(btnTiepDonDanhSachDonTiepChuyenPhong);

        JLabel lblTiepDonDanhSachDonTiepTiep = new JLabel("DANH SÁCH ĐÓN TIẾP", SwingConstants.RIGHT);
        lblTiepDonDanhSachDonTiepTiep.setFont(UngDungPhongChu.MUC);
        lblTiepDonDanhSachDonTiepTiep.setForeground(new Color(139, 20, 20));
        pnlTiepDonDanhSachDonTiepCongCu.add(pnlTiepDonDanhSachDonTiepBoLoc, BorderLayout.WEST);
        pnlTiepDonDanhSachDonTiepCongCu.add(lblTiepDonDanhSachDonTiepTiep, BorderLayout.EAST);
        add(pnlTiepDonDanhSachDonTiepCongCu, BorderLayout.NORTH);

        JPanel pnlTiepDonDanhSachDonTiepGiua = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachDonTiepGiua.setBackground(Color.WHITE);

        JPanel pnlTiepDonDanhSachDonTiepTimKiem = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachDonTiepTimKiem.setBackground(new Color(255, 255, 204));
        pnlTiepDonDanhSachDonTiepTimKiem.setBorder(new MatteBorder(0, 0, 1, 0, LUOI));
        pnlTiepDonDanhSachDonTiepTimKiem.setPreferredSize(new Dimension(0, 28));
        txtTiepDonDanhSachDonTiepTimKiem.setFont(UngDungPhongChu.THAN);
        txtTiepDonDanhSachDonTiepTimKiem.setBackground(new Color(255, 255, 204));
        txtTiepDonDanhSachDonTiepTimKiem.setBorder(new EmptyBorder(0, 10, 0, 8));
        txtTiepDonDanhSachDonTiepTimKiem.putClientProperty("JTextField.placeholderText", "Tìm theo Mã BN, Họ tên, SĐT, Phòng khám...");
        pnlTiepDonDanhSachDonTiepTimKiem.add(txtTiepDonDanhSachDonTiepTimKiem, BorderLayout.CENTER);
        pnlTiepDonDanhSachDonTiepGiua.add(pnlTiepDonDanhSachDonTiepTimKiem, BorderLayout.NORTH);

        String[] cols = {"STT", "Thời Gian ĐK", "Mã Lượt", "Mã BN", "Họ Tên Bệnh Nhân", "SĐT", "Phòng Khám", "Trạng Thái", "Ưu Tiên", "Ghi Chú Tiếp Đón"};
        moHinhThanhVien = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTiepDonDanhSachDonTiep = new JTable(moHinhThanhVien);
        tblTiepDonDanhSachDonTiep.setFont(UngDungPhongChu.THAN);
        tblTiepDonDanhSachDonTiep.setRowHeight(26);
        tblTiepDonDanhSachDonTiep.setShowGrid(true);
        tblTiepDonDanhSachDonTiep.setGridColor(LUOI);
        tblTiepDonDanhSachDonTiep.setFillsViewportHeight(true);
        tblTiepDonDanhSachDonTiep.setSelectionBackground(new Color(0, 142, 255));
        tblTiepDonDanhSachDonTiep.setSelectionForeground(Color.WHITE);
        JPopupMenu pumTiepDonDanhSachDonTiepNguCanh = new JPopupMenu();
        JMenuItem mniTiepDonDanhSachDonTiepChuyenSangPhongKhamKhac = new JMenuItem("Chuyển sang phòng khám khác...");
        mniTiepDonDanhSachDonTiepChuyenSangPhongKhamKhac.addActionListener(e -> chuyenTiepDonDanhSachLuotDaChon());
        pumTiepDonDanhSachDonTiepNguCanh.add(mniTiepDonDanhSachDonTiepChuyenSangPhongKhamKhac);
        tblTiepDonDanhSachDonTiep.setComponentPopupMenu(pumTiepDonDanhSachDonTiepNguCanh);
        tblTiepDonDanhSachDonTiep.getTableHeader().setPreferredSize(new Dimension(0, 26));
        tblTiepDonDanhSachDonTiep.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblTiepDonDanhSachDonTiepDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblTiepDonDanhSachDonTiepDanhSach, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setBackground(TIEU_DE_MAU_NEN);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, LUOI), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
        tblTiepDonDanhSachDonTiep.setRowSorter(boSapXepThanhVien);

        txtTiepDonDanhSachDonTiepTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locTiepDonDanhSachLuotTiepDonTheoBoLoc(); }
            @Override public void removeUpdate(DocumentEvent e) { locTiepDonDanhSachLuotTiepDonTheoBoLoc(); }
            @Override public void changedUpdate(DocumentEvent e) { locTiepDonDanhSachLuotTiepDonTheoBoLoc(); }
        });
        cmpTiepDonDanhSachDonTiepTrangThai.addActionListener(e -> loadTiepDonDanhSachLuotTiepDon());

        JScrollPane scrTiepDonDanhSachDonTiepCuon = new JScrollPane(tblTiepDonDanhSachDonTiep);
        scrTiepDonDanhSachDonTiepCuon.setBorder(null);
        pnlTiepDonDanhSachDonTiepGiua.add(scrTiepDonDanhSachDonTiepCuon, BorderLayout.CENTER);
        add(pnlTiepDonDanhSachDonTiepGiua, BorderLayout.CENTER);

        JPanel pnlTiepDonDanhSachDonTiepChanTrang = new JPanel(new BorderLayout());
        pnlTiepDonDanhSachDonTiepChanTrang.setBackground(new Color(246, 248, 251));
        pnlTiepDonDanhSachDonTiepChanTrang.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(4, 10, 4, 10)));
        lblTiepDonDanhSachDonTiepDangTaiDanhSachDon.setFont(UngDungPhongChu.NHO);
        pnlTiepDonDanhSachDonTiepChanTrang.add(lblTiepDonDanhSachDonTiepDangTaiDanhSachDon, BorderLayout.CENTER);
        add(pnlTiepDonDanhSachDonTiepChanTrang, BorderLayout.SOUTH);

        loadTiepDonDanhSachLuotTiepDon();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadTiepDonDanhSachLuotTiepDon();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locTiepDonDanhSachLuotTiepDonTheoBoLoc() {
        String vanBan = txtTiepDonDanhSachDonTiepTimKiem.getText();
        if (vanBan == null || vanBan.trim().isEmpty()) {
            boSapXepThanhVien.setRowFilter(null);
        } else {
            boSapXepThanhVien.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(vanBan.trim())));
        }
    }

    // Tải dữ liệu bất đồng bộ
    private void loadTiepDonDanhSachLuotTiepDon() {
        LocalDate tuNgay;
        LocalDate denNgay;
        try {
            tuNgay = LocalDate.parse(txtTiepDonDanhSachDonTiepTuNgay.getText().trim(), NGAY_DINH_DANG);
            denNgay = LocalDate.parse(txtTiepDonDanhSachDonTiepDenNgay.getText().trim(), NGAY_DINH_DANG);
        } catch (Exception ex) {
            lblTiepDonDanhSachDonTiepDangTaiDanhSachDon.setText("Vui lòng nhập ngày đúng định dạng dd/MM/yyyy.");
            return;
        }
        final int maCoSo = Math.max(1, NguoiDungPhien.getInstance().getFacilityId());
        final String trangThaiBoLoc = Objects.toString(cmpTiepDonDanhSachDonTiepTrangThai.getSelectedItem(), "Tất cả");
        final LocalDateTime thoiDiemBatDau = tuNgay.atStartOfDay();
        final LocalDateTime toTs = denNgay.plusDays(1).atStartOfDay();
        lblTiepDonDanhSachDonTiepDangTaiDanhSachDon.setText("Đang tải dữ liệu...");

        new SwingWorker<List<Object[]>, Void>() {
            private final List<Integer> daTaiCacMa = new ArrayList<>();

            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> cacDong = new ArrayList<>();
                for (var dong : UngDungHandlerFactory.getTiepDonBangTheoDoiHandler().getLuotKhamTheoKhoangThoiGian(
                        maCoSo, thoiDiemBatDau, toTs, "Tất cả".equals(trangThaiBoLoc) ? null : trangThaiBoLoc)) {
                    daTaiCacMa.add(dong.id());
                    cacDong.add(new Object[]{dong.queue(), dong.receivedAt() == null ? "" : dong.receivedAt().format(DINH_DANG_NGAY_GIO),
                            dong.code(), dong.patientCode(), dong.patientName(), dong.phone(), dong.room(), dong.status(),
                            dong.priority() ? "Ưu tiên" : "", dong.note()});
                }
                return cacDong;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<Object[]> cacDong = get();
                    moHinhThanhVien.setRowCount(0);
                    dongLuotKhamCacMa.clear();
                    dongLuotKhamCacMa.addAll(daTaiCacMa);
                    for (Object[] r : cacDong) moHinhThanhVien.addRow(r);
                    lblTiepDonDanhSachDonTiepDangTaiDanhSachDon.setText("Tổng số lượt đón tiếp: " + cacDong.size());
                } catch (Exception ex) {
                    lblTiepDonDanhSachDonTiepDangTaiDanhSachDon.setText("Không tải được danh sách đón tiếp: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Chuyển đang chọn lượt khám
    private void chuyenTiepDonDanhSachLuotDaChon() {
        int dongHienThi = tblTiepDonDanhSachDonTiep.getSelectedRow();
        if (dongHienThi < 0 || GraphicsEnvironment.isHeadless()) return;
        int dongMoHinh = tblTiepDonDanhSachDonTiep.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh < 0 || dongMoHinh >= dongLuotKhamCacMa.size()) return;
        int maLuotKham = dongLuotKhamCacMa.get(dongMoHinh);
        String maBenhNhan = Objects.toString(moHinhThanhVien.getValueAt(dongMoHinh, 3), "");
        String tenBenhNhan = Objects.toString(moHinhThanhVien.getValueAt(dongMoHinh, 4), "");

        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ.", "Chuyển Phòng Khám", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var cacDichVu = KhamBenhCompositionRoot.createDefault();
        List<PhongKham> hoatDongCacPhong = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVu.examQueue())).getDanhSachPhongKhamDangHoatDong(auth.idCoSo());
        if (hoatDongCacPhong.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không có phòng khám đang hoạt động trong cơ sở hiện tại.", "Chuyển Phòng Khám", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        PhongKham daChonPhong = ChonPhongKhamChuyenDenHopThoai.selectRoom(this, hoatDongCacPhong);
        if (daChonPhong == null) return;

        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() {
                var res = cacDichVu.transferVisit().handle(new TransferLuotKhamCommand(
                        maLuotKham,
                        daChonPhong.getId(),
                        TransferLyDoMa.CLINIC_LOAD_BALANCING,
                        "Chuyển phòng từ Danh Sách Đón Tiếp",
                        auth));
                if (res != null && res.isSuccess()) return null;
                return res == null ? "Không nhận được kết quả chuyển phòng."
                        : res.getError().map(err -> err.thongDiep()).orElse("Không thể chuyển phòng khám.");
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    String err = get();
                    if (err != null) {
                        JOptionPane.showMessageDialog(DanhSachDonTiepManHinh.this, err, "Không thể chuyển phòng khám", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    loadTiepDonDanhSachLuotTiepDon();
                    new PhieuChuyenPhongKhamInHopThoai(chuSoHuu, tenBenhNhan, maBenhNhan, daChonPhong.getTenPhong()).setVisible(true);
                } catch (Exception ignored) {}
            }
        }.execute();
    }
}
