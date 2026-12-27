package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang.ThongTinXacThuc;

import vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhBieuTuongVaHienThiBang;
import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhBieuTuongVaHienThiBang.CheckBoxMiniIcon;
import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhBieuTuongVaHienThiBang.HistoryStatusDotComponent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Nội dung Tab "Bệnh Nhân" trên màn hình Khám Bệnh: lưới hành chính 8 hàng và bảng Lịch Sử Khám và Điều Trị.
 */
public final class KhamBenhThongTinBenhNhanThe extends JPanel {

    private static final DateTimeFormatter NGAY_GIO_BO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final JLabel lblKhamBenhThongTinBenhNhanMaBN;
    private final JLabel lblKhamBenhThongTinBenhNhanMaBA;
    private final JLabel lblKhamBenhThongTinBenhNhanTenBN;
    private final JLabel lblKhamBenhThongTinBenhNhanGioiTinh;
    private final JLabel lblKhamBenhThongTinBenhNhanNgaySinh;
    private final JLabel lblKhamBenhThongTinBenhNhanTuoi;
    private final JLabel lblKhamBenhThongTinBenhNhanDanToc;
    private final JLabel lblKhamBenhThongTinBenhNhanNgheNghiep;
    private final JLabel lblKhamBenhThongTinBenhNhanQuocTich;
    private final JLabel lblKhamBenhThongTinBenhNhanDienThoai;
    private final JLabel lblKhamBenhThongTinBenhNhanDiaChi;
    private final JLabel lblKhamBenhThongTinBenhNhanCmnd;
    private final JLabel lblKhamBenhThongTinBenhNhanDonTiepLuc;
    private final JLabel lblKhamBenhThongTinBenhNhanLoaiDonTiep;
    private final JLabel lblKhamBenhThongTinBenhNhanDoiTuong;
    private final JLabel lblKhamBenhThongTinBenhNhanSoVaoKhoa;
    private final JLabel lblKhamBenhThongTinBenhNhanMaDieuTri;
    private final JLabel lblKhamBenhThongTinBenhNhanLyDoKham;
    private final JLabel lblKhamBenhThongTinBenhNhanKhoaPhong;
    private final JLabel lblKhamBenhThongTinBenhNhanBacSiKham;
    private final JLabel lblKhamBenhThongTinBenhNhanBenhAn;
    private final JLabel lblKhamBenhThongTinBenhNhanNgayVao;
    private final JLabel lblKhamBenhThongTinBenhNhanNgayRa;
    private final JLabel lblKhamBenhThongTinBenhNhanXuTri;
    private final JLabel lblKhamBenhThongTinBenhNhanChanDoan;

    private final DefaultTableModel moHinhLichSu;
    private JTable tblKhamBenhThongTinBenhNhanLichSu;
    private final java.util.List<Integer> lichSuLuotKhamCacMa = new java.util.ArrayList<>();
    private java.util.function.IntConsumer batLichSuLuotKhamDaChon;
    private boolean dangDungLaiLichSu;

    public void setOnHistoryVisitSelected(java.util.function.IntConsumer handler) {
        batLichSuLuotKhamDaChon = handler;
    }

    public void selectHistoryVisit(int visitId) {
        dangDungLaiLichSu = true;
        try {
            int chiSo = lichSuLuotKhamCacMa.indexOf(visitId);
            if (chiSo >= 0) tblKhamBenhThongTinBenhNhanLichSu.setRowSelectionInterval(chiSo, chiSo);
            else tblKhamBenhThongTinBenhNhanLichSu.clearSelection();
        } finally { dangDungLaiLichSu = false; }
    }

    private final JTextField txtKhamBenhThongTinBenhNhanXacMinhCCCD = verificationField("cccd");
    private final JTextField txtKhamBenhThongTinBenhNhanNgayXacMinhXuatKho = verificationField("issueDate");
    private final JTextField txtKhamBenhThongTinBenhNhanXacMinhXuatKhoViTri = verificationField("issuePlace");
    private final JTextField txtKhamBenhThongTinBenhNhanXacMinhBaoHiem = verificationField("insurance");
    private final JTextField txtKhamBenhThongTinBenhNhanXacMinhTrangThai = verificationField("status");
    private final JTextArea txaKhamBenhThongTinBenhNhanGhiChuXacMinh = new JTextArea(2, 30);

    public KhamBenhThongTinBenhNhanThe() {
        setLayout(new BorderLayout(0, 4));
        setBackground(new Color(248, 250, 253));
        setBorder(new EmptyBorder(4, 6, 4, 6));

        JPanel pnlKhamBenhThongTinBenhNhanBieuMauLuoi = new JPanel(new GridBagLayout());
        pnlKhamBenhThongTinBenhNhanBieuMauLuoi.setBackground(new Color(248, 250, 253));
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(1, 3, 1, 3);
        c.anchor = GridBagConstraints.WEST;

        int r = 0;

        lblKhamBenhThongTinBenhNhanMaBN = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanMaBA = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanTenBN = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Mã BN:", lblKhamBenhThongTinBenhNhanMaBN, 1,
                "Mã Bệnh Án:", lblKhamBenhThongTinBenhNhanMaBA, 1,
                "Bệnh nhân:", lblKhamBenhThongTinBenhNhanTenBN, 3,
                null, null, 0);

        lblKhamBenhThongTinBenhNhanGioiTinh = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanNgaySinh = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanTuoi = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanDanToc = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Giới tính:", lblKhamBenhThongTinBenhNhanGioiTinh, 1,
                "Ngày sinh:", lblKhamBenhThongTinBenhNhanNgaySinh, 1,
                "Tuổi:", lblKhamBenhThongTinBenhNhanTuoi, 1,
                "Dân tộc:", lblKhamBenhThongTinBenhNhanDanToc, 1);

        lblKhamBenhThongTinBenhNhanNgheNghiep = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanQuocTich = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanDienThoai = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Nghề nghiệp:", lblKhamBenhThongTinBenhNhanNgheNghiep, 1,
                "Quốc tịch:", lblKhamBenhThongTinBenhNhanQuocTich, 1,
                "Điện thoại:", lblKhamBenhThongTinBenhNhanDienThoai, 3,
                null, null, 0);

        lblKhamBenhThongTinBenhNhanDiaChi = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanCmnd = createValueLabel("", false);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Địa chỉ:", lblKhamBenhThongTinBenhNhanDiaChi, 3,
                "CMND/CCCD:", lblKhamBenhThongTinBenhNhanCmnd, 3,
                null, null, 0,
                null, null, 0);

        lblKhamBenhThongTinBenhNhanDonTiepLuc = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanLoaiDonTiep = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanDoiTuong = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Đón tiếp lúc:", lblKhamBenhThongTinBenhNhanDonTiepLuc, 1,
                "Loại đón tiếp:", lblKhamBenhThongTinBenhNhanLoaiDonTiep, 1,
                "Đối tượng:", lblKhamBenhThongTinBenhNhanDoiTuong, 3,
                null, null, 0);

        JLabel lblKhamBenhThongTinBenhNhanSoVaoVien = createValueLabel("", false);
        lblKhamBenhThongTinBenhNhanSoVaoKhoa = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanMaDieuTri = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanLyDoKham = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Số vào viện:", lblKhamBenhThongTinBenhNhanSoVaoVien, 1,
                "Số vào khoa:", lblKhamBenhThongTinBenhNhanSoVaoKhoa, 1,
                "Mã điều trị:", lblKhamBenhThongTinBenhNhanMaDieuTri, 1,
                "Lý do khám:", lblKhamBenhThongTinBenhNhanLyDoKham, 1);

        lblKhamBenhThongTinBenhNhanKhoaPhong = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanBacSiKham = createValueLabel("", true);
        JLabel lblKhamBenhThongTinBenhNhanDieuDuong = createValueLabel("", false);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Khoa phòng:", lblKhamBenhThongTinBenhNhanKhoaPhong, 3,
                "Bác sĩ khám:", lblKhamBenhThongTinBenhNhanBacSiKham, 1,
                "Điều dưỡng:", lblKhamBenhThongTinBenhNhanDieuDuong, 1,
                null, null, 0);

        lblKhamBenhThongTinBenhNhanBenhAn = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanNgayVao = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanNgayRa = createValueLabel("", true);
        lblKhamBenhThongTinBenhNhanXuTri = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r++,
                "Bệnh án:", lblKhamBenhThongTinBenhNhanBenhAn, 1,
                "Ngày vào:", lblKhamBenhThongTinBenhNhanNgayVao, 1,
                "Ngày ra:", lblKhamBenhThongTinBenhNhanNgayRa, 1,
                "Xử trí:", lblKhamBenhThongTinBenhNhanXuTri, 1);

        lblKhamBenhThongTinBenhNhanChanDoan = createValueLabel("", true);
        addRow(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, c, r,
                "Chẩn đoán:", lblKhamBenhThongTinBenhNhanChanDoan, 3,
                null, null, 0,
                null, null, 0,
                null, null, 0);

        add(pnlKhamBenhThongTinBenhNhanBieuMauLuoi, BorderLayout.NORTH);

        // Dải tab lịch sử phía dưới
        JTabbedPane tabKhamBenhThongTinBenhNhanDuoiThe = KhamBenhBieuTuongVaHienThiBang.createStyledTabbedPane();
        String[] cols = {"", "Ngày Vào", "Hình Thức Vào", "Khoa", "Phòng", "Thẻ BHYT", "Ngày Sinh", "Ngày Ra", "Xử Trí"};
        moHinhLichSu = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        tabKhamBenhThongTinBenhNhanDuoiThe.addTab("Lịch Sử Khám và Điều Trị", buildHistoryTablePanel());
        tabKhamBenhThongTinBenhNhanDuoiThe.addTab("Thông Tin Xác Thực", buildVerificationPanel());
        add(tabKhamBenhThongTinBenhNhanDuoiThe, BorderLayout.CENTER);
    }

    // Dựng verification khung
    private JPanel buildVerificationPanel() {
        JPanel pnlKhamBenhThongTinBenhNhanNoiDung = new JPanel(new BorderLayout(0, 6));
        pnlKhamBenhThongTinBenhNhanNoiDung.setBorder(new EmptyBorder(8, 8, 8, 8));
        JPanel pnlKhamBenhThongTinBenhNhanTruong = new JPanel(new GridLayout(0, 2, 8, 4));
        pnlKhamBenhThongTinBenhNhanTruong.add(new JLabel("Số CCCD"));
        pnlKhamBenhThongTinBenhNhanTruong.add(txtKhamBenhThongTinBenhNhanXacMinhCCCD);
        pnlKhamBenhThongTinBenhNhanTruong.add(new JLabel("Ngày cấp"));
        pnlKhamBenhThongTinBenhNhanTruong.add(txtKhamBenhThongTinBenhNhanNgayXacMinhXuatKho);
        pnlKhamBenhThongTinBenhNhanTruong.add(new JLabel("Nơi cấp"));
        pnlKhamBenhThongTinBenhNhanTruong.add(txtKhamBenhThongTinBenhNhanXacMinhXuatKhoViTri);
        pnlKhamBenhThongTinBenhNhanTruong.add(new JLabel("Số thẻ BHYT"));
        pnlKhamBenhThongTinBenhNhanTruong.add(txtKhamBenhThongTinBenhNhanXacMinhBaoHiem);
        pnlKhamBenhThongTinBenhNhanTruong.add(new JLabel("Trạng thái xác thực tại Đón Tiếp"));
        pnlKhamBenhThongTinBenhNhanTruong.add(txtKhamBenhThongTinBenhNhanXacMinhTrangThai);

        txaKhamBenhThongTinBenhNhanGhiChuXacMinh.setName("examination.verification.note");
        txaKhamBenhThongTinBenhNhanGhiChuXacMinh.setEditable(false);
        txaKhamBenhThongTinBenhNhanGhiChuXacMinh.setLineWrap(true);
        txaKhamBenhThongTinBenhNhanGhiChuXacMinh.setWrapStyleWord(true);
        JPanel pnlKhamBenhThongTinBenhNhanGhiChu2 = new JPanel(new BorderLayout(0, 4));
        pnlKhamBenhThongTinBenhNhanGhiChu2.add(new JLabel("Ghi chú đối chiếu"), BorderLayout.NORTH);
        pnlKhamBenhThongTinBenhNhanGhiChu2.add(new JScrollPane(txaKhamBenhThongTinBenhNhanGhiChuXacMinh), BorderLayout.CENTER);

        pnlKhamBenhThongTinBenhNhanNoiDung.add(pnlKhamBenhThongTinBenhNhanTruong, BorderLayout.NORTH);
        pnlKhamBenhThongTinBenhNhanNoiDung.add(pnlKhamBenhThongTinBenhNhanGhiChu2, BorderLayout.CENTER);
        return pnlKhamBenhThongTinBenhNhanNoiDung;
    }

    // Xử lý verification ô nhập
    private static JTextField verificationField(String name) {
        JTextField txtKhamBenhThongTinBenhNhanTruong = new JTextField();
        txtKhamBenhThongTinBenhNhanTruong.setName("examination.verification." + name);
        txtKhamBenhThongTinBenhNhanTruong.setEditable(false);
        return txtKhamBenhThongTinBenhNhanTruong;
    }

    // Xóa trắng verification
    public void clearVerification() {
        showVerification(null);
    }

    // Hiển thị verification
    private void showVerification(ThongTinXacThuc data) {
        txtKhamBenhThongTinBenhNhanXacMinhCCCD.setText(data == null ? "" : data.cccd());
        txtKhamBenhThongTinBenhNhanNgayXacMinhXuatKho.setText(data == null ? "" : Objects.toString(data.ngayCap(), ""));
        txtKhamBenhThongTinBenhNhanXacMinhXuatKhoViTri.setText(data == null ? "" : data.noiCap());
        txtKhamBenhThongTinBenhNhanXacMinhBaoHiem.setText(data == null ? "" : data.bhyt());
        String trangThai2 = data == null ? "" : Objects.toString(data.trangThai(), "");
        txtKhamBenhThongTinBenhNhanXacMinhTrangThai.setText(data != null && trangThai2.isBlank() ? "Chưa xác thực" : trangThai2);
        txaKhamBenhThongTinBenhNhanGhiChuXacMinh.setText(data == null ? "" : data.ghiChu());
        txaKhamBenhThongTinBenhNhanGhiChuXacMinh.setCaretPosition(0);
    }

    // Dựng lịch sử bảng khung
    private JPanel buildHistoryTablePanel() {
        JPanel pnlKhamBenhThongTinBenhNhanKhung2 = new JPanel(new BorderLayout());
        pnlKhamBenhThongTinBenhNhanKhung2.setBackground(Color.WHITE);

        tblKhamBenhThongTinBenhNhanLichSu = new JTable(moHinhLichSu) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int dongChieuCao = getRowHeight();
                int chieuCaoDaVe = getRowCount() * dongChieuCao;
                int tongChieuCao = getParent() != null ? getParent().getHeight() : getHeight();
                if (tongChieuCao > chieuCaoDaVe && dongChieuCao > 0) {
                    g.setColor(new Color(238, 241, 245));
                    for (int y = chieuCaoDaVe; y < tongChieuCao; y += dongChieuCao) {
                        g.drawLine(0, y, getWidth(), y);
                    }
                    int x = 0;
                    for (int i = 0; i < getColumnCount(); i++) {
                        x += getColumnModel().getColumn(i).getWidth();
                        g.drawLine(x - 1, chieuCaoDaVe, x - 1, tongChieuCao);
                    }
                }
            }

            // Lấy scrollable tracks viewport chiều cao
            @Override
            public boolean getScrollableTracksViewportHeight() {
                return getPreferredSize().height < getParent().getHeight();
            }
        };

        tblKhamBenhThongTinBenhNhanLichSu.setName("examination.history");
        tblKhamBenhThongTinBenhNhanLichSu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblKhamBenhThongTinBenhNhanLichSu.getSelectionModel().addListSelectionListener(event -> {
            if (dangDungLaiLichSu || event.getValueIsAdjusting() || batLichSuLuotKhamDaChon == null) return;
            int dong = tblKhamBenhThongTinBenhNhanLichSu.getSelectedRow();
            if (dong >= 0) batLichSuLuotKhamDaChon.accept(lichSuLuotKhamCacMa.get(tblKhamBenhThongTinBenhNhanLichSu.convertRowIndexToModel(dong)));
        });
        tblKhamBenhThongTinBenhNhanLichSu.setFont(UngDungPhongChu.NHO);
        tblKhamBenhThongTinBenhNhanLichSu.setRowHeight(24);
        tblKhamBenhThongTinBenhNhanLichSu.setShowGrid(true);
        tblKhamBenhThongTinBenhNhanLichSu.setGridColor(new Color(235, 239, 244));
        tblKhamBenhThongTinBenhNhanLichSu.setBackground(Color.WHITE);
        tblKhamBenhThongTinBenhNhanLichSu.setSelectionBackground(new Color(215, 232, 250));
        tblKhamBenhThongTinBenhNhanLichSu.setSelectionForeground(Color.BLACK);

        JTableHeader thdKhamBenhThongTinBenhNhanTieuDe = tblKhamBenhThongTinBenhNhanLichSu.getTableHeader();
        thdKhamBenhThongTinBenhNhanTieuDe.setPreferredSize(new Dimension(100, 25));
        thdKhamBenhThongTinBenhNhanTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhThongTinBenhNhanTieuDe.setBackground(new Color(242, 245, 250));
        thdKhamBenhThongTinBenhNhanTieuDe.setForeground(new Color(25, 25, 25));
        thdKhamBenhThongTinBenhNhanTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 216, 224)));

        int[] cotCacDoRong = {26, 125, 105, 130, 165, 110, 95, 95, 95};
        for (int i = 0; i < cotCacDoRong.length; i++) {
            tblKhamBenhThongTinBenhNhanLichSu.getColumnModel().getColumn(i).setPreferredWidth(cotCacDoRong[i]);
        }
        tblKhamBenhThongTinBenhNhanLichSu.getColumnModel().getColumn(0).setMaxWidth(28);

        tblKhamBenhThongTinBenhNhanLichSu.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhThongTinBenhNhanBang2, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                return new HistoryStatusDotComponent(isSelected, value != null ? value.toString() : "");
            }
        });

        tblKhamBenhThongTinBenhNhanLichSu.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhThongTinBenhNhanBang, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lblKhamBenhThongTinBenhNhanThongTin = (JLabel) super.getTableCellRendererComponent(tblKhamBenhThongTinBenhNhanBang, value, isSelected, hasFocus, row, col);
                lblKhamBenhThongTinBenhNhanThongTin.setIcon(new CheckBoxMiniIcon());
                lblKhamBenhThongTinBenhNhanThongTin.setText(". " + (value != null ? value.toString() : ""));
                lblKhamBenhThongTinBenhNhanThongTin.setFont(UngDungPhongChu.NHO);
                return lblKhamBenhThongTinBenhNhanThongTin;
            }
        });

        JScrollPane scrKhamBenhThongTinBenhNhanCuon = new JScrollPane(tblKhamBenhThongTinBenhNhanLichSu);
        scrKhamBenhThongTinBenhNhanCuon.setColumnHeaderView(tblKhamBenhThongTinBenhNhanLichSu.getTableHeader());
        scrKhamBenhThongTinBenhNhanCuon.getViewport().setBackground(Color.WHITE);
        scrKhamBenhThongTinBenhNhanCuon.setBorder(BorderFactory.createLineBorder(new Color(205, 214, 226)));
        pnlKhamBenhThongTinBenhNhanKhung2.add(scrKhamBenhThongTinBenhNhanCuon, BorderLayout.CENTER);
        return pnlKhamBenhThongTinBenhNhanKhung2;
    }

    /** Gắn thông tin hành chính và trạng thái lượt khám hiện tại của bệnh nhân. */
    public void bindPatient(AdminPatientItem p) {
        if (p == null) return;
        showVerification(p.xacThuc);
        lblKhamBenhThongTinBenhNhanMaBN.setText(p.maThanhVien);
        lblKhamBenhThongTinBenhNhanMaBA.setText(p.maBenhAnBanGhi);
        lblKhamBenhThongTinBenhNhanTenBN.setText(p.tenThanhVien);
        lblKhamBenhThongTinBenhNhanGioiTinh.setText(p.gioiTinhThanhVien);
        lblKhamBenhThongTinBenhNhanNgaySinh.setText(p.ngaySinhThanhVien);
        lblKhamBenhThongTinBenhNhanTuoi.setText(p.bieuMauTuoi);
        lblKhamBenhThongTinBenhNhanDanToc.setText(p.danTocThanhVien != null && !p.danTocThanhVien.isBlank() ? p.danTocThanhVien : "Kinh");
        lblKhamBenhThongTinBenhNhanNgheNghiep.setText(p.ngheNghiepThanhVien != null ? p.ngheNghiepThanhVien : "");
        lblKhamBenhThongTinBenhNhanQuocTich.setText(p.quocTichThanhVien != null && !p.quocTichThanhVien.isBlank() ? p.quocTichThanhVien : "Việt Nam");
        lblKhamBenhThongTinBenhNhanDienThoai.setText(p.soDienThoaiThanhVien);
        lblKhamBenhThongTinBenhNhanDiaChi.setText(p.diaChiThanhVien);
        lblKhamBenhThongTinBenhNhanCmnd.setText(p.cccd != null ? p.cccd : "");
        lblKhamBenhThongTinBenhNhanDonTiepLuc.setText(p.ngayNhapVien);
        lblKhamBenhThongTinBenhNhanLoaiDonTiep.setText(p.loaiDangKyThanhVien != null && !p.loaiDangKyThanhVien.isBlank() ? p.loaiDangKyThanhVien : "Khám bệnh");
        lblKhamBenhThongTinBenhNhanDoiTuong.setText(p.loaiYeuCauThanhVien);
        lblKhamBenhThongTinBenhNhanSoVaoKhoa.setText("KKB/" + p.maThanhVien);
        lblKhamBenhThongTinBenhNhanMaDieuTri.setText(p.maHoaDonThanhVien);
        lblKhamBenhThongTinBenhNhanLyDoKham.setText(p.chanDoanThanhVien != null ? p.chanDoanThanhVien : "");
        lblKhamBenhThongTinBenhNhanKhoaPhong.setText(p.khoaThanhVien);
        lblKhamBenhThongTinBenhNhanBacSiKham.setText(p.bacSiThanhVien);
        lblKhamBenhThongTinBenhNhanBenhAn.setText("Khám đa khoa");
        lblKhamBenhThongTinBenhNhanNgayVao.setText(p.ngayNhapVien);
        lblKhamBenhThongTinBenhNhanNgayRa.setText(p.thoiGianRaVienThanhVien != null ? p.thoiGianRaVienThanhVien : "");
        lblKhamBenhThongTinBenhNhanXuTri.setText(KhamBenhManHinh.formatVisitStatus(p.trangThaiLuotKham));
        lblKhamBenhThongTinBenhNhanChanDoan.setText(p.chanDoanThanhVien);
    }

    /** Đổ danh sách lượt khám lịch sử từ DB (hoặc fallback từ item hiện tại nếu chưa có dữ liệu DB). */
    public void setVisitHistory(AdminPatientItem p, List<KhamBenhLichSuMatHang> historyRows) {
        dangDungLaiLichSu = true;
        try { rebuildVisitHistory(p, historyRows); }
        finally { dangDungLaiLichSu = false; }
    }

    private void rebuildVisitHistory(AdminPatientItem p, List<KhamBenhLichSuMatHang> historyRows) {
        lichSuLuotKhamCacMa.clear();
        moHinhLichSu.setRowCount(0);
        if (p == null) {
            return;
        }
        if (historyRows != null && !historyRows.isEmpty()) {
            for (KhamBenhLichSuMatHang dong : historyRows) {
                String nhapVien = dong.thoiGianNhapVien() != null ? dong.thoiGianNhapVien().format(NGAY_GIO_BO_DINH_DANG) : "";
                String raVien = dong.thoiGianXuatVien() != null ? dong.thoiGianXuatVien().format(NGAY_GIO_BO_DINH_DANG) : "";
                String luotKhamBhyt = "BHYT".equalsIgnoreCase(dong.loaiBenTra()) ? dong.soTheBHYT() : "";
                lichSuLuotKhamCacMa.add(dong.idLuotKham());
                moHinhLichSu.addRow(new Object[]{
                        dong.trangThaiLuotKham() != null ? dong.trangThaiLuotKham() : "",
                        nhapVien,
                        dong.loaiDangKy(),
                        dong.tenKhoa(),
                        dong.tenPhongKham(),
                        luotKhamBhyt,
                        p.ngaySinhThanhVien,
                        raVien,
                        KhamBenhManHinh.formatVisitStatus(dong.trangThaiLuotKham())
                });
            }
            return;
        }
        String loaiDangKy = p.loaiDangKyThanhVien != null && !p.loaiDangKyThanhVien.isBlank() ? p.loaiDangKyThanhVien : "Khám bệnh";
        String tenKhoa = p.tenKhoaThanhVien != null && !p.tenKhoaThanhVien.isBlank() ? p.tenKhoaThanhVien : "Khoa Khám Bệnh";
        String phongHienThi = p.phongKhamTenPhong != null && !p.phongKhamTenPhong.isBlank() ? p.phongKhamTenPhong : p.khoaThanhVien;
        lichSuLuotKhamCacMa.add(p.maLuotKhamThanhVien);
        moHinhLichSu.addRow(new Object[]{
                p.trangThaiLuotKham,
                p.ngayNhapVien,
                loaiDangKy,
                tenKhoa,
                phongHienThi,
                p.soBhytThanhVien != null ? p.soBhytThanhVien : "",
                p.ngaySinhThanhVien,
                p.thoiGianRaVienThanhVien != null ? p.thoiGianRaVienThanhVien : "",
                KhamBenhManHinh.formatVisitStatus(p.trangThaiLuotKham)
        });
    }

    // Xóa trắng lịch sử
    public void clearHistory() {
        dangDungLaiLichSu = true;
        try { moHinhLichSu.setRowCount(0); lichSuLuotKhamCacMa.clear(); }
        finally { dangDungLaiLichSu = false; }
    }

    // Gán hồ sơ loại
    public void setRecordType(String recordType) {
        lblKhamBenhThongTinBenhNhanBenhAn.setText(recordType);
    }

    // Lấy lịch sử mô hình dữ liệu
    public DefaultTableModel getHistoryModel() {
        return moHinhLichSu;
    }

    // Thêm dòng
    private static void addRow(JPanel pnlKhamBenhThongTinBenhNhanKhung, GridBagConstraints c, int row,
                               String l1, JComponent cmpKhamBenhThongTinBenhNhanV1, int span1,
                               String l2, JComponent cmpKhamBenhThongTinBenhNhanV2, int span2,
                               String l3, JComponent cmpKhamBenhThongTinBenhNhanV3, int span3,
                               String l4, JComponent cmpKhamBenhThongTinBenhNhanV4, int span4) {
        c.gridy = row;
        int col = 0;

        String[] cacNhan = {l1, l2, l3, l4};
        JComponent[] vals = {cmpKhamBenhThongTinBenhNhanV1, cmpKhamBenhThongTinBenhNhanV2, cmpKhamBenhThongTinBenhNhanV3, cmpKhamBenhThongTinBenhNhanV4};
        int[] cacDoan = {span1, span2, span3, span4};

        for (int i = 0; i < 4; i++) {
            if (cacNhan[i] == null || vals[i] == null) continue;
            c.gridx = col++;
            c.gridwidth = 1;
            c.weightx = 0;
            pnlKhamBenhThongTinBenhNhanKhung.add(createFieldTitle(cacNhan[i]), c);

            c.gridx = col;
            c.gridwidth = cacDoan[i];
            c.weightx = cacDoan[i] >= 3 ? 0.50 : 0.25;
            pnlKhamBenhThongTinBenhNhanKhung.add(vals[i], c);
            col += cacDoan[i];
        }
        c.gridwidth = 1;
    }

    // Tạo ô nhập tiêu đề
    private static JLabel createFieldTitle(String text) {
        JLabel lblKhamBenhThongTinBenhNhanThongTin2 = new JLabel(text);
        lblKhamBenhThongTinBenhNhanThongTin2.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThongTinBenhNhanThongTin2.setForeground(new Color(45, 45, 45));
        lblKhamBenhThongTinBenhNhanThongTin2.setPreferredSize(new Dimension(76, 18));
        return lblKhamBenhThongTinBenhNhanThongTin2;
    }

    // Tạo giá trị nhãn
    private static JLabel createValueLabel(String text, boolean isNavy) {
        JLabel lblKhamBenhThongTinBenhNhanThongTin3 = new JLabel(text);
        lblKhamBenhThongTinBenhNhanThongTin3.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThongTinBenhNhanThongTin3.setForeground(isNavy ? new Color(0, 65, 155) : Color.BLACK);
        lblKhamBenhThongTinBenhNhanThongTin3.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 215, 222)));
        lblKhamBenhThongTinBenhNhanThongTin3.setPreferredSize(new Dimension(95, 18));
        return lblKhamBenhThongTinBenhNhanThongTin3;
    }

}
