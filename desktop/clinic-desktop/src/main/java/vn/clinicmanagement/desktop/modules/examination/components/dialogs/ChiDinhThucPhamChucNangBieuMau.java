package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.inventory.handler.BaoCaoNhaThuocHandler;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodConsultData;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodItem;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuTuVanThucPhamChucNangInHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Hộp thoại Kê / Tư vấn Thực phẩm chức năng và xem Báo cáo thống kê TPCN. */
public final class ChiDinhThucPhamChucNangBieuMau extends JPanel {

    private static final DecimalFormat TIEN_DINH_DANG = new DecimalFormat("#,##0");

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private final INhaThuocBaoCaoRepository congBaoCao;
    private final int maLuotKhamThanhVien;
    private final int maBacSiThanhVien;
    private final String tenBenhNhanThanhVien;
    private final String maBenhNhanThanhVien;

    private final JComboBox<FunctionalFoodItem> cmpKhamBenhChiDinhThucPhamItems = new JComboBox<>();
    private final JSpinner spnKhamBenhChiDinhThucPhamBoChonSoLuong = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final JTextField txtKhamBenhChiDinhThucPhamDosage = new JTextField("1 viên/lần", 12);
    private final JTextField txtKhamBenhChiDinhThucPhamTanSuat = new JTextField("2 lần/ngày", 12);
    private final JTextField txtKhamBenhChiDinhThucPhamHuongDan = new JTextField("Uống sau ăn", 16);
    private final JTextField txtKhamBenhChiDinhThucPhamAdvice = new JTextField("Uống đủ nước, nghỉ ngơi hợp lý.", 28);
    private final DefaultTableModel moHinhDaChon = new DefaultTableModel(
            new String[]{"Mã", "Tên thực phẩm chức năng", "ĐVT", "SL", "Đơn giá", "Thành tiền", "Cách dùng"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tblKhamBenhChiDinhThucPhamDaChon = new JTable(moHinhDaChon);
    private final List<FunctionalFoodItem> phanTuDanhMuc = new ArrayList<>();
    private final List<DonThuocMatHangDauVao> cacDongChiTietBanNhap = new ArrayList<>();
    private final JLabel lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc = new JLabel("Đang tải danh mục thực phẩm chức năng...");

    public ChiDinhThucPhamChucNangBieuMau(
            KhamBenhCompositionRoot.Services services,
            INhaThuocBaoCaoRepository reportPort,
            int visitId,
            int doctorId,
            String patientName,
            String patientCode
    ) {
        this.cacDichVuThanhVien = services;
        this.congBaoCao = reportPort;
        this.maLuotKhamThanhVien = visitId;
        this.maBacSiThanhVien = doctorId;
        this.tenBenhNhanThanhVien = Objects.toString(patientName, "");
        this.maBenhNhanThanhVien = Objects.toString(patientCode, "");

        setLayout(new BorderLayout(0, 8));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(12, 14, 12, 14));
        setPreferredSize(new Dimension(920, 560));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        cmpKhamBenhChiDinhThucPhamItems.setRenderer(new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstKhamBenhChiDinhThucPhamDanhSach, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(lstKhamBenhChiDinhThucPhamDanhSach, value, index, isSelected, cellHasFocus);
                if (value instanceof FunctionalFoodItem phanTu) {
                    setText(phanTu.ma() + " - " + phanTu.ten() + " (" + phanTu.donVi() + " | Tồn: "
                            + TIEN_DINH_DANG.format(phanTu.soLuongTon()) + " | " + TIEN_DINH_DANG.format(phanTu.donGiaMacDinh()) + "đ)");
                }
                return this;
            }
        });

        loadKhamBenhChiDinhThucPhamChucNangDanhMuc();
    }

    // Lấy cbo các mục
    public JComboBox<FunctionalFoodItem> getCboItems() {
        return cmpKhamBenhChiDinhThucPhamItems;
    }

    // Lấy tbl đang chọn
    public JTable getTblSelected() {
        return tblKhamBenhChiDinhThucPhamDaChon;
    }

    // Dựng phần đầu
    private JPanel buildHeader() {
        JPanel pnlKhamBenhChiDinhThucPhamKhung2 = new JPanel(new BorderLayout(0, 4));
        pnlKhamBenhChiDinhThucPhamKhung2.setOpaque(false);
        JLabel lblKhamBenhChiDinhThucPhamNang = new JLabel("CHỈ ĐỊNH / TƯ VẤN THỰC PHẨM CHỨC NĂNG");
        lblKhamBenhChiDinhThucPhamNang.setFont(UngDungPhongChu.THAN_DAM.deriveFont(15f));
        lblKhamBenhChiDinhThucPhamNang.setForeground(new Color(10, 86, 179));
        JLabel lblKhamBenhChiDinhThucPhamBenhNhan = new JLabel("Bệnh nhân: " + tenBenhNhanThanhVien + " (" + maBenhNhanThanhVien + ")   |   Lượt khám #" + maLuotKhamThanhVien);
        lblKhamBenhChiDinhThucPhamBenhNhan.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhChiDinhThucPhamKhung2.add(lblKhamBenhChiDinhThucPhamNang, BorderLayout.NORTH);
        pnlKhamBenhChiDinhThucPhamKhung2.add(lblKhamBenhChiDinhThucPhamBenhNhan, BorderLayout.SOUTH);
        return pnlKhamBenhChiDinhThucPhamKhung2;
    }

    // Dựng ở giữa
    private JPanel buildCenter() {
        JPanel pnlKhamBenhChiDinhThucPhamGiua = new JPanel(new BorderLayout(0, 8));
        pnlKhamBenhChiDinhThucPhamGiua.setOpaque(false);

        JPanel pnlKhamBenhChiDinhThucPhamBanGhi = new JPanel(new GridBagLayout());
        pnlKhamBenhChiDinhThucPhamBanGhi.setBackground(new Color(246, 249, 253));
        pnlKhamBenhChiDinhThucPhamBanGhi.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(189, 202, 215)),
                new EmptyBorder(8, 10, 8, 10)));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 4, 3, 6);
        g.anchor = GridBagConstraints.WEST;

        g.gridx = 0; g.gridy = 0; pnlKhamBenhChiDinhThucPhamBanGhi.add(new JLabel("Sản phẩm TPCN:"), g);
        g.gridx = 1; g.gridwidth = 4; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        pnlKhamBenhChiDinhThucPhamBanGhi.add(cmpKhamBenhChiDinhThucPhamItems, g);

        JButton btnKhamBenhChiDinhThucPhamThem = new JButton("+ Thêm");
        btnKhamBenhChiDinhThucPhamThem.addActionListener(e -> addDraftLine());
        g.gridx = 5; g.gridwidth = 1; g.fill = GridBagConstraints.NONE; g.weightx = 0;
        pnlKhamBenhChiDinhThucPhamBanGhi.add(btnKhamBenhChiDinhThucPhamThem, g);

        g.gridx = 0; g.gridy = 1; pnlKhamBenhChiDinhThucPhamBanGhi.add(new JLabel("Số lượng:"), g);
        g.gridx = 1; pnlKhamBenhChiDinhThucPhamBanGhi.add(spnKhamBenhChiDinhThucPhamBoChonSoLuong, g);
        g.gridx = 2; pnlKhamBenhChiDinhThucPhamBanGhi.add(new JLabel("Liều dùng:"), g);
        g.gridx = 3; pnlKhamBenhChiDinhThucPhamBanGhi.add(txtKhamBenhChiDinhThucPhamDosage, g);
        g.gridx = 4; pnlKhamBenhChiDinhThucPhamBanGhi.add(new JLabel("Tần suất:"), g);
        g.gridx = 5; pnlKhamBenhChiDinhThucPhamBanGhi.add(txtKhamBenhChiDinhThucPhamTanSuat, g);

        g.gridx = 0; g.gridy = 2; pnlKhamBenhChiDinhThucPhamBanGhi.add(new JLabel("Hướng dẫn:"), g);
        g.gridx = 1; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        pnlKhamBenhChiDinhThucPhamBanGhi.add(txtKhamBenhChiDinhThucPhamHuongDan, g);
        g.gridx = 3; g.gridwidth = 1; g.fill = GridBagConstraints.NONE;
        pnlKhamBenhChiDinhThucPhamBanGhi.add(new JLabel("Lời dặn chung:"), g);
        g.gridx = 4; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        pnlKhamBenhChiDinhThucPhamBanGhi.add(txtKhamBenhChiDinhThucPhamAdvice, g);

        pnlKhamBenhChiDinhThucPhamGiua.add(pnlKhamBenhChiDinhThucPhamBanGhi, BorderLayout.NORTH);

        tblKhamBenhChiDinhThucPhamDaChon.setRowHeight(24);
        tblKhamBenhChiDinhThucPhamDaChon.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhChiDinhThucPhamGiua.add(new JScrollPane(tblKhamBenhChiDinhThucPhamDaChon), BorderLayout.CENTER);
        return pnlKhamBenhChiDinhThucPhamGiua;
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlKhamBenhChiDinhThucPhamChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhChiDinhThucPhamChanTrang.setOpaque(false);
        lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhChiDinhThucPhamChanTrang.add(lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc, BorderLayout.WEST);

        JPanel pnlKhamBenhChiDinhThucPhamHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlKhamBenhChiDinhThucPhamHanhDong.setOpaque(false);
        JButton btnKhamBenhChiDinhThucPhamLuuChiDinhTpcn = new JButton("Lưu Chỉ Định TPCN");
        JButton btnKhamBenhChiDinhThucPhamTrongPhieuTuVan = new JButton("In Phiếu Tư Vấn");
        JButton btnKhamBenhChiDinhThucPhamBaoCaoThongKeTpcn = new JButton("Báo Cáo Thống Kê TPCN");
        btnKhamBenhChiDinhThucPhamLuuChiDinhTpcn.addActionListener(e -> saveKhamBenhChiDinhThucPhamChucNang());
        btnKhamBenhChiDinhThucPhamTrongPhieuTuVan.addActionListener(e -> openKhamBenhChiDinhThucPhamChucNangXemTruocBanIn());
        btnKhamBenhChiDinhThucPhamBaoCaoThongKeTpcn.addActionListener(e -> openKhamBenhChiDinhThucPhamChucNangBaoCao());
        pnlKhamBenhChiDinhThucPhamHanhDong.add(btnKhamBenhChiDinhThucPhamBaoCaoThongKeTpcn);
        pnlKhamBenhChiDinhThucPhamHanhDong.add(btnKhamBenhChiDinhThucPhamTrongPhieuTuVan);
        pnlKhamBenhChiDinhThucPhamHanhDong.add(btnKhamBenhChiDinhThucPhamLuuChiDinhTpcn);
        pnlKhamBenhChiDinhThucPhamChanTrang.add(pnlKhamBenhChiDinhThucPhamHanhDong, BorderLayout.EAST);
        return pnlKhamBenhChiDinhThucPhamChanTrang;
    }

    // Tải các mục
    private void loadKhamBenhChiDinhThucPhamChucNangDanhMuc() {
        var auth = KhamBenhPhienNguCanh.current();
        if (congBaoCao == null || auth == null) {
            lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc.setText("Cần phiên đăng nhập và kết nối CSDL để tải danh mục TPCN.");
            return;
        }
        new SwingWorker<List<FunctionalFoodItem>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<FunctionalFoodItem> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(congBaoCao)).getDanhSachThucPhamChucNang(auth.idCoSo());
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    phanTuDanhMuc.clear();
                    cmpKhamBenhChiDinhThucPhamItems.removeAllItems();
                    List<FunctionalFoodItem> danhSach = get();
                    phanTuDanhMuc.addAll(danhSach);
                    for (FunctionalFoodItem phanTu : danhSach) {
                        cmpKhamBenhChiDinhThucPhamItems.addItem(phanTu);
                    }
                    lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc.setText("Đã tải " + danhSach.size() + " sản phẩm thực phẩm chức năng.");
                } catch (Exception ex) {
                    lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc.setText("Lỗi tải danh mục TPCN: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Thêm nháp dòng
    private void addDraftLine() {
        if (!(cmpKhamBenhChiDinhThucPhamItems.getSelectedItem() instanceof FunctionalFoodItem phanTu)) {
            return;
        }
        int qty = ((Number) spnKhamBenhChiDinhThucPhamBoChonSoLuong.getValue()).intValue();
        BigDecimal q = BigDecimal.valueOf(qty);
        BigDecimal soTien = phanTu.donGiaMacDinh().multiply(q);
        String huongDan = (txtKhamBenhChiDinhThucPhamDosage.getText().trim() + " - " + txtKhamBenhChiDinhThucPhamTanSuat.getText().trim() + " - " + txtKhamBenhChiDinhThucPhamHuongDan.getText().trim()).trim();

        cacDongChiTietBanNhap.add(new DonThuocMatHangDauVao(
                phanTu.id(), q, phanTu.donGiaMacDinh(),
                txtKhamBenhChiDinhThucPhamDosage.getText().trim(), "Uống", "30 ngày", 30,
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                txtKhamBenhChiDinhThucPhamHuongDan.getText().trim()));
        moHinhDaChon.addRow(new Object[]{
                phanTu.ma(), phanTu.ten(), phanTu.donVi(), qty,
                TIEN_DINH_DANG.format(phanTu.donGiaMacDinh()), TIEN_DINH_DANG.format(soTien), huongDan
        });
    }

    // Lưu consultation
    private void saveKhamBenhChiDinhThucPhamChucNang() {
        if (cacDongChiTietBanNhap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng thêm ít nhất 1 sản phẩm thực phẩm chức năng.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var auth = KhamBenhPhienNguCanh.current();
        if (cacDichVuThanhVien == null || auth == null || maLuotKhamThanhVien <= 0) {
            JOptionPane.showMessageDialog(this, "Chưa có lượt khám hoặc phiên đăng nhập hợp lệ.", "Lỗi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int doc = maBacSiThanhVien > 0 ? maBacSiThanhVien : auth.idNhanVien();
        PrescribeThuocCommand cmd = new PrescribeThuocCommand(
                maLuotKhamThanhVien, doc, auth.idCoSo(), null,
                "Tư vấn Thực phẩm chức năng", txtKhamBenhChiDinhThucPhamAdvice.getText().trim(), false,
                List.copyOf(cacDongChiTietBanNhap), auth);
        guiKhamBenhChiDinhThucPhamChucNang(cmd);
    }

    // Gửi chỉ định; nếu có cảnh báo dị ứng hoặc trùng thành phần thì chỉ gửi lại khi bác sĩ xác nhận
    private void guiKhamBenhChiDinhThucPhamChucNang(PrescribeThuocCommand cmd) {
        new SwingWorker<vn.clinicmanagement.application.common.KetQua<?>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected vn.clinicmanagement.application.common.KetQua<?> doInBackground() {
                return KhamBenhCompositionRoot.prescribeWithAutoStart(cacDichVuThanhVien, cmd);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    var res = get();
                    if (KhamBenhCompositionRoot.laCanhBaoThuoc(res)) {
                        if (KhamBenhCompositionRoot.xacNhanCanhBaoThuoc(ChiDinhThucPhamChucNangBieuMau.this, res)) guiKhamBenhChiDinhThucPhamChucNang(cmd.daXacNhanCanhBao());
                        return;
                    }
                    String err = res.isSuccess() ? null : res.getError().map(e -> e.thongDiep()).orElse("Không thể lưu chỉ định TPCN.");
                    if (err != null) {
                        JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this, err, "Lỗi lưu TPCN", JOptionPane.ERROR_MESSAGE);
                    } else {
                        lblKhamBenhChiDinhThucPhamDangTaiDanhMucThuc.setText("Đã lưu chỉ định thực phẩm chức năng xuống CSDL.");
                        JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this, "Đã lưu chỉ định thực phẩm chức năng thành công!", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this, "Lỗi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Mở in xem trước
    private void openKhamBenhChiDinhThucPhamChucNangXemTruocBanIn() {
        var auth = KhamBenhPhienNguCanh.current();
        if (congBaoCao == null || auth == null) return;
        new SwingWorker<FunctionalFoodConsultData, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected FunctionalFoodConsultData doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(congBaoCao)).getThongTinTuVanThucPhamChucNang(maLuotKhamThanhVien, auth.idCoSo());
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    FunctionalFoodConsultData duLieu = get();
                    if (duLieu == null || duLieu.cacDong().isEmpty()) {
                        JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this,
                                "Lượt khám này chưa có dữ liệu tư vấn Thực phẩm chức năng.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    if (!GraphicsEnvironment.isHeadless()) {
                        new PhieuTuVanThucPhamChucNangInHopThoai(
                                SwingUtilities.getWindowAncestor(ChiDinhThucPhamChucNangBieuMau.this), duLieu).setVisible(true);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this, "Lỗi tải phiếu tư vấn: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Mở tóm tắt báo cáo
    private void openKhamBenhChiDinhThucPhamChucNangBaoCao() {
        var auth = KhamBenhPhienNguCanh.current();
        if (congBaoCao == null || auth == null) return;
        LocalDateTime tu = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime to = LocalDateTime.of(LocalDate.now(), LocalTime.of(23, 59)).plusMinutes(1);
        new SwingWorker<BaoCaoKetQua, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected BaoCaoKetQua doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new BaoCaoNhaThuocHandler(congBaoCao)).getBaoCaoTuVanThucPhamChucNang(auth.idCoSo(), tu, to);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    BaoCaoKetQua res = get();
                    var moHinh = new DefaultTableModel(res.cacCot().toArray(), 0) {
                        @Override public boolean isCellEditable(int r, int c) { return false; }
                    };
                    for (var dong : res.cacDong()) moHinh.addRow(dong.toArray());
                    JTable tblKhamBenhChiDinhThucPhamDanhSach = new JTable(moHinh);
                    tblKhamBenhChiDinhThucPhamDanhSach.setRowHeight(24);
                    tblKhamBenhChiDinhThucPhamDanhSach.setAutoCreateRowSorter(true);
                    JPanel pnlKhamBenhChiDinhThucPhamKhung = new JPanel(new BorderLayout(0, 6));
                    pnlKhamBenhChiDinhThucPhamKhung.setPreferredSize(new Dimension(980, 480));
                    pnlKhamBenhChiDinhThucPhamKhung.add(new JLabel(res.tieuDe() + "   —   " + res.tomTatDangChu()), BorderLayout.NORTH);
                    pnlKhamBenhChiDinhThucPhamKhung.add(new JScrollPane(tblKhamBenhChiDinhThucPhamDanhSach), BorderLayout.CENTER);
                    JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this, pnlKhamBenhChiDinhThucPhamKhung, "Báo Cáo Thống Kê Thực Phẩm Chức Năng", JOptionPane.PLAIN_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ChiDinhThucPhamChucNangBieuMau.this, "Không thể tải báo cáo TPCN: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
