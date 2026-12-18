package vn.clinicmanagement.desktop.modules.print.khambenh.xutri;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Giao diện Xem và In "PHIẾU HẸN TÁI KHÁM" (K3_015_A1_PhieuHenTaiKham.doc).
 * Tự động chuyển hướng / kích hoạt sau khi bác sĩ nhấn [💾 Lưu] trên tab Xử Trí.
 * Khớp 100% giao diện trong ảnh chụp thực tế media_1793380172130_9595cffb.jpg:
 * - Cột thiết lập in bên trái:
 *   + Nút [In (Ctrl+P) F1] kích thước lớn + Bản in spinner + In tự động + In tiếp
 *   + Mục "Máy In"
 *   + Mục "Tùy Chọn" (link Cấu hình máy in, In tất cả các trang, Chiều giấy, Khổ giấy, In 2 mặt, In A5...)
 *   + Mục "Xuất File..." ([PDF])
 * - Khung giấy in trung tâm:
 *   + Nền xám tiêu chuẩn in (#BFBFBF / #CECECE)
 *   + Tờ phiếu "PHIẾU HẸN TÁI KHÁM" viền đen có bóng đổ (Drop Shadow)
 *   + Thông tin cơ sở ở giữa, Barcode bên phải
 *   + Thông tin bệnh nhân: Mã người bệnh, Họ tên, Tuổi, Giới tính, Địa chỉ, Hẹn tái khám lúc, Lời dặn
 *   + Chữ ký bác sĩ khám bệnh: "Họ tên: bieuCBT"
 *   + Dòng ghi chú chân trang: "Ghi chú: Người bệnh vui lòng mang theo phiếu này khi đi khám lại."
 * - Thanh điều hướng trang & thu phóng chân trang:
 *   + Nút chuyển trang [|<] [<] [ 1 ] / 1 [>] [>|]
 *   + Thanh trượt Zoom [-] [====] [+] 100%
 */
public class PhieuHenTaiKhamXemTruocKhung extends JPanel {

    private String maBenhNhanThanhVien = "";
    private String tenBenhNhanThanhVien = "";
    private String benhNhanTuoi = "";
    private String benhNhanGioiTinh = "";
    private String benhNhanDiaChiThanhVien = "";
    private String thoiGianLichHenThanhVien = "";
    private String bacSiHuongDanThanhVien = "";
    private String ngayKhamThanhVien = "";
    private String tenBacSiThanhVien = "";
    private String tenBenhVien = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current().upperFacilityName();
    private String benhVienDiaChi = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current().address();
    private String soMaVach = "";

    private JSpinner spnInKhamBenhPhieuHenTaiKhamChonSoBanSao;
    private JCheckBox chkInKhamBenhPhieuHenTaiKhamTuDongIn;
    private JCheckBox chkInKhamBenhPhieuHenTaiKhamTiepTucIn;
    private JComboBox<String> cmpInKhamBenhPhieuHenTaiKhamPrinters;
    private JComboBox<String> cmpInKhamBenhPhieuHenTaiKhamMayInProfiles;
    private JComboBox<String> cmpInKhamBenhPhieuHenTaiKhamTrangKhoang;
    private JTextField txtInKhamBenhPhieuHenTaiKhamPages;
    private JComboBox<String> cmpInKhamBenhPhieuHenTaiKhamChieuGiay;
    private JComboBox<String> cmpInKhamBenhPhieuHenTaiKhamGiayKichThuoc;
    private JCheckBox chkInKhamBenhPhieuHenTaiKhamHaiMat;
    private JCheckBox chkInKhamBenhPhieuHenTaiKhamIn5Tren4;
    private JSlider sldInKhamBenhPhieuHenTaiKhamThuPhongTruot;
    private JLabel lblInKhamBenhPhieuHenTaiKhamZoomPhanTram;
    private JComponent cmpInKhamBenhPhieuHenTaiKhamPhieuMatVe;

    public PhieuHenTaiKhamXemTruocKhung() {
        this("", "", "", "", "", "", "", "", "");
    }

    public PhieuHenTaiKhamXemTruocKhung(String code, String name, String age, String gender,
                                         String address, String appointTime, String instructions,
                                         String date, String doc) {
        if (code != null && !code.isEmpty()) this.maBenhNhanThanhVien = code;
        if (name != null && !name.isEmpty()) this.tenBenhNhanThanhVien = name;
        if (age != null && !age.isEmpty()) this.benhNhanTuoi = age;
        if (gender != null && !gender.isEmpty()) this.benhNhanGioiTinh = gender;
        if (address != null && !address.isEmpty()) this.benhNhanDiaChiThanhVien = address;
        if (appointTime != null && !appointTime.isEmpty()) this.thoiGianLichHenThanhVien = appointTime;
        if (instructions != null) this.bacSiHuongDanThanhVien = instructions;
        if (date != null && !date.isEmpty()) this.ngayKhamThanhVien = date;
        if (doc != null && !doc.isEmpty()) this.tenBacSiThanhVien = doc;

        setLayout(new BorderLayout());
        setBackground(new Color(240, 240, 240));

        // 1. CỘT CẤU HÌNH IN BÊN TRÁI
        add(buildLeftSidebar(), BorderLayout.WEST);

        // 2. KHUNG TRUNG TÂM XEM TỜ PHIẾU
        cmpInKhamBenhPhieuHenTaiKhamPhieuMatVe = new AppointmentSlipCanvas();
        JScrollPane scrInKhamBenhPhieuHenTaiKhamXemTruoc = new JScrollPane(cmpInKhamBenhPhieuHenTaiKhamPhieuMatVe);
        scrInKhamBenhPhieuHenTaiKhamXemTruoc.setBorder(BorderFactory.createEmptyBorder());
        scrInKhamBenhPhieuHenTaiKhamXemTruoc.getViewport().setBackground(new Color(192, 192, 192));
        scrInKhamBenhPhieuHenTaiKhamXemTruoc.getVerticalScrollBar().setUnitIncrement(16);
        scrInKhamBenhPhieuHenTaiKhamXemTruoc.getHorizontalScrollBar().setUnitIncrement(16);
        add(scrInKhamBenhPhieuHenTaiKhamXemTruoc, BorderLayout.CENTER);

        // 3. THANH ĐIỀU HƯỚNG VÀ THU PHÓNG DƯỚI CÙNG
        add(buildBottomStatusBar(), BorderLayout.SOUTH);
    }

    /**
     * Cột bên trái cấu hình lệnh in, máy in, khổ giấy, xuất file.
     */
    private JPanel buildLeftSidebar() {
        JPanel pnlInKhamBenhPhieuHenTaiKhamThanhBen = new JPanel();
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.setLayout(new BoxLayout(pnlInKhamBenhPhieuHenTaiKhamThanhBen, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.setBackground(new Color(240, 240, 240));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(195, 200, 210)),
                new EmptyBorder(6, 7, 6, 7)
        ));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.setPreferredSize(new Dimension(145, 600));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.setMinimumSize(new Dimension(145, 400));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.setMaximumSize(new Dimension(145, Integer.MAX_VALUE));

        // --- CỤM 1: NÚT IN LỚN & BẢN IN, IN TỰ ĐỘNG, IN TIẾP ---
        JPanel pnlInKhamBenhPhieuHenTaiKhamInHanhDong = new JPanel(new BorderLayout(5, 0));
        pnlInKhamBenhPhieuHenTaiKhamInHanhDong.setOpaque(false);
        pnlInKhamBenhPhieuHenTaiKhamInHanhDong.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Nút In lớn
        JButton btnInKhamBenhPhieuHenTaiKhamInLon = new JButton();
        btnInKhamBenhPhieuHenTaiKhamInLon.setLayout(new BoxLayout(btnInKhamBenhPhieuHenTaiKhamInLon, BoxLayout.Y_AXIS));
        btnInKhamBenhPhieuHenTaiKhamInLon.setBackground(new Color(245, 248, 252));
        btnInKhamBenhPhieuHenTaiKhamInLon.setFocusPainted(false);
        btnInKhamBenhPhieuHenTaiKhamInLon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhPhieuHenTaiKhamInLon.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(165, 180, 205), 1),
                new EmptyBorder(3, 4, 3, 4)
        ));
        btnInKhamBenhPhieuHenTaiKhamInLon.setPreferredSize(new Dimension(68, 62));

        JLabel lblInKhamBenhPhieuHenTaiKhamMayInBieuTuong = new JLabel(vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(28, 28));
        lblInKhamBenhPhieuHenTaiKhamMayInBieuTuong.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblInKhamBenhPhieuHenTaiKhamIn = new JLabel("In");
        lblInKhamBenhPhieuHenTaiKhamIn.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuHenTaiKhamIn.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblInKhamBenhPhieuHenTaiKhamVanBanDieuKhienP = new JLabel("(Ctrl+P)");
        lblInKhamBenhPhieuHenTaiKhamVanBanDieuKhienP.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        lblInKhamBenhPhieuHenTaiKhamVanBanDieuKhienP.setForeground(new Color(80, 85, 95));
        lblInKhamBenhPhieuHenTaiKhamVanBanDieuKhienP.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblInKhamBenhPhieuHenTaiKhamPhim1 = new JLabel("F1");
        lblInKhamBenhPhieuHenTaiKhamPhim1.setFont(new Font("Segoe UI", Font.BOLD, 9));
        lblInKhamBenhPhieuHenTaiKhamPhim1.setForeground(new Color(80, 85, 95));
        lblInKhamBenhPhieuHenTaiKhamPhim1.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnInKhamBenhPhieuHenTaiKhamInLon.add(lblInKhamBenhPhieuHenTaiKhamMayInBieuTuong);
        btnInKhamBenhPhieuHenTaiKhamInLon.add(lblInKhamBenhPhieuHenTaiKhamIn);
        btnInKhamBenhPhieuHenTaiKhamInLon.add(lblInKhamBenhPhieuHenTaiKhamVanBanDieuKhienP);
        btnInKhamBenhPhieuHenTaiKhamInLon.add(lblInKhamBenhPhieuHenTaiKhamPhim1);

        btnInKhamBenhPhieuHenTaiKhamInLon.addActionListener(e -> inPhieuHenTaiKham());

        // Cột nhỏ bên phải nút In
        JPanel pnlInKhamBenhPhieuHenTaiKhamInTuyChon = new JPanel();
        pnlInKhamBenhPhieuHenTaiKhamInTuyChon.setLayout(new BoxLayout(pnlInKhamBenhPhieuHenTaiKhamInTuyChon, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuHenTaiKhamInTuyChon.setOpaque(false);

        JPanel pnlInKhamBenhPhieuHenTaiKhamBanSao = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlInKhamBenhPhieuHenTaiKhamBanSao.setOpaque(false);
        JLabel lblInKhamBenhPhieuHenTaiKhamBanIn = new JLabel("Bản in");
        lblInKhamBenhPhieuHenTaiKhamBanIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        spnInKhamBenhPhieuHenTaiKhamChonSoBanSao = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spnInKhamBenhPhieuHenTaiKhamChonSoBanSao.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        spnInKhamBenhPhieuHenTaiKhamChonSoBanSao.setPreferredSize(new Dimension(32, 20));
        pnlInKhamBenhPhieuHenTaiKhamBanSao.add(lblInKhamBenhPhieuHenTaiKhamBanIn);
        pnlInKhamBenhPhieuHenTaiKhamBanSao.add(spnInKhamBenhPhieuHenTaiKhamChonSoBanSao);

        chkInKhamBenhPhieuHenTaiKhamTuDongIn = new JCheckBox("In tự động", true);
        chkInKhamBenhPhieuHenTaiKhamTuDongIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        chkInKhamBenhPhieuHenTaiKhamTuDongIn.setOpaque(false);
        chkInKhamBenhPhieuHenTaiKhamTuDongIn.setMargin(new Insets(1, 0, 1, 0));

        chkInKhamBenhPhieuHenTaiKhamTiepTucIn = new JCheckBox("In tiếp", false);
        chkInKhamBenhPhieuHenTaiKhamTiepTucIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        chkInKhamBenhPhieuHenTaiKhamTiepTucIn.setOpaque(false);
        chkInKhamBenhPhieuHenTaiKhamTiepTucIn.setMargin(new Insets(1, 0, 1, 0));

        pnlInKhamBenhPhieuHenTaiKhamInTuyChon.add(pnlInKhamBenhPhieuHenTaiKhamBanSao);
        pnlInKhamBenhPhieuHenTaiKhamInTuyChon.add(Box.createVerticalStrut(2));
        pnlInKhamBenhPhieuHenTaiKhamInTuyChon.add(chkInKhamBenhPhieuHenTaiKhamTuDongIn);
        pnlInKhamBenhPhieuHenTaiKhamInTuyChon.add(chkInKhamBenhPhieuHenTaiKhamTiepTucIn);

        pnlInKhamBenhPhieuHenTaiKhamInHanhDong.add(btnInKhamBenhPhieuHenTaiKhamInLon, BorderLayout.WEST);
        pnlInKhamBenhPhieuHenTaiKhamInHanhDong.add(pnlInKhamBenhPhieuHenTaiKhamInTuyChon, BorderLayout.CENTER);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(pnlInKhamBenhPhieuHenTaiKhamInHanhDong);

        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(8));

        // --- CỤM 2: MÁY IN ---
        JLabel lblInKhamBenhPhieuHenTaiKhamMayIn = new JLabel("Máy In");
        lblInKhamBenhPhieuHenTaiKhamMayIn.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuHenTaiKhamMayIn.setForeground(new Color(30, 30, 30));
        lblInKhamBenhPhieuHenTaiKhamMayIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(lblInKhamBenhPhieuHenTaiKhamMayIn);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(2));

        cmpInKhamBenhPhieuHenTaiKhamPrinters = createSidebarComboBox(new String[]{"Canon LBP 2900", "HP LaserJet Pro", "Microsoft Print to PDF"});
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(cmpInKhamBenhPhieuHenTaiKhamPrinters);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(4));

        cmpInKhamBenhPhieuHenTaiKhamMayInProfiles = createSidebarComboBox(new String[]{"Mặc định (Ready)", "Khoa khám bệnh", "Cổng thanh toán"});
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(cmpInKhamBenhPhieuHenTaiKhamMayInProfiles);

        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(8));

        // --- CỤM 3: TÙY CHỌN ---
        JPanel pnlInKhamBenhPhieuHenTaiKhamTuyChonTieuDe = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuHenTaiKhamTuyChonTieuDe.setOpaque(false);
        pnlInKhamBenhPhieuHenTaiKhamTuyChonTieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblInKhamBenhPhieuHenTaiKhamTuyChon = new JLabel("Tùy Chọn");
        lblInKhamBenhPhieuHenTaiKhamTuyChon.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuHenTaiKhamTuyChon.setForeground(new Color(30, 30, 30));

        JLabel lblInKhamBenhPhieuHenTaiKhamCauHinhMayIn = new JLabel("<html><u>Cấu hình máy in</u></html>");
        lblInKhamBenhPhieuHenTaiKhamCauHinhMayIn.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        lblInKhamBenhPhieuHenTaiKhamCauHinhMayIn.setForeground(new Color(0, 102, 204));
        lblInKhamBenhPhieuHenTaiKhamCauHinhMayIn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblInKhamBenhPhieuHenTaiKhamCauHinhMayIn.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                JOptionPane.showMessageDialog(pnlInKhamBenhPhieuHenTaiKhamThanhBen, "Mở hộp thoại cấu hình Driver máy in của hệ điều hành.", "Cấu Hình Máy In", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        pnlInKhamBenhPhieuHenTaiKhamTuyChonTieuDe.add(lblInKhamBenhPhieuHenTaiKhamTuyChon, BorderLayout.WEST);
        pnlInKhamBenhPhieuHenTaiKhamTuyChonTieuDe.add(lblInKhamBenhPhieuHenTaiKhamCauHinhMayIn, BorderLayout.EAST);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(pnlInKhamBenhPhieuHenTaiKhamTuyChonTieuDe);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(3));

        cmpInKhamBenhPhieuHenTaiKhamTrangKhoang = createSidebarComboBox(new String[]{"In tất cả các trang", "Trang hiện tại", "Trang chỉ định"});
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(cmpInKhamBenhPhieuHenTaiKhamTrangKhoang);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(4));

        // Trang in
        JPanel pnlInKhamBenhPhieuHenTaiKhamTrangIn = new JPanel(new BorderLayout(3, 0));
        pnlInKhamBenhPhieuHenTaiKhamTrangIn.setOpaque(false);
        pnlInKhamBenhPhieuHenTaiKhamTrangIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInKhamBenhPhieuHenTaiKhamTrangIn = new JLabel("Trang in");
        lblInKhamBenhPhieuHenTaiKhamTrangIn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        txtInKhamBenhPhieuHenTaiKhamPages = new JTextField("");
        txtInKhamBenhPhieuHenTaiKhamPages.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        txtInKhamBenhPhieuHenTaiKhamPages.setPreferredSize(new Dimension(75, 20));
        pnlInKhamBenhPhieuHenTaiKhamTrangIn.add(lblInKhamBenhPhieuHenTaiKhamTrangIn, BorderLayout.WEST);
        pnlInKhamBenhPhieuHenTaiKhamTrangIn.add(txtInKhamBenhPhieuHenTaiKhamPages, BorderLayout.CENTER);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(pnlInKhamBenhPhieuHenTaiKhamTrangIn);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(4));

        // Chiều giấy
        JPanel pnlInKhamBenhPhieuHenTaiKhamChieuGiay = new JPanel(new BorderLayout(3, 0));
        pnlInKhamBenhPhieuHenTaiKhamChieuGiay.setOpaque(false);
        pnlInKhamBenhPhieuHenTaiKhamChieuGiay.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInKhamBenhPhieuHenTaiKhamChieuGiay = new JLabel("Chiều giấy");
        lblInKhamBenhPhieuHenTaiKhamChieuGiay.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        cmpInKhamBenhPhieuHenTaiKhamChieuGiay = createSidebarComboBox(new String[]{"Chiều dọc", "Chiều ngang"});
        cmpInKhamBenhPhieuHenTaiKhamChieuGiay.setPreferredSize(new Dimension(75, 20));
        pnlInKhamBenhPhieuHenTaiKhamChieuGiay.add(lblInKhamBenhPhieuHenTaiKhamChieuGiay, BorderLayout.WEST);
        pnlInKhamBenhPhieuHenTaiKhamChieuGiay.add(cmpInKhamBenhPhieuHenTaiKhamChieuGiay, BorderLayout.CENTER);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(pnlInKhamBenhPhieuHenTaiKhamChieuGiay);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(4));

        // Khổ giấy
        JPanel pnlInKhamBenhPhieuHenTaiKhamKhoGiay = new JPanel(new BorderLayout(3, 0));
        pnlInKhamBenhPhieuHenTaiKhamKhoGiay.setOpaque(false);
        pnlInKhamBenhPhieuHenTaiKhamKhoGiay.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblInKhamBenhPhieuHenTaiKhamKhoGiay = new JLabel("Khổ giấy");
        lblInKhamBenhPhieuHenTaiKhamKhoGiay.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        cmpInKhamBenhPhieuHenTaiKhamGiayKichThuoc = createSidebarComboBox(new String[]{"A4 (210mm x 297...", "A5 (148mm x 210...", "Letter"});
        cmpInKhamBenhPhieuHenTaiKhamGiayKichThuoc.setPreferredSize(new Dimension(82, 20));
        pnlInKhamBenhPhieuHenTaiKhamKhoGiay.add(lblInKhamBenhPhieuHenTaiKhamKhoGiay, BorderLayout.WEST);
        pnlInKhamBenhPhieuHenTaiKhamKhoGiay.add(cmpInKhamBenhPhieuHenTaiKhamGiayKichThuoc, BorderLayout.CENTER);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(pnlInKhamBenhPhieuHenTaiKhamKhoGiay);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(5));

        chkInKhamBenhPhieuHenTaiKhamHaiMat = new JCheckBox("In 2 mặt", false);
        chkInKhamBenhPhieuHenTaiKhamHaiMat.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        chkInKhamBenhPhieuHenTaiKhamHaiMat.setOpaque(false);
        chkInKhamBenhPhieuHenTaiKhamHaiMat.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkInKhamBenhPhieuHenTaiKhamHaiMat.setMargin(new Insets(1, 0, 1, 0));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(chkInKhamBenhPhieuHenTaiKhamHaiMat);

        chkInKhamBenhPhieuHenTaiKhamIn5Tren4 = new JCheckBox("In A5 vào khay giấy A4", false);
        chkInKhamBenhPhieuHenTaiKhamIn5Tren4.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        chkInKhamBenhPhieuHenTaiKhamIn5Tren4.setOpaque(false);
        chkInKhamBenhPhieuHenTaiKhamIn5Tren4.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkInKhamBenhPhieuHenTaiKhamIn5Tren4.setMargin(new Insets(1, 0, 1, 0));
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(chkInKhamBenhPhieuHenTaiKhamIn5Tren4);

        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(10));

        // --- CỤM 4: XUẤT FILE... ---
        JLabel lblInKhamBenhPhieuHenTaiKhamXuatFile = new JLabel("Xuất File...");
        lblInKhamBenhPhieuHenTaiKhamXuatFile.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuHenTaiKhamXuatFile.setForeground(new Color(30, 30, 30));
        lblInKhamBenhPhieuHenTaiKhamXuatFile.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(lblInKhamBenhPhieuHenTaiKhamXuatFile);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalStrut(4));

        JPanel pnlInKhamBenhPhieuHenTaiKhamXuatNut = new JPanel(new GridLayout(1, 2, 4, 0));
        pnlInKhamBenhPhieuHenTaiKhamXuatNut.setOpaque(false);
        pnlInKhamBenhPhieuHenTaiKhamXuatNut.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInKhamBenhPhieuHenTaiKhamXuatNut.setMaximumSize(new Dimension(135, 45));

        JButton btnInKhamBenhPhieuHenTaiKhamPDF = new JButton("Pdf", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(16, 18));
        btnInKhamBenhPhieuHenTaiKhamPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhPhieuHenTaiKhamPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhPhieuHenTaiKhamPDF.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnInKhamBenhPhieuHenTaiKhamPDF.setBackground(Color.WHITE);
        btnInKhamBenhPhieuHenTaiKhamPDF.setFocusPainted(false);
        btnInKhamBenhPhieuHenTaiKhamPDF.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhPhieuHenTaiKhamPDF.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnInKhamBenhPhieuHenTaiKhamPDF.addActionListener(e -> xuatPdfPhieuHenTaiKham());


        pnlInKhamBenhPhieuHenTaiKhamXuatNut.add(btnInKhamBenhPhieuHenTaiKhamPDF);
        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(pnlInKhamBenhPhieuHenTaiKhamXuatNut);

        pnlInKhamBenhPhieuHenTaiKhamThanhBen.add(Box.createVerticalGlue());

        return pnlInKhamBenhPhieuHenTaiKhamThanhBen;
    }

    private void inPhieuHenTaiKham() {
        vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.printComponent(
                this, cmpInKhamBenhPhieuHenTaiKhamPhieuMatVe, "PhieuHenTaiKham_" + maBenhNhanThanhVien);
    }

    private void xuatPdfPhieuHenTaiKham() {
        vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro.exportPagesAsPdf(
                this, java.util.List.of(cmpInKhamBenhPhieuHenTaiKhamPhieuMatVe), "PHIEU_HEN_TAI_KHAM_" + maBenhNhanThanhVien + ".pdf",
                cmpInKhamBenhPhieuHenTaiKhamChieuGiay.getSelectedIndex() == 1,
                cmpInKhamBenhPhieuHenTaiKhamGiayKichThuoc.getSelectedIndex());
    }

    // Tạo thanh bên hộp chọn hộp
    private JComboBox<String> createSidebarComboBox(String[] items) {
        JComboBox<String> cmpInKhamBenhPhieuHenTaiKhamDieuKhien = new JComboBox<>(items);
        cmpInKhamBenhPhieuHenTaiKhamDieuKhien.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        cmpInKhamBenhPhieuHenTaiKhamDieuKhien.setBackground(Color.WHITE);
        cmpInKhamBenhPhieuHenTaiKhamDieuKhien.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmpInKhamBenhPhieuHenTaiKhamDieuKhien.setMaximumSize(new Dimension(135, 21));
        cmpInKhamBenhPhieuHenTaiKhamDieuKhien.setPreferredSize(new Dimension(135, 21));
        return cmpInKhamBenhPhieuHenTaiKhamDieuKhien;
    }

    /**
     * Thanh điều hướng trang và thanh thu phóng chân trang.
     */
    private JPanel buildBottomStatusBar() {
        JPanel pnlInKhamBenhPhieuHenTaiKhamKhung = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuHenTaiKhamKhung.setBackground(new Color(240, 240, 240));
        pnlInKhamBenhPhieuHenTaiKhamKhung.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(205, 210, 220)));
        pnlInKhamBenhPhieuHenTaiKhamKhung.setPreferredSize(new Dimension(1000, 26));

        // Bên trái: |<  <  [ 1 ] / 1  >  >|
        JPanel pnlInKhamBenhPhieuHenTaiKhamNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 1));
        pnlInKhamBenhPhieuHenTaiKhamNav.setOpaque(false);

        JButton btnInKhamBenhPhieuHenTaiKhamDauTien = createNavButton("|<");
        JButton btnInKhamBenhPhieuHenTaiKhamTruoc = createNavButton("<");
        JTextField txtInKhamBenhPhieuHenTaiKhamHienTaiTuoiBenhNhan = new JTextField("1", 2);
        txtInKhamBenhPhieuHenTaiKhamHienTaiTuoiBenhNhan.setHorizontalAlignment(JTextField.CENTER);
        txtInKhamBenhPhieuHenTaiKhamHienTaiTuoiBenhNhan.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        txtInKhamBenhPhieuHenTaiKhamHienTaiTuoiBenhNhan.setPreferredSize(new Dimension(24, 19));
        JLabel lblInKhamBenhPhieuHenTaiKhamTongSoTrang = new JLabel("/ 1");
        lblInKhamBenhPhieuHenTaiKhamTongSoTrang.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JButton btnInKhamBenhPhieuHenTaiKhamKeTiep = createNavButton(">");
        JButton btnInKhamBenhPhieuHenTaiKhamCuoi = createNavButton(">|");

        pnlInKhamBenhPhieuHenTaiKhamNav.add(btnInKhamBenhPhieuHenTaiKhamDauTien);
        pnlInKhamBenhPhieuHenTaiKhamNav.add(btnInKhamBenhPhieuHenTaiKhamTruoc);
        pnlInKhamBenhPhieuHenTaiKhamNav.add(txtInKhamBenhPhieuHenTaiKhamHienTaiTuoiBenhNhan);
        pnlInKhamBenhPhieuHenTaiKhamNav.add(lblInKhamBenhPhieuHenTaiKhamTongSoTrang);
        pnlInKhamBenhPhieuHenTaiKhamNav.add(btnInKhamBenhPhieuHenTaiKhamKeTiep);
        pnlInKhamBenhPhieuHenTaiKhamNav.add(btnInKhamBenhPhieuHenTaiKhamCuoi);
        pnlInKhamBenhPhieuHenTaiKhamKhung.add(pnlInKhamBenhPhieuHenTaiKhamNav, BorderLayout.WEST);

        // Bên phải: [-] [====] [+] 100%
        JPanel pnlInKhamBenhPhieuHenTaiKhamThuPhong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 1));
        pnlInKhamBenhPhieuHenTaiKhamThuPhong.setOpaque(false);

        JLabel lblInKhamBenhPhieuHenTaiKhamThuPhongDauRa = new JLabel("－");
        lblInKhamBenhPhieuHenTaiKhamThuPhongDauRa.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblInKhamBenhPhieuHenTaiKhamThuPhongDauRa.setCursor(new Cursor(Cursor.HAND_CURSOR));

        sldInKhamBenhPhieuHenTaiKhamThuPhongTruot = new JSlider(50, 150, 100);
        sldInKhamBenhPhieuHenTaiKhamThuPhongTruot.setPreferredSize(new Dimension(100, 18));
        sldInKhamBenhPhieuHenTaiKhamThuPhongTruot.setOpaque(false);

        JLabel lblInKhamBenhPhieuHenTaiKhamThuPhongIn = new JLabel("＋");
        lblInKhamBenhPhieuHenTaiKhamThuPhongIn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblInKhamBenhPhieuHenTaiKhamThuPhongIn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        lblInKhamBenhPhieuHenTaiKhamZoomPhanTram = new JLabel("100%");
        lblInKhamBenhPhieuHenTaiKhamZoomPhanTram.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblInKhamBenhPhieuHenTaiKhamZoomPhanTram.setPreferredSize(new Dimension(36, 18));

        sldInKhamBenhPhieuHenTaiKhamThuPhongTruot.addChangeListener(e -> {
            lblInKhamBenhPhieuHenTaiKhamZoomPhanTram.setText(sldInKhamBenhPhieuHenTaiKhamThuPhongTruot.getValue() + "%");
        });

        pnlInKhamBenhPhieuHenTaiKhamThuPhong.add(lblInKhamBenhPhieuHenTaiKhamThuPhongDauRa);
        pnlInKhamBenhPhieuHenTaiKhamThuPhong.add(sldInKhamBenhPhieuHenTaiKhamThuPhongTruot);
        pnlInKhamBenhPhieuHenTaiKhamThuPhong.add(lblInKhamBenhPhieuHenTaiKhamThuPhongIn);
        pnlInKhamBenhPhieuHenTaiKhamThuPhong.add(lblInKhamBenhPhieuHenTaiKhamZoomPhanTram);
        pnlInKhamBenhPhieuHenTaiKhamKhung.add(pnlInKhamBenhPhieuHenTaiKhamThuPhong, BorderLayout.EAST);

        return pnlInKhamBenhPhieuHenTaiKhamKhung;
    }

    // Tạo nav nút bấm
    private JButton createNavButton(String text) {
        JButton btnInKhamBenhPhieuHenTaiKhamThaoTac = new JButton(text);
        btnInKhamBenhPhieuHenTaiKhamThaoTac.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        btnInKhamBenhPhieuHenTaiKhamThaoTac.setFocusPainted(false);
        btnInKhamBenhPhieuHenTaiKhamThaoTac.setMargin(new Insets(1, 3, 1, 3));
        btnInKhamBenhPhieuHenTaiKhamThaoTac.setPreferredSize(new Dimension(22, 19));
        btnInKhamBenhPhieuHenTaiKhamThaoTac.setBackground(Color.WHITE);
        btnInKhamBenhPhieuHenTaiKhamThaoTac.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        return btnInKhamBenhPhieuHenTaiKhamThaoTac;
    }

    /**
     * Vùng vẽ tờ giấy in "PHIẾU HẸN TÁI KHÁM"
     */
    private class AppointmentSlipCanvas extends JPanel {

        private final int TRANG_TINH_CHIEU_RONG = 680;
        private final int TRANG_TINH_CHIEU_CAO = 460;

        public AppointmentSlipCanvas() {
            setOpaque(true);
            setBackground(new Color(192, 192, 192));
            setPreferredSize(new Dimension(TRANG_TINH_CHIEU_RONG + 80, TRANG_TINH_CHIEU_CAO + 60));
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Căn giữa tờ giấy
            int x = Math.max(30, (getWidth() - TRANG_TINH_CHIEU_RONG) / 2);
            int y = Math.max(20, (getHeight() - TRANG_TINH_CHIEU_CAO) / 2);

            // Bóng đổ (Drop Shadow)
            g2.setColor(new Color(140, 140, 140, 180));
            g2.fillRect(x + 4, y + 4, TRANG_TINH_CHIEU_RONG, TRANG_TINH_CHIEU_CAO);
            g2.setColor(new Color(170, 170, 170, 120));
            g2.fillRect(x + 2, y + 2, TRANG_TINH_CHIEU_RONG, TRANG_TINH_CHIEU_CAO);

            // Tờ giấy trắng
            g2.setColor(Color.WHITE);
            g2.fillRect(x, y, TRANG_TINH_CHIEU_RONG, TRANG_TINH_CHIEU_CAO);
            // Viền đen mảnh bo tờ giấy
            g2.setColor(Color.BLACK);
            g2.drawRect(x, y, TRANG_TINH_CHIEU_RONG - 1, TRANG_TINH_CHIEU_CAO - 1);

            // 2. THÔNG TIN BỆNH VIỆN / TRUNG TÂM Y TẾ (Ở giữa phía trên)
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Times New Roman", Font.BOLD, 13));
            FontMetrics fmh1 = g2.getFontMetrics();
            int doRongTenBenhVien = fmh1.stringWidth(tenBenhVien);
            int giuaVanBanX = x + (TRANG_TINH_CHIEU_RONG / 2) - 15;
            g2.drawString(tenBenhVien, giuaVanBanX - doRongTenBenhVien / 2, y + 40);

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 11));
            FontMetrics fmh2 = g2.getFontMetrics();
            int hospAddrW = fmh2.stringWidth(benhVienDiaChi);
            g2.drawString(benhVienDiaChi, giuaVanBanX - hospAddrW / 2, y + 56);

            // 3. BARCODE VÀ MÃ 1-436 (Góc trên bên phải)
            int thanhX = x + TRANG_TINH_CHIEU_RONG - 145;
            int thanhY = y + 30;
            paintBarcode(g2, thanhX, thanhY, 105, 20);

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 10));
            g2.drawString(soMaVach, thanhX + 38, thanhY + 31);

            // 4. TIÊU ĐỀ: PHIẾU HẸN TÁI KHÁM (Ở giữa, in đậm lớn)
            g2.setFont(new Font("Times New Roman", Font.BOLD, 16));
            FontMetrics fmt = g2.getFontMetrics();
            String tieuDe = "PHIẾU HẸN TÁI KHÁM";
            int tieuDeChieuRong = fmt.stringWidth(tieuDe);
            g2.drawString(tieuDe, x + (TRANG_TINH_CHIEU_RONG - tieuDeChieuRong) / 2, y + 105);

            // 5. CÁC DÒNG THÔNG TIN BỆNH NHÂN (Bên trái)
            int noiDungX = x + 40;
            int dongChiTietY = y + 138;
            int khoangCachDong = 21;

            g2.setFont(new Font("Times New Roman", Font.PLAIN, 11));

            // Dòng 1: - Mã người bệnh: 22001770
            g2.drawString("- Mã người bệnh: " + maBenhNhanThanhVien, noiDungX, dongChiTietY);

            // Dòng 2: - Họ tên người bệnh: NGUYỄN THỊ LIÊN        Tuổi: 38    Nữ
            dongChiTietY += khoangCachDong;
            g2.drawString("- Họ tên người bệnh: " + tenBenhNhanThanhVien, noiDungX, dongChiTietY);
            g2.drawString("Tuổi: " + benhNhanTuoi, noiDungX + 340, dongChiTietY);
            g2.drawString(benhNhanGioiTinh, noiDungX + 415, dongChiTietY);

            // Dòng 3: - Địa chỉ: Xã Mường Lai, Huyện Lục Yên, Tỉnh Yên Bái
            dongChiTietY += khoangCachDong;
            g2.drawString("- Địa chỉ: " + benhNhanDiaChiThanhVien, noiDungX, dongChiTietY);

            // Dòng 4: - Hẹn tái khám lúc: 15 giờ 57 ngày 19 tháng 08 năm 2022
            dongChiTietY += khoangCachDong;
            g2.drawString("- Hẹn tái khám lúc: " + thoiGianLichHenThanhVien, noiDungX, dongChiTietY);

            // Dòng 5: - Lời dặn của bác sĩ:
            dongChiTietY += khoangCachDong;
            g2.drawString("- Lời dặn của bác sĩ: " + bacSiHuongDanThanhVien, noiDungX, dongChiTietY);

            // 6. KHỐI KÝ TÊN BÁC SĨ (Góc dưới bên phải)
            int docX = x + 460;
            int docY = y + 275;

            g2.setFont(new Font("Times New Roman", Font.ITALIC, 11));
            g2.drawString(ngayKhamThanhVien, docX, docY);

            g2.setFont(new Font("Times New Roman", Font.BOLD, 12));
            g2.drawString("BÁC SĨ KHÁM BỆNH", docX + 8, docY + 18);

            g2.setFont(new Font("Times New Roman", Font.ITALIC, 9));
            g2.drawString("(Ký và ghi rõ họ tên)", docX + 22, docY + 31);

            // Tên bác sĩ dưới cùng
            g2.setFont(new Font("Times New Roman", Font.PLAIN, 11));
            g2.drawString("Họ tên: " + tenBacSiThanhVien, docX + 22, docY + 95);

            // 7. GHI CHÚ CHÂN TRANG (Căn giữa phía dưới)
            g2.setFont(new Font("Times New Roman", Font.BOLD, 11));
            String ghiChuChanTrang = "Ghi chú: Người bệnh vui lòng mang theo phiếu này khi đi khám lại.";
            FontMetrics fmf = g2.getFontMetrics();
            int chanTrangChieuRong = fmf.stringWidth(ghiChuChanTrang);
            g2.drawString(ghiChuChanTrang, x + (TRANG_TINH_CHIEU_RONG - chanTrangChieuRong) / 2, y + TRANG_TINH_CHIEU_CAO - 40);

            g2.dispose();
        }

        // Vẽ barcode
        private void paintBarcode(Graphics2D g2, int x, int y, int w, int h) {
            g2.setColor(Color.BLACK);
            // Các vạch barcode
            int[] thanhCacDoRong = {2, 1, 3, 1, 1, 2, 1, 3, 2, 1, 2, 1, 1, 3, 1, 2, 1, 2, 3, 1, 1, 2, 1, 3, 1, 2, 2, 1};
            int cx = x;
            boolean thanh2 = true;
            for (int bw : thanhCacDoRong) {
                if (thanh2) {
                    g2.fillRect(cx, y, bw, h);
                }
                cx += bw + 1;
                thanh2 = !thanh2;
                if (cx >= x + w) break;
            }
        }
    }
}
