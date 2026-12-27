package vn.clinicmanagement.desktop.modules.paraclinical.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import static vn.clinicmanagement.desktop.modules.paraclinical.components.LayMauBieuTuong.Kind.*;

/** Laboratory results workspace measured against the 1586 x 888 reference content area. */
public final class XetNghiemKetQuaBoCuc {
    public static final Color XANH_DUONG = new Color(0, 0, 205);
    public static final Color CHON = new Color(0, 130, 255);
    private static final Color DONG_CHI_TIET = new Color(185, 185, 185);
    public final JComboBox<String> cmpCanLamSangXetNghiemKetQuaLoaiNgay = new JComboBox<>(new String[]{"Ngày y lệnh", "Ngày lấy mẫu", "Ngày trả kết quả"});
    public final JComboBox<String> cmpCanLamSangXetNghiemKetQuaTrangThai2 = new JComboBox<>(new String[]{"(Tất cả phiếu)", "Đã lấy mẫu", "Đang thực hiện", "Đã duyệt KQ", "Đã trả KQ", "Đã hủy"});
    public final JCheckBox chkCanLamSangXetNghiemKetQuaNgoaiTru = new JCheckBox("Ngoại trú", true), chkCanLamSangXetNghiemKetQuaNoiTru = new JCheckBox("Nội trú", true);
    public final JButton btnCanLamSangXetNghiemKetQuaTrinhDon = tool(MENU, "Menu"), btnCanLamSangXetNghiemKetQuaIn = tool(PRINT, "In"), btnCanLamSangXetNghiemKetQuaLamMoi = tool(REFRESH, "Làm Mới"),
            btnCanLamSangXetNghiemKetQuaTimKiem = tool(SEARCH, "Tìm Kiếm"), btnCanLamSangXetNghiemKetQuaXoa = flat(CLEAR, ""),
            btnCanLamSangXetNghiemKetQuaPhongDen = flat(EXPAND, "Phóng To"), btnCanLamSangXetNghiemKetQuaLuu = flat(SAVE, "Lưu"), btnCanLamSangXetNghiemKetQuaLichSu = flat(HISTORY, "Lịch Sử"),
            btnCanLamSangXetNghiemKetQuaBieuDo = flat(CHART, "Biểu Đồ"), btnCanLamSangXetNghiemKetQuaThucHien = flat(COLLECT, "Thực Hiện"),
            btnCanLamSangXetNghiemKetQuaCauHinhCLS = flat(FORMULA, "Cấu hình CLS"), btnCanLamSangXetNghiemKetQuaHuyThucHien = flat(CANCEL_EXEC, "Hủy Thực Hiện"),
            btnCanLamSangXetNghiemKetQuaDuyetKetQua = flat(APPROVE, "Duyệt Kết Quả"), btnCanLamSangXetNghiemKetQuaHuyDuyet = flat(CANCEL_EXEC, "Hủy Duyệt"),
            btnCanLamSangXetNghiemKetQuaTraKetQua = flat(COLLECT, "Trả Kết Quả"), btnCanLamSangXetNghiemKetQuaInKetQua3 = flat(PRINT, "In Kết Quả (F3)");
    public final JLabel lblCanLamSangXetNghiemKetQuaBenhNhan = banner(true), lblCanLamSangXetNghiemKetQuaBaoHiem = banner(false), lblCanLamSangXetNghiemKetQuaDiaChi = banner(false),
            lblCanLamSangXetNghiemKetQuaLoaiBaoHiem = label(" "), lblCanLamSangXetNghiemKetQuaTyLeBaoHiem = label(" ");
    public final JTextField txtCanLamSangXetNghiemKetQuaTuKhoa = new JTextField();
    public final JTextField txtCanLamSangXetNghiemKetQuaKetLuan = new JTextField();
    public final JComboBox<String> cmpCanLamSangXetNghiemKetQuaPhong = new JComboBox<>(new String[]{"(Tất cả phòng xét nghiệm)"});
    public final JLabel lblCanLamSangXetNghiemKetQuaMaChiDinhVien2 = value(), lblCanLamSangXetNghiemKetQuaMaThucHien = value(), lblCanLamSangXetNghiemKetQuaMaVach = value(), lblCanLamSangXetNghiemKetQuaChanDoan = value(),
            lblCanLamSangXetNghiemKetQuaDaChiDinh = value(), lblCanLamSangXetNghiemKetQuaDaThu = value(), lblCanLamSangXetNghiemKetQuaDaThucHien = value(), lblCanLamSangXetNghiemKetQuaPhanHoi = label(" ");
    private boolean dangThucThiCheDo = false;
    public final DefaultTableModel moHinhHangDoiThanhVien = new DefaultTableModel(new String[]{"", "Barcode", "Tên Bệnh Nhân", "STT Lấy"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    public final DefaultTableModel moHinhKetQua = new DefaultTableModel(new String[]{"Tên Xét Nghiệm", "SL", "Kết Quả", "Đơn Vị", "Loại Bệnh Phẩm", "Ghi Chú (Thực Hiện)", "Máy XN/Người Nhập", "Mã XN"}, 0) {
        @Override public boolean isCellEditable(int row, int col) {
            return dangThucThiCheDo && row > 0 && (col == 2 || col == 3 || col == 5);
        }
    };
    public final JTable tblCanLamSangXetNghiemKetQuaHangDoi = new JTable(moHinhHangDoiThanhVien) {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(new Color(220, 222, 226));
            int batDau = getRowCount() * getRowHeight();
            for (int y = batDau; y < getHeight(); y += getRowHeight()) g.drawLine(0, y, getWidth(), y);
            int x = 0;
            for (int c = 0; c < getColumnCount(); c++) {
                x += getColumnModel().getColumn(c).getWidth(); g.drawLine(x, batDau, x, getHeight());
            }
        }
    };
    public final JTable tblCanLamSangXetNghiemKetQuaKetQua = new JTable(moHinhKetQua);
    public final JPanel pnlCanLamSangXetNghiemKetQuaCongCu = toolbar();
    public final JPanel pnlCanLamSangXetNghiemKetQuaSieuDuLieu = metadata();
    public final JButton btnCanLamSangXetNghiemKetQuaTuyChon = new JButton("◀ Tùy Chọn ▾");
    public final JLabel lblCanLamSangXetNghiemKetQuaTatCaPhieu0 = new JLabel("Tất cả phiếu (0)", SwingConstants.CENTER);
    public final JLabel lblCanLamSangXetNghiemKetQuaNgayKhoang = new JLabel(" ", SwingConstants.LEFT);
    public final JPanel pnlCanLamSangXetNghiemKetQuaTuyChonTieuDe = buildOptionsHeaderBar();
    public final JPanel pnlCanLamSangXetNghiemKetQuaKhoangNgay = buildDateRangeBar();
    public final JPanel pnlCanLamSangXetNghiemKetQuaTimKiemCatBo = searchStrip();
    public final JPanel pnlCanLamSangXetNghiemKetQuaChanTrangHangDoi = new JPanel(new BorderLayout());
    public final JPanel pnlCanLamSangXetNghiemKetQuaDieuKhien = controls();
    public final vn.clinicmanagement.desktop.core.components.ThanhPhanTrang thanhPhanTrangHangDoi =
            new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50, true);
    public final JScrollPane scrCanLamSangXetNghiemKetQuaHangDoiKhungCuon;
    public final JScrollPane scrCanLamSangXetNghiemKetQuaKetQuaKhungCuon;
    public final JSplitPane splCanLamSangXetNghiemKetQuaTach;
    private double tyLeThanhVien = 1;
    private int chieuRongCuoiMayChu = -1;

    public XetNghiemKetQuaBoCuc(JPanel pnlCanLamSangXetNghiemKetQuaKhungChua2) {
        pnlCanLamSangXetNghiemKetQuaKhungChua2.setLayout(new BorderLayout()); pnlCanLamSangXetNghiemKetQuaKhungChua2.setBackground(Color.WHITE);
        pnlCanLamSangXetNghiemKetQuaKhungChua2.setPreferredSize(new Dimension(1586, 888));
        configureTable(tblCanLamSangXetNghiemKetQuaHangDoi); configureTable(tblCanLamSangXetNghiemKetQuaKetQua);
        tblCanLamSangXetNghiemKetQuaHangDoi.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tblCanLamSangXetNghiemKetQuaHangDoi.setFillsViewportHeight(true); tblCanLamSangXetNghiemKetQuaHangDoi.setShowGrid(true);
        tblCanLamSangXetNghiemKetQuaHangDoi.setGridColor(new Color(220, 222, 226));
        tblCanLamSangXetNghiemKetQuaKetQua.setShowGrid(false);
        scrCanLamSangXetNghiemKetQuaHangDoiKhungCuon = scroll(tblCanLamSangXetNghiemKetQuaHangDoi);
        scrCanLamSangXetNghiemKetQuaHangDoiKhungCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrCanLamSangXetNghiemKetQuaKetQuaKhungCuon = scroll(tblCanLamSangXetNghiemKetQuaKetQua);
        JPanel pnlCanLamSangXetNghiemKetQuaTrai = new JPanel(new BorderLayout()); pnlCanLamSangXetNghiemKetQuaTrai.setMinimumSize(new Dimension());
        JPanel pnlCanLamSangXetNghiemKetQuaTraiPhiaTren = new JPanel();
        pnlCanLamSangXetNghiemKetQuaTraiPhiaTren.setLayout(new BoxLayout(pnlCanLamSangXetNghiemKetQuaTraiPhiaTren, BoxLayout.Y_AXIS));
        pnlCanLamSangXetNghiemKetQuaTraiPhiaTren.add(pnlCanLamSangXetNghiemKetQuaTuyChonTieuDe);
        pnlCanLamSangXetNghiemKetQuaTraiPhiaTren.add(pnlCanLamSangXetNghiemKetQuaKhoangNgay);
        pnlCanLamSangXetNghiemKetQuaTraiPhiaTren.add(pnlCanLamSangXetNghiemKetQuaTimKiemCatBo);
        pnlCanLamSangXetNghiemKetQuaTrai.add(pnlCanLamSangXetNghiemKetQuaTraiPhiaTren, BorderLayout.NORTH); pnlCanLamSangXetNghiemKetQuaTrai.add(scrCanLamSangXetNghiemKetQuaHangDoiKhungCuon);
        cmpCanLamSangXetNghiemKetQuaPhong.setFont(UngDungPhongChu.XET_NGHIEM); cmpCanLamSangXetNghiemKetQuaPhong.setForeground(Color.RED);
        pnlCanLamSangXetNghiemKetQuaChanTrangHangDoi.add(cmpCanLamSangXetNghiemKetQuaPhong); pnlCanLamSangXetNghiemKetQuaChanTrangHangDoi.setBorder(new MatteBorder(1, 0, 0, 0, DONG_CHI_TIET));
        JPanel pnlChanTrangTrai = new JPanel(new BorderLayout());
        pnlChanTrangTrai.add(thanhPhanTrangHangDoi, BorderLayout.NORTH);
        pnlChanTrangTrai.add(pnlCanLamSangXetNghiemKetQuaChanTrangHangDoi, BorderLayout.SOUTH);
        pnlCanLamSangXetNghiemKetQuaTrai.add(pnlChanTrangTrai, BorderLayout.SOUTH);
        JPanel pnlCanLamSangXetNghiemKetQuaPhai = new JPanel(new BorderLayout()); pnlCanLamSangXetNghiemKetQuaPhai.setBackground(Color.WHITE); pnlCanLamSangXetNghiemKetQuaPhai.setMinimumSize(new Dimension());
        pnlCanLamSangXetNghiemKetQuaPhai.add(pnlCanLamSangXetNghiemKetQuaSieuDuLieu, BorderLayout.NORTH);
        // A real category row scrolls with the result, followed by test rows.
        scrCanLamSangXetNghiemKetQuaKetQuaKhungCuon.setRowHeaderView(null);
        pnlCanLamSangXetNghiemKetQuaPhai.add(scrCanLamSangXetNghiemKetQuaKetQuaKhungCuon);
        pnlCanLamSangXetNghiemKetQuaPhai.add(pnlCanLamSangXetNghiemKetQuaDieuKhien, BorderLayout.SOUTH);
        splCanLamSangXetNghiemKetQuaTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlCanLamSangXetNghiemKetQuaTrai, pnlCanLamSangXetNghiemKetQuaPhai);
        splCanLamSangXetNghiemKetQuaTach.setBorder(null); splCanLamSangXetNghiemKetQuaTach.setDividerSize(2); splCanLamSangXetNghiemKetQuaTach.setContinuousLayout(true); splCanLamSangXetNghiemKetQuaTach.setResizeWeight(388.0 / 1586);
        pnlCanLamSangXetNghiemKetQuaKhungChua2.add(pnlCanLamSangXetNghiemKetQuaCongCu, BorderLayout.NORTH); pnlCanLamSangXetNghiemKetQuaKhungChua2.add(splCanLamSangXetNghiemKetQuaTach);
        btnCanLamSangXetNghiemKetQuaLuu.setEnabled(false); btnCanLamSangXetNghiemKetQuaThucHien.setEnabled(false); btnCanLamSangXetNghiemKetQuaLichSu.setEnabled(false); btnCanLamSangXetNghiemKetQuaBieuDo.setEnabled(false);
        DefaultTableCellRenderer rdrCanLamSangXetNghiemKetQuaCanGiua = new DefaultTableCellRenderer(); rdrCanLamSangXetNghiemKetQuaCanGiua.setHorizontalAlignment(SwingConstants.CENTER);
        tblCanLamSangXetNghiemKetQuaKetQua.getColumnModel().getColumn(1).setCellRenderer(rdrCanLamSangXetNghiemKetQuaCanGiua);
        tblCanLamSangXetNghiemKetQuaKetQua.getColumnModel().getColumn(2).setCellRenderer(rdrCanLamSangXetNghiemKetQuaCanGiua);
        tblCanLamSangXetNghiemKetQuaKetQua.getColumnModel().getColumn(3).setCellRenderer(rdrCanLamSangXetNghiemKetQuaCanGiua);
    }

    // Xử lý thanh công cụ
    private JPanel toolbar() {
        JPanel pnlCanLamSangXetNghiemKetQuaHuyHieu = new JPanel(new GridLayout(2, 1)); pnlCanLamSangXetNghiemKetQuaHuyHieu.setOpaque(false);
        pnlCanLamSangXetNghiemKetQuaHuyHieu.setBorder(new MatteBorder(0, 1, 0, 0, DONG_CHI_TIET)); pnlCanLamSangXetNghiemKetQuaHuyHieu.add(lblCanLamSangXetNghiemKetQuaLoaiBaoHiem); pnlCanLamSangXetNghiemKetQuaHuyHieu.add(lblCanLamSangXetNghiemKetQuaTyLeBaoHiem);
        JPanel pnlCanLamSangXetNghiemKetQuaNoiDung2 = new JPanel(null) {
            @Override public void doLayout() {
                int w = Math.max(820, getWidth());
                btnCanLamSangXetNghiemKetQuaTrinhDon.setBounds(4, 2, 46, 53);
                btnCanLamSangXetNghiemKetQuaIn.setBounds(52, 2, 42, 53);
                cmpCanLamSangXetNghiemKetQuaLoaiNgay.setBounds(100, 4, 152, 24);
                cmpCanLamSangXetNghiemKetQuaTrangThai2.setBounds(100, 30, 152, 24);
                chkCanLamSangXetNghiemKetQuaNgoaiTru.setBounds(258, 4, 78, 22);
                chkCanLamSangXetNghiemKetQuaNoiTru.setBounds(258, 30, 78, 22);
                btnCanLamSangXetNghiemKetQuaLamMoi.setBounds(340, 2, 58, 53);
                btnCanLamSangXetNghiemKetQuaTimKiem.setBounds(400, 2, 62, 53);

                int huyHieuChieuRong = 64;
                int bangThongBaoX = 470;
                int bangThongBaoChieuRong = Math.max(180, w - bangThongBaoX - huyHieuChieuRong - 8);
                lblCanLamSangXetNghiemKetQuaBenhNhan.setBounds(bangThongBaoX, 3, bangThongBaoChieuRong, 18);
                lblCanLamSangXetNghiemKetQuaBaoHiem.setBounds(bangThongBaoX, 21, bangThongBaoChieuRong, 17);
                lblCanLamSangXetNghiemKetQuaDiaChi.setBounds(bangThongBaoX, 38, bangThongBaoChieuRong, 17);
                pnlCanLamSangXetNghiemKetQuaHuyHieu.setBounds(w - huyHieuChieuRong, 1, huyHieuChieuRong, 55);
            }
        };
        pnlCanLamSangXetNghiemKetQuaNoiDung2.setOpaque(true); pnlCanLamSangXetNghiemKetQuaNoiDung2.setBackground(new Color(249, 249, 249));
        pnlCanLamSangXetNghiemKetQuaNoiDung2.setBorder(new MatteBorder(0, 0, 1, 0, DONG_CHI_TIET));
        pnlCanLamSangXetNghiemKetQuaNoiDung2.setPreferredSize(new Dimension(0, 58));
        for (JComboBox<String> cmpCanLamSangXetNghiemKetQuaDieuKhien2 : java.util.List.of(cmpCanLamSangXetNghiemKetQuaLoaiNgay, cmpCanLamSangXetNghiemKetQuaTrangThai2)) cmpCanLamSangXetNghiemKetQuaDieuKhien2.setFont(UngDungPhongChu.NHO);
        for (JCheckBox chkCanLamSangXetNghiemKetQuaKiemTra : java.util.List.of(chkCanLamSangXetNghiemKetQuaNgoaiTru, chkCanLamSangXetNghiemKetQuaNoiTru)) {
            chkCanLamSangXetNghiemKetQuaKiemTra.setFont(UngDungPhongChu.NHO); chkCanLamSangXetNghiemKetQuaKiemTra.setOpaque(false);
            chkCanLamSangXetNghiemKetQuaKiemTra.setMargin(new Insets(0, 0, 0, 0)); chkCanLamSangXetNghiemKetQuaKiemTra.setIconTextGap(3);
        }
        lblCanLamSangXetNghiemKetQuaLoaiBaoHiem.setFont(UngDungPhongChu.LAY_MAU_BANG_THONG_BAO); lblCanLamSangXetNghiemKetQuaLoaiBaoHiem.setForeground(Color.RED);
        lblCanLamSangXetNghiemKetQuaLoaiBaoHiem.setHorizontalAlignment(SwingConstants.CENTER);
        lblCanLamSangXetNghiemKetQuaTyLeBaoHiem.setFont(UngDungPhongChu.LAY_MAU_BANG_THONG_BAO); lblCanLamSangXetNghiemKetQuaTyLeBaoHiem.setForeground(XANH_DUONG);
        lblCanLamSangXetNghiemKetQuaTyLeBaoHiem.setHorizontalAlignment(SwingConstants.CENTER);
        for (Component c : java.util.List.of(btnCanLamSangXetNghiemKetQuaTrinhDon, btnCanLamSangXetNghiemKetQuaIn, cmpCanLamSangXetNghiemKetQuaLoaiNgay, cmpCanLamSangXetNghiemKetQuaTrangThai2, chkCanLamSangXetNghiemKetQuaNgoaiTru, chkCanLamSangXetNghiemKetQuaNoiTru,
                btnCanLamSangXetNghiemKetQuaLamMoi, btnCanLamSangXetNghiemKetQuaTimKiem, lblCanLamSangXetNghiemKetQuaBenhNhan, lblCanLamSangXetNghiemKetQuaBaoHiem, lblCanLamSangXetNghiemKetQuaDiaChi, pnlCanLamSangXetNghiemKetQuaHuyHieu)) {
            pnlCanLamSangXetNghiemKetQuaNoiDung2.add(c);
        }
        return pnlCanLamSangXetNghiemKetQuaNoiDung2;
    }

    // Thanh Tùy Chọn + tiêu đề bộ lọc ở đầu hàng đợi Xét Nghiệm
    private JPanel buildOptionsHeaderBar() {
        JPanel pnlCanLamSangXetNghiemKetQuaKhung2 = new JPanel(new BorderLayout(0, 0));
        pnlCanLamSangXetNghiemKetQuaKhung2.setBackground(new Color(235, 241, 248));
        pnlCanLamSangXetNghiemKetQuaKhung2.setBorder(new MatteBorder(0, 0, 1, 0, new Color(195, 206, 220)));
        pnlCanLamSangXetNghiemKetQuaKhung2.setPreferredSize(new Dimension(265, 28));
        pnlCanLamSangXetNghiemKetQuaKhung2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        btnCanLamSangXetNghiemKetQuaTuyChon.setName("labResult.filterOptions");
        btnCanLamSangXetNghiemKetQuaTuyChon.setFont(UngDungPhongChu.NHO_DAM);
        btnCanLamSangXetNghiemKetQuaTuyChon.setForeground(new Color(28, 78, 138));
        btnCanLamSangXetNghiemKetQuaTuyChon.setBackground(new Color(235, 241, 248));
        btnCanLamSangXetNghiemKetQuaTuyChon.setFocusPainted(false);
        btnCanLamSangXetNghiemKetQuaTuyChon.setBorderPainted(false);
        btnCanLamSangXetNghiemKetQuaTuyChon.setContentAreaFilled(true);
        btnCanLamSangXetNghiemKetQuaTuyChon.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 0, 1, new Color(195, 206, 220)),
                new EmptyBorder(2, 8, 2, 8)));
        btnCanLamSangXetNghiemKetQuaTuyChon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCanLamSangXetNghiemKetQuaTuyChon.setToolTipText("Lọc danh sách phiếu xét nghiệm theo trạng thái, đối tượng và khoảng ngày");

        lblCanLamSangXetNghiemKetQuaTatCaPhieu0.setFont(UngDungPhongChu.NHO_DAM);
        lblCanLamSangXetNghiemKetQuaTatCaPhieu0.setForeground(new Color(30, 41, 59));
        lblCanLamSangXetNghiemKetQuaTatCaPhieu0.setOpaque(true);
        lblCanLamSangXetNghiemKetQuaTatCaPhieu0.setBackground(new Color(252, 244, 214));
        lblCanLamSangXetNghiemKetQuaTatCaPhieu0.setBorder(new EmptyBorder(2, 6, 2, 6));

        pnlCanLamSangXetNghiemKetQuaKhung2.add(btnCanLamSangXetNghiemKetQuaTuyChon, BorderLayout.WEST);
        pnlCanLamSangXetNghiemKetQuaKhung2.add(lblCanLamSangXetNghiemKetQuaTatCaPhieu0, BorderLayout.CENTER);
        return pnlCanLamSangXetNghiemKetQuaKhung2;
    }

    // Dải hiển thị khoảng ngày xét nghiệm (bấm để chọn nhanh Hôm nay / 7 ngày / 30 ngày)
    private JPanel buildDateRangeBar() {
        JPanel pnlCanLamSangXetNghiemKetQuaKhung = new JPanel(new BorderLayout(4, 0));
        pnlCanLamSangXetNghiemKetQuaKhung.setBackground(new Color(255, 255, 207));
        pnlCanLamSangXetNghiemKetQuaKhung.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, DONG_CHI_TIET),
                new EmptyBorder(2, 6, 2, 6)));
        pnlCanLamSangXetNghiemKetQuaKhung.setPreferredSize(new Dimension(265, 24));
        pnlCanLamSangXetNghiemKetQuaKhung.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        lblCanLamSangXetNghiemKetQuaNgayKhoang.setFont(UngDungPhongChu.NHO);
        lblCanLamSangXetNghiemKetQuaNgayKhoang.setForeground(new Color(70, 65, 42));
        lblCanLamSangXetNghiemKetQuaNgayKhoang.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanLamSangXetNghiemKetQuaNgayKhoang.setToolTipText("Bấm để chọn khoảng ngày xét nghiệm");
        JLabel lblCanLamSangXetNghiemKetQuaGoiY = new JLabel("▾");
        lblCanLamSangXetNghiemKetQuaGoiY.setFont(UngDungPhongChu.NHO);
        lblCanLamSangXetNghiemKetQuaGoiY.setForeground(new Color(90, 90, 90));
        pnlCanLamSangXetNghiemKetQuaKhung.add(lblCanLamSangXetNghiemKetQuaNgayKhoang, BorderLayout.CENTER);
        pnlCanLamSangXetNghiemKetQuaKhung.add(lblCanLamSangXetNghiemKetQuaGoiY, BorderLayout.EAST);
        return pnlCanLamSangXetNghiemKetQuaKhung;
    }

    // Tìm kiếm strip
    private JPanel searchStrip() {
        JPanel pnlCanLamSangXetNghiemKetQuaNoiDung = new JPanel(new BorderLayout()); pnlCanLamSangXetNghiemKetQuaNoiDung.setBackground(new Color(255, 255, 216));
        pnlCanLamSangXetNghiemKetQuaNoiDung.setBorder(new MatteBorder(0, 0, 1, 0, DONG_CHI_TIET));
        pnlCanLamSangXetNghiemKetQuaNoiDung.setPreferredSize(new Dimension(265, 30));
        pnlCanLamSangXetNghiemKetQuaNoiDung.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        txtCanLamSangXetNghiemKetQuaTuKhoa.setFont(UngDungPhongChu.XET_NGHIEM_DAM); txtCanLamSangXetNghiemKetQuaTuKhoa.setOpaque(false); txtCanLamSangXetNghiemKetQuaTuKhoa.setBorder(new EmptyBorder(0, 5, 0, 0));
        txtCanLamSangXetNghiemKetQuaTuKhoa.putClientProperty("JTextField.placeholderText", "Barcode, tên bệnh nhân");
        btnCanLamSangXetNghiemKetQuaXoa.setPreferredSize(new Dimension(32, 28)); btnCanLamSangXetNghiemKetQuaXoa.setBorder(BorderFactory.createLineBorder(new Color(190,190,190))); pnlCanLamSangXetNghiemKetQuaNoiDung.add(txtCanLamSangXetNghiemKetQuaTuKhoa); pnlCanLamSangXetNghiemKetQuaNoiDung.add(btnCanLamSangXetNghiemKetQuaXoa, BorderLayout.EAST); return pnlCanLamSangXetNghiemKetQuaNoiDung;
    }

    // Xử lý metadata
    private JPanel metadata() {
        LayMauBoCuc cmpCanLamSangXetNghiemKetQuaDieuKhien3 = new LayMauBoCuc(1198, 167);
        cmpCanLamSangXetNghiemKetQuaDieuKhien3.setBorder(new MatteBorder(0, 0, 1, 0, DONG_CHI_TIET));
        cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(label("Mã phiếu chỉ định :"), 7, 2, 178, 31); cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(lblCanLamSangXetNghiemKetQuaMaChiDinhVien2, 185, 2, 222, 29);
        cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(label("Mã phiếu thực hiện :"), 424, 2, 185, 31); cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(lblCanLamSangXetNghiemKetQuaMaThucHien, 609, 2, 178, 29);
        cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(label("Barcode :"), 804, 2, 96, 31);
        lblCanLamSangXetNghiemKetQuaMaVach.setFont(UngDungPhongChu.LAY_MAU_MA_VACH); lblCanLamSangXetNghiemKetQuaMaVach.setForeground(new Color(199, 0, 0));
        lblCanLamSangXetNghiemKetQuaMaVach.setHorizontalAlignment(SwingConstants.CENTER); cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(lblCanLamSangXetNghiemKetQuaMaVach, 900, 2, 193, 29);
        JLabel[] cacGiaTri = {lblCanLamSangXetNghiemKetQuaChanDoan, lblCanLamSangXetNghiemKetQuaDaChiDinh, lblCanLamSangXetNghiemKetQuaDaThu, lblCanLamSangXetNghiemKetQuaDaThucHien};
        String[] cacChuThich = {"Chẩn đoán :", "Thông tin chỉ định :", "Thông tin lấy mẫu :", "Thông tin thực hiện :"};
        for (int i = 0; i < 4; i++) {
            cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(label(cacChuThich[i]), 7, 34 + 32 * i, 178, 31);
            cmpCanLamSangXetNghiemKetQuaDieuKhien3.place(cacGiaTri[i], 185, 34 + 32 * i, 1004, 29);
        }
        return cmpCanLamSangXetNghiemKetQuaDieuKhien3;
    }

    // Xử lý controls
    private JPanel controls() {
        LayMauBoCuc cmpCanLamSangXetNghiemKetQuaDieuKhien = new LayMauBoCuc(1198, 114); cmpCanLamSangXetNghiemKetQuaDieuKhien.setOpaque(true); cmpCanLamSangXetNghiemKetQuaDieuKhien.setBackground(new Color(249, 249, 249));
        JPanel pnlCanLamSangXetNghiemKetQuaBanGhi = new JPanel(new BorderLayout(6, 0)); pnlCanLamSangXetNghiemKetQuaBanGhi.setBackground(new Color(245, 250, 253));
        pnlCanLamSangXetNghiemKetQuaBanGhi.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(DONG_CHI_TIET), new EmptyBorder(0, 8, 0, 8)));
        JLabel lblCanLamSangXetNghiemKetQuaKetLuan = new JLabel("Kết luận:");
        lblCanLamSangXetNghiemKetQuaKetLuan.setFont(UngDungPhongChu.XET_NGHIEM);
        lblCanLamSangXetNghiemKetQuaKetLuan.setForeground(new Color(105, 112, 118));
        txtCanLamSangXetNghiemKetQuaKetLuan.setFont(UngDungPhongChu.XET_NGHIEM);
        txtCanLamSangXetNghiemKetQuaKetLuan.setOpaque(false);
        txtCanLamSangXetNghiemKetQuaKetLuan.setBorder(new EmptyBorder(0, 2, 0, 2));
        txtCanLamSangXetNghiemKetQuaKetLuan.setEditable(false);
        lblCanLamSangXetNghiemKetQuaPhanHoi.addPropertyChangeListener("text", e -> {
            String msg = String.valueOf(e.getNewValue());
            cmpCanLamSangXetNghiemKetQuaDieuKhien.setToolTipText(msg);
            txtCanLamSangXetNghiemKetQuaKetLuan.setToolTipText(msg);
        });
        pnlCanLamSangXetNghiemKetQuaBanGhi.add(lblCanLamSangXetNghiemKetQuaKetLuan, BorderLayout.WEST);
        pnlCanLamSangXetNghiemKetQuaBanGhi.add(txtCanLamSangXetNghiemKetQuaKetLuan, BorderLayout.CENTER);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(pnlCanLamSangXetNghiemKetQuaBanGhi, 0, 0, 888, 45);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaPhongDen, 889, 0, 184, 45);
        JPanel pnlCanLamSangXetNghiemKetQuaTrenVachNgan = new JPanel(); pnlCanLamSangXetNghiemKetQuaTrenVachNgan.setBackground(DONG_CHI_TIET); cmpCanLamSangXetNghiemKetQuaDieuKhien.place(pnlCanLamSangXetNghiemKetQuaTrenVachNgan, 1073, 4, 1, 37);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaLuu, 1075, 0, 122, 45);
        JSeparator sepCanLamSangXetNghiemKetQuaDauPhanCach = new JSeparator(); cmpCanLamSangXetNghiemKetQuaDieuKhien.place(sepCanLamSangXetNghiemKetQuaDauPhanCach, 0, 45, 1198, 1);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaLichSu, 10, 55, 122, 48); cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaBieuDo, 142, 55, 133, 48);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaCauHinhCLS, 695, 54, 178, 49);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaHuyThucHien, 878, 54, 162, 49);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaDuyetKetQua, 1044, 54, 152, 49);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaHuyDuyet, 882, 54, 158, 49);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaTraKetQua, 1044, 54, 152, 49);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaInKetQua3, 1030, 54, 166, 49);
        JPanel pnlCanLamSangXetNghiemKetQuaVachNgan = new JPanel(); pnlCanLamSangXetNghiemKetQuaVachNgan.setBackground(DONG_CHI_TIET); cmpCanLamSangXetNghiemKetQuaDieuKhien.place(pnlCanLamSangXetNghiemKetQuaVachNgan, 1042, 55, 1, 48);
        cmpCanLamSangXetNghiemKetQuaDieuKhien.place(btnCanLamSangXetNghiemKetQuaThucHien, 1062, 54, 135, 49);
        btnCanLamSangXetNghiemKetQuaCauHinhCLS.setVisible(false);
        btnCanLamSangXetNghiemKetQuaHuyThucHien.setVisible(false);
        btnCanLamSangXetNghiemKetQuaDuyetKetQua.setVisible(false);
        btnCanLamSangXetNghiemKetQuaHuyDuyet.setVisible(false);
        btnCanLamSangXetNghiemKetQuaTraKetQua.setVisible(false);
        btnCanLamSangXetNghiemKetQuaInKetQua3.setVisible(false);
        return cmpCanLamSangXetNghiemKetQuaDieuKhien;
    }

    // Gán quy trình giai đoạn
    public void setWorkflowStage(TrangThaiChiDinhDichVu st) {
        boolean isExecuting = st != null && st.isExecuting();
        boolean isApproved = st != null && st.isApproved();
        boolean isReleased = st != null && st.isResultReleased();
        this.dangThucThiCheDo = isExecuting;
        txtCanLamSangXetNghiemKetQuaKetLuan.setEditable(isExecuting);
        btnCanLamSangXetNghiemKetQuaThucHien.setVisible(!isExecuting && !isApproved && !isReleased);
        btnCanLamSangXetNghiemKetQuaCauHinhCLS.setVisible(isExecuting);
        btnCanLamSangXetNghiemKetQuaHuyThucHien.setVisible(isExecuting);
        btnCanLamSangXetNghiemKetQuaDuyetKetQua.setVisible(isExecuting);
        btnCanLamSangXetNghiemKetQuaHuyDuyet.setText(isReleased ? "Hủy Trả KQ" : "Hủy Duyệt");
        btnCanLamSangXetNghiemKetQuaHuyDuyet.setVisible(isApproved || isReleased);
        btnCanLamSangXetNghiemKetQuaTraKetQua.setVisible(isApproved);
        btnCanLamSangXetNghiemKetQuaInKetQua3.setVisible(isReleased);
        pnlCanLamSangXetNghiemKetQuaDieuKhien.revalidate();
        pnlCanLamSangXetNghiemKetQuaDieuKhien.repaint();
        tblCanLamSangXetNghiemKetQuaKetQua.repaint();
    }

    // Gán quy trình giai đoạn
    public void setWorkflowStage(String status) {
        setWorkflowStage(status == null || status.isBlank() ? null : TrangThaiChiDinhDichVu.fromCode(status));
    }

    // Gán executing mode
    public void setExecutingMode(boolean executing) {
        setWorkflowStage(executing ? TrangThaiChiDinhDichVu.DANG_THUC_HIEN : null);
    }

    // Kiểm tra xem có phải executing mode
    public boolean isExecutingMode() { return dangThucThiCheDo; }

    // Đổi kích thước
    public void resize(JPanel pnlCanLamSangXetNghiemKetQuaKhungChua) {
        tyLeThanhVien = Math.max(0.45, Math.min(0.72, (pnlCanLamSangXetNghiemKetQuaKhungChua.getWidth() / 1586.0) * 0.68));
        pnlCanLamSangXetNghiemKetQuaCongCu.setPreferredSize(new Dimension(0, 58)); pnlCanLamSangXetNghiemKetQuaSieuDuLieu.setPreferredSize(new Dimension(0, 114));
        pnlCanLamSangXetNghiemKetQuaTimKiemCatBo.setPreferredSize(new Dimension(0, 26)); pnlCanLamSangXetNghiemKetQuaChanTrangHangDoi.setPreferredSize(new Dimension(0, 26));
        pnlCanLamSangXetNghiemKetQuaDieuKhien.setPreferredSize(new Dimension(0, 74)); btnCanLamSangXetNghiemKetQuaXoa.setPreferredSize(new Dimension(26, 24));
        tblCanLamSangXetNghiemKetQuaHangDoi.setRowHeight(40); tblCanLamSangXetNghiemKetQuaKetQua.setRowHeight(25);
        if (tblCanLamSangXetNghiemKetQuaKetQua.getRowCount() > 0) tblCanLamSangXetNghiemKetQuaKetQua.setRowHeight(0, 23);
        for (JTable tblCanLamSangXetNghiemKetQuaBang : java.util.List.of(tblCanLamSangXetNghiemKetQuaHangDoi, tblCanLamSangXetNghiemKetQuaKetQua)) tblCanLamSangXetNghiemKetQuaBang.getTableHeader().setPreferredSize(new Dimension(0, 25));
        int[] phai = {265, 45, 110, 78, 155, 195, 145, 95};
        configureQueueColumns();
        widths(tblCanLamSangXetNghiemKetQuaKetQua, phai);
        scrCanLamSangXetNghiemKetQuaKetQuaKhungCuon.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 14));
        resizeIcons(pnlCanLamSangXetNghiemKetQuaKhungChua);
        if (pnlCanLamSangXetNghiemKetQuaKhungChua.getWidth() != chieuRongCuoiMayChu) {
            chieuRongCuoiMayChu = pnlCanLamSangXetNghiemKetQuaKhungChua.getWidth();
            splCanLamSangXetNghiemKetQuaTach.setDividerLocation(Math.max(265, Math.min(310, (int) Math.round(pnlCanLamSangXetNghiemKetQuaKhungChua.getWidth() * 0.215))));
        }
    }

    // Căn cột bảng hàng đợi co giãn theo chiều rộng panel trái (không để khoảng trống khi kéo)
    private void configureQueueColumns() {
        var cm = tblCanLamSangXetNghiemKetQuaHangDoi.getColumnModel();
        if (cm.getColumnCount() < 4) return;
        cm.getColumn(0).setMinWidth(22); cm.getColumn(0).setMaxWidth(26); cm.getColumn(0).setPreferredWidth(24);
        cm.getColumn(1).setMinWidth(58); cm.getColumn(1).setMaxWidth(88); cm.getColumn(1).setPreferredWidth(70);
        cm.getColumn(2).setMinWidth(110); cm.getColumn(2).setMaxWidth(Integer.MAX_VALUE); cm.getColumn(2).setPreferredWidth(180);
        cm.getColumn(3).setMinWidth(34); cm.getColumn(3).setMaxWidth(46); cm.getColumn(3).setPreferredWidth(38);
    }

    // Xử lý scale
    public double scale() { return tyLeThanhVien; }
    // Xử lý widths
    private void widths(JTable tblCanLamSangXetNghiemKetQuaBang4, int[] widths) {
        for (int i = 0; i < widths.length; i++) {
            TableColumn cot = tblCanLamSangXetNghiemKetQuaBang4.getColumnModel().getColumn(i); cot.setMinWidth(0); cot.setMaxWidth(Integer.MAX_VALUE);
            cot.setPreferredWidth(widths[i]); cot.setWidth(widths[i]);
        }
    }
    // Đổi kích thước icons
    private void resizeIcons(Container parent) {
        for (Component c : parent.getComponents()) {
            if (c instanceof AbstractButton btnCanLamSangXetNghiemKetQuaDieuKhien && btnCanLamSangXetNghiemKetQuaDieuKhien.getIcon() instanceof LayMauBieuTuong bieuTuong)
                btnCanLamSangXetNghiemKetQuaDieuKhien.setIcon(new LayMauBieuTuong(bieuTuong.kind(), btnCanLamSangXetNghiemKetQuaDieuKhien == btnCanLamSangXetNghiemKetQuaXoa ? 16 : btnCanLamSangXetNghiemKetQuaDieuKhien == btnCanLamSangXetNghiemKetQuaThucHien ? 20 : 22));
            if (c instanceof Container khungChua2) resizeIcons(khungChua2);
        }
    }
    // Cuộn tới
    private static JScrollPane scroll(JTable tblCanLamSangXetNghiemKetQuaBang3) {
        JScrollPane scrCanLamSangXetNghiemKetQuaCuon = new JScrollPane(tblCanLamSangXetNghiemKetQuaBang3); scrCanLamSangXetNghiemKetQuaCuon.setBorder(null); scrCanLamSangXetNghiemKetQuaCuon.getViewport().setBackground(Color.WHITE);
        scrCanLamSangXetNghiemKetQuaCuon.setColumnHeaderView(tblCanLamSangXetNghiemKetQuaBang3.getTableHeader()); scrCanLamSangXetNghiemKetQuaCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrCanLamSangXetNghiemKetQuaCuon.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED); XetNghiemThanhCuon.install(scrCanLamSangXetNghiemKetQuaCuon); return scrCanLamSangXetNghiemKetQuaCuon;
    }
    // Cấu hình bảng
    private static void configureTable(JTable tblCanLamSangXetNghiemKetQuaBang2) {
        tblCanLamSangXetNghiemKetQuaBang2.setFont(UngDungPhongChu.XET_NGHIEM); tblCanLamSangXetNghiemKetQuaBang2.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tblCanLamSangXetNghiemKetQuaBang2.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); tblCanLamSangXetNghiemKetQuaBang2.setSelectionBackground(CHON); tblCanLamSangXetNghiemKetQuaBang2.setSelectionForeground(Color.WHITE);
        tblCanLamSangXetNghiemKetQuaBang2.setIntercellSpacing(new Dimension(1, 1)); tblCanLamSangXetNghiemKetQuaBang2.getTableHeader().setReorderingAllowed(false);
        tblCanLamSangXetNghiemKetQuaBang2.getTableHeader().setFont(UngDungPhongChu.TIEU_DE_XET_NGHIEM);
        tblCanLamSangXetNghiemKetQuaBang2.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblCanLamSangXetNghiemKetQuaDanhSach, Object v, boolean s, boolean f, int r, int col) {
                super.getTableCellRendererComponent(tblCanLamSangXetNghiemKetQuaDanhSach, v, false, false, r, col); setFont(tblCanLamSangXetNghiemKetQuaDanhSach.getTableHeader().getFont()); setBackground(Color.WHITE);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, new Color(225, 225, 225)), new EmptyBorder(0, tblCanLamSangXetNghiemKetQuaDanhSach.getColumnCount() == 8 && col == 0 ? 40 : 8, 0, 2)));
                return this;
            }
        });
    }
    // Tạo nhãn
    private static JLabel label(String text) { JLabel lblCanLamSangXetNghiemKetQuaThongTin = new JLabel(text); lblCanLamSangXetNghiemKetQuaThongTin.setFont(UngDungPhongChu.XET_NGHIEM); return lblCanLamSangXetNghiemKetQuaThongTin; }
    // Xử lý dải tiêu đề
    private static JLabel banner(boolean bold) {
        JLabel lblCanLamSangXetNghiemKetQuaThongTin2 = new JLabel(" ", SwingConstants.RIGHT); lblCanLamSangXetNghiemKetQuaThongTin2.setFont(bold ? UngDungPhongChu.LAY_MAU_BANG_THONG_BAO : UngDungPhongChu.XET_NGHIEM);
        lblCanLamSangXetNghiemKetQuaThongTin2.setForeground(new Color(145, 0, 0)); return lblCanLamSangXetNghiemKetQuaThongTin2;
    }
    // Lấy giá trị
    private static JLabel value() {
        JLabel lblCanLamSangXetNghiemKetQuaThongTin3 = label(" "); lblCanLamSangXetNghiemKetQuaThongTin3.setForeground(XANH_DUONG);
        lblCanLamSangXetNghiemKetQuaThongTin3.setBorder(new AbstractBorder() {
            @Override public Insets getBorderInsets(Component c) { return new Insets(0, 0, 1, 0); }
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                g.setColor(new Color(120, 120, 120)); for (int i=x; i<x+w; i+=2) g.drawLine(i,y+h-1,i,y+h-1);
            }
        }); return lblCanLamSangXetNghiemKetQuaThongTin3;
    }
    // Xử lý flat
    private static JButton flat(LayMauBieuTuong.Kind icon, String text) {
        JButton btnCanLamSangXetNghiemKetQuaThaoTac = new JButton(text, new LayMauBieuTuong(icon, 38)); btnCanLamSangXetNghiemKetQuaThaoTac.setFont(UngDungPhongChu.XET_NGHIEM);
        btnCanLamSangXetNghiemKetQuaThaoTac.setFocusPainted(false); btnCanLamSangXetNghiemKetQuaThaoTac.setContentAreaFilled(false); btnCanLamSangXetNghiemKetQuaThaoTac.setBorder(new EmptyBorder(0, 2, 0, 2)); return btnCanLamSangXetNghiemKetQuaThaoTac;
    }
    // Xử lý tool
    private static JButton tool(LayMauBieuTuong.Kind icon, String text) {
        JButton btnCanLamSangXetNghiemKetQuaThaoTac2 = flat(icon, text); btnCanLamSangXetNghiemKetQuaThaoTac2.setHorizontalTextPosition(SwingConstants.CENTER); btnCanLamSangXetNghiemKetQuaThaoTac2.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnCanLamSangXetNghiemKetQuaThaoTac2.setIconTextGap(3); return btnCanLamSangXetNghiemKetQuaThaoTac2;
    }
}
