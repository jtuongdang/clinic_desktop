package vn.clinicmanagement.desktop.modules.print.khambenh.xutri;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

/**
 * Cửa sổ xem trước và in Phiếu Khám Bệnh / Phiếu Chuyển Phòng Khám:
 * "In — Phiếu chuyển phòng khám"
 * Khớp 100% media_1793381633910_5fdd704b.jpg
 */
public class PhieuChuyenPhongKhamInHopThoai extends JDialog {

    private final String tenBenhNhanThanhVien;
    private final String maBenhNhanThanhVien;
    private final String dichPhongThanhVien;

    public PhieuChuyenPhongKhamInHopThoai(Window owner, String patientName, String patientCode, String targetRoom) {
        super(owner, "In — Phiếu chuyển phòng khám", ModalityType.MODELESS);
        this.tenBenhNhanThanhVien = patientName != null ? patientName : "";
        this.maBenhNhanThanhVien = patientCode != null ? patientCode : "";
        this.dichPhongThanhVien = targetRoom != null ? targetRoom : "";

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1100, 720);
        setLocationRelativeTo(owner);

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamChinh = createPreviewPanel(patientName, patientCode, targetRoom, null);

        setContentPane(pnlInKhamBenhPhieuChuyenPhongKhamChinh);
    }

    /**
     * Tạo Panel hoàn chỉnh cho màn hình xem trước in ấn (dùng cả trong Dialog và Snapshot Render)
     */
    public static JPanel createPreviewPanel(String pName, String pCode, String room, Runnable onPrint) {
        String ten = pName != null ? pName : "";
        String ma = pCode != null ? pCode : "";
        String dichPhong = room != null ? room : "";

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2 = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2.setBackground(new Color(90, 95, 105));

        // 1. Cột trái: Thanh công cụ in
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamTrai = new JPanel();
        pnlInKhamBenhPhieuChuyenPhongKhamTrai.setLayout(new BoxLayout(pnlInKhamBenhPhieuChuyenPhongKhamTrai, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChuyenPhongKhamTrai.setPreferredSize(new Dimension(135, 680));
        pnlInKhamBenhPhieuChuyenPhongKhamTrai.setBackground(new Color(245, 246, 248));
        pnlInKhamBenhPhieuChuyenPhongKhamTrai.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 210, 220)));

        // Nút In to với icon máy in
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamTrenDongIn = new JPanel(new BorderLayout(6, 0));
        pnlInKhamBenhPhieuChuyenPhongKhamTrenDongIn.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamTrenDongIn.setBorder(new EmptyBorder(6, 6, 6, 6));

        JButton btnInKhamBenhPhieuChuyenPhongKhamIn = new JButton();
        btnInKhamBenhPhieuChuyenPhongKhamIn.setLayout(new BorderLayout());
        btnInKhamBenhPhieuChuyenPhongKhamIn.setPreferredSize(new Dimension(72, 70));
        btnInKhamBenhPhieuChuyenPhongKhamIn.setBackground(Color.WHITE);
        btnInKhamBenhPhieuChuyenPhongKhamIn.setBorder(new LineBorder(new Color(180, 190, 205), 1));
        btnInKhamBenhPhieuChuyenPhongKhamIn.setFocusPainted(false);

        JLabel lblInKhamBenhPhieuChuyenPhongKhamMayInBieuTuong = new JLabel(vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(28, 28));
        lblInKhamBenhPhieuChuyenPhongKhamMayInBieuTuong.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamIn1 = new JLabel("<html><center>In<br>(Ctrl+P)<br>F1</center></html>");
        lblInKhamBenhPhieuChuyenPhongKhamIn1.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblInKhamBenhPhieuChuyenPhongKhamIn1.setHorizontalAlignment(SwingConstants.CENTER);
        lblInKhamBenhPhieuChuyenPhongKhamIn1.setForeground(new Color(50, 55, 65));

        btnInKhamBenhPhieuChuyenPhongKhamIn.add(lblInKhamBenhPhieuChuyenPhongKhamMayInBieuTuong, BorderLayout.CENTER);
        btnInKhamBenhPhieuChuyenPhongKhamIn.add(lblInKhamBenhPhieuChuyenPhongKhamIn1, BorderLayout.SOUTH);
        btnInKhamBenhPhieuChuyenPhongKhamIn.addActionListener(e -> {
            if (onPrint != null) onPrint.run();
        });
        pnlInKhamBenhPhieuChuyenPhongKhamTrenDongIn.add(btnInKhamBenhPhieuChuyenPhongKhamIn, BorderLayout.WEST);

        // Bản in + Checkbox bên phải nút In
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn = new JPanel();
        pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn.setLayout(new BoxLayout(pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn.setOpaque(false);

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamBanSao = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInKhamBenhPhieuChuyenPhongKhamBanSao.setOpaque(false);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamBanIn = new JLabel("Bản in");
        lblInKhamBenhPhieuChuyenPhongKhamBanIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JSpinner spnInKhamBenhPhieuChuyenPhongKhamBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spnInKhamBenhPhieuChuyenPhongKhamBanSao.setPreferredSize(new Dimension(36, 18));
        spnInKhamBenhPhieuChuyenPhongKhamBanSao.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        pnlInKhamBenhPhieuChuyenPhongKhamBanSao.add(lblInKhamBenhPhieuChuyenPhongKhamBanIn);
        pnlInKhamBenhPhieuChuyenPhongKhamBanSao.add(spnInKhamBenhPhieuChuyenPhongKhamBanSao);
        pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn.add(pnlInKhamBenhPhieuChuyenPhongKhamBanSao);

        JCheckBox chkInKhamBenhPhieuChuyenPhongKhamInTuDong = new JCheckBox("In tự động", true);
        chkInKhamBenhPhieuChuyenPhongKhamInTuDong.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        chkInKhamBenhPhieuChuyenPhongKhamInTuDong.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn.add(chkInKhamBenhPhieuChuyenPhongKhamInTuDong);

        JCheckBox chkInKhamBenhPhieuChuyenPhongKhamInTiep = new JCheckBox("In tiếp", false);
        chkInKhamBenhPhieuChuyenPhongKhamInTiep.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        chkInKhamBenhPhieuChuyenPhongKhamInTiep.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn.add(chkInKhamBenhPhieuChuyenPhongKhamInTiep);

        pnlInKhamBenhPhieuChuyenPhongKhamTrenDongIn.add(pnlInKhamBenhPhieuChuyenPhongKhamTuyChonIn, BorderLayout.CENTER);
        pnlInKhamBenhPhieuChuyenPhongKhamTrai.add(pnlInKhamBenhPhieuChuyenPhongKhamTrenDongIn);

        // Các thiết lập máy in phía dưới
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat = new JPanel();
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.setLayout(new BoxLayout(pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.setBorder(new EmptyBorder(0, 6, 6, 6));

        JLabel lblInKhamBenhPhieuChuyenPhongKhamMayIn = new JLabel("Máy In");
        lblInKhamBenhPhieuChuyenPhongKhamMayIn.setFont(UngDungPhongChu.NHO_DAM);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(lblInKhamBenhPhieuChuyenPhongKhamMayIn);

        JComboBox<String> cmpInKhamBenhPhieuChuyenPhongKhamMayIn = new JComboBox<>(new String[]{"Microsoft Print to PDF", "Canon LBP 2900"});
        cmpInKhamBenhPhieuChuyenPhongKhamMayIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        cmpInKhamBenhPhieuChuyenPhongKhamMayIn.setMaximumSize(new Dimension(122, 22));
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(cmpInKhamBenhPhieuChuyenPhongKhamMayIn);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(Box.createVerticalStrut(8));

        // Tùy chọn & Cấu hình máy in
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamOpt = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChuyenPhongKhamOpt.setOpaque(false);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamTuyChon = new JLabel("Tùy Chọn");
        lblInKhamBenhPhieuChuyenPhongKhamTuyChon.setFont(UngDungPhongChu.NHO_DAM);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamCauHinhMayIn = new JLabel("<html><u><font color='#0066CC'>Cấu hình máy in</font></u></html>");
        lblInKhamBenhPhieuChuyenPhongKhamCauHinhMayIn.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        lblInKhamBenhPhieuChuyenPhongKhamCauHinhMayIn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        pnlInKhamBenhPhieuChuyenPhongKhamOpt.add(lblInKhamBenhPhieuChuyenPhongKhamTuyChon, BorderLayout.WEST);
        pnlInKhamBenhPhieuChuyenPhongKhamOpt.add(lblInKhamBenhPhieuChuyenPhongKhamCauHinhMayIn, BorderLayout.EAST);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(pnlInKhamBenhPhieuChuyenPhongKhamOpt);

        JComboBox<String> cmpInKhamBenhPhieuChuyenPhongKhamTuoiBenhNhanPhamVi = new JComboBox<>(new String[]{"In tất cả các trang", "Trang hiện tại"});
        cmpInKhamBenhPhieuChuyenPhongKhamTuoiBenhNhanPhamVi.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        cmpInKhamBenhPhieuChuyenPhongKhamTuoiBenhNhanPhamVi.setMaximumSize(new Dimension(122, 22));
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(cmpInKhamBenhPhieuChuyenPhongKhamTuoiBenhNhanPhamVi);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(Box.createVerticalStrut(4));

        JLabel lblInKhamBenhPhieuChuyenPhongKhamTrangIn = new JLabel("Trang in");
        lblInKhamBenhPhieuChuyenPhongKhamTrangIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(lblInKhamBenhPhieuChuyenPhongKhamTrangIn);

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamHuong = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInKhamBenhPhieuChuyenPhongKhamHuong.setOpaque(false);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamChieuGiay = new JLabel("Chiều giấy");
        lblInKhamBenhPhieuChuyenPhongKhamChieuGiay.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        JComboBox<String> cmpInKhamBenhPhieuChuyenPhongKhamHuong = new JComboBox<>(new String[]{"Chiều dọc", "Chiều ngang"});
        cmpInKhamBenhPhieuChuyenPhongKhamHuong.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        cmpInKhamBenhPhieuChuyenPhongKhamHuong.setPreferredSize(new Dimension(72, 20));
        pnlInKhamBenhPhieuChuyenPhongKhamHuong.add(lblInKhamBenhPhieuChuyenPhongKhamChieuGiay);
        pnlInKhamBenhPhieuChuyenPhongKhamHuong.add(cmpInKhamBenhPhieuChuyenPhongKhamHuong);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(pnlInKhamBenhPhieuChuyenPhongKhamHuong);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(Box.createVerticalStrut(4));

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamKhoGiay = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInKhamBenhPhieuChuyenPhongKhamKhoGiay.setOpaque(false);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamKhoGiay = new JLabel("Khổ giấy");
        lblInKhamBenhPhieuChuyenPhongKhamKhoGiay.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        JComboBox<String> cmpInKhamBenhPhieuChuyenPhongKhamKichThuoc = new JComboBox<>(new String[]{"A4 (210mm x 297", "A5 (148mm x 210", "A6 (105mm x 148"});
        cmpInKhamBenhPhieuChuyenPhongKhamKichThuoc.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        cmpInKhamBenhPhieuChuyenPhongKhamKichThuoc.setPreferredSize(new Dimension(78, 20));
        pnlInKhamBenhPhieuChuyenPhongKhamKhoGiay.add(lblInKhamBenhPhieuChuyenPhongKhamKhoGiay);
        pnlInKhamBenhPhieuChuyenPhongKhamKhoGiay.add(cmpInKhamBenhPhieuChuyenPhongKhamKichThuoc);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(pnlInKhamBenhPhieuChuyenPhongKhamKhoGiay);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(Box.createVerticalStrut(6));

        JCheckBox chkInKhamBenhPhieuChuyenPhongKhamIn2Mat = new JCheckBox("In 2 mặt", false);
        chkInKhamBenhPhieuChuyenPhongKhamIn2Mat.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        chkInKhamBenhPhieuChuyenPhongKhamIn2Mat.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(chkInKhamBenhPhieuChuyenPhongKhamIn2Mat);

        JCheckBox chkInKhamBenhPhieuChuyenPhongKhamIn5VaoKhayGiay = new JCheckBox("In A5 vào khay giấy A4", false);
        chkInKhamBenhPhieuChuyenPhongKhamIn5VaoKhayGiay.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        chkInKhamBenhPhieuChuyenPhongKhamIn5VaoKhayGiay.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(chkInKhamBenhPhieuChuyenPhongKhamIn5VaoKhayGiay);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(Box.createVerticalStrut(12));

        // Xuất File
        JLabel lblInKhamBenhPhieuChuyenPhongKhamXuatFile = new JLabel("Xuất File...");
        lblInKhamBenhPhieuChuyenPhongKhamXuatFile.setFont(UngDungPhongChu.NHO_DAM);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(lblInKhamBenhPhieuChuyenPhongKhamXuatFile);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(Box.createVerticalStrut(4));

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamXuat = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlInKhamBenhPhieuChuyenPhongKhamXuat.setOpaque(false);

        JButton btnInKhamBenhPhieuChuyenPhongKhamPDF = new JButton("Pdf", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(16, 18));
        btnInKhamBenhPhieuChuyenPhongKhamPDF.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        btnInKhamBenhPhieuChuyenPhongKhamPDF.setPreferredSize(new Dimension(58, 38));
        btnInKhamBenhPhieuChuyenPhongKhamPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhPhieuChuyenPhongKhamPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhPhieuChuyenPhongKhamPDF.setBackground(Color.WHITE);


        pnlInKhamBenhPhieuChuyenPhongKhamXuat.add(btnInKhamBenhPhieuChuyenPhongKhamPDF);
        pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat.add(pnlInKhamBenhPhieuChuyenPhongKhamXuat);

        pnlInKhamBenhPhieuChuyenPhongKhamTrai.add(pnlInKhamBenhPhieuChuyenPhongKhamBieuMauCaiDat);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2.add(pnlInKhamBenhPhieuChuyenPhongKhamTrai, BorderLayout.WEST);

        // 2. Center: Giấy in A6 đặt trên nền xám
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamGiuaGiay = new JPanel(new GridBagLayout());
        pnlInKhamBenhPhieuChuyenPhongKhamGiuaGiay.setBackground(new Color(90, 95, 105));

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamGiayPhieu = createPaperSlip(ten, ma, dichPhong);
        btnInKhamBenhPhieuChuyenPhongKhamIn.addActionListener(e -> {
            if (onPrint != null) onPrint.run();
            else vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.printComponent(pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2, pnlInKhamBenhPhieuChuyenPhongKhamGiayPhieu, "PhieuKhamBenh_" + ma);
        });
        btnInKhamBenhPhieuChuyenPhongKhamPDF.addActionListener(e -> vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.exportComponentAsPdf(
                pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2, pnlInKhamBenhPhieuChuyenPhongKhamGiayPhieu, "DT_001_A6_PhieuKhamBenh_" + ma + ".pdf"));
        pnlInKhamBenhPhieuChuyenPhongKhamGiuaGiay.add(pnlInKhamBenhPhieuChuyenPhongKhamGiayPhieu);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2.add(pnlInKhamBenhPhieuChuyenPhongKhamGiuaGiay, BorderLayout.CENTER);

        // 3. Bottom: Thanh điều hướng trang & Zoom
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamDuoi = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChuyenPhongKhamDuoi.setBackground(new Color(238, 240, 244));
        pnlInKhamBenhPhieuChuyenPhongKhamDuoi.setPreferredSize(new Dimension(1100, 26));
        pnlInKhamBenhPhieuChuyenPhongKhamDuoi.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(205, 210, 220)));

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.setOpaque(false);
        JLabel lblInKhamBenhPhieuChuyenPhongKhamTrinhDon = new JLabel(" ≡ ");
        lblInKhamBenhPhieuChuyenPhongKhamTrinhDon.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JLabel lblInKhamBenhPhieuChuyenPhongKhamDauTien = new JLabel("|◀");
        JLabel lblInKhamBenhPhieuChuyenPhongKhamTruoc = new JLabel("◀");
        JLabel lblInKhamBenhPhieuChuyenPhongKham11 = new JLabel(" 1 / 1 ");
        lblInKhamBenhPhieuChuyenPhongKham11.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JLabel lblInKhamBenhPhieuChuyenPhongKhamKeTiep = new JLabel("▶");
        JLabel lblInKhamBenhPhieuChuyenPhongKhamCuoi = new JLabel("▶|");
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.add(lblInKhamBenhPhieuChuyenPhongKhamTrinhDon);
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.add(lblInKhamBenhPhieuChuyenPhongKhamDauTien);
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.add(lblInKhamBenhPhieuChuyenPhongKhamTruoc);
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.add(lblInKhamBenhPhieuChuyenPhongKham11);
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.add(lblInKhamBenhPhieuChuyenPhongKhamKeTiep);
        pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai.add(lblInKhamBenhPhieuChuyenPhongKhamCuoi);
        pnlInKhamBenhPhieuChuyenPhongKhamDuoi.add(pnlInKhamBenhPhieuChuyenPhongKhamDieuHuongTrai, BorderLayout.WEST);

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamPhaiThuPhong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlInKhamBenhPhieuChuyenPhongKhamPhaiThuPhong.setOpaque(false);
        JLabel lblInKhamBenhPhieuChuyenPhongKham100 = new JLabel("100%");
        lblInKhamBenhPhieuChuyenPhongKham100.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JSlider sldInKhamBenhPhieuChuyenPhongKhamThuPhongTruot = new JSlider(50, 200, 100);
        sldInKhamBenhPhieuChuyenPhongKhamThuPhongTruot.setPreferredSize(new Dimension(110, 16));
        sldInKhamBenhPhieuChuyenPhongKhamThuPhongTruot.setOpaque(false);
        pnlInKhamBenhPhieuChuyenPhongKhamPhaiThuPhong.add(lblInKhamBenhPhieuChuyenPhongKham100);
        pnlInKhamBenhPhieuChuyenPhongKhamPhaiThuPhong.add(sldInKhamBenhPhieuChuyenPhongKhamThuPhongTruot);
        pnlInKhamBenhPhieuChuyenPhongKhamDuoi.add(pnlInKhamBenhPhieuChuyenPhongKhamPhaiThuPhong, BorderLayout.EAST);

        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2.add(pnlInKhamBenhPhieuChuyenPhongKhamDuoi, BorderLayout.SOUTH);

        return pnlInKhamBenhPhieuChuyenPhongKhamNoiDung2;
    }

    /**
     * Tạo phiếu in A6 màu trắng với nội dung chi tiết khớp 100% ảnh mẫu
     */
    private static JPanel createPaperSlip(String patientName, String patientCode, String targetRoom) {
        Color mauXanhDam = new Color(16, 42, 110);

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamGiay = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChuyenPhongKhamGiay.setPreferredSize(new Dimension(210, 440));
        pnlInKhamBenhPhieuChuyenPhongKhamGiay.setBackground(Color.WHITE);
        pnlInKhamBenhPhieuChuyenPhongKhamGiay.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(50, 50, 50), 1),
                new EmptyBorder(12, 12, 12, 12)
        ));

        JPanel pnlInKhamBenhPhieuChuyenPhongKhamNoiDung = new JPanel();
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.setLayout(new BoxLayout(pnlInKhamBenhPhieuChuyenPhongKhamNoiDung, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.setOpaque(false);

        // Đầu trang. Sở Y Tế & Bệnh viện
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        JLabel lblInKhamBenhPhieuChuyenPhongKhamTieuDe1 = new JLabel(coSo.upperGoverningBody());
        lblInKhamBenhPhieuChuyenPhongKhamTieuDe1.setFont(new Font("Times New Roman", Font.PLAIN, 10));
        lblInKhamBenhPhieuChuyenPhongKhamTieuDe1.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamTieuDe1.setForeground(mauXanhDam);

        JLabel lblInKhamBenhPhieuChuyenPhongKhamTieuDe2 = new JLabel(coSo.upperFacilityName());
        lblInKhamBenhPhieuChuyenPhongKhamTieuDe2.setFont(new Font("Times New Roman", Font.BOLD, 11));
        lblInKhamBenhPhieuChuyenPhongKhamTieuDe2.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamTieuDe2.setForeground(mauXanhDam);

        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamTieuDe1);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamTieuDe2);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(3));

        // Đường kẻ ngang 1
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(createSolidLine(180, mauXanhDam));
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(2));

        // Tên phiếu
        JLabel lblInKhamBenhPhieuChuyenPhongKhamBenh = new JLabel("PHIẾU KHÁM BỆNH");
        lblInKhamBenhPhieuChuyenPhongKhamBenh.setFont(new Font("Times New Roman", Font.BOLD, 13));
        lblInKhamBenhPhieuChuyenPhongKhamBenh.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamBenh.setForeground(mauXanhDam);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamBenh);

        JLabel lblInKhamBenhPhieuChuyenPhongKham105811082022 = new JLabel("NGÀY KHÁM: 10:58 11/08/2022");
        lblInKhamBenhPhieuChuyenPhongKham105811082022.setFont(new Font("Times New Roman", Font.PLAIN, 9));
        lblInKhamBenhPhieuChuyenPhongKham105811082022.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKham105811082022.setForeground(mauXanhDam);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKham105811082022);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(3));

        // Đường kẻ ngang 2
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(createSolidLine(180, mauXanhDam));
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(8));

        // Phòng khám hẹn
        JLabel lblInKhamBenhPhieuChuyenPhongKhamHen = new JLabel("PK hẹn: " + targetRoom);
        lblInKhamBenhPhieuChuyenPhongKhamHen.setFont(new Font("Times New Roman", Font.BOLD, 11));
        lblInKhamBenhPhieuChuyenPhongKhamHen.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamHen.setForeground(mauXanhDam);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamHen);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(2));

        // SỐ: 1 (Chữ rất to, đậm, navy)
        JLabel lblInKhamBenhPhieuChuyenPhongKhamSo = new JLabel("SỐ: 1");
        lblInKhamBenhPhieuChuyenPhongKhamSo.setFont(new Font("Times New Roman", Font.BOLD, 30));
        lblInKhamBenhPhieuChuyenPhongKhamSo.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamSo.setForeground(mauXanhDam);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamSo);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(6));

        // Nét đứt phân cách (Dashed line)
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(createDashedLine(180, mauXanhDam));
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(8));

        // Khối thông tin bệnh nhân
        JLabel lblInKhamBenhPhieuChuyenPhongKhamMa = new JLabel("MÃ BỆNH NHÂN: " + patientCode);
        lblInKhamBenhPhieuChuyenPhongKhamMa.setFont(new Font("Times New Roman", Font.PLAIN, 10));
        lblInKhamBenhPhieuChuyenPhongKhamMa.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamMa.setForeground(mauXanhDam);

        JLabel lblInKhamBenhPhieuChuyenPhongKhamTen = new JLabel("HỌ TÊN: " + patientName);
        lblInKhamBenhPhieuChuyenPhongKhamTen.setFont(new Font("Times New Roman", Font.BOLD, 10));
        lblInKhamBenhPhieuChuyenPhongKhamTen.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamTen.setForeground(mauXanhDam);

        JLabel lblInKhamBenhPhieuChuyenPhongKhamGioiTinhNam198933 = new JLabel("Giới tính NS: Nam / 1989 (33 tuổi)");
        lblInKhamBenhPhieuChuyenPhongKhamGioiTinhNam198933.setFont(new Font("Times New Roman", Font.PLAIN, 10));
        lblInKhamBenhPhieuChuyenPhongKhamGioiTinhNam198933.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblInKhamBenhPhieuChuyenPhongKhamGioiTinhNam198933.setForeground(mauXanhDam);

        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamMa);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(2));
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamTen);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(2));
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamGioiTinhNam198933);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(6));

        // Mã vạch Barcode
        JLabel lblInKhamBenhPhieuChuyenPhongKhamBarcode = new JLabel(new BarcodeMiniIcon(100, 20));
        lblInKhamBenhPhieuChuyenPhongKhamBarcode.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(lblInKhamBenhPhieuChuyenPhongKhamBarcode);
        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(Box.createVerticalStrut(6));

        // Khối chữ ký Lễ tân bên phải
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamKy = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuChuyenPhongKhamKy.setOpaque(false);
        JPanel pnlInKhamBenhPhieuChuyenPhongKhamKyPhai = new JPanel();
        pnlInKhamBenhPhieuChuyenPhongKhamKyPhai.setLayout(new BoxLayout(pnlInKhamBenhPhieuChuyenPhongKhamKyPhai, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChuyenPhongKhamKyPhai.setOpaque(false);

        JLabel lblInKhamBenhPhieuChuyenPhongKhamTan = new JLabel("LỄ TÂN");
        lblInKhamBenhPhieuChuyenPhongKhamTan.setFont(new Font("Times New Roman", Font.BOLD, 10));
        lblInKhamBenhPhieuChuyenPhongKhamTan.setForeground(mauXanhDam);
        lblInKhamBenhPhieuChuyenPhongKhamTan.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblInKhamBenhPhieuChuyenPhongKhamTiennv = new JLabel("tiennv");
        lblInKhamBenhPhieuChuyenPhongKhamTiennv.setFont(new Font("Times New Roman", Font.PLAIN, 10));
        lblInKhamBenhPhieuChuyenPhongKhamTiennv.setForeground(mauXanhDam);
        lblInKhamBenhPhieuChuyenPhongKhamTiennv.setAlignmentX(Component.CENTER_ALIGNMENT);

        pnlInKhamBenhPhieuChuyenPhongKhamKyPhai.add(lblInKhamBenhPhieuChuyenPhongKhamTan);
        pnlInKhamBenhPhieuChuyenPhongKhamKyPhai.add(Box.createVerticalStrut(2));
        pnlInKhamBenhPhieuChuyenPhongKhamKyPhai.add(lblInKhamBenhPhieuChuyenPhongKhamTiennv);
        pnlInKhamBenhPhieuChuyenPhongKhamKy.add(pnlInKhamBenhPhieuChuyenPhongKhamKyPhai, BorderLayout.EAST);

        pnlInKhamBenhPhieuChuyenPhongKhamNoiDung.add(pnlInKhamBenhPhieuChuyenPhongKhamKy);

        pnlInKhamBenhPhieuChuyenPhongKhamGiay.add(pnlInKhamBenhPhieuChuyenPhongKhamNoiDung, BorderLayout.NORTH);
        return pnlInKhamBenhPhieuChuyenPhongKhamGiay;
    }

    // Tạo solid dòng
    private static JComponent createSolidLine(int w, Color color) {
        JComponent cmpInKhamBenhPhieuChuyenPhongKhamComp2 = new JComponent() {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(color);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        cmpInKhamBenhPhieuChuyenPhongKhamComp2.setPreferredSize(new Dimension(w, 1));
        cmpInKhamBenhPhieuChuyenPhongKhamComp2.setMaximumSize(new Dimension(w, 1));
        return cmpInKhamBenhPhieuChuyenPhongKhamComp2;
    }

    // Tạo dashed dòng
    private static JComponent createDashedLine(int w, Color color) {
        JComponent cmpInKhamBenhPhieuChuyenPhongKhamComp = new JComponent() {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(color);
                Stroke netDut = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{3.0f, 3.0f}, 0.0f);
                g2.setStroke(netDut);
                g2.drawLine(0, 0, getWidth(), 0);
                g2.dispose();
            }
        };
        cmpInKhamBenhPhieuChuyenPhongKhamComp.setPreferredSize(new Dimension(w, 1));
        cmpInKhamBenhPhieuChuyenPhongKhamComp.setMaximumSize(new Dimension(w, 1));
        return cmpInKhamBenhPhieuChuyenPhongKhamComp;
    }

    // =========================================================================
    // ICONS
    // =========================================================================

    private static class BarcodeMiniIcon implements Icon {
        private final int chieuRongThanhVien;
        private final int chieuCaoThanhVien;
        public BarcodeMiniIcon(int width, int height) {
            this.chieuRongThanhVien = width;
            this.chieuCaoThanhVien = height;
        }
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return chieuRongThanhVien; }
        @Override public int getIconHeight() { return chieuCaoThanhVien; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.BLACK);
            int hienTaiX = x;
            int[] thanhCacDoRong = {2, 1, 3, 1, 1, 2, 3, 1, 2, 2, 1, 2, 1, 3, 2, 1, 3, 1, 2, 1, 2, 2, 1, 2, 3, 1, 1, 2};
            for (int bw : thanhCacDoRong) {
                if (hienTaiX + bw > x + chieuRongThanhVien) break;
                g2.fillRect(hienTaiX, y, bw, chieuCaoThanhVien);
                hienTaiX += bw + 1;
            }
            g2.dispose();
        }
    }
}
