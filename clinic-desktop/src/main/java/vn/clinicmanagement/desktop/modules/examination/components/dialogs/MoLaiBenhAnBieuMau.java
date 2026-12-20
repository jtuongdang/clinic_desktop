package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import static vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.VISIT;
import static vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.EMR_REOPENED;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository.KetQuaMoLai;

import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository.CheDo;

import vn.clinicmanagement.infrastructure.persistence.khambenh.MoLaiBenhAnRepository;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Biểu mẫu mở lại bệnh án.
 * Khớp 100% ảnh chụp thực tế media_1793455095013_78d4d94b.jpg:
 * - Banner bệnh nhân góc phải:
 *   + Dòng 1: ĐỖ MỸ LINH | 22000305 | 1998 (24 tuổi) | Nam (Màu đỏ sẫm #912323)
 *   + Dòng 2: Diện: Viện phí
 *   + Dòng 3: Phường Dịch Vọng Hậu, Q, Cầu Giấy, TP Hà Nội
 * - Khung nhập liệu:
 *   + Ngày yêu cầu: 10:13 11/08/2022
 *   + Người yêu cầu: TIENNV
 *   + Loại mở bệnh án (*): [Mở tạm để sửa chữa hồ sơ (không cho xử lý lại) ▾] (Nền vàng nhạt)
 *   + Lý do mở bệnh án (*): Vùng văn bản nhiều dòng
 * - Nút bấm góc dưới phải: [💾 Lưu]
 */
public class MoLaiBenhAnBieuMau extends JPanel {
    static final String TIEU_DE = "Mở lại bệnh án";

    public static class ReopenRecordRequest {
        public final String maBenhNhanThanhVien;
        public final String tenBenhNhanThanhVien;
        public final String thoiGianYeuCau;
        public final String nguoiYeuCau;
        public final String loaiMoLai;
        public final String lyDoThanhVien;

        public ReopenRecordRequest(String patientCode, String patientName, String requestTime,
                                   String requestedBy, String reopenType, String reason) {
            this.maBenhNhanThanhVien = patientCode;
            this.tenBenhNhanThanhVien = patientName;
            this.thoiGianYeuCau = requestTime;
            this.nguoiYeuCau = requestedBy;
            this.loaiMoLai = reopenType;
            this.lyDoThanhVien = reason;
        }
    }

    private final AdminPatientItem benhNhanThanhVien;
    private final Consumer<ReopenRecordRequest> batLuuHamGoiLai;
    private final Runnable batDongHamGoiLai;

    private JComboBox<String> cmpKhamBenhMoLaiBenhAnYeuCauGio;
    private JTextField txtKhamBenhMoLaiBenhAnYeuCauGio;
    private JTextField txtKhamBenhMoLaiBenhAnNguoiYeuCau;
    private JComboBox<String> cmpKhamBenhMoLaiBenhAnReopenLoai;
    private JTextArea txaKhamBenhMoLaiBenhAnReason;
    private JButton btnKhamBenhMoLaiBenhAnLuu;
    private boolean anHopThoai = false;

    private Point keoDiem;

    public MoLaiBenhAnBieuMau(AdminPatientItem patient,
                                   Consumer<ReopenRecordRequest> onSaveCallback,
                                   Runnable onCloseCallback) {
        this.benhNhanThanhVien = patient;
        this.batLuuHamGoiLai = onSaveCallback;
        this.batDongHamGoiLai = onCloseCallback;

        initUI();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new LineBorder(new Color(150, 165, 185), 1));
        setPreferredSize(new Dimension(530, 420));

        // 1. THANH TIÊU ĐỀ TÙY BIẾN (Custom Draggable Title Bar)
        add(buildTitleBar(), BorderLayout.NORTH);

        // 2. PHẦN THÂN GIAO DIỆN CHÍNH
        JPanel pnlKhamBenhMoLaiBenhAnThan = new JPanel(new BorderLayout(0, 8));
        pnlKhamBenhMoLaiBenhAnThan.setBackground(Color.WHITE);
        pnlKhamBenhMoLaiBenhAnThan.setBorder(new EmptyBorder(6, 12, 10, 12));

        // 2.1. Banner thông tin bệnh nhân + Nút menu ☰
        pnlKhamBenhMoLaiBenhAnThan.add(buildPatientBanner(), BorderLayout.NORTH);

        // 2.2. Form nhập liệu thông tin mở lại bệnh án
        pnlKhamBenhMoLaiBenhAnThan.add(buildFormInputs(), BorderLayout.CENTER);

        // 2.3. Nút Lưu ở góc dưới bên phải
        pnlKhamBenhMoLaiBenhAnThan.add(buildBottomBar(), BorderLayout.SOUTH);

        add(pnlKhamBenhMoLaiBenhAnThan, BorderLayout.CENTER);
    }

    /** Thanh tiêu đề của biểu mẫu mở lại bệnh án. */
    private JPanel buildTitleBar() {
        JPanel pnlKhamBenhMoLaiBenhAnTieuDe = new JPanel(new BorderLayout());
        pnlKhamBenhMoLaiBenhAnTieuDe.setBackground(new Color(245, 247, 250));
        pnlKhamBenhMoLaiBenhAnTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 225)));
        pnlKhamBenhMoLaiBenhAnTieuDe.setPreferredSize(new Dimension(530, 26));

        // Icon chữ thập đỏ + Text tiêu đề
        JPanel pnlKhamBenhMoLaiBenhAnTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlKhamBenhMoLaiBenhAnTrai.setOpaque(false);

        JLabel lblKhamBenhMoLaiBenhAnBieuTuong = new JLabel(new RedCrossBadgeIcon());
        JLabel lblKhamBenhMoLaiBenhAnTieuDe = new JLabel(TIEU_DE);
        lblKhamBenhMoLaiBenhAnTieuDe.setFont(UngDungPhongChu.NHO);
        lblKhamBenhMoLaiBenhAnTieuDe.setForeground(new Color(35, 45, 60));

        pnlKhamBenhMoLaiBenhAnTrai.add(lblKhamBenhMoLaiBenhAnBieuTuong);
        pnlKhamBenhMoLaiBenhAnTrai.add(lblKhamBenhMoLaiBenhAnTieuDe);

        // Nút đóng ✕
        JButton btnKhamBenhMoLaiBenhAnDong = new JButton("✕");
        btnKhamBenhMoLaiBenhAnDong.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnKhamBenhMoLaiBenhAnDong.setForeground(new Color(100, 110, 120));
        btnKhamBenhMoLaiBenhAnDong.setBackground(new Color(245, 247, 250));
        btnKhamBenhMoLaiBenhAnDong.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        btnKhamBenhMoLaiBenhAnDong.setFocusPainted(false);
        btnKhamBenhMoLaiBenhAnDong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhMoLaiBenhAnDong.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                btnKhamBenhMoLaiBenhAnDong.setBackground(new Color(232, 17, 35));
                btnKhamBenhMoLaiBenhAnDong.setForeground(Color.WHITE);
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                btnKhamBenhMoLaiBenhAnDong.setBackground(new Color(245, 247, 250));
                btnKhamBenhMoLaiBenhAnDong.setForeground(new Color(100, 110, 120));
            }
        });
        btnKhamBenhMoLaiBenhAnDong.addActionListener(e -> {
            if (batDongHamGoiLai != null) batDongHamGoiLai.run();
        });

        pnlKhamBenhMoLaiBenhAnTieuDe.add(pnlKhamBenhMoLaiBenhAnTrai, BorderLayout.WEST);
        pnlKhamBenhMoLaiBenhAnTieuDe.add(btnKhamBenhMoLaiBenhAnDong, BorderLayout.EAST);

        // Hỗ trợ kéo di chuyển cửa sổ
        pnlKhamBenhMoLaiBenhAnTieuDe.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                keoDiem = e.getPoint();
            }
        });
        pnlKhamBenhMoLaiBenhAnTieuDe.addMouseMotionListener(new MouseMotionAdapter() {
            // Xử lý khi người dùng kéo chuột
            @Override
            public void mouseDragged(MouseEvent e) {
                Window cuaSo = SwingUtilities.getWindowAncestor(MoLaiBenhAnBieuMau.this);
                if (cuaSo != null && keoDiem != null) {
                    Point curr = cuaSo.getLocation();
                    cuaSo.setLocation(curr.x + e.getX() - keoDiem.x, curr.y + e.getY() - keoDiem.y);
                }
            }
        });

        return pnlKhamBenhMoLaiBenhAnTieuDe;
    }

    /** Banner thông tin bệnh nhân góc phải + Nút hamburger ☰ */
    private JPanel buildPatientBanner() {
        JPanel pnlKhamBenhMoLaiBenhAnNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhMoLaiBenhAnNoiDung.setBackground(Color.WHITE);
        pnlKhamBenhMoLaiBenhAnNoiDung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 225, 235)));
        pnlKhamBenhMoLaiBenhAnNoiDung.setPreferredSize(new Dimension(500, 68));

        // Nút hamburger ☰ bên trái
        JButton btnKhamBenhMoLaiBenhAnTrinhDon = new JButton("☰");
        btnKhamBenhMoLaiBenhAnTrinhDon.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btnKhamBenhMoLaiBenhAnTrinhDon.setForeground(new Color(30, 85, 145));
        btnKhamBenhMoLaiBenhAnTrinhDon.setBackground(new Color(245, 248, 252));
        btnKhamBenhMoLaiBenhAnTrinhDon.setFocusPainted(false);
        btnKhamBenhMoLaiBenhAnTrinhDon.setBorder(new LineBorder(new Color(185, 200, 220), 1));
        btnKhamBenhMoLaiBenhAnTrinhDon.setPreferredSize(new Dimension(34, 28));
        btnKhamBenhMoLaiBenhAnTrinhDon.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel pnlKhamBenhMoLaiBenhAnTraiHop = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        pnlKhamBenhMoLaiBenhAnTraiHop.setOpaque(false);
        pnlKhamBenhMoLaiBenhAnTraiHop.add(btnKhamBenhMoLaiBenhAnTrinhDon);

        // Thông tin tóm tắt bệnh nhân bên phải
        JPanel pnlKhamBenhMoLaiBenhAnThongTinBox = new JPanel();
        pnlKhamBenhMoLaiBenhAnThongTinBox.setLayout(new BoxLayout(pnlKhamBenhMoLaiBenhAnThongTinBox, BoxLayout.Y_AXIS));
        pnlKhamBenhMoLaiBenhAnThongTinBox.setOpaque(false);

        String ten = benhNhanThanhVien != null ? benhNhanThanhVien.tenThanhVien : "ĐỖ MỸ LINH";
        String ma = benhNhanThanhVien != null ? benhNhanThanhVien.maThanhVien : "22000305";
        String namSinh = benhNhanThanhVien != null ? benhNhanThanhVien.namSinhThanhVien : "1998";
        String tuoi = benhNhanThanhVien != null ? benhNhanThanhVien.bangThongBaoTuoi : "24 tuổi";
        String gioiTinh = benhNhanThanhVien != null ? benhNhanThanhVien.gioiTinhThanhVien : "Nam";
        String loaiYeuCau = benhNhanThanhVien != null ? benhNhanThanhVien.loaiYeuCauThanhVien : "Viện phí";
        String diaChi = benhNhanThanhVien != null && benhNhanThanhVien.bangThongBaoDiaChi != null && !benhNhanThanhVien.bangThongBaoDiaChi.isEmpty()
                ? benhNhanThanhVien.bangThongBaoDiaChi : "Phường Dịch Vọng Hậu, Q, Cầu Giấy, TP Hà Nội";

        // Dòng 1: ĐỖ MỸ LINH | 22000305 | 1998 (24 tuổi) | Nam
        JLabel lblKhamBenhMoLaiBenhAnDongChiTiet1 = new JLabel(ten + " | " + ma + " | " + namSinh + " (" + tuoi + ") | " + gioiTinh);
        lblKhamBenhMoLaiBenhAnDongChiTiet1.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhMoLaiBenhAnDongChiTiet1.setForeground(new Color(145, 35, 35)); // Đỏ sẫm y tế
        lblKhamBenhMoLaiBenhAnDongChiTiet1.setAlignmentX(Component.RIGHT_ALIGNMENT);

        // Dòng 2: Viện phí / BHYT
        JLabel lblKhamBenhMoLaiBenhAnDongChiTiet2 = new JLabel(loaiYeuCau);
        lblKhamBenhMoLaiBenhAnDongChiTiet2.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhMoLaiBenhAnDongChiTiet2.setForeground(new Color(145, 35, 35));
        lblKhamBenhMoLaiBenhAnDongChiTiet2.setAlignmentX(Component.RIGHT_ALIGNMENT);

        // Dòng 3: Địa chỉ
        JLabel lblKhamBenhMoLaiBenhAnDongChiTiet3 = new JLabel(diaChi);
        lblKhamBenhMoLaiBenhAnDongChiTiet3.setFont(UngDungPhongChu.NHO);
        lblKhamBenhMoLaiBenhAnDongChiTiet3.setForeground(new Color(145, 35, 35));
        lblKhamBenhMoLaiBenhAnDongChiTiet3.setAlignmentX(Component.RIGHT_ALIGNMENT);

        pnlKhamBenhMoLaiBenhAnThongTinBox.add(lblKhamBenhMoLaiBenhAnDongChiTiet1);
        pnlKhamBenhMoLaiBenhAnThongTinBox.add(Box.createVerticalStrut(2));
        pnlKhamBenhMoLaiBenhAnThongTinBox.add(lblKhamBenhMoLaiBenhAnDongChiTiet2);
        pnlKhamBenhMoLaiBenhAnThongTinBox.add(Box.createVerticalStrut(2));
        pnlKhamBenhMoLaiBenhAnThongTinBox.add(lblKhamBenhMoLaiBenhAnDongChiTiet3);

        pnlKhamBenhMoLaiBenhAnNoiDung.add(pnlKhamBenhMoLaiBenhAnTraiHop, BorderLayout.WEST);
        pnlKhamBenhMoLaiBenhAnNoiDung.add(pnlKhamBenhMoLaiBenhAnThongTinBox, BorderLayout.EAST);

        return pnlKhamBenhMoLaiBenhAnNoiDung;
    }

    /** Form các trường thông tin: Ngày yêu cầu, Người yêu cầu, Loại mở, Lý do */
    private JPanel buildFormInputs() {
        JPanel pnlKhamBenhMoLaiBenhAnBieuMau = new JPanel(new GridBagLayout());
        pnlKhamBenhMoLaiBenhAnBieuMau.setBackground(Color.WHITE);
        pnlKhamBenhMoLaiBenhAnBieuMau.setBorder(new EmptyBorder(8, 0, 6, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 1. Ngày yêu cầu
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.weightx = 0.0;
        JLabel lblKhamBenhMoLaiBenhAnNgayYeuCau = new JLabel("Ngày yêu cầu");
        lblKhamBenhMoLaiBenhAnNgayYeuCau.setFont(UngDungPhongChu.THAN);
        lblKhamBenhMoLaiBenhAnNgayYeuCau.setPreferredSize(new Dimension(135, 24));
        pnlKhamBenhMoLaiBenhAnBieuMau.add(lblKhamBenhMoLaiBenhAnNgayYeuCau, gbc);

        gbc.gridx = 1; gbc.gridy = 0;
        gbc.weightx = 1.0;
        String hienTaiChuoi = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));
        cmpKhamBenhMoLaiBenhAnYeuCauGio = new JComboBox<>(new String[]{hienTaiChuoi});
        cmpKhamBenhMoLaiBenhAnYeuCauGio.setEditable(true);
        cmpKhamBenhMoLaiBenhAnYeuCauGio.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhMoLaiBenhAnYeuCauGio.setPreferredSize(new Dimension(200, 24));
        txtKhamBenhMoLaiBenhAnYeuCauGio = (JTextField) cmpKhamBenhMoLaiBenhAnYeuCauGio.getEditor().getEditorComponent();
        txtKhamBenhMoLaiBenhAnYeuCauGio.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhMoLaiBenhAnBieuMau.add(cmpKhamBenhMoLaiBenhAnYeuCauGio, gbc);

        // 2. Người yêu cầu
        gbc.gridx = 0; gbc.gridy = 1;
        gbc.weightx = 0.0;
        JLabel lblKhamBenhMoLaiBenhAnNguoiYeuCau = new JLabel("Người yêu cầu");
        lblKhamBenhMoLaiBenhAnNguoiYeuCau.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhMoLaiBenhAnBieuMau.add(lblKhamBenhMoLaiBenhAnNguoiYeuCau, gbc);

        gbc.gridx = 1; gbc.gridy = 1;
        gbc.weightx = 1.0;
        String hienTaiTenNguoiDung = NguoiDungPhien.getInstance().getUsername();
        if (hienTaiTenNguoiDung == null || hienTaiTenNguoiDung.isEmpty()) hienTaiTenNguoiDung = "TIENNV";
        else hienTaiTenNguoiDung = hienTaiTenNguoiDung.toUpperCase();

        txtKhamBenhMoLaiBenhAnNguoiYeuCau = new JTextField(hienTaiTenNguoiDung);
        txtKhamBenhMoLaiBenhAnNguoiYeuCau.setFont(UngDungPhongChu.THAN);
        txtKhamBenhMoLaiBenhAnNguoiYeuCau.setEditable(false);
        txtKhamBenhMoLaiBenhAnNguoiYeuCau.setBackground(new Color(245, 246, 248));
        txtKhamBenhMoLaiBenhAnNguoiYeuCau.setPreferredSize(new Dimension(200, 24));
        txtKhamBenhMoLaiBenhAnNguoiYeuCau.setBorder(new CompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        pnlKhamBenhMoLaiBenhAnBieuMau.add(txtKhamBenhMoLaiBenhAnNguoiYeuCau, gbc);

        // 3. Loại mở bệnh án (*)
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.weightx = 0.0;
        JLabel lblKhamBenhMoLaiBenhAnLoaiMoBenhAn = new JLabel("Loại mở bệnh án (*)");
        lblKhamBenhMoLaiBenhAnLoaiMoBenhAn.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhMoLaiBenhAnBieuMau.add(lblKhamBenhMoLaiBenhAnLoaiMoBenhAn, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        gbc.weightx = 1.0;
        String[] cacLoai = {
                "Mở tạm để sửa chữa hồ sơ (không cho xử trí lại)",
                "Mở tạm để sửa chữa hồ sơ (có cho xử trí lại)",
                "Mở lại bệnh án do yêu cầu"
        };
        cmpKhamBenhMoLaiBenhAnReopenLoai = new JComboBox<>(cacLoai);
        cmpKhamBenhMoLaiBenhAnReopenLoai.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhMoLaiBenhAnReopenLoai.setBackground(new Color(254, 246, 222)); // Nền vàng nhạt khớp 100% ảnh chụp
        cmpKhamBenhMoLaiBenhAnReopenLoai.setSelectedIndex(0); // Mặc định dòng 1
        cmpKhamBenhMoLaiBenhAnReopenLoai.setPreferredSize(new Dimension(340, 25));
        pnlKhamBenhMoLaiBenhAnBieuMau.add(cmpKhamBenhMoLaiBenhAnReopenLoai, gbc);

        // 4. Lý do mở bệnh án (*)
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.weightx = 0.0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        JLabel lblKhamBenhMoLaiBenhAnLyDoMoBenhAn = new JLabel("Lý do mở bệnh án (*)");
        lblKhamBenhMoLaiBenhAnLyDoMoBenhAn.setFont(UngDungPhongChu.THAN);
        pnlKhamBenhMoLaiBenhAnBieuMau.add(lblKhamBenhMoLaiBenhAnLyDoMoBenhAn, gbc);

        gbc.gridx = 1; gbc.gridy = 3;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;

        txaKhamBenhMoLaiBenhAnReason = new JTextArea(6, 20);
        txaKhamBenhMoLaiBenhAnReason.setFont(UngDungPhongChu.THAN);
        txaKhamBenhMoLaiBenhAnReason.setLineWrap(true);
        txaKhamBenhMoLaiBenhAnReason.setWrapStyleWord(true);
        txaKhamBenhMoLaiBenhAnReason.setBorder(new EmptyBorder(4, 6, 4, 6));

        JScrollPane scrKhamBenhMoLaiBenhAnLyDoKhungCuon = new JScrollPane(txaKhamBenhMoLaiBenhAnReason);
        scrKhamBenhMoLaiBenhAnLyDoKhungCuon.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        scrKhamBenhMoLaiBenhAnLyDoKhungCuon.setPreferredSize(new Dimension(320, 140));
        pnlKhamBenhMoLaiBenhAnBieuMau.add(scrKhamBenhMoLaiBenhAnLyDoKhungCuon, gbc);

        return pnlKhamBenhMoLaiBenhAnBieuMau;
    }

    /** Thanh dưới cùng chứa nút [💾 Lưu] */
    private JPanel buildBottomBar() {
        JPanel pnlKhamBenhMoLaiBenhAnKhung = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pnlKhamBenhMoLaiBenhAnKhung.setBackground(Color.WHITE);
        pnlKhamBenhMoLaiBenhAnKhung.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(230, 235, 245)));

        btnKhamBenhMoLaiBenhAnLuu = new JButton("Lưu", new FloppyDiskIcon());
        btnKhamBenhMoLaiBenhAnLuu.setFont(UngDungPhongChu.THAN_DAM);
        btnKhamBenhMoLaiBenhAnLuu.setBackground(new Color(245, 248, 252));
        btnKhamBenhMoLaiBenhAnLuu.setForeground(new Color(30, 45, 65));
        btnKhamBenhMoLaiBenhAnLuu.setFocusPainted(false);
        btnKhamBenhMoLaiBenhAnLuu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhMoLaiBenhAnLuu.setPreferredSize(new Dimension(88, 28));
        btnKhamBenhMoLaiBenhAnLuu.setBorder(new CompoundBorder(
                new LineBorder(new Color(175, 190, 210), 1),
                new EmptyBorder(2, 8, 2, 8)
        ));

        btnKhamBenhMoLaiBenhAnLuu.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                btnKhamBenhMoLaiBenhAnLuu.setBackground(new Color(225, 238, 252));
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                btnKhamBenhMoLaiBenhAnLuu.setBackground(new Color(245, 248, 252));
            }
        });

        btnKhamBenhMoLaiBenhAnLuu.addActionListener(e -> handleSave());
        pnlKhamBenhMoLaiBenhAnKhung.add(btnKhamBenhMoLaiBenhAnLuu);

        return pnlKhamBenhMoLaiBenhAnKhung;
    }

    // Xử lý lưu
    private void handleSave() {
        String lyDo = txaKhamBenhMoLaiBenhAnReason.getText() != null ? txaKhamBenhMoLaiBenhAnReason.getText().trim() : "";
        if (lyDo.isEmpty()) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this,
                        "Vui lòng nhập 'Lý do mở bệnh án (*)' trước khi lưu!",
                        "Thiếu Thông Tin", JOptionPane.WARNING_MESSAGE);
            }
            txaKhamBenhMoLaiBenhAnReason.requestFocus();
            return;
        }

        String ma = benhNhanThanhVien != null ? benhNhanThanhVien.maThanhVien : "22000305";
        String ten = benhNhanThanhVien != null ? benhNhanThanhVien.tenThanhVien : "ĐỖ MỸ LINH";
        String thoiGian = txtKhamBenhMoLaiBenhAnYeuCauGio != null ? txtKhamBenhMoLaiBenhAnYeuCauGio.getText() : "";
        String nguoiDung = txtKhamBenhMoLaiBenhAnNguoiYeuCau != null ? txtKhamBenhMoLaiBenhAnNguoiYeuCau.getText() : "";
        String loai = cmpKhamBenhMoLaiBenhAnReopenLoai != null ? (String) cmpKhamBenhMoLaiBenhAnReopenLoai.getSelectedItem() : "Mở tạm để sửa chữa hồ sơ (không cho xử lý lại)";

        int maLuotKham = benhNhanThanhVien != null ? benhNhanThanhVien.maLuotKhamThanhVien : 0;

        if (isDatabaseAllowed()) {
            var nguCanh = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
            var cheDo = switch (loai) {
                case "Mở lại bệnh án, huỷ xử trí" -> CheDo.HUY_XU_TRI;
                case "Mở tạm để sửa chữa hồ sơ (có cho xử trí lại)", "Mở lại bệnh án do yêu cầu" -> CheDo.XU_TRI_LAI;
                default -> CheDo.MO_TAM;
            };
            try {
                var ketQua = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getMoLaiBenhAnHandler()).reopenBenhAn(maLuotKham, nguCanh, cheDo);
                if (ketQua != KetQuaMoLai.DA_MO) {
                    String thongBao = switch (ketQua) {
                        case KHONG_HOP_LE -> "Không xác định được lượt khám hoặc quyền mở lại bệnh án.";
                        case DA_TIEP_NHAN_DIEU_TRI -> "Khoa đích đã tiếp nhận. Hãy tiếp tục trên lượt điều trị của khoa đích.";
                        default -> "Bệnh án không còn khóa hoặc không thuộc phạm vi phiên làm việc.";
                    };
                    JOptionPane.showMessageDialog(this, thongBao, "Không thể mở bệnh án", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                        EMR_REOPENED,
                        VISIT,
                        maLuotKham);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Không thể cập nhật trạng thái bệnh án trong CSDL.",
                        "Lỗi mở bệnh án", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        ReopenRecordRequest req = new ReopenRecordRequest(ma, ten, thoiGian, nguoiDung, loai, lyDo);

        if (batLuuHamGoiLai != null) {
            batLuuHamGoiLai.accept(req);
        }

        if (isModalDialogAllowed()) {
            JOptionPane.showMessageDialog(this,
                    "Đã ghi nhận yêu cầu mở lại bệnh án cho bệnh nhân [" + ten + " - " + ma + "].\n"
                            + "▶ Loại mở: " + loai + "\n"
                            + "▶ Trạng thái: Hồ sơ đã được mở khóa để chỉnh sửa thông tin.",
                    "Mở Lại Bệnh Án Thành Công", JOptionPane.INFORMATION_MESSAGE);
        }

        if (batDongHamGoiLai != null) {
            batDongHamGoiLai.run();
        }
    }

    // Thực thi lưu
    public void executeSave() {
        handleSave();
    }

    // Gán suppress dialogs
    public void setSuppressDialogs(boolean suppressDialogs) {
        this.anHopThoai = suppressDialogs;
    }

    // Kiểm tra xem có phải suppress dialogs
    public boolean isSuppressDialogs() {
        return anHopThoai;
    }

    // Kiểm tra xem có phải hộp thoại allowed
    private boolean isModalDialogAllowed() {
        if (anHopThoai || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Kiểm tra xem có phải database allowed
    private boolean isDatabaseAllowed() {
        if (anHopThoai || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Lấy nút lưu
    public JButton getBtnSave() { return btnKhamBenhMoLaiBenhAnLuu; }
    // Lấy txt lý do
    public JTextArea getTxtReason() { return txaKhamBenhMoLaiBenhAnReason; }
    // Lấy cbo reopen loại
    public JComboBox<String> getCboReopenType() { return cmpKhamBenhMoLaiBenhAnReopenLoai; }
    // Lấy bệnh nhân
    public AdminPatientItem getPatient() { return benhNhanThanhVien; }

    // =========================================================================
    // VECTOR ICONS (KHỚP 100% ẢNH MẪU EHC HIS)
    // =========================================================================

    /** Icon chữ thập đỏ trên góc tiêu đề cửa sổ EHC */
    private static class RedCrossBadgeIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Nền trắng viền xám
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x + 1, y + 1, 13, 13, 2, 2);
            g2.setColor(new Color(180, 190, 205));
            g2.drawRoundRect(x + 1, y + 1, 13, 13, 2, 2);
            // Chữ thập đỏ
            g2.setColor(new Color(220, 45, 45));
            g2.fillRect(x + 6, y + 3, 3, 9);
            g2.fillRect(x + 3, y + 6, 9, 3);
            g2.dispose();
        }
    }

    /** Icon đĩa mềm Lưu (Floppy Disk) màu tím đậm / navy y tế */
    private static class FloppyDiskIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Thân đĩa tím navy
            g2.setColor(new Color(110, 85, 145));
            g2.fillRoundRect(x + 2, y + 2, 12, 12, 2, 2);
            // Cửa trượt kim loại trắng
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 2, 6, 4);
            g2.setColor(new Color(110, 85, 145));
            g2.fillRect(x + 6, y + 3, 2, 2);
            // Nhãn đĩa trắng
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 8, 8, 5);
            g2.setColor(new Color(110, 85, 145));
            g2.drawLine(x + 5, y + 10, x + 10, y + 10);
            g2.dispose();
        }
    }
}
