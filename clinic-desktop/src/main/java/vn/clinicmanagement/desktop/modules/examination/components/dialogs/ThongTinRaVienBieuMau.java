package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhXuTriThe;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.function.Consumer;

/**
 * Biểu mẫu cập nhật thông tin ra viện.
 * Tự động hiển thị khi chọn hình thức xử trí "Cấp toa cho về" trong tab Xử Trí.
 * Khớp 100% ảnh chụp thực tế media_1793377745349_a2277d12.jpg:
 * - Tiêu đề cửa sổ: ➕ EHC - Cập Nhật Thông Tin Ra Viện - Phiếu tóm tắt ra viện
 * - Hàng 1: Thời gian ra viện (23/08/2022 📅▾)
 * - Khung 2 cột x 3 hàng text areas:
 *   + Cột 1:
 *     1. Tình trạng bệnh nhân khi ra viện: (Nền vàng nhạt #FFFFE6, có con trỏ |)
 *     2. Hướng điều trị tiếp theo và chế độ dinh dưỡng, sinh hoạt:
 *     3. Lời dặn của bác sĩ:
 *   + Cột 2:
 *     1. Quá trình bệnh lý và diễn biến lâm sàng:
 *     2. Tóm tắt kết quả xét nghiệm:
 *     3. Lời dặn của bác sĩ:
 * - Hàng tái khám:
 *   + Thời gian hẹn tái khám (nếu có): [Chọn ngày 📅▾]
 *   + Phím tắt ngày nhanh: [2 ngày sau] [1 tuần sau] [2 tuần sau] [1 tháng sau]
 * - Nút chức năng góc phải dưới:
 *   + [✔ Lưu và In (Ctrl+P)]
 *   + [💾 Đóng (Esc)]
 */
public class ThongTinRaVienBieuMau extends JPanel {
    static final String TIEU_DE = "Cập nhật thông tin ra viện";

    private final Consumer<DischargeSummaryData> batLuuHamGoiLai;
    private final Runnable batDongHamGoiLai;

    private JTextField txtKhamBenhThongTinRaVienThoiGianRaVien;
    private JTextArea txaKhamBenhThongTinRaVienTinhTrangRaVien;
    private JTextArea txaKhamBenhThongTinRaVienQuaTrinhBenhLy;
    private JTextArea txaKhamBenhThongTinRaVienHuongDieuTri;
    private JTextArea txaKhamBenhThongTinRaVienTomTatXetNghiem;
    private JTextArea txaKhamBenhThongTinRaVienLoiDanBacSiTrai;
    private JTextArea txaKhamBenhThongTinRaVienLoiDanBacSiPhai;
    private JTextField txtKhamBenhThongTinRaVienHenTaiKham;

    private JButton btnKhamBenhThongTinRaVienLuuVaIn;
    private JButton btnKhamBenhThongTinRaVienDong;

    public static class DischargeSummaryData {
        public String thoiGianRaVien;
        public String tinhTrangRaVien;
        public String quaTrinhBenhLy;
        public String huongDieuTri;
        public String tomTatXetNghiem;
        public String loiDanBacSiTrai;
        public String loiDanBacSiPhai;
        public String henTaiKham;
    }

    public ThongTinRaVienBieuMau(Consumer<DischargeSummaryData> onSaveCallback, Runnable onCloseCallback) {
        this.batLuuHamGoiLai = onSaveCallback;
        this.batDongHamGoiLai = onCloseCallback;

        initUI();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(new Color(240, 243, 248));
        setBorder(new LineBorder(new Color(160, 175, 195), 1));
        setPreferredSize(new Dimension(680, 520));

        // 1. THANH TIÊU ĐỀ WINDOWS EHC
        JPanel pnlKhamBenhThongTinRaVienCuaSoTieuDe = new JPanel(new BorderLayout());
        pnlKhamBenhThongTinRaVienCuaSoTieuDe.setBackground(Color.WHITE);
        pnlKhamBenhThongTinRaVienCuaSoTieuDe.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 220, 235)),
                new EmptyBorder(4, 8, 4, 6)
        ));

        JPanel pnlKhamBenhThongTinRaVienTieuDeTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlKhamBenhThongTinRaVienTieuDeTrai.setBackground(Color.WHITE);
        JLabel lblKhamBenhThongTinRaVienBieuTuong = new JLabel(new MedicalRedCrossIcon());
        JLabel lblKhamBenhThongTinRaVienTieuDe = new JLabel(TIEU_DE);
        lblKhamBenhThongTinRaVienTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhThongTinRaVienTieuDe.setForeground(new Color(20, 25, 35));
        pnlKhamBenhThongTinRaVienTieuDeTrai.add(lblKhamBenhThongTinRaVienBieuTuong);
        pnlKhamBenhThongTinRaVienTieuDeTrai.add(lblKhamBenhThongTinRaVienTieuDe);

        JButton btnKhamBenhThongTinRaVienTieuDeDong = new JButton("✕");
        btnKhamBenhThongTinRaVienTieuDeDong.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnKhamBenhThongTinRaVienTieuDeDong.setForeground(new Color(100, 110, 125));
        btnKhamBenhThongTinRaVienTieuDeDong.setBackground(Color.WHITE);
        btnKhamBenhThongTinRaVienTieuDeDong.setBorder(new EmptyBorder(2, 8, 2, 8));
        btnKhamBenhThongTinRaVienTieuDeDong.setFocusPainted(false);
        btnKhamBenhThongTinRaVienTieuDeDong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThongTinRaVienTieuDeDong.addActionListener(e -> {
            if (batDongHamGoiLai != null) batDongHamGoiLai.run();
        });

        pnlKhamBenhThongTinRaVienCuaSoTieuDe.add(pnlKhamBenhThongTinRaVienTieuDeTrai, BorderLayout.WEST);
        pnlKhamBenhThongTinRaVienCuaSoTieuDe.add(btnKhamBenhThongTinRaVienTieuDeDong, BorderLayout.EAST);
        add(pnlKhamBenhThongTinRaVienCuaSoTieuDe, BorderLayout.NORTH);

        // 2. KHU VỰC NỘI DUNG CHÍNH
        JPanel pnlKhamBenhThongTinRaVienNoiDung = new JPanel(new BorderLayout(0, 8));
        pnlKhamBenhThongTinRaVienNoiDung.setBackground(new Color(240, 243, 248));
        pnlKhamBenhThongTinRaVienNoiDung.setBorder(new EmptyBorder(8, 10, 8, 10));

        // 2a. Hàng 1: Thời gian ra viện
        JPanel pnlKhamBenhThongTinRaVienRaVienNgay = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlKhamBenhThongTinRaVienRaVienNgay.setBackground(new Color(240, 243, 248));

        JLabel lblKhamBenhThongTinRaVienThoiGianRaVien = new JLabel("Thời gian ra viện");
        lblKhamBenhThongTinRaVienThoiGianRaVien.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThongTinRaVienThoiGianRaVien.setForeground(new Color(25, 30, 40));

        JPanel pnlKhamBenhThongTinRaVienNgayDauVao = new JPanel(new BorderLayout());
        pnlKhamBenhThongTinRaVienNgayDauVao.setBackground(Color.WHITE);
        pnlKhamBenhThongTinRaVienNgayDauVao.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhThongTinRaVienNgayDauVao.setPreferredSize(new Dimension(135, 24));

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        txtKhamBenhThongTinRaVienThoiGianRaVien = new JTextField(sdf.format(new Date()));
        txtKhamBenhThongTinRaVienThoiGianRaVien.setFont(UngDungPhongChu.NHO);
        txtKhamBenhThongTinRaVienThoiGianRaVien.setHorizontalAlignment(SwingConstants.CENTER);
        txtKhamBenhThongTinRaVienThoiGianRaVien.setBorder(new EmptyBorder(2, 4, 2, 2));

        JButton btnKhamBenhThongTinRaVienLichRaVien = new JButton(new CalendarDropIcon());
        btnKhamBenhThongTinRaVienLichRaVien.setPreferredSize(new Dimension(22, 22));
        btnKhamBenhThongTinRaVienLichRaVien.setBackground(new Color(245, 247, 250));
        btnKhamBenhThongTinRaVienLichRaVien.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhThongTinRaVienLichRaVien.setFocusPainted(false);
        btnKhamBenhThongTinRaVienLichRaVien.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThongTinRaVienLichRaVien.addActionListener(e -> txtKhamBenhThongTinRaVienThoiGianRaVien.setText(sdf.format(new Date())));

        pnlKhamBenhThongTinRaVienNgayDauVao.add(txtKhamBenhThongTinRaVienThoiGianRaVien, BorderLayout.CENTER);
        pnlKhamBenhThongTinRaVienNgayDauVao.add(btnKhamBenhThongTinRaVienLichRaVien, BorderLayout.EAST);

        pnlKhamBenhThongTinRaVienRaVienNgay.add(lblKhamBenhThongTinRaVienThoiGianRaVien);
        pnlKhamBenhThongTinRaVienRaVienNgay.add(pnlKhamBenhThongTinRaVienNgayDauVao);
        pnlKhamBenhThongTinRaVienNoiDung.add(pnlKhamBenhThongTinRaVienRaVienNgay, BorderLayout.NORTH);

        // 2b. Lưới 2 cột x 3 hàng các ô văn bản
        JPanel pnlKhamBenhThongTinRaVienLuoiVanBanVung = new JPanel(new GridLayout(3, 2, 8, 6));
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.setBackground(new Color(240, 243, 248));

        // Hàng 1, Cột 1: Tình trạng bệnh nhân khi ra viện: (Nền vàng nhạt #FFFFE6)
        txaKhamBenhThongTinRaVienTinhTrangRaVien = new JTextArea();
        txaKhamBenhThongTinRaVienTinhTrangRaVien.setFont(UngDungPhongChu.NHO);
        txaKhamBenhThongTinRaVienTinhTrangRaVien.setBackground(new Color(255, 255, 235)); // Màu kem vàng nhạt khớp ảnh
        txaKhamBenhThongTinRaVienTinhTrangRaVien.setLineWrap(true);
        txaKhamBenhThongTinRaVienTinhTrangRaVien.setWrapStyleWord(true);
        txaKhamBenhThongTinRaVienTinhTrangRaVien.setBorder(new EmptyBorder(3, 5, 3, 5));
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.add(createLabeledArea("Tình trạng bệnh nhân khi ra viện:", txaKhamBenhThongTinRaVienTinhTrangRaVien));

        // Hàng 1, Cột 2: Quá trình bệnh lý và diễn biến lâm sàng:
        txaKhamBenhThongTinRaVienQuaTrinhBenhLy = createDefaultTextArea();
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.add(createLabeledArea("Quá trình bệnh lý và diễn biến lâm sàng:", txaKhamBenhThongTinRaVienQuaTrinhBenhLy));

        // Hàng 2, Cột 1: Hướng điều trị tiếp theo và chế độ dinh dưỡng, sinh hoạt:
        txaKhamBenhThongTinRaVienHuongDieuTri = createDefaultTextArea();
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.add(createLabeledArea("Hướng điều trị tiếp theo và chế độ dinh dưỡng, sinh hoạt:", txaKhamBenhThongTinRaVienHuongDieuTri));

        // Hàng 2, Cột 2: Tóm tắt kết quả xét nghiệm:
        txaKhamBenhThongTinRaVienTomTatXetNghiem = createDefaultTextArea();
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.add(createLabeledArea("Tóm tắt kết quả xét nghiệm:", txaKhamBenhThongTinRaVienTomTatXetNghiem));

        // Hàng 3, Cột 1: Lời dặn của bác sĩ:
        txaKhamBenhThongTinRaVienLoiDanBacSiTrai = createDefaultTextArea();
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.add(createLabeledArea("Lời dặn của bác sĩ:", txaKhamBenhThongTinRaVienLoiDanBacSiTrai));

        // Hàng 3, Cột 2: Lời dặn của bác sĩ:
        txaKhamBenhThongTinRaVienLoiDanBacSiPhai = createDefaultTextArea();
        pnlKhamBenhThongTinRaVienLuoiVanBanVung.add(createLabeledArea("Lời dặn của bác sĩ:", txaKhamBenhThongTinRaVienLoiDanBacSiPhai));

        pnlKhamBenhThongTinRaVienNoiDung.add(pnlKhamBenhThongTinRaVienLuoiVanBanVung, BorderLayout.CENTER);

        // 2c. Hàng dưới: Hẹn tái khám + Nút Lưu & In / Đóng
        JPanel pnlKhamBenhThongTinRaVienDuoiMuc = new JPanel(new BorderLayout(0, 8));
        pnlKhamBenhThongTinRaVienDuoiMuc.setBackground(new Color(240, 243, 248));
        pnlKhamBenhThongTinRaVienDuoiMuc.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel pnlKhamBenhThongTinRaVienTaiKham = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlKhamBenhThongTinRaVienTaiKham.setBackground(new Color(240, 243, 248));

        JLabel lblKhamBenhThongTinRaVienThoiGianHenTaiKham = new JLabel("Thời gian hẹn tái khám (nếu có):");
        lblKhamBenhThongTinRaVienThoiGianHenTaiKham.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThongTinRaVienThoiGianHenTaiKham.setForeground(new Color(25, 30, 40));

        JPanel pnlKhamBenhThongTinRaVienTaiKhamDauVao = new JPanel(new BorderLayout());
        pnlKhamBenhThongTinRaVienTaiKhamDauVao.setBackground(Color.WHITE);
        pnlKhamBenhThongTinRaVienTaiKhamDauVao.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhThongTinRaVienTaiKhamDauVao.setPreferredSize(new Dimension(135, 24));

        txtKhamBenhThongTinRaVienHenTaiKham = new JTextField("Chọn ngày");
        txtKhamBenhThongTinRaVienHenTaiKham.setFont(UngDungPhongChu.NHO);
        txtKhamBenhThongTinRaVienHenTaiKham.setForeground(new Color(100, 110, 125));
        txtKhamBenhThongTinRaVienHenTaiKham.setHorizontalAlignment(SwingConstants.CENTER);
        txtKhamBenhThongTinRaVienHenTaiKham.setBorder(new EmptyBorder(2, 4, 2, 2));

        JButton btnKhamBenhThongTinRaVienLichTaiKham = new JButton(new CalendarDropIcon());
        btnKhamBenhThongTinRaVienLichTaiKham.setPreferredSize(new Dimension(22, 22));
        btnKhamBenhThongTinRaVienLichTaiKham.setBackground(new Color(245, 247, 250));
        btnKhamBenhThongTinRaVienLichTaiKham.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhThongTinRaVienLichTaiKham.setFocusPainted(false);
        btnKhamBenhThongTinRaVienLichTaiKham.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThongTinRaVienLichTaiKham.addActionListener(e -> setReexamDateOffset(Calendar.DAY_OF_YEAR, 7));

        pnlKhamBenhThongTinRaVienTaiKhamDauVao.add(txtKhamBenhThongTinRaVienHenTaiKham, BorderLayout.CENTER);
        pnlKhamBenhThongTinRaVienTaiKhamDauVao.add(btnKhamBenhThongTinRaVienLichTaiKham, BorderLayout.EAST);

        pnlKhamBenhThongTinRaVienTaiKham.add(lblKhamBenhThongTinRaVienThoiGianHenTaiKham);
        pnlKhamBenhThongTinRaVienTaiKham.add(pnlKhamBenhThongTinRaVienTaiKhamDauVao);

        // Các nút bấm nhanh ngày hẹn tái khám
        pnlKhamBenhThongTinRaVienTaiKham.add(createQuickDateLink("2 ngày sau", Calendar.DAY_OF_YEAR, 2));
        pnlKhamBenhThongTinRaVienTaiKham.add(createQuickDateLink("1 tuần sau", Calendar.DAY_OF_YEAR, 7));
        pnlKhamBenhThongTinRaVienTaiKham.add(createQuickDateLink("2 tuần sau", Calendar.DAY_OF_YEAR, 14));
        pnlKhamBenhThongTinRaVienTaiKham.add(createQuickDateLink("1 tháng sau", Calendar.MONTH, 1));

        pnlKhamBenhThongTinRaVienDuoiMuc.add(pnlKhamBenhThongTinRaVienTaiKham, BorderLayout.NORTH);

        // Hàng nút chức năng góc phải dưới: [Lưu và In (Ctrl+P)] [Đóng (Esc)]
        JPanel pnlKhamBenhThongTinRaVienHanhDongNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        pnlKhamBenhThongTinRaVienHanhDongNut.setBackground(new Color(240, 243, 248));

        btnKhamBenhThongTinRaVienLuuVaIn = new JButton("Lưu và In (Ctrl+P)", new GreenCheckIcon());
        btnKhamBenhThongTinRaVienLuuVaIn.setFont(UngDungPhongChu.NHO);
        btnKhamBenhThongTinRaVienLuuVaIn.setForeground(new Color(25, 30, 40));
        btnKhamBenhThongTinRaVienLuuVaIn.setBackground(Color.WHITE);
        btnKhamBenhThongTinRaVienLuuVaIn.setFocusPainted(false);
        btnKhamBenhThongTinRaVienLuuVaIn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThongTinRaVienLuuVaIn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(4, 10, 4, 10)
        ));
        btnKhamBenhThongTinRaVienLuuVaIn.addActionListener(e -> saveVaInKhamBenhThongTinRaVien());

        btnKhamBenhThongTinRaVienDong = new JButton("Đóng (Esc)", new KhamBenhXuTriThe.SaveDiskIcon());
        btnKhamBenhThongTinRaVienDong.setFont(UngDungPhongChu.NHO);
        btnKhamBenhThongTinRaVienDong.setForeground(new Color(25, 30, 40));
        btnKhamBenhThongTinRaVienDong.setBackground(Color.WHITE);
        btnKhamBenhThongTinRaVienDong.setFocusPainted(false);
        btnKhamBenhThongTinRaVienDong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThongTinRaVienDong.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(4, 10, 4, 10)
        ));
        btnKhamBenhThongTinRaVienDong.addActionListener(e -> {
            if (batDongHamGoiLai != null) batDongHamGoiLai.run();
        });

        pnlKhamBenhThongTinRaVienHanhDongNut.add(btnKhamBenhThongTinRaVienLuuVaIn);
        pnlKhamBenhThongTinRaVienHanhDongNut.add(btnKhamBenhThongTinRaVienDong);
        pnlKhamBenhThongTinRaVienDuoiMuc.add(pnlKhamBenhThongTinRaVienHanhDongNut, BorderLayout.SOUTH);

        pnlKhamBenhThongTinRaVienNoiDung.add(pnlKhamBenhThongTinRaVienDuoiMuc, BorderLayout.SOUTH);
        add(pnlKhamBenhThongTinRaVienNoiDung, BorderLayout.CENTER);

        // Đăng ký phím tắt Ctrl+P và Esc
        setupKeyBindings();
    }

    // Tạo mặc định nội dung chữ area
    private JTextArea createDefaultTextArea() {
        JTextArea txaKhamBenhThongTinRaVienVung = new JTextArea();
        txaKhamBenhThongTinRaVienVung.setFont(UngDungPhongChu.NHO);
        txaKhamBenhThongTinRaVienVung.setBackground(Color.WHITE);
        txaKhamBenhThongTinRaVienVung.setLineWrap(true);
        txaKhamBenhThongTinRaVienVung.setWrapStyleWord(true);
        txaKhamBenhThongTinRaVienVung.setBorder(new EmptyBorder(3, 5, 3, 5));
        return txaKhamBenhThongTinRaVienVung;
    }

    // Tạo labeled area
    private JPanel createLabeledArea(String labelText, JTextArea txaKhamBenhThongTinRaVienArea) {
        JPanel pnlKhamBenhThongTinRaVienKhung = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhThongTinRaVienKhung.setBackground(new Color(240, 243, 248));

        JLabel lblKhamBenhThongTinRaVienThongTin = new JLabel(labelText);
        lblKhamBenhThongTinRaVienThongTin.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThongTinRaVienThongTin.setForeground(new Color(25, 30, 40));

        JScrollPane scrKhamBenhThongTinRaVienCuon = new JScrollPane(txaKhamBenhThongTinRaVienArea);
        scrKhamBenhThongTinRaVienCuon.setBorder(new LineBorder(new Color(185, 195, 210), 1));

        pnlKhamBenhThongTinRaVienKhung.add(lblKhamBenhThongTinRaVienThongTin, BorderLayout.NORTH);
        pnlKhamBenhThongTinRaVienKhung.add(scrKhamBenhThongTinRaVienCuon, BorderLayout.CENTER);
        return pnlKhamBenhThongTinRaVienKhung;
    }

    // Tạo nhanh ngày link
    private JLabel createQuickDateLink(String text, int calendarField, int amount) {
        JLabel lblKhamBenhThongTinRaVienLienKet = new JLabel(text);
        lblKhamBenhThongTinRaVienLienKet.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThongTinRaVienLienKet.setForeground(new Color(0, 51, 153));
        lblKhamBenhThongTinRaVienLienKet.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblKhamBenhThongTinRaVienLienKet.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                setReexamDateOffset(calendarField, amount);
            }
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                lblKhamBenhThongTinRaVienLienKet.setText("<html><u>" + text + "</u></html>");
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                lblKhamBenhThongTinRaVienLienKet.setText(text);
            }
        });
        return lblKhamBenhThongTinRaVienLienKet;
    }

    // Gán tái khám ngày offset
    private void setReexamDateOffset(int field, int amount) {
        Calendar lich = Calendar.getInstance();
        lich.add(field, amount);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        txtKhamBenhThongTinRaVienHenTaiKham.setText(sdf.format(lich.getTime()));
        txtKhamBenhThongTinRaVienHenTaiKham.setForeground(new Color(25, 30, 40));
    }

    // Xử lý lưu và in
    private void saveVaInKhamBenhThongTinRaVien() {
        DischargeSummaryData duLieu = new DischargeSummaryData();
        duLieu.thoiGianRaVien = txtKhamBenhThongTinRaVienThoiGianRaVien.getText().trim();
        duLieu.tinhTrangRaVien = txaKhamBenhThongTinRaVienTinhTrangRaVien.getText().trim();
        duLieu.quaTrinhBenhLy = txaKhamBenhThongTinRaVienQuaTrinhBenhLy.getText().trim();
        duLieu.huongDieuTri = txaKhamBenhThongTinRaVienHuongDieuTri.getText().trim();
        duLieu.tomTatXetNghiem = txaKhamBenhThongTinRaVienTomTatXetNghiem.getText().trim();
        duLieu.loiDanBacSiTrai = txaKhamBenhThongTinRaVienLoiDanBacSiTrai.getText().trim();
        duLieu.loiDanBacSiPhai = txaKhamBenhThongTinRaVienLoiDanBacSiPhai.getText().trim();
        duLieu.henTaiKham = txtKhamBenhThongTinRaVienHenTaiKham.getText().trim();

        if (batLuuHamGoiLai != null) {
            batLuuHamGoiLai.accept(duLieu);
        }

        JOptionPane.showMessageDialog(this,
                "<html>Đã lưu và xuất in <b>Phiếu tóm tắt ra viện</b> thành công!<br>" +
                        "Thời gian ra viện: " + duLieu.thoiGianRaVien + "<br>" +
                        "Hẹn tái khám: " + duLieu.henTaiKham + "</html>",
                "Thông Báo Lưu Phiếu Ra Viện", JOptionPane.INFORMATION_MESSAGE);

        if (batDongHamGoiLai != null) {
            batDongHamGoiLai.run();
        }
    }

    // Thiết lập khóa bindings
    private void setupKeyBindings() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeDialog");
        am.put("closeDialog", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                if (batDongHamGoiLai != null) batDongHamGoiLai.run();
            }
        });

        int che = GraphicsEnvironment.isHeadless() ? java.awt.event.InputEvent.CTRL_DOWN_MASK : Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_P, che), "saveAndPrint");
        am.put("saveAndPrint", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(ActionEvent e) {
                saveVaInKhamBenhThongTinRaVien();
            }
        });
    }

    // --- CÁC BIỂU TƯỢNG VECTOR KHỚP ẢNH ---
    public static class MedicalRedCrossIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(180, 40, 40));
            g2.fillRoundRect(x + 1, y + 1, 14, 14, 3, 3);

            g2.setColor(Color.WHITE);
            g2.fillRect(x + 6, y + 3, 4, 10);
            g2.fillRect(x + 3, y + 6, 10, 4);

            g2.dispose();
        }
    }

    public static class CalendarDropIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Tờ lịch
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 2, y + 2, 8, 9);
            g2.setColor(new Color(120, 135, 155));
            g2.drawRect(x + 2, y + 2, 8, 9);
            g2.setColor(new Color(190, 60, 60));
            g2.fillRect(x + 2, y + 2, 8, 3);

            // Mũi tên xổ
            g2.setColor(new Color(60, 70, 85));
            Polygon daGiac = new Polygon();
            daGiac.addPoint(x + 11, y + 5);
            daGiac.addPoint(x + 15, y + 5);
            daGiac.addPoint(x + 13, y + 8);
            g2.fillPolygon(daGiac);

            g2.dispose();
        }
    }

    public static class GreenCheckIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(75, 140, 120));
            g2.fillRoundRect(x + 1, y + 1, 13, 13, 2, 2);

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 3, y + 7, x + 6, y + 11);
            g2.drawLine(x + 6, y + 11, x + 12, y + 4);

            g2.dispose();
        }
    }
}
