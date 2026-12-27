package vn.clinicmanagement.desktop.modules.reception.dangky;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonKieuMau;

import vn.clinicmanagement.desktop.modules.reception.giaodien.YTeBatLenBoChon;

import vn.clinicmanagement.infrastructure.persistence.tiepdon.lichhen.LichHenTiepDonRepository;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Khung nhập liệu thông tin bệnh nhân và thông tin thẻ BHYT.
 * Khớp 100% chi tiết trong ảnh chụp mẫu.
 */
public class DangKyKhamBenhBieuMau extends JPanel {

    private static final String[] CAC_DAN_TOC = {"Kinh", "Tày", "Thái", "Mường", "Khác"};
    private static final String[] CAC_QUOC_TICH = {"Việt nam", "Khác"};
    private static final String[] CAC_MA_NOI_SONG_BAO_HIEM = {"", "K1", "K2", "K3"};

    private YTeBatLenBoChon cmpTiepDonDangKyKhamBenhBoChonDichVu;
    private YTeBatLenBoChon cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong;
    private final List<PhongKham> phongKhamCacPhong = new ArrayList<>();
    private final List<DanhMucDichVu> lamSangCacDichVu = new ArrayList<>();
    private Integer maBenhNhanThanhVien2;
    private boolean lichHenCheDo;
    private Integer maLichHenDangSua;
    private JPanel pnlTiepDonDangKyKhamBenhLichHen;
    private JLabel lblTiepDonDangKyKhamBenhLichHenCheDo;
    private JTextField txtTiepDonDangKyKhamBenhLichHenNgay;
    private JTextField txtTiepDonDangKyKhamBenhLichHenGio;
    private JComboBox<DoctorOption> cmpTiepDonDangKyKhamBenhLichHenBacSi;
    private JComboBox<String> cmpTiepDonDangKyKhamBenhLichHenNguon;
    private SwingWorker<List<DoctorOption>, Void> lichHenBacSiTacVuNen;
    private PhanQuyenNguCanh lichHenBacSiNguCanh;
    private Integer maBacSiDangSua;
    private long lichHenBacSiYeuCau;


    public record DoctorOption(int id, String label) {
        @Override public String toString() { return label; }
    }

    public record AppointmentDraft(
            Integer editingAppointmentId,
            Integer patientId,
            String patientCode,
            String fullName,
            String genderCode,
            LocalDate dob,
            String phone,
            String cccd,
            String address,
            String reason,
            LocalDateTime startAt,
            int doctorId,
            String source
    ) {}
    private boolean lamSangCacDichVuSanSang;
    private TiepDonNhapNgayKhung cmpTiepDonDangKyKhamBenhBaoHiemBatDauDauVao;
    private TiepDonNhapNgayKhung cmpTiepDonDangKyKhamBenhBaoHiemKetThucDauVao;
    private BiConsumer<String, String> batTimKiemBoLangNghe;

    private JComboBox<String> cmpTiepDonDangKyKhamBenhDoiTuong;
    private JCheckBox chkTiepDonDangKyKhamBenhUuTien;
    private JTextField txtTiepDonDangKyKhamBenhDienThoaiTimKiem;
    private JTextField txtTiepDonDangKyKhamBenhCCCDTimKiem;
    private JTextField txtTiepDonDangKyKhamBenhMaBN;
    private JTextField txtTiepDonDangKyKhamBenhHoTen;
    private JComboBox<String> cmpTiepDonDangKyKhamBenhGioiTinh;
    private JTextField txtTiepDonDangKyKhamBenhNgay;
    private JTextField txtTiepDonDangKyKhamBenhThang;
    private JTextField txtTiepDonDangKyKhamBenhNam;
    private JTextField txtTiepDonDangKyKhamBenhNoiSinh;
    private JTextField txtTiepDonDangKyKhamBenhSoNhaThonPho;
    private JTextField txtTiepDonDangKyKhamBenhMaHanhChinh;
    private JLabel lblTiepDonDangKyKhamBenhDiaChi;
    private JTextField txtTiepDonDangKyKhamBenhNgheNghiep;
    private JTextField txtTiepDonDangKyKhamBenhDienThoai;
    private JTextField txtTiepDonDangKyKhamBenhEmail;
    private JComboBox<String> cmpTiepDonDangKyKhamBenhDanToc;
    private JComboBox<String> cmpTiepDonDangKyKhamBenhQuocTich;
    private JTextField txtTiepDonDangKyKhamBenhCCCD;
    private JTextField txtTiepDonDangKyKhamBenhNgayCCCD;
    private JTextField txtTiepDonDangKyKhamBenhThangCCCD;
    private JTextField txtTiepDonDangKyKhamBenhNamCCCD;
    private JTextField txtTiepDonDangKyKhamBenhNoiCap;
    private JTextField txtTiepDonDangKyKhamBenhWork;
    private JComboBox<String> cmpTiepDonDangKyKhamBenhDkKham;
    private JTextField txtTiepDonDangKyKhamBenhGio;
    private JTextField txtTiepDonDangKyKhamBenhReason;
    private JCheckBox chkTiepDonDangKyKhamBenhCoGiayKhaiSinh;
    private JCheckBox chkTiepDonDangKyKhamBenhKhongGiuThe;
    private final JTextField[] baoHiemSoCacTruongThanhVien = new JTextField[4];
    private JComboBox<String> cmpTiepDonDangKyKhamBenhNoiSong;
    private JTextField txtTiepDonDangKyKhamBenhBaoHiemCoSoMa;
    private JTextField txtTiepDonDangKyKhamBenhBaoHiemCoSoTen;
    private JTextField txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay;
    private JTextField txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay;
    private JTextField txtTiepDonDangKyKhamBenhDiaChiThe;
    private JComboBox<String> cmpTiepDonDangKyKhamBenhTuyen;
    private JLabel lblTiepDonDangKyKhamBenhTyLe;
    private JCheckBox chkTiepDonDangKyKhamBenhKhongCungChiTra;
    private final JTextField[] cacTruongNgayMienBaoHiem = new JTextField[3];
    private final JTextField[] baoHiemNgayDuNamNamCacTruong = new JTextField[3];

    public DangKyKhamBenhBieuMau() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 226)));

        // --- 1. THANH TÌM KIẾM NHANH TRÊN CÙNG ---
        JPanel pnlTiepDonDangKyKhamBenhTimKiem = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        pnlTiepDonDangKyKhamBenhTimKiem.setBackground(new Color(250, 250, 250));
        pnlTiepDonDangKyKhamBenhTimKiem.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(225, 232, 240)));
        pnlTiepDonDangKyKhamBenhTimKiem.setPreferredSize(new Dimension(1000, 32));
        pnlTiepDonDangKyKhamBenhTimKiem.setMinimumSize(new Dimension(0, 32));
        pnlTiepDonDangKyKhamBenhTimKiem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JLabel lblTiepDonDangKyKhamBenhDoiTuong = new JLabel("Đối tượng:");
        lblTiepDonDangKyKhamBenhDoiTuong.setFont(UngDungPhongChu.THAN_DAM);
        cmpTiepDonDangKyKhamBenhDoiTuong = new JComboBox<>(new String[]{"Viện phí", "BHYT"});
        cmpTiepDonDangKyKhamBenhDoiTuong.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhDoiTuong.setPreferredSize(new Dimension(95, 20));

        chkTiepDonDangKyKhamBenhUuTien = new JCheckBox("ĐN vn tiền");
        chkTiepDonDangKyKhamBenhUuTien.setFont(UngDungPhongChu.NHO_DAM);
        chkTiepDonDangKyKhamBenhUuTien.setForeground(new Color(205, 35, 35)); // Màu đỏ chuẩn
        chkTiepDonDangKyKhamBenhUuTien.setOpaque(false);

        JLabel lblTiepDonDangKyKhamBenhTimKiem = new JLabel("Tìm kiếm :");
        lblTiepDonDangKyKhamBenhTimKiem.setFont(UngDungPhongChu.THAN_DAM);
        lblTiepDonDangKyKhamBenhTimKiem.setForeground(new Color(125, 25, 125)); // Tím đậm chuẩn EHC

        JLabel lblTiepDonDangKyKhamBenhSoDienThoai = new JLabel("Số điện thoại:");
        lblTiepDonDangKyKhamBenhSoDienThoai.setFont(UngDungPhongChu.THAN);
        txtTiepDonDangKyKhamBenhDienThoaiTimKiem = createInput(80, 22);

        JLabel lblTiepDonDangKyKhamBenhSo = new JLabel("Số CCCD:");
        lblTiepDonDangKyKhamBenhSo.setFont(UngDungPhongChu.THAN);
        txtTiepDonDangKyKhamBenhCCCDTimKiem = createInput(110, 22);
        txtTiepDonDangKyKhamBenhDienThoaiTimKiem.addActionListener(e -> fireSearch());
        txtTiepDonDangKyKhamBenhCCCDTimKiem.addActionListener(e -> fireSearch());

        pnlTiepDonDangKyKhamBenhTimKiem.add(lblTiepDonDangKyKhamBenhDoiTuong);
        pnlTiepDonDangKyKhamBenhTimKiem.add(cmpTiepDonDangKyKhamBenhDoiTuong);
        pnlTiepDonDangKyKhamBenhTimKiem.add(chkTiepDonDangKyKhamBenhUuTien);
        pnlTiepDonDangKyKhamBenhTimKiem.add(lblTiepDonDangKyKhamBenhTimKiem);
        pnlTiepDonDangKyKhamBenhTimKiem.add(lblTiepDonDangKyKhamBenhSoDienThoai);
        pnlTiepDonDangKyKhamBenhTimKiem.add(txtTiepDonDangKyKhamBenhDienThoaiTimKiem);
        pnlTiepDonDangKyKhamBenhTimKiem.add(lblTiepDonDangKyKhamBenhSo);
        pnlTiepDonDangKyKhamBenhTimKiem.add(txtTiepDonDangKyKhamBenhCCCDTimKiem);

        pnlTiepDonDangKyKhamBenhTimKiem.setLayout(new TiepDonBoCucMau(806, 34,
                new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 76},
                new int[]{259, 64}, new int[]{326, 77}, new int[]{404, 88},
                new int[]{495, 52}, new int[]{549, 106}));
        pnlTiepDonDangKyKhamBenhTimKiem.setPreferredSize(new Dimension(806, 34));

        // --- 2. VÙNG FORM CHÍNH: CỘT TRÁI TÌM KIẾM/HÀNH CHÍNH, CỘT PHẢI BHYT ---
        JPanel pnlTiepDonDangKyKhamBenhBieuMau = new JPanel(new BorderLayout());
        pnlTiepDonDangKyKhamBenhBieuMau.setBackground(Color.WHITE);
        pnlTiepDonDangKyKhamBenhBieuMau.setBorder(new EmptyBorder(0, 2, 0, 2));

        JPanel pnlTiepDonDangKyKhamBenhBenhNhan = new JPanel(new BorderLayout());
        pnlTiepDonDangKyKhamBenhBenhNhan.setBackground(Color.WHITE);
        pnlTiepDonDangKyKhamBenhBenhNhan.add(pnlTiepDonDangKyKhamBenhTimKiem, BorderLayout.NORTH);
        pnlTiepDonDangKyKhamBenhBenhNhan.add(buildPatientDemographicsPanel(), BorderLayout.CENTER);
        JPanel pnlTiepDonDangKyKhamBenhBaoHiem = buildInsuranceCardPanel();
        pnlTiepDonDangKyKhamBenhBaoHiem.setOpaque(true);
        pnlTiepDonDangKyKhamBenhBaoHiem.setBackground(Color.WHITE);
        pnlTiepDonDangKyKhamBenhBaoHiem.setBorder(new EmptyBorder(0, 0, 0, 0));
        pnlTiepDonDangKyKhamBenhBenhNhan.setMinimumSize(new Dimension(0, 0));
        pnlTiepDonDangKyKhamBenhBaoHiem.setMinimumSize(new Dimension(0, 0));

        JPanel pnlTiepDonDangKyKhamBenhCot = new JPanel(null) {
            @Override public void doLayout() {
                int trai = (int) Math.round(getWidth() * 806.0 / 1392.0);
                pnlTiepDonDangKyKhamBenhBenhNhan.setBounds(0, 0, trai, getHeight());
                pnlTiepDonDangKyKhamBenhBaoHiem.setBounds(trai + 1, 0, getWidth() - trai - 1, getHeight());
            }
        };
        pnlTiepDonDangKyKhamBenhCot.setBackground(new Color(150, 150, 150));
        pnlTiepDonDangKyKhamBenhCot.add(pnlTiepDonDangKyKhamBenhBenhNhan);
        pnlTiepDonDangKyKhamBenhCot.add(pnlTiepDonDangKyKhamBenhBaoHiem);
        pnlTiepDonDangKyKhamBenhBieuMau.add(pnlTiepDonDangKyKhamBenhCot, BorderLayout.CENTER);

        add(pnlTiepDonDangKyKhamBenhBieuMau, BorderLayout.CENTER);
        pnlTiepDonDangKyKhamBenhLichHen = buildAppointmentModeBar();
        pnlTiepDonDangKyKhamBenhLichHen.setVisible(false);
        add(pnlTiepDonDangKyKhamBenhLichHen, BorderLayout.SOUTH);
        TiepDonKieuMau.apply(this);
        chkTiepDonDangKyKhamBenhUuTien.setFont(UngDungPhongChu.TIEP_DON);

        txtTiepDonDangKyKhamBenhGio.setText(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
                .format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
    }

    /** Cột trái: Thông tin hành chính bệnh nhân */
    private JPanel buildPatientDemographicsPanel() {
        JPanel pnlTiepDonDangKyKhamBenhKhung3 = new JPanel();
        pnlTiepDonDangKyKhamBenhKhung3.setLayout(new BoxLayout(pnlTiepDonDangKyKhamBenhKhung3, BoxLayout.Y_AXIS));
        pnlTiepDonDangKyKhamBenhKhung3.setOpaque(false);

        // Dòng 1: Mã BN, Họ và tên
        JPanel pnlTiepDonDangKyKhamBenhR1 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR1.add(createLabel("Mã BN:", 65));
        txtTiepDonDangKyKhamBenhMaBN = createInput(100, 22);
        txtTiepDonDangKyKhamBenhMaBN.setFont(UngDungPhongChu.THAN_DAM);
        pnlTiepDonDangKyKhamBenhR1.add(txtTiepDonDangKyKhamBenhMaBN);
        pnlTiepDonDangKyKhamBenhR1.add(createLabel("Họ và tên:"));
        txtTiepDonDangKyKhamBenhHoTen = createInput(285, 22);
        txtTiepDonDangKyKhamBenhHoTen.setFont(UngDungPhongChu.THAN_DAM);
        pnlTiepDonDangKyKhamBenhR1.add(txtTiepDonDangKyKhamBenhHoTen);
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR1);

        // Dòng 2: Giới tính, Ngày sinh (3 ô), 22 tuổi, Nơi sinh
        JPanel pnlTiepDonDangKyKhamBenhR2 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR2.add(createLabel("Giới tính:", 65));
        cmpTiepDonDangKyKhamBenhGioiTinh = new JComboBox<>(new String[]{"Nữ", "Nam", "Khác"});
        cmpTiepDonDangKyKhamBenhGioiTinh.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhGioiTinh.setPreferredSize(new Dimension(100, 20));
        pnlTiepDonDangKyKhamBenhR2.add(cmpTiepDonDangKyKhamBenhGioiTinh);

        pnlTiepDonDangKyKhamBenhR2.add(createLabel("Ngày sinh:", 63));
        JPanel pnlTiepDonDangKyKhamBenhNgaySinhTruong = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 0));
        pnlTiepDonDangKyKhamBenhNgaySinhTruong.setOpaque(false);
        txtTiepDonDangKyKhamBenhNgay = createInput(26, 22); txtTiepDonDangKyKhamBenhNgay.setHorizontalAlignment(SwingConstants.CENTER);
        txtTiepDonDangKyKhamBenhThang = createInput(26, 22); txtTiepDonDangKyKhamBenhThang.setHorizontalAlignment(SwingConstants.CENTER);
        txtTiepDonDangKyKhamBenhNam = createInput(44, 22); txtTiepDonDangKyKhamBenhNam.setHorizontalAlignment(SwingConstants.CENTER);
        pnlTiepDonDangKyKhamBenhNgaySinhTruong.add(txtTiepDonDangKyKhamBenhNgay);
        pnlTiepDonDangKyKhamBenhNgaySinhTruong.add(txtTiepDonDangKyKhamBenhThang);
        pnlTiepDonDangKyKhamBenhNgaySinhTruong.add(txtTiepDonDangKyKhamBenhNam);
        pnlTiepDonDangKyKhamBenhNgaySinhTruong.setLayout(new TiepDonBoCucMau(97, 20, new int[]{0, 26}, new int[]{26, 26}, new int[]{52, 45}));
        pnlTiepDonDangKyKhamBenhR2.add(pnlTiepDonDangKyKhamBenhNgaySinhTruong);
        pnlTiepDonDangKyKhamBenhR2.add(Box.createHorizontalStrut(52));

        JLabel lblTiepDonDangKyKhamBenhTuoi = new JLabel("");
        lblTiepDonDangKyKhamBenhTuoi.setFont(UngDungPhongChu.THAN_DAM);
        lblTiepDonDangKyKhamBenhTuoi.setForeground(new Color(0, 85, 204)); // Xanh lam chuẩn
        lblTiepDonDangKyKhamBenhTuoi.setBorder(new EmptyBorder(0, 4, 0, 4));
        pnlTiepDonDangKyKhamBenhR2.add(lblTiepDonDangKyKhamBenhTuoi);
        javax.swing.event.DocumentListener tuoiBoLangNghe = new javax.swing.event.DocumentListener() {
            // Cập nhật tuổi
            private void updateTiepDonBieuMauTuoiBenhNhan() {
                try {
                    LocalDate sinh2 = LocalDate.of(Integer.parseInt(txtTiepDonDangKyKhamBenhNam.getText()),
                            Integer.parseInt(txtTiepDonDangKyKhamBenhThang.getText()), Integer.parseInt(txtTiepDonDangKyKhamBenhNgay.getText()));
                    LocalDate homNay = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
                    lblTiepDonDangKyKhamBenhTuoi.setText(sinh2.isAfter(homNay) ? "" : java.time.Period.between(sinh2, homNay).getYears() + " tuổi");
                } catch (RuntimeException invalidDate) { lblTiepDonDangKyKhamBenhTuoi.setText(""); }
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { updateTiepDonBieuMauTuoiBenhNhan(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { updateTiepDonBieuMauTuoiBenhNhan(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { updateTiepDonBieuMauTuoiBenhNhan(); }
        };
        for (JTextField txtTiepDonDangKyKhamBenhTruong4 : new JTextField[]{txtTiepDonDangKyKhamBenhNgay, txtTiepDonDangKyKhamBenhThang, txtTiepDonDangKyKhamBenhNam})
            txtTiepDonDangKyKhamBenhTruong4.getDocument().addDocumentListener(tuoiBoLangNghe);

        pnlTiepDonDangKyKhamBenhR2.add(Box.createHorizontalStrut(72));
        pnlTiepDonDangKyKhamBenhR2.add(createLabel("Nơi sinh:", 56));
        txtTiepDonDangKyKhamBenhNoiSinh = createInput(216, 22);
        pnlTiepDonDangKyKhamBenhR2.add(txtTiepDonDangKyKhamBenhNoiSinh);
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR2);

        // Dòng 3: SN/thôn/phố, Ty/Hộ/Xp, Địa chỉ gợi ý, Nghề nghiệp
        JPanel pnlTiepDonDangKyKhamBenhR32 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR32.setLayout(new FlowLayout(FlowLayout.LEFT, 3, 0));
        pnlTiepDonDangKyKhamBenhR32.add(createLabel("SN/thôn/phố:", 77));
        txtTiepDonDangKyKhamBenhSoNhaThonPho = createInput(100, 22);
        pnlTiepDonDangKyKhamBenhR32.add(txtTiepDonDangKyKhamBenhSoNhaThonPho);
        pnlTiepDonDangKyKhamBenhR32.add(createLabel("Tụ/hộ/Xp:", 61));
        txtTiepDonDangKyKhamBenhMaHanhChinh = createInput(100, 22);
        pnlTiepDonDangKyKhamBenhR32.add(txtTiepDonDangKyKhamBenhMaHanhChinh);

        lblTiepDonDangKyKhamBenhDiaChi = createLabel("", 168);
        pnlTiepDonDangKyKhamBenhR32.add(lblTiepDonDangKyKhamBenhDiaChi);

        pnlTiepDonDangKyKhamBenhR32.add(createLabel("Nghề nghiệp:"));
        txtTiepDonDangKyKhamBenhNgheNghiep = createInput(196, 22);
        pnlTiepDonDangKyKhamBenhR32.add(txtTiepDonDangKyKhamBenhNgheNghiep);
        pnlTiepDonDangKyKhamBenhR32.add(createBrowseButton());
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR32);

        // Dòng 4: Điện thoại, Email, Dân tộc, Quốc tịch
        JPanel pnlTiepDonDangKyKhamBenhR42 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR42.add(createLabel("Điện thoại:", 65));
        txtTiepDonDangKyKhamBenhDienThoai = createInput(100, 22);
        pnlTiepDonDangKyKhamBenhR42.add(txtTiepDonDangKyKhamBenhDienThoai);
        pnlTiepDonDangKyKhamBenhR42.add(createLabel("Email:", 55));
        txtTiepDonDangKyKhamBenhEmail = createInput(100, 22);
        pnlTiepDonDangKyKhamBenhR42.add(txtTiepDonDangKyKhamBenhEmail);
        pnlTiepDonDangKyKhamBenhR42.add(Box.createHorizontalStrut(10));
        pnlTiepDonDangKyKhamBenhR42.add(createLabel("Dân tộc:", 50));
        cmpTiepDonDangKyKhamBenhDanToc = new JComboBox<>(CAC_DAN_TOC);
        cmpTiepDonDangKyKhamBenhDanToc.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhDanToc.setPreferredSize(new Dimension(109, 20));
        pnlTiepDonDangKyKhamBenhR42.add(cmpTiepDonDangKyKhamBenhDanToc);
        pnlTiepDonDangKyKhamBenhR42.add(Box.createHorizontalStrut(3));
        pnlTiepDonDangKyKhamBenhR42.add(createLabel("Quốc tịch:", 61));
        cmpTiepDonDangKyKhamBenhQuocTich = new JComboBox<>(CAC_QUOC_TICH);
        cmpTiepDonDangKyKhamBenhQuocTich.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhQuocTich.setPreferredSize(new Dimension(212, 20));
        pnlTiepDonDangKyKhamBenhR42.add(cmpTiepDonDangKyKhamBenhQuocTich);
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR42);

        // Dòng 5: CMND/CCCD, Ngày cấp, Nơi cấp
        JPanel pnlTiepDonDangKyKhamBenhR52 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR52.add(createLabel("CMND/CCCD:", 83));
        txtTiepDonDangKyKhamBenhCCCD = createInput(100, 22);
        pnlTiepDonDangKyKhamBenhR52.add(txtTiepDonDangKyKhamBenhCCCD);
        pnlTiepDonDangKyKhamBenhR52.add(createLabel("Ngày cấp:", 60));
        JPanel pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 0));
        pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong.setOpaque(false);
        txtTiepDonDangKyKhamBenhNgayCCCD = createInput(26, 22); txtTiepDonDangKyKhamBenhNgayCCCD.setHorizontalAlignment(SwingConstants.CENTER);
        txtTiepDonDangKyKhamBenhThangCCCD = createInput(26, 22); txtTiepDonDangKyKhamBenhThangCCCD.setHorizontalAlignment(SwingConstants.CENTER);
        txtTiepDonDangKyKhamBenhNamCCCD = createInput(44, 22); txtTiepDonDangKyKhamBenhNamCCCD.setHorizontalAlignment(SwingConstants.CENTER);
        pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong.add(txtTiepDonDangKyKhamBenhNgayCCCD);
        pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong.add(txtTiepDonDangKyKhamBenhThangCCCD);
        pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong.add(txtTiepDonDangKyKhamBenhNamCCCD);
        pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong.setLayout(new TiepDonBoCucMau(97, 20, new int[]{0, 26}, new int[]{26, 26}, new int[]{52, 45}));
        pnlTiepDonDangKyKhamBenhR52.add(pnlTiepDonDangKyKhamBenhXuatKhoNgayTruong);
        pnlTiepDonDangKyKhamBenhR52.add(Box.createHorizontalStrut(11));
        pnlTiepDonDangKyKhamBenhR52.add(createLabel("Nơi cấp:", 51));
        txtTiepDonDangKyKhamBenhNoiCap = createInput(374, 22);
        pnlTiepDonDangKyKhamBenhR52.add(txtTiepDonDangKyKhamBenhNoiCap);
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR52);

        // Dòng 6: TT khác, Nơi làm việc
        JPanel pnlTiepDonDangKyKhamBenhR6 = createRowPanel();
        JButton btnTiepDonDangKyKhamBenhKhac = new JButton("TT khác");
        btnTiepDonDangKyKhamBenhKhac.setFont(UngDungPhongChu.NHO);
        btnTiepDonDangKyKhamBenhKhac.setPreferredSize(new Dimension(74, 22));
        btnTiepDonDangKyKhamBenhKhac.setMargin(new Insets(1, 4, 1, 4));
        pnlTiepDonDangKyKhamBenhR6.add(btnTiepDonDangKyKhamBenhKhac);
        pnlTiepDonDangKyKhamBenhR6.add(Box.createHorizontalStrut(372));
        pnlTiepDonDangKyKhamBenhR6.add(createLabel("Nơi làm việc:", 78));
        txtTiepDonDangKyKhamBenhWork = createInput(267, 22);
        pnlTiepDonDangKyKhamBenhR6.add(txtTiepDonDangKyKhamBenhWork);
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR6);

        // Dòng 7: ĐK khám, Lúc, Lý do khám
        JPanel pnlTiepDonDangKyKhamBenhR72 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR72.add(createLabel("ĐK khám:", 65));
        cmpTiepDonDangKyKhamBenhDkKham = new JComboBox<>(new String[]{"Khám bệnh", "Tái khám", "Cấp cứu"});
        cmpTiepDonDangKyKhamBenhDkKham.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhDkKham.setPreferredSize(new Dimension(100, 20));
        pnlTiepDonDangKyKhamBenhR72.add(cmpTiepDonDangKyKhamBenhDkKham);
        pnlTiepDonDangKyKhamBenhR72.add(createLabel("Lúc:", 29));
        txtTiepDonDangKyKhamBenhGio = createInput(126, 22);
        pnlTiepDonDangKyKhamBenhR72.add(txtTiepDonDangKyKhamBenhGio);
        pnlTiepDonDangKyKhamBenhR72.add(Box.createHorizontalStrut(6));
        pnlTiepDonDangKyKhamBenhR72.add(createLabel("Lý do khám:", 73));
        txtTiepDonDangKyKhamBenhReason = createInput(109, 22);
        pnlTiepDonDangKyKhamBenhR72.add(txtTiepDonDangKyKhamBenhReason);
        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR72);

        // Dòng 8: Dịch vụ, Phòng khám (Nạp động hoàn toàn từ CSDL)
        JPanel pnlTiepDonDangKyKhamBenhR8 = createRowPanel();
        pnlTiepDonDangKyKhamBenhR8.add(createLabel("Dịch vụ:", 65));
        cmpTiepDonDangKyKhamBenhBoChonDichVu = new YTeBatLenBoChon(new String[0], "", 258, 20);
        pnlTiepDonDangKyKhamBenhR8.add(cmpTiepDonDangKyKhamBenhBoChonDichVu);

        pnlTiepDonDangKyKhamBenhR8.add(createLabel("Phòng khám:", 78));
        cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong = new YTeBatLenBoChon(new String[0], "", 395, 20);
        cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setHighlighted(true);
        pnlTiepDonDangKyKhamBenhR8.add(cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong);

        // Sau khi chọn Dịch Vụ: Chuyển focus sang Phòng Khám và bôi vàng
        cmpTiepDonDangKyKhamBenhBoChonDichVu.setOnSelectListener(svc -> {
            cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.requestFocusAndHighlight();
            if (batDichVuBoLangNghe != null) {
                batDichVuBoLangNghe.accept(svc);
            }
        });

        pnlTiepDonDangKyKhamBenhKhung3.add(pnlTiepDonDangKyKhamBenhR8);
        pnlTiepDonDangKyKhamBenhR1.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 60}, new int[]{243, 276}));
        pnlTiepDonDangKyKhamBenhR2.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 60}, new int[]{243, 97}, new int[]{340, 61}, new int[]{401, 50}, new int[]{451, 78}, new int[]{529, 59}, new int[]{589, 212}));
        pnlTiepDonDangKyKhamBenhR32.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 60}, new int[]{243, 97}, new int[]{342, 168}, new int[]{512, 76}, new int[]{589, 196}, new int[]{786, 15}));
        pnlTiepDonDangKyKhamBenhR42.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 60}, new int[]{243, 97}, new int[]{340, 17}, new int[]{357, 54}, new int[]{411, 108}, new int[]{519, 10}, new int[]{529, 59}, new int[]{589, 212}));
        pnlTiepDonDangKyKhamBenhR52.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 60}, new int[]{243, 97}, new int[]{340, 18}, new int[]{358, 53}, new int[]{411, 390}));
        pnlTiepDonDangKyKhamBenhR6.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{76, 390}, new int[]{467, 73}, new int[]{541, 260}));
        pnlTiepDonDangKyKhamBenhR72.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 99}, new int[]{182, 29}, new int[]{212, 117}, new int[]{329, 7}, new int[]{336, 75}, new int[]{411, 390}));
        pnlTiepDonDangKyKhamBenhR8.setLayout(new TiepDonBoCucMau(806, 22, new int[]{4, 72}, new int[]{78, 252}, new int[]{336, 75}, new int[]{411, 390}));
        txtTiepDonDangKyKhamBenhMaBN.setHorizontalAlignment(SwingConstants.CENTER);
        txtTiepDonDangKyKhamBenhGio.setBorder(BorderFactory.createEmptyBorder());
        txtTiepDonDangKyKhamBenhGio.setOpaque(false);
        return pnlTiepDonDangKyKhamBenhKhung3;
    }

    private java.util.function.Consumer<String> batDichVuBoLangNghe;

    // Gán khi phòng khám thay đổi
    public void setOnClinicRoomChanged(java.util.function.Consumer<String> listener) {
        if (cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong != null) {
            cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setOnSelectListener(listener);
        }
    }

    // Xử lý entered căn cước công dân
    public String enteredCccd() {
        return txtTiepDonDangKyKhamBenhCCCD != null ? txtTiepDonDangKyKhamBenhCCCD.getText().trim() : "";
    }

    // Xử lý prepare duplicate căn cước công dân tìm kiếm
    public void prepareDuplicateCccdSearch() {
        if (txtTiepDonDangKyKhamBenhCCCD != null && txtTiepDonDangKyKhamBenhCCCDTimKiem != null) {
            txtTiepDonDangKyKhamBenhCCCDTimKiem.setText(txtTiepDonDangKyKhamBenhCCCD.getText().trim());
        }
    }

    // Gán khi dịch vụ thay đổi
    public void setOnServiceChanged(java.util.function.Consumer<String> listener) {
        this.batDichVuBoLangNghe = listener;
    }

    /** Cột phải: Thông tin thẻ BHYT */
    private JPanel buildInsuranceCardPanel() {
        JPanel pnlTiepDonDangKyKhamBenhKhung = new JPanel();
        pnlTiepDonDangKyKhamBenhKhung.setLayout(new BoxLayout(pnlTiepDonDangKyKhamBenhKhung, BoxLayout.Y_AXIS));
        pnlTiepDonDangKyKhamBenhKhung.setOpaque(false);

        // Tiêu đề & 2 Checkbox đỏ
        JPanel pnlTiepDonDangKyKhamBenhDongBaoHiem = createInsuranceRowPanel();
        JLabel lblTiepDonDangKyKhamBenhThongTinTheBHYT = new JLabel("Thông tin thẻ BHYT");
        lblTiepDonDangKyKhamBenhThongTinTheBHYT.setFont(UngDungPhongChu.THAN_DAM);
        pnlTiepDonDangKyKhamBenhDongBaoHiem.add(lblTiepDonDangKyKhamBenhThongTinTheBHYT);

        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh = new JCheckBox("TE có giấy khai sinh");
        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.setFont(UngDungPhongChu.NHO);
        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.setForeground(new Color(205, 30, 30));
        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.setOpaque(false);
        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.setPreferredSize(new Dimension(chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.getPreferredSize().width, 20));
        pnlTiepDonDangKyKhamBenhDongBaoHiem.add(chkTiepDonDangKyKhamBenhCoGiayKhaiSinh);

        chkTiepDonDangKyKhamBenhKhongGiuThe = new JCheckBox("Không giữ thẻ BHYT");
        chkTiepDonDangKyKhamBenhKhongGiuThe.setFont(UngDungPhongChu.NHO);
        chkTiepDonDangKyKhamBenhKhongGiuThe.setForeground(new Color(205, 30, 30));
        chkTiepDonDangKyKhamBenhKhongGiuThe.setOpaque(false);
        chkTiepDonDangKyKhamBenhKhongGiuThe.setPreferredSize(new Dimension(chkTiepDonDangKyKhamBenhKhongGiuThe.getPreferredSize().width, 20));
        pnlTiepDonDangKyKhamBenhDongBaoHiem.add(chkTiepDonDangKyKhamBenhKhongGiuThe);
        pnlTiepDonDangKyKhamBenhDongBaoHiem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhDongBaoHiem);

        // Dòng 1: Số BHYT (4 ô phân đoạn), Nơi sống
        JPanel pnlTiepDonDangKyKhamBenhR12 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR12.add(createLabel("Số BHYT:", 64));
        JPanel pnlTiepDonDangKyKhamBenhBaoHiemSoTruong = new JPanel(new FlowLayout(FlowLayout.LEFT, 1, 0));
        pnlTiepDonDangKyKhamBenhBaoHiemSoTruong.setOpaque(false);
        this.baoHiemSoCacTruongThanhVien[0] = createInput(35, 22);
        this.baoHiemSoCacTruongThanhVien[1] = createInput(35, 22);
        this.baoHiemSoCacTruongThanhVien[2] = createInput(35, 22);
        this.baoHiemSoCacTruongThanhVien[3] = createInput(115, 22);
        pnlTiepDonDangKyKhamBenhBaoHiemSoTruong.add(this.baoHiemSoCacTruongThanhVien[0]);
        pnlTiepDonDangKyKhamBenhBaoHiemSoTruong.add(this.baoHiemSoCacTruongThanhVien[1]);
        pnlTiepDonDangKyKhamBenhBaoHiemSoTruong.add(this.baoHiemSoCacTruongThanhVien[2]);
        pnlTiepDonDangKyKhamBenhBaoHiemSoTruong.add(this.baoHiemSoCacTruongThanhVien[3]);
        pnlTiepDonDangKyKhamBenhBaoHiemSoTruong.setLayout(new TiepDonBoCucMau(222, 20, new int[]{0, 32}, new int[]{32, 32}, new int[]{64, 32}, new int[]{96, 126}));
        pnlTiepDonDangKyKhamBenhR12.add(pnlTiepDonDangKyKhamBenhBaoHiemSoTruong);
        pnlTiepDonDangKyKhamBenhR12.add(createLabel("Nơi sống:", 58));
        cmpTiepDonDangKyKhamBenhNoiSong = new JComboBox<>(CAC_MA_NOI_SONG_BAO_HIEM);
        cmpTiepDonDangKyKhamBenhNoiSong.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhNoiSong.setPreferredSize(new Dimension(50, 20));
        pnlTiepDonDangKyKhamBenhR12.add(cmpTiepDonDangKyKhamBenhNoiSong);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR12);

        // Dòng 2: KCBBĐ
        JPanel pnlTiepDonDangKyKhamBenhR22 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR22.add(createLabel("KCBBĐ:", 64));
        txtTiepDonDangKyKhamBenhBaoHiemCoSoMa = createInput(65, 22);
        txtTiepDonDangKyKhamBenhBaoHiemCoSoTen = createInput(270, 22);
        pnlTiepDonDangKyKhamBenhR22.add(txtTiepDonDangKyKhamBenhBaoHiemCoSoMa);
        pnlTiepDonDangKyKhamBenhR22.add(txtTiepDonDangKyKhamBenhBaoHiemCoSoTen);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR22);

        // Dòng 3: Hạn thẻ
        JPanel pnlTiepDonDangKyKhamBenhR3 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR3.add(createLabel("Hạn thẻ:", 64));
        txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay = createInput(100, 22);
        cmpTiepDonDangKyKhamBenhBaoHiemBatDauDauVao = new TiepDonNhapNgayKhung(txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay);
        pnlTiepDonDangKyKhamBenhR3.add(cmpTiepDonDangKyKhamBenhBaoHiemBatDauDauVao);
        pnlTiepDonDangKyKhamBenhR3.add(new JLabel(" - "));
        txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay = createInput(100, 22);
        cmpTiepDonDangKyKhamBenhBaoHiemKetThucDauVao = new TiepDonNhapNgayKhung(txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay);
        pnlTiepDonDangKyKhamBenhR3.add(cmpTiepDonDangKyKhamBenhBaoHiemKetThucDauVao);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR3);

        // Dòng 4: Địa chỉ thẻ
        JPanel pnlTiepDonDangKyKhamBenhR4 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR4.add(createLabel("Địa chỉ thẻ:", 66));
        txtTiepDonDangKyKhamBenhDiaChiThe = createInput(335, 22);
        pnlTiepDonDangKyKhamBenhR4.add(txtTiepDonDangKyKhamBenhDiaChiThe);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR4);

        // Dòng 5: Tuyến KCB
        JPanel pnlTiepDonDangKyKhamBenhR5 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR5.add(createLabel("Tuyến KCB:", 71));
        cmpTiepDonDangKyKhamBenhTuyen = new JComboBox<>(new String[]{"", "Đúng tuyến", "Trái tuyến"});
        cmpTiepDonDangKyKhamBenhTuyen.setFont(UngDungPhongChu.THAN);
        cmpTiepDonDangKyKhamBenhTuyen.setPreferredSize(new Dimension(224, 20));
        pnlTiepDonDangKyKhamBenhR5.add(cmpTiepDonDangKyKhamBenhTuyen);
        lblTiepDonDangKyKhamBenhTyLe = new JLabel("0%");
        lblTiepDonDangKyKhamBenhTyLe.setFont(UngDungPhongChu.THAN_DAM);
        lblTiepDonDangKyKhamBenhTyLe.setForeground(new Color(0, 95, 205));
        lblTiepDonDangKyKhamBenhTyLe.setBorder(new EmptyBorder(0, 4, 0, 0));
        pnlTiepDonDangKyKhamBenhR5.add(lblTiepDonDangKyKhamBenhTyLe);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR5);

        // Dòng 6: Giấy chứng nhận không cùng chi trả
        JPanel pnlTiepDonDangKyKhamBenhR62 = createInsuranceRowPanel();
        chkTiepDonDangKyKhamBenhKhongCungChiTra = new JCheckBox("Giấy chứng nhận không cùng chi trả trong năm");
        chkTiepDonDangKyKhamBenhKhongCungChiTra.setFont(UngDungPhongChu.NHO);
        chkTiepDonDangKyKhamBenhKhongCungChiTra.setForeground(new Color(0, 80, 185)); // Màu xanh lam chuẩn
        chkTiepDonDangKyKhamBenhKhongCungChiTra.setOpaque(false);
        chkTiepDonDangKyKhamBenhKhongCungChiTra.setPreferredSize(new Dimension(chkTiepDonDangKyKhamBenhKhongCungChiTra.getPreferredSize().width, 20));
        pnlTiepDonDangKyKhamBenhR62.add(chkTiepDonDangKyKhamBenhKhongCungChiTra);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR62);

        // Dòng 7: Ngày miễn cùng chi trả
        JPanel pnlTiepDonDangKyKhamBenhR7 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR7.add(createLabel("Ngày miễn cùng chi trả:", 188));
        cacTruongNgayMienBaoHiem[0] = createInput(25, 22);
        cacTruongNgayMienBaoHiem[1] = createInput(25, 22);
        cacTruongNgayMienBaoHiem[2] = createInput(45, 22);
        pnlTiepDonDangKyKhamBenhR7.add(cacTruongNgayMienBaoHiem[0]);
        pnlTiepDonDangKyKhamBenhR7.add(cacTruongNgayMienBaoHiem[1]);
        pnlTiepDonDangKyKhamBenhR7.add(cacTruongNgayMienBaoHiem[2]);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR7);

        // Dòng 8: Ngày đóng đủ 5 năm liên tục
        JPanel pnlTiepDonDangKyKhamBenhR82 = createInsuranceRowPanel();
        pnlTiepDonDangKyKhamBenhR82.add(createLabel("Ngày đóng đủ 5 năm liên tục:", 188));
        baoHiemNgayDuNamNamCacTruong[0] = createInput(25, 22);
        baoHiemNgayDuNamNamCacTruong[1] = createInput(25, 22);
        baoHiemNgayDuNamNamCacTruong[2] = createInput(45, 22);
        pnlTiepDonDangKyKhamBenhR82.add(baoHiemNgayDuNamNamCacTruong[0]);
        pnlTiepDonDangKyKhamBenhR82.add(baoHiemNgayDuNamNamCacTruong[1]);
        pnlTiepDonDangKyKhamBenhR82.add(baoHiemNgayDuNamNamCacTruong[2]);
        pnlTiepDonDangKyKhamBenhKhung.add(pnlTiepDonDangKyKhamBenhR82);
        pnlTiepDonDangKyKhamBenhDongBaoHiem.setLayout(new TiepDonBoCucMau(586, 36, new int[]{5, 132}, new int[]{139, 134}, new int[]{275, 160}));
        pnlTiepDonDangKyKhamBenhR12.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 68}, new int[]{73, 222}, new int[]{298, 51}, new int[]{351, 52}));
        pnlTiepDonDangKyKhamBenhR22.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 68}, new int[]{73, 64}, new int[]{137, 266}));
        pnlTiepDonDangKyKhamBenhR3.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 68}, new int[]{73, 98}, new int[]{171, 23}, new int[]{194, 98}));
        pnlTiepDonDangKyKhamBenhR4.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 68}, new int[]{73, 330}));
        pnlTiepDonDangKyKhamBenhR5.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 68}, new int[]{73, 220}, new int[]{313, 35}));
        pnlTiepDonDangKyKhamBenhR62.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 400}));
        pnlTiepDonDangKyKhamBenhR7.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 190}, new int[]{195, 26}, new int[]{221, 26}, new int[]{247, 45}));
        pnlTiepDonDangKyKhamBenhR82.setLayout(new TiepDonBoCucMau(586, 22, new int[]{5, 190}, new int[]{195, 26}, new int[]{221, 26}, new int[]{247, 45}));
        return pnlTiepDonDangKyKhamBenhKhung;
    }

    // Tạo dòng khung
    private JPanel createRowPanel() {
        JPanel pnlTiepDonDangKyKhamBenhKhung2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlTiepDonDangKyKhamBenhKhung2.setOpaque(false);
        pnlTiepDonDangKyKhamBenhKhung2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return pnlTiepDonDangKyKhamBenhKhung2;
    }

    // Tạo bảo hiểm dòng khung
    private JPanel createInsuranceRowPanel() {
        JPanel pnlTiepDonDangKyKhamBenhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlTiepDonDangKyKhamBenhDong.setOpaque(false);
        pnlTiepDonDangKyKhamBenhDong.setMinimumSize(new Dimension(0, 20));
        pnlTiepDonDangKyKhamBenhDong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return pnlTiepDonDangKyKhamBenhDong;
    }

    // Tạo nhãn
    private JLabel createLabel(String text) {
        JLabel lblTiepDonDangKyKhamBenhThongTin2 = new JLabel(text);
        lblTiepDonDangKyKhamBenhThongTin2.setFont(UngDungPhongChu.THAN);
        lblTiepDonDangKyKhamBenhThongTin2.setForeground(new Color(25, 25, 25));
        return lblTiepDonDangKyKhamBenhThongTin2;
    }

    // Tạo nhãn
    private JLabel createLabel(String text, int width) {
        JLabel lblTiepDonDangKyKhamBenhThongTin = createLabel(text);
        lblTiepDonDangKyKhamBenhThongTin.setPreferredSize(new Dimension(width, 20));
        return lblTiepDonDangKyKhamBenhThongTin;
    }

    // Tạo ô nhập
    private JTextField createInput(int w, int h) {
        JTextField txtTiepDonDangKyKhamBenhNoiDung = new JTextField();
        txtTiepDonDangKyKhamBenhNoiDung.setFont(UngDungPhongChu.THAN);
        txtTiepDonDangKyKhamBenhNoiDung.setPreferredSize(new Dimension(w, Math.min(h, 20)));
        txtTiepDonDangKyKhamBenhNoiDung.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(120, 120, 120), 1),
                new EmptyBorder(1, 4, 1, 4)
        ));
        return txtTiepDonDangKyKhamBenhNoiDung;
    }

    // Tạo browse nút bấm
    private JButton createBrowseButton() {
        JButton btnTiepDonDangKyKhamBenhThaoTac = new JButton("...");
        btnTiepDonDangKyKhamBenhThaoTac.setFont(UngDungPhongChu.NHO);
        btnTiepDonDangKyKhamBenhThaoTac.setPreferredSize(new Dimension(22, 20));
        btnTiepDonDangKyKhamBenhThaoTac.setMargin(new Insets(0, 0, 0, 0));
        return btnTiepDonDangKyKhamBenhThaoTac;
    }

    // Lấy phòng khám các phòng khám
    public List<PhongKham> getClinicRooms() {
        return List.copyOf(phongKhamCacPhong);
    }

    // Gán phòng khám các phòng khám
    public void setClinicRooms(List<PhongKham> rooms) {
        Objects.requireNonNull(rooms, "rooms");
        phongKhamCacPhong.clear();
        phongKhamCacPhong.addAll(rooms);
        String daChonPhong = cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.getText();
        String[] phongCacNhan = clinicRoomChooserLabels(rooms);
        cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setItems(phongCacNhan);
        if (java.util.Arrays.stream(phongCacNhan).anyMatch(label -> label.equalsIgnoreCase(daChonPhong))) {
            cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setText(daChonPhong);
        } else {
            cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setText(phongCacNhan.length == 0 ? "" : phongCacNhan[0]);
        }
    }

    /** Tạm chặn lưu khi tải lại danh mục, giữ lựa chọn đang hiển thị đến khi nhận kết quả. */
    public void beginClinicalServiceLoad() { lamSangCacDichVuSanSang = false; }

    // Gán lâm sàng các dịch vụ
    public void setClinicalServices(List<DanhMucDichVu> services) {
        Objects.requireNonNull(services, "services");
        lamSangCacDichVu.clear();
        lamSangCacDichVu.addAll(services);
        lamSangCacDichVuSanSang = !services.isEmpty();
        String daChonDichVu = cmpTiepDonDangKyKhamBenhBoChonDichVu.getText();
        String[] dichVuCacNhan = clinicalServiceChooserLabels(services);
        cmpTiepDonDangKyKhamBenhBoChonDichVu.setItems(dichVuCacNhan);
        if (java.util.Arrays.stream(dichVuCacNhan).anyMatch(label -> label.equalsIgnoreCase(daChonDichVu))) {
            cmpTiepDonDangKyKhamBenhBoChonDichVu.setText(daChonDichVu);
        } else {
            cmpTiepDonDangKyKhamBenhBoChonDichVu.setText(dichVuCacNhan.length == 0 ? "" : dichVuCacNhan[0]);
        }
    }

    // Xử lý lâm sàng dịch vụ chooser các nhãn
    public static String[] clinicalServiceChooserLabels(List<DanhMucDichVu> services) {
        if (services == null || services.isEmpty()) {
            return new String[0];
        }
        return services.stream()
                .map(DanhMucDichVu::getTenDichVu)
                .filter(Objects::nonNull)
                .toArray(String[]::new);
    }

    // Lấy lâm sàng các dịch vụ
    public List<DanhMucDichVu> getClinicalServices() {
        return List.copyOf(lamSangCacDichVu);
    }

    // Lấy chooser dịch vụ
    public YTeBatLenBoChon getChooserService() {
        return cmpTiepDonDangKyKhamBenhBoChonDichVu;
    }

    // Xử lý phòng khám phòng khám chooser các nhãn
    private static String[] clinicRoomChooserLabels(List<PhongKham> rooms) {
        Map<String, Long> tenCacSoLuong = new HashMap<>();
        for (PhongKham phong : rooms) {
            tenCacSoLuong.merge(normalizedRoomName(phong), 1L, Long::sum);
        }
        return rooms.stream()
                .map(room -> tenCacSoLuong.get(normalizedRoomName(room)) > 1
                        ? room.getTenPhong() + " (#" + room.getId() + ")"
                        : room.getTenPhong())
                .toArray(String[]::new);
    }

    // Xử lý normalized phòng khám tên
    private static String normalizedRoomName(PhongKham room) {
        return room.getTenPhong().trim().toLowerCase(Locale.ROOT);
    }

    // Gán khi tìm kiếm
    public void setOnSearch(BiConsumer<String, String> listener) {
        this.batTimKiemBoLangNghe = listener;
    }

    // Xử lý fire tìm kiếm
    private void fireSearch() {
        if (batTimKiemBoLangNghe != null) {
            batTimKiemBoLangNghe.accept(txtTiepDonDangKyKhamBenhDienThoaiTimKiem.getText().trim(), txtTiepDonDangKyKhamBenhCCCDTimKiem.getText().trim());
        }
    }

    // Chọn bệnh nhân
    public void selectTiepDonBieuMauBenhNhan(BenhNhan patient, BaoHiem insurance) {
        Objects.requireNonNull(patient, "patient");
        maBenhNhanThanhVien2 = patient.getId();
        txtTiepDonDangKyKhamBenhMaBN.setText(nullToEmpty(patient.getMaBenhNhanFormat()));
        txtTiepDonDangKyKhamBenhHoTen.setText(patient.getHoTen());
        GioiTinh gioiTinh = patient.getGioiTinh();
        cmpTiepDonDangKyKhamBenhGioiTinh.setSelectedItem(gioiTinh == null ? null : gioiTinh.getDescription());
        setDateFields(patient.getNgaySinh(), txtTiepDonDangKyKhamBenhNgay, txtTiepDonDangKyKhamBenhThang, txtTiepDonDangKyKhamBenhNam);
        txtTiepDonDangKyKhamBenhNoiSinh.setText(nullToEmpty(patient.getNoiSinh()));
        txtTiepDonDangKyKhamBenhSoNhaThonPho.setText(nullToEmpty(patient.getSoNhaThonPho()));
        txtTiepDonDangKyKhamBenhMaHanhChinh.setText(nullToEmpty(patient.getMaXa()));
        lblTiepDonDangKyKhamBenhDiaChi.setText(nullToEmpty(patient.getDiaChi()));
        txtTiepDonDangKyKhamBenhNgheNghiep.setText(nullToEmpty(patient.getNgheNghiep()));
        txtTiepDonDangKyKhamBenhDienThoai.setText(nullToEmpty(patient.getDienThoai()));
        txtTiepDonDangKyKhamBenhEmail.setText(nullToEmpty(patient.getEmail()));
        selectComboValue(cmpTiepDonDangKyKhamBenhDanToc, CAC_DAN_TOC, patient.getDanToc());
        selectComboValue(cmpTiepDonDangKyKhamBenhQuocTich, CAC_QUOC_TICH, patient.getQuocTich());
        txtTiepDonDangKyKhamBenhCCCD.setText(nullToEmpty(patient.getSoCCCD()));
        setDateFields(patient.getNgayCapCCCD(), txtTiepDonDangKyKhamBenhNgayCCCD, txtTiepDonDangKyKhamBenhThangCCCD, txtTiepDonDangKyKhamBenhNamCCCD);
        txtTiepDonDangKyKhamBenhNoiCap.setText(nullToEmpty(patient.getNoiCapCCCD()));
        txtTiepDonDangKyKhamBenhWork.setText(nullToEmpty(patient.getNoiLamViec()));
        if (insurance == null) {
            clearInsuranceFields();
            cmpTiepDonDangKyKhamBenhDoiTuong.setSelectedItem("Viện phí");
        } else {
            setInsuranceFields(insurance);
            boolean coThe = insurance.getSoBaoHiem() != null && !insurance.getSoBaoHiem().isBlank();
            cmpTiepDonDangKyKhamBenhDoiTuong.setSelectedItem(coThe ? "BHYT" : "Viện phí");
        }
    }

    // Chọn phòng khám theo tên trên ô chọn phòng của biểu mẫu
    public void selectClinicRoomByName(String roomName) {
        if (roomName != null && !roomName.isBlank()) {
            cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setText(roomName);
        }
    }

    // Xóa trắng các ô nhập trên biểu mẫu
    public void deleteTiepDonBieuMau() {
        clearValidationMarkers(this);
        maBenhNhanThanhVien2 = null;
        txtTiepDonDangKyKhamBenhDienThoaiTimKiem.setText("");
        txtTiepDonDangKyKhamBenhCCCDTimKiem.setText("");
        txtTiepDonDangKyKhamBenhMaBN.setText("");
        txtTiepDonDangKyKhamBenhHoTen.setText("");
        cmpTiepDonDangKyKhamBenhGioiTinh.setSelectedIndex(0);
        clearDateFields(txtTiepDonDangKyKhamBenhNgay, txtTiepDonDangKyKhamBenhThang, txtTiepDonDangKyKhamBenhNam);
        txtTiepDonDangKyKhamBenhNoiSinh.setText("");
        txtTiepDonDangKyKhamBenhSoNhaThonPho.setText("");
        txtTiepDonDangKyKhamBenhMaHanhChinh.setText("");
        lblTiepDonDangKyKhamBenhDiaChi.setText("");
        txtTiepDonDangKyKhamBenhNgheNghiep.setText("");
        txtTiepDonDangKyKhamBenhDienThoai.setText("");
        txtTiepDonDangKyKhamBenhEmail.setText("");
        cmpTiepDonDangKyKhamBenhDanToc.setModel(new DefaultComboBoxModel<>(CAC_DAN_TOC));
        cmpTiepDonDangKyKhamBenhQuocTich.setModel(new DefaultComboBoxModel<>(CAC_QUOC_TICH));
        txtTiepDonDangKyKhamBenhCCCD.setText("");
        clearDateFields(txtTiepDonDangKyKhamBenhNgayCCCD, txtTiepDonDangKyKhamBenhThangCCCD, txtTiepDonDangKyKhamBenhNamCCCD);
        txtTiepDonDangKyKhamBenhNoiCap.setText("");
        txtTiepDonDangKyKhamBenhWork.setText("");
        cmpTiepDonDangKyKhamBenhDkKham.setSelectedIndex(0);
        txtTiepDonDangKyKhamBenhGio.setText(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
                .format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
        txtTiepDonDangKyKhamBenhReason.setText("");
        cmpTiepDonDangKyKhamBenhDoiTuong.setSelectedIndex(0);
        chkTiepDonDangKyKhamBenhUuTien.setSelected(false);
        String[] dichVuCacNhan = clinicalServiceChooserLabels(lamSangCacDichVu);
        cmpTiepDonDangKyKhamBenhBoChonDichVu.setText(dichVuCacNhan.length == 0 ? "" : dichVuCacNhan[0]);
        cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.setText(phongKhamCacPhong.isEmpty() ? "" : clinicRoomChooserLabels(phongKhamCacPhong)[0]);
        clearInsuranceFields();
        resetAppointmentFields();
    }

    // Dựng lịch hẹn mode thanh
    private JPanel buildAppointmentModeBar() {
        JPanel pnlTiepDonDangKyKhamBenhKhung4 = new JPanel(new BorderLayout(8, 0));
        pnlTiepDonDangKyKhamBenhKhung4.setBackground(new Color(235, 244, 255));
        pnlTiepDonDangKyKhamBenhKhung4.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 3, 0, 0, new Color(24, 119, 242)),
                new EmptyBorder(4, 8, 4, 8)));

        lblTiepDonDangKyKhamBenhLichHenCheDo = new JLabel("CHẾ ĐỘ ĐẶT LỊCH HẸN — Nhập thông tin phía trên & bấm F2 để lưu");
        lblTiepDonDangKyKhamBenhLichHenCheDo.setFont(UngDungPhongChu.THAN_DAM);
        lblTiepDonDangKyKhamBenhLichHenCheDo.setForeground(new Color(18, 86, 175));

        JPanel pnlTiepDonDangKyKhamBenhTruong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlTiepDonDangKyKhamBenhTruong.setOpaque(false);
        txtTiepDonDangKyKhamBenhLichHenNgay = createInput(82, 22);
        txtTiepDonDangKyKhamBenhLichHenGio = createInput(50, 22);
        cmpTiepDonDangKyKhamBenhLichHenBacSi = new JComboBox<>();
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setFont(UngDungPhongChu.TIEP_DON);
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setPreferredSize(new Dimension(175, 22));
        cmpTiepDonDangKyKhamBenhLichHenNguon = new JComboBox<>(new String[]{"LE_TAN", "DIEN_THOAI", "ONLINE"});
        cmpTiepDonDangKyKhamBenhLichHenNguon.setFont(UngDungPhongChu.TIEP_DON);
        cmpTiepDonDangKyKhamBenhLichHenNguon.setPreferredSize(new Dimension(95, 22));

        JLabel lblTiepDonDangKyKhamBenhNgayHen = new JLabel("Ngày hẹn:"); lblTiepDonDangKyKhamBenhNgayHen.setFont(UngDungPhongChu.TIEP_DON);
        JLabel lblTiepDonDangKyKhamBenhGio = new JLabel("Giờ:"); lblTiepDonDangKyKhamBenhGio.setFont(UngDungPhongChu.TIEP_DON);
        JLabel lblTiepDonDangKyKhamBenhBacSi = new JLabel("Bác sĩ:"); lblTiepDonDangKyKhamBenhBacSi.setFont(UngDungPhongChu.TIEP_DON);
        JLabel lblTiepDonDangKyKhamBenhNguon = new JLabel("Nguồn:"); lblTiepDonDangKyKhamBenhNguon.setFont(UngDungPhongChu.TIEP_DON);
        pnlTiepDonDangKyKhamBenhTruong.add(lblTiepDonDangKyKhamBenhNgayHen); pnlTiepDonDangKyKhamBenhTruong.add(txtTiepDonDangKyKhamBenhLichHenNgay);
        pnlTiepDonDangKyKhamBenhTruong.add(lblTiepDonDangKyKhamBenhGio); pnlTiepDonDangKyKhamBenhTruong.add(txtTiepDonDangKyKhamBenhLichHenGio);
        pnlTiepDonDangKyKhamBenhTruong.add(lblTiepDonDangKyKhamBenhBacSi); pnlTiepDonDangKyKhamBenhTruong.add(cmpTiepDonDangKyKhamBenhLichHenBacSi);
        pnlTiepDonDangKyKhamBenhTruong.add(lblTiepDonDangKyKhamBenhNguon); pnlTiepDonDangKyKhamBenhTruong.add(cmpTiepDonDangKyKhamBenhLichHenNguon);

        pnlTiepDonDangKyKhamBenhKhung4.add(lblTiepDonDangKyKhamBenhLichHenCheDo, BorderLayout.WEST);
        pnlTiepDonDangKyKhamBenhKhung4.add(pnlTiepDonDangKyKhamBenhTruong, BorderLayout.EAST);
        resetAppointmentFields();
        return pnlTiepDonDangKyKhamBenhKhung4;
    }

    // Kiểm tra xem có phải lịch hẹn mode
    public boolean isAppointmentMode() {
        return lichHenCheDo;
    }

    // Gán lịch hẹn mode
    public void setAppointmentMode(boolean active) {
        this.lichHenCheDo = active;
        if (pnlTiepDonDangKyKhamBenhLichHen != null) {
            if (active) loadTiepDonBieuMauBacSiTheoLichHen();
            else resetDoctorCatalog();
            pnlTiepDonDangKyKhamBenhLichHen.setVisible(active);
            revalidate();
            repaint();
        }
    }

    // Đặt lại lịch hẹn các ô nhập
    public void resetAppointmentFields() {
        maLichHenDangSua = null;
        maBacSiDangSua = null;
        if (cmpTiepDonDangKyKhamBenhLichHenBacSi != null) cmpTiepDonDangKyKhamBenhLichHenBacSi.setSelectedIndex(-1);
        if (txtTiepDonDangKyKhamBenhLichHenNgay != null) {
            txtTiepDonDangKyKhamBenhLichHenNgay.setText(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1)
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        }
        if (txtTiepDonDangKyKhamBenhLichHenGio != null) txtTiepDonDangKyKhamBenhLichHenGio.setText("08:30");
        if (cmpTiepDonDangKyKhamBenhLichHenNguon != null) cmpTiepDonDangKyKhamBenhLichHenNguon.setSelectedIndex(0);
        if (lblTiepDonDangKyKhamBenhLichHenCheDo != null) {
            lblTiepDonDangKyKhamBenhLichHenCheDo.setText("CHẾ ĐỘ ĐẶT LỊCH HẸN — Nhập thông tin phía trên & bấm F2 để lưu");
            lblTiepDonDangKyKhamBenhLichHenCheDo.setForeground(new Color(18, 86, 175));
        }
    }

    // Đổ dữ liệu vào từ lịch hẹn
    public void loadTiepDonBieuMauTuLichHen(
            int apptId, int patId, String code, String fullName, LocalDate dob,
            String genderCode, String phone, String cccd, String address,
            LocalDateTime startAt, int doctorId, String source, String reason) {
        this.maLichHenDangSua = apptId;
        this.maBenhNhanThanhVien2 = patId > 0 ? patId : null;
        txtTiepDonDangKyKhamBenhMaBN.setText(nullToEmpty(code));
        txtTiepDonDangKyKhamBenhHoTen.setText(nullToEmpty(fullName));
        setDateFields(dob, txtTiepDonDangKyKhamBenhNgay, txtTiepDonDangKyKhamBenhThang, txtTiepDonDangKyKhamBenhNam);
        if ("F".equalsIgnoreCase(genderCode) || "Nữ".equalsIgnoreCase(genderCode)) cmpTiepDonDangKyKhamBenhGioiTinh.setSelectedItem("Nữ");
        else if ("M".equalsIgnoreCase(genderCode) || "Nam".equalsIgnoreCase(genderCode)) cmpTiepDonDangKyKhamBenhGioiTinh.setSelectedItem("Nam");
        txtTiepDonDangKyKhamBenhDienThoai.setText(nullToEmpty(phone));
        txtTiepDonDangKyKhamBenhCCCD.setText(nullToEmpty(cccd));
        lblTiepDonDangKyKhamBenhDiaChi.setText(nullToEmpty(address));
        txtTiepDonDangKyKhamBenhReason.setText(nullToEmpty(reason));
        if (startAt != null) {
            txtTiepDonDangKyKhamBenhLichHenNgay.setText(startAt.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            txtTiepDonDangKyKhamBenhLichHenGio.setText(startAt.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
            txtTiepDonDangKyKhamBenhGio.setText(startAt.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
        }
        maBacSiDangSua = doctorId;
        loadTiepDonBieuMauBacSiTheoLichHen();
        selectEditingDoctor();
        if (source != null && !source.isBlank()) cmpTiepDonDangKyKhamBenhLichHenNguon.setSelectedItem(source);
        lblTiepDonDangKyKhamBenhLichHenCheDo.setText("");
    }

    // Dựng lịch hẹn nháp
    public AppointmentDraft buildAppointmentDraft() {
        String hoTen = txtTiepDonDangKyKhamBenhHoTen.getText().trim();
        if (hoTen.isBlank()) throw invalid("Vui lòng nhập họ và tên bệnh nhân để đặt lịch hẹn.", txtTiepDonDangKyKhamBenhHoTen);
        LocalDate ngayLichHen;
        java.time.LocalTime thoiGianLichHen;
        try {
            ngayLichHen = LocalDate.parse(txtTiepDonDangKyKhamBenhLichHenNgay.getText().trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT));
        } catch (DateTimeParseException ex) {
            throw invalid("Ngày hẹn phải là ngày hợp lệ theo dạng dd/MM/yyyy.", txtTiepDonDangKyKhamBenhLichHenNgay);
        }
        try {
            thoiGianLichHen = java.time.LocalTime.parse(txtTiepDonDangKyKhamBenhLichHenGio.getText().trim(), DateTimeFormatter.ofPattern("HH:mm")
                    .withResolverStyle(ResolverStyle.STRICT));
        } catch (DateTimeParseException ex) {
            throw invalid("Giờ hẹn phải có định dạng HH:mm (ví dụ 08:30).", txtTiepDonDangKyKhamBenhLichHenGio);
        }
        if (lichHenBacSiNguCanh == null || !lichHenBacSiNguCanh.equals(KhamBenhPhienNguCanh.current())) {
            throw invalid("Danh sách bác sĩ chưa sẵn sàng cho phiên làm việc hiện tại.", cmpTiepDonDangKyKhamBenhLichHenBacSi);
        }
        DoctorOption doc = (DoctorOption) cmpTiepDonDangKyKhamBenhLichHenBacSi.getSelectedItem();
        if (doc == null) throw invalid("Vui lòng chọn bác sĩ từ danh sách đang hoạt động.", cmpTiepDonDangKyKhamBenhLichHenBacSi);
        int docId = doc.id();
        LocalDate ngaySinh = readDate("Ngày sinh", maLichHenDangSua == null && maBenhNhanThanhVien2 == null
                && txtTiepDonDangKyKhamBenhMaBN.getText().isBlank(), txtTiepDonDangKyKhamBenhNgay, txtTiepDonDangKyKhamBenhThang, txtTiepDonDangKyKhamBenhNam);
        if (ngaySinh != null && ngaySinh.isAfter(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")))) {
            throw invalid("Ngày sinh không được nằm trong tương lai.", txtTiepDonDangKyKhamBenhNgay);
        }
        String gioiTinh = switch (Objects.toString(cmpTiepDonDangKyKhamBenhGioiTinh.getSelectedItem(), "")) {
            case "Nữ" -> "F";
            case "Nam" -> "M";
            default -> "O";
        };
        return new AppointmentDraft(
                maLichHenDangSua, maBenhNhanThanhVien2, txtTiepDonDangKyKhamBenhMaBN.getText().trim(), hoTen, gioiTinh, ngaySinh,
                txtTiepDonDangKyKhamBenhDienThoai.getText().trim(), txtTiepDonDangKyKhamBenhCCCD.getText().trim(), lblTiepDonDangKyKhamBenhDiaChi.getText().trim(),
                txtTiepDonDangKyKhamBenhReason.getText().trim(), LocalDateTime.of(ngayLichHen, thoiGianLichHen), docId,
                Objects.toString(cmpTiepDonDangKyKhamBenhLichHenNguon.getSelectedItem(), "LE_TAN")
        );
    }

    // Tải lịch hẹn doctors
    private void loadTiepDonBieuMauBacSiTheoLichHen() {
        var auth = KhamBenhPhienNguCanh.current();
        if (!Objects.equals(auth, lichHenBacSiNguCanh)) resetDoctorCatalog();
        if (auth == null || lichHenBacSiTacVuNen != null || cmpTiepDonDangKyKhamBenhLichHenBacSi.getItemCount() > 0) return;

        lichHenBacSiNguCanh = auth;
        long yeuCau = ++lichHenBacSiYeuCau;
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setEnabled(false);
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setToolTipText("Đang tải danh sách bác sĩ…");
        lichHenBacSiTacVuNen = DocDuLieuNen.load(() -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).getDanhSachBacSi(auth.idCoSo())
                .stream().map(doctor -> new DoctorOption(doctor.id(), doctor.code() + " - " + doctor.name())).toList(),
                doctors -> {
                    if (yeuCau != lichHenBacSiYeuCau) return;
                    lichHenBacSiTacVuNen = null;
                    if (!lichHenCheDo || !auth.equals(KhamBenhPhienNguCanh.current())) {
                        resetDoctorCatalog();
                        return;
                    }
                    cmpTiepDonDangKyKhamBenhLichHenBacSi.setModel(new DefaultComboBoxModel<>(doctors.toArray(DoctorOption[]::new)));
                    cmpTiepDonDangKyKhamBenhLichHenBacSi.setEnabled(!doctors.isEmpty());
                    cmpTiepDonDangKyKhamBenhLichHenBacSi.setToolTipText(doctors.isEmpty() ? "Cơ sở chưa có bác sĩ đang hoạt động." : null);
                    selectEditingDoctor();
                }, error -> {
                    if (yeuCau != lichHenBacSiYeuCau) return;
                    lichHenBacSiTacVuNen = null;
                    cmpTiepDonDangKyKhamBenhLichHenBacSi.setToolTipText("Không tải được danh sách bác sĩ. Mở lại tab Lịch Hẹn để thử lại.");
                });
    }

    // Chọn editing bác sĩ
    private void selectEditingDoctor() {
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setSelectedIndex(-1);
        for (int chiSo = 0; chiSo < cmpTiepDonDangKyKhamBenhLichHenBacSi.getItemCount(); chiSo++) {
            if (Objects.equals(cmpTiepDonDangKyKhamBenhLichHenBacSi.getItemAt(chiSo).id(), maBacSiDangSua)) {
                cmpTiepDonDangKyKhamBenhLichHenBacSi.setSelectedIndex(chiSo);
                return;
            }
        }
    }

    // Đặt lại bác sĩ danh mục
    private void resetDoctorCatalog() {
        lichHenBacSiYeuCau++;
        if (lichHenBacSiTacVuNen != null) lichHenBacSiTacVuNen.cancel(true);
        lichHenBacSiTacVuNen = null;
        lichHenBacSiNguCanh = null;
        cmpTiepDonDangKyKhamBenhLichHenBacSi.removeAllItems();
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setEnabled(false);
        cmpTiepDonDangKyKhamBenhLichHenBacSi.setToolTipText(null);
    }

    // Xóa notify
    @Override
    public void removeNotify() {
        resetDoctorCatalog();
        super.removeNotify();
    }

    // Chuyển sang đăng ký khám lệnh xử lý
    public RegisterBenhNhanCommand toRegisterCommand(PhanQuyenNguCanh authorizationContext,
                                                    KiemToanTacNhanNguCanh auditActorContext) {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(maBenhNhanThanhVien2);
        benhNhan.setMaBenhNhanFormat(txtTiepDonDangKyKhamBenhMaBN.getText().trim());
        String hoTen = txtTiepDonDangKyKhamBenhHoTen.getText().trim();
        int cuoiKhoangTrang = hoTen.lastIndexOf(' ');
        if (cuoiKhoangTrang < 1 || hoTen.substring(0, cuoiKhoangTrang).isBlank())
            throw invalid("Vui lòng nhập đầy đủ họ và tên người bệnh.", txtTiepDonDangKyKhamBenhHoTen);
        benhNhan.setHo(cuoiKhoangTrang < 0 ? "" : hoTen.substring(0, cuoiKhoangTrang).trim());
        benhNhan.setTen(cuoiKhoangTrang < 0 ? hoTen : hoTen.substring(cuoiKhoangTrang + 1).trim());
        benhNhan.setGioiTinh(switch (Objects.toString(cmpTiepDonDangKyKhamBenhGioiTinh.getSelectedItem(), "")) {
            case "Nữ" -> GioiTinh.F;
            case "Nam" -> GioiTinh.M;
            case "Khác" -> GioiTinh.O;
            default -> null;
        });
        if (benhNhan.getGioiTinh() == null) throw invalid("Vui lòng chọn giới tính.", cmpTiepDonDangKyKhamBenhGioiTinh);
        LocalDate sinh2 = readDate("Ngày sinh", true, txtTiepDonDangKyKhamBenhNgay, txtTiepDonDangKyKhamBenhThang, txtTiepDonDangKyKhamBenhNam);
        if (sinh2.isAfter(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))))
            throw invalid("Ngày sinh không được nằm trong tương lai.", txtTiepDonDangKyKhamBenhNgay);
        benhNhan.setNgaySinh(sinh2);
        benhNhan.setNoiSinh(txtTiepDonDangKyKhamBenhNoiSinh.getText().trim());
        benhNhan.setSoNhaThonPho(txtTiepDonDangKyKhamBenhSoNhaThonPho.getText().trim());
        benhNhan.setMaXa(txtTiepDonDangKyKhamBenhMaHanhChinh.getText().trim());
        benhNhan.setDiaChi(lblTiepDonDangKyKhamBenhDiaChi.getText());
        benhNhan.setNgheNghiep(txtTiepDonDangKyKhamBenhNgheNghiep.getText().trim());
        if (!txtTiepDonDangKyKhamBenhDienThoai.getText().isBlank()) {
            try { new vn.clinicmanagement.domain.common.valueobjects.DienThoaiSo(txtTiepDonDangKyKhamBenhDienThoai.getText()); }
            catch (IllegalArgumentException error) { throw invalid("Số điện thoại không hợp lệ. Vui lòng nhập số di động đúng định dạng, ví dụ 0912345678.", txtTiepDonDangKyKhamBenhDienThoai); }
        }
        benhNhan.setDienThoai(txtTiepDonDangKyKhamBenhDienThoai.getText().trim());
        benhNhan.setEmail(txtTiepDonDangKyKhamBenhEmail.getText().trim());
        benhNhan.setDanToc((String) cmpTiepDonDangKyKhamBenhDanToc.getSelectedItem());
        benhNhan.setQuocTich((String) cmpTiepDonDangKyKhamBenhQuocTich.getSelectedItem());
        benhNhan.setSoCCCD(txtTiepDonDangKyKhamBenhCCCD.getText().trim());
        benhNhan.setNgayCapCCCD(readDate("Ngày cấp CMND/CCCD", false, txtTiepDonDangKyKhamBenhNgayCCCD, txtTiepDonDangKyKhamBenhThangCCCD, txtTiepDonDangKyKhamBenhNamCCCD));
        benhNhan.setNoiCapCCCD(txtTiepDonDangKyKhamBenhNoiCap.getText().trim());
        benhNhan.setNoiLamViec(txtTiepDonDangKyKhamBenhWork.getText().trim());

        if (cmpTiepDonDangKyKhamBenhDkKham.getSelectedItem() == null || cmpTiepDonDangKyKhamBenhDkKham.getSelectedItem().toString().isBlank())
            throw invalid("Vui lòng chọn loại đăng ký khám.", cmpTiepDonDangKyKhamBenhDkKham);
        if (cmpTiepDonDangKyKhamBenhDoiTuong.getSelectedItem() == null) throw invalid("Vui lòng chọn đối tượng khám.", cmpTiepDonDangKyKhamBenhDoiTuong);
        if ("BHYT".equals(cmpTiepDonDangKyKhamBenhDoiTuong.getSelectedItem()) && textFromFields(baoHiemSoCacTruongThanhVien).isBlank())
            throw invalid("Đối tượng BHYT cần có số thẻ bảo hiểm. Vui lòng nhập số thẻ BHYT.", baoHiemSoCacTruongThanhVien[0]);
        BaoHiem baoHiem = buildInsurance();
        Integer maDichVu = resolveSelectedServiceId();
        String daChonPhong = cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.getText();
        String[] phongCacNhan = clinicRoomChooserLabels(phongKhamCacPhong);
        int maPhong = java.util.stream.IntStream.range(0, phongKhamCacPhong.size())
                .filter(index -> phongCacNhan[index].equalsIgnoreCase(daChonPhong))
                .mapToObj(phongKhamCacPhong::get)
                .map(PhongKham::getId)
                .filter(Objects::nonNull)
                .findFirst()
                .or(() -> phongKhamCacPhong.stream()
                        .filter(room -> room.getTenPhong().equalsIgnoreCase(daChonPhong.trim()))
                        .map(PhongKham::getId)
                        .filter(Objects::nonNull)
                        .findFirst())
                .orElseThrow(() -> invalid(phongKhamCacPhong.isEmpty() ? "Chưa tải được danh sách phòng khám. Vui lòng bấm Làm Mới và thử lại." : "Vui lòng chọn phòng khám có trong danh sách.", cmpTiepDonDangKyKhamBenhBoChonPhongKhamPhong.getTextField()));
        DoiTuongKham loaiBenChiTra = switch (Objects.toString(cmpTiepDonDangKyKhamBenhDoiTuong.getSelectedItem(), "")) {
            case "BHYT" -> DoiTuongKham.BHYT;
            case "Dịch vụ" -> DoiTuongKham.DICH_VU_YEU_CAU;
            default -> DoiTuongKham.THU_PHI;
        };
        return new RegisterBenhNhanCommand(benhNhan, baoHiem, maPhong, maDichVu,
                Objects.toString(cmpTiepDonDangKyKhamBenhDkKham.getSelectedItem(), ""),
                txtTiepDonDangKyKhamBenhReason.getText().trim(), loaiBenChiTra, chkTiepDonDangKyKhamBenhUuTien.isSelected(),
                authorizationContext.idNhanVien(), authorizationContext, auditActorContext);
    }

    // Xác định đang chọn dịch vụ mã định danh
    private Integer resolveSelectedServiceId() {
        if (!lamSangCacDichVuSanSang || lamSangCacDichVu.isEmpty()) {
            throw invalid("Chưa có danh mục dịch vụ khám để đăng ký. Vui lòng bấm Làm Mới để tải lại; nếu danh mục vẫn trống, hãy kiểm tra cấu hình dịch vụ.", cmpTiepDonDangKyKhamBenhBoChonDichVu.getTextField());
        }
        String daChonDichVu = cmpTiepDonDangKyKhamBenhBoChonDichVu.getText() == null ? "" : cmpTiepDonDangKyKhamBenhBoChonDichVu.getText().trim();
        if (daChonDichVu.isEmpty()) {
            throw invalid("Vui lòng chọn dịch vụ khám.", cmpTiepDonDangKyKhamBenhBoChonDichVu.getTextField());
        }
        return lamSangCacDichVu.stream()
                .filter(service -> service.getTenDichVu() != null
                        && service.getTenDichVu().trim().equalsIgnoreCase(daChonDichVu))
                .map(DanhMucDichVu::getId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> invalid("Dịch vụ khám đang chọn không có trong danh mục. Vui lòng chọn lại dịch vụ.", cmpTiepDonDangKyKhamBenhBoChonDichVu.getTextField()));
    }

    // Dựng bảo hiểm
    private BaoHiem buildInsurance() {
        String soBaoHiem = textFromFields(baoHiemSoCacTruongThanhVien);
        if (soBaoHiem.isBlank() && txtTiepDonDangKyKhamBenhBaoHiemCoSoMa.getText().isBlank()
                && txtTiepDonDangKyKhamBenhBaoHiemCoSoTen.getText().isBlank()
                && txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay.getText().isBlank() && txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay.getText().isBlank()
                && txtTiepDonDangKyKhamBenhDiaChiThe.getText().isBlank() && Objects.toString(cmpTiepDonDangKyKhamBenhNoiSong.getSelectedItem(), "").isBlank()
                && cmpTiepDonDangKyKhamBenhTuyen.getSelectedIndex() == 0 && "0%".equals(lblTiepDonDangKyKhamBenhTyLe.getText())
                && textFromFields(cacTruongNgayMienBaoHiem).isBlank()
                && textFromFields(baoHiemNgayDuNamNamCacTruong).isBlank()
                && !chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.isSelected() && !chkTiepDonDangKyKhamBenhKhongGiuThe.isSelected()
                && !chkTiepDonDangKyKhamBenhKhongCungChiTra.isSelected()) {
            return null;
        }
        BaoHiem baoHiem = new BaoHiem();
        baoHiem.setMaBenhNhan(maBenhNhanThanhVien2 == null ? 0 : maBenhNhanThanhVien2);
        baoHiem.setSoBaoHiem(soBaoHiem);
        baoHiem.setMaNoiSong((String) cmpTiepDonDangKyKhamBenhNoiSong.getSelectedItem());
        baoHiem.setMaNoiDangKyKCB(txtTiepDonDangKyKhamBenhBaoHiemCoSoMa.getText().trim());
        baoHiem.setNoiDangKyKCB(txtTiepDonDangKyKhamBenhBaoHiemCoSoTen.getText().trim());
        LocalDate batDau = readInsuranceDate("Ngày bắt đầu thẻ BHYT", false, txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay, cmpTiepDonDangKyKhamBenhBaoHiemBatDauDauVao);
        LocalDate ketThuc = readInsuranceDate("Ngày hết hạn thẻ BHYT", !soBaoHiem.isBlank(), txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay, cmpTiepDonDangKyKhamBenhBaoHiemKetThucDauVao);
        if (batDau != null && ketThuc != null && batDau.isAfter(ketThuc))
            throw invalid("Ngày bắt đầu thẻ BHYT phải trước hoặc bằng ngày hết hạn.", dateFocus(cmpTiepDonDangKyKhamBenhBaoHiemBatDauDauVao));
        baoHiem.setNgayBatDau(batDau);
        baoHiem.setNgayHetHan(ketThuc);
        baoHiem.setDiaChiThe(txtTiepDonDangKyKhamBenhDiaChiThe.getText().trim());
        baoHiem.setDungTuyen(!"Trái tuyến".equals(cmpTiepDonDangKyKhamBenhTuyen.getSelectedItem()));
        int tyLe;
        try { tyLe = parsePercentage(lblTiepDonDangKyKhamBenhTyLe.getText()); }
        catch (IllegalArgumentException error) { throw invalid("Mức hưởng BHYT phải từ 0 đến 100%.", cmpTiepDonDangKyKhamBenhTuyen); }
        if (tyLe < 0 || tyLe > 100) throw invalid("Mức hưởng BHYT phải từ 0 đến 100%.", cmpTiepDonDangKyKhamBenhTuyen);
        baoHiem.setMucHuong(tyLe);
        baoHiem.setCoGiayKhaiSinh(chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.isSelected());
        baoHiem.setKhongGiuThe(chkTiepDonDangKyKhamBenhKhongGiuThe.isSelected());
        baoHiem.setMienCungChiTra(chkTiepDonDangKyKhamBenhKhongCungChiTra.isSelected());
        baoHiem.setNgayMienCungChiTra(readDate("Ngày miễn cùng chi trả", false, cacTruongNgayMienBaoHiem));
        baoHiem.setNgayDu5NamLienTuc(readDate("Ngày đóng đủ 5 năm liên tục", false, baoHiemNgayDuNamNamCacTruong));
        return baoHiem;
    }

    // Gán bảo hiểm các ô nhập
    private void setInsuranceFields(BaoHiem insurance) {
        setTextFields(baoHiemSoCacTruongThanhVien, insurance.getSoBaoHiem(), new int[]{2, 1, 2});
        selectComboValue(cmpTiepDonDangKyKhamBenhNoiSong, CAC_MA_NOI_SONG_BAO_HIEM, insurance.getMaNoiSong());
        txtTiepDonDangKyKhamBenhBaoHiemCoSoMa.setText(nullToEmpty(insurance.getMaNoiDangKyKCB()));
        txtTiepDonDangKyKhamBenhBaoHiemCoSoTen.setText(nullToEmpty(insurance.getNoiDangKyKCB()));
        txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay.setText(formatDate(insurance.getNgayBatDau()));
        txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay.setText(formatDate(insurance.getNgayHetHan()));
        txtTiepDonDangKyKhamBenhDiaChiThe.setText(nullToEmpty(insurance.getDiaChiThe()));
        cmpTiepDonDangKyKhamBenhTuyen.setSelectedItem(insurance.isDungTuyen() ? "Đúng tuyến" : "Trái tuyến");
        lblTiepDonDangKyKhamBenhTyLe.setText(insurance.getMucHuong() + "%");
        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.setSelected(insurance.isCoGiayKhaiSinh());
        chkTiepDonDangKyKhamBenhKhongGiuThe.setSelected(insurance.isKhongGiuThe());
        chkTiepDonDangKyKhamBenhKhongCungChiTra.setSelected(insurance.isMienCungChiTra());
        setDateFields(insurance.getNgayMienCungChiTra(), cacTruongNgayMienBaoHiem);
        setDateFields(insurance.getNgayDu5NamLienTuc(), baoHiemNgayDuNamNamCacTruong);
    }

    // Xóa trắng bảo hiểm các ô nhập
    private void clearInsuranceFields() {
        for (JTextField txtTiepDonDangKyKhamBenhTruong6 : baoHiemSoCacTruongThanhVien) txtTiepDonDangKyKhamBenhTruong6.setText("");
        cmpTiepDonDangKyKhamBenhNoiSong.setModel(new DefaultComboBoxModel<>(CAC_MA_NOI_SONG_BAO_HIEM));
        txtTiepDonDangKyKhamBenhBaoHiemCoSoMa.setText("");
        txtTiepDonDangKyKhamBenhBaoHiemCoSoTen.setText("");
        txtTiepDonDangKyKhamBenhBaoHiemBatDauNgay.setText("");
        txtTiepDonDangKyKhamBenhBaoHiemKetThucNgay.setText("");
        txtTiepDonDangKyKhamBenhDiaChiThe.setText("");
        cmpTiepDonDangKyKhamBenhTuyen.setSelectedIndex(0);
        lblTiepDonDangKyKhamBenhTyLe.setText("0%");
        chkTiepDonDangKyKhamBenhCoGiayKhaiSinh.setSelected(false);
        chkTiepDonDangKyKhamBenhKhongGiuThe.setSelected(false);
        chkTiepDonDangKyKhamBenhKhongCungChiTra.setSelected(false);
        clearDateFields(cacTruongNgayMienBaoHiem);
        clearDateFields(baoHiemNgayDuNamNamCacTruong);
    }

    // Gán nội dung chữ các ô nhập
    private static void setTextFields(JTextField[] fields, String value, int[] segmentLengths) {
        String remaining = nullToEmpty(value);
        for (int i = 0; i < fields.length; i++) {
            int doDai = i < segmentLengths.length ? segmentLengths[i] : remaining.length();
            int ketThuc = Math.min(doDai, remaining.length());
            fields[i].setText(remaining.substring(0, ketThuc));
            remaining = remaining.substring(ketThuc);
        }
    }

    // Xử lý chuỗi hiển thị từ các ô nhập
    private static String textFromFields(JTextField[] fields) {
        StringBuilder giaTri = new StringBuilder();
        for (JTextField txtTiepDonDangKyKhamBenhTruong7 : fields) giaTri.append(txtTiepDonDangKyKhamBenhTruong7.getText().trim());
        return giaTri.toString();
    }

    // Xóa trắng validation markers
    private static void clearValidationMarkers(Container parent) {
        for (Component con : parent.getComponents()) {
            if (con instanceof JComponent cmpTiepDonDangKyKhamBenhPhan) DangKyKhamNhapLieuNgoaiLe.clearInput(cmpTiepDonDangKyKhamBenhPhan);
            if (con instanceof Container khungChua) clearValidationMarkers(khungChua);
        }
    }

    // Xử lý không hợp lệ
    private static DangKyKhamNhapLieuNgoaiLe invalid(String message, JComponent cmpTiepDonDangKyKhamBenhTruong) {
        return new DangKyKhamNhapLieuNgoaiLe(message, cmpTiepDonDangKyKhamBenhTruong);
    }

    /** Kiểm tra từng nhóm ngày và chỉ tới ô còn thiếu thay vì hiển thị lỗi chung. */
    private static LocalDate readDate(String label, boolean required, JTextField... fields) {
        boolean tatCaTrong = java.util.Arrays.stream(fields).allMatch(txtTiepDonDangKyKhamBenhTruong -> txtTiepDonDangKyKhamBenhTruong.getText().isBlank());
        if (tatCaTrong && !required) return null;
        for (JTextField txtTiepDonDangKyKhamBenhTruong5 : fields) if (txtTiepDonDangKyKhamBenhTruong5.getText().isBlank())
            throw invalid(tatCaTrong ? "Vui lòng nhập " + Character.toLowerCase(label.charAt(0)) + label.substring(1) + "."
                    : label + " cần đủ ngày, tháng và năm.", txtTiepDonDangKyKhamBenhTruong5);
        try { return dateFromFields(fields); }
        catch (IllegalArgumentException error) { throw invalid(label + " không hợp lệ. Vui lòng kiểm tra ngày, tháng và năm.", fields[0]); }
    }

    // Xử lý ngày tiêu điểm
    private static JTextField dateFocus(TiepDonNhapNgayKhung cmpTiepDonDangKyKhamBenhKhung) {
        for (Component thanhPhan : cmpTiepDonDangKyKhamBenhKhung.getComponents()) if (thanhPhan instanceof JTextField txtTiepDonDangKyKhamBenhTruong2 && txtTiepDonDangKyKhamBenhTruong2.getText().isBlank()) return txtTiepDonDangKyKhamBenhTruong2;
        return (JTextField) cmpTiepDonDangKyKhamBenhKhung.getComponent(0);
    }

    // Đọc bảo hiểm ngày
    private static LocalDate readInsuranceDate(String label, boolean required, JTextField txtTiepDonDangKyKhamBenhGiaTri, TiepDonNhapNgayKhung cmpTiepDonDangKyKhamBenhHien) {
        if (txtTiepDonDangKyKhamBenhGiaTri.getText().isBlank()) {
            if (!required) return null;
            throw invalid("Vui lòng nhập " + Character.toLowerCase(label.charAt(0)) + label.substring(1) + ".", dateFocus(cmpTiepDonDangKyKhamBenhHien));
        }
        try { return parseDate(txtTiepDonDangKyKhamBenhGiaTri.getText()); }
        catch (IllegalArgumentException error) { throw invalid(label + " không hợp lệ. Vui lòng nhập đủ ngày, tháng, năm và kiểm tra ngày có tồn tại.", dateFocus(cmpTiepDonDangKyKhamBenhHien)); }
    }

    // Xử lý ngày từ các ô nhập
    private static LocalDate dateFromFields(JTextField... fields) {
        String day = fields[0].getText().trim();
        String thang = fields[1].getText().trim();
        String nam2 = fields[2].getText().trim();
        if (day.isEmpty() && thang.isEmpty() && nam2.isEmpty()) return null;
        try {
            return LocalDate.of(Integer.parseInt(nam2), Integer.parseInt(thang), Integer.parseInt(day));
        } catch (NumberFormatException | DateTimeException exception) {
            throw new IllegalArgumentException("Date fields must contain a valid day, month, and year.", exception);
        }
    }

    // Phân tích ngày
    private static LocalDate parseDate(String value) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        try {
            return LocalDate.parse(trimmed, DateTimeFormatter.ofPattern("d/M/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Date must use the day/month/year format.", exception);
        }
    }

    // Gán ngày các ô nhập
    private static void setDateFields(LocalDate date, JTextField... fields) {
        if (date == null) {
            clearDateFields(fields);
            return;
        }
        fields[0].setText(String.format("%02d", date.getDayOfMonth()));
        fields[1].setText(String.format("%02d", date.getMonthValue()));
        fields[2].setText(Integer.toString(date.getYear()));
    }

    // Xóa trắng ngày các ô nhập
    private static void clearDateFields(JTextField... fields) {
        for (JTextField txtTiepDonDangKyKhamBenhTruong3 : fields) txtTiepDonDangKyKhamBenhTruong3.setText("");
    }

    // Định dạng ngày
    private static String formatDate(LocalDate date) {
        return date == null ? "" : date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    // Phân tích percentage
    private static int parsePercentage(String value) {
        String cacChuSo = value.replaceAll("[^0-9]", "");
        return cacChuSo.isEmpty() ? 0 : Integer.parseInt(cacChuSo);
    }

    // Chọn hộp chọn giá trị
    private static void selectComboValue(JComboBox<String> cmpTiepDonDangKyKhamBenhDieuKhien, String[] options, String value) {
        DefaultComboBoxModel<String> moHinh = new DefaultComboBoxModel<>(options);
        if (value != null && moHinh.getIndexOf(value) == -1) {
            moHinh.addElement(value);
        }
        moHinh.setSelectedItem(value);
        cmpTiepDonDangKyKhamBenhDieuKhien.setModel(moHinh);
    }

    // Xử lý rỗng đến trống
    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
