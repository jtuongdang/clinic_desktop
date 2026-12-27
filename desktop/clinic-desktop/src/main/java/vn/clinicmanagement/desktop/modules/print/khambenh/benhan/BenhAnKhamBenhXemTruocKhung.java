package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import static vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.VISIT;
import static vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.EMR_PRINT;
import static vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.EMR_EXPORT_PDF;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Giao diện Xem và In: "BỆNH ÁN KHÁM BỆNH - CHUYÊN KHOA TAI - MŨI - HỌNG" (EHC EMR Print Station).
 * Kích hoạt khi bấm vào mục "In ▾" -> "Bệnh Án Khám Bệnh" trên thanh công cụ Khám Bệnh.
 * Khớp 100% giao diện trong ảnh chụp thực tế:
 * - Cột chức năng bên trái (Bệnh án điện tử):
 *   + [✍ Ký Tài Liệu]
 *   + [☑ Duyệt Tài Liệu] (disabled)
 *   + [💾 Lưu Tài Liệu]
 *   + [✕ Hủy Tài Liệu] (disabled)
 *   + Xuất file... [PDF]
 *   + Dòng chữ đỏ chân trang: "Chưa Ký !"
 */
public class BenhAnKhamBenhXemTruocKhung extends JPanel {

    private MedicalRecordData duLieuThanhVien;
    private JComponent cmpInKhamBenhBenhAnKhamBenhTrangTinh;

    public BenhAnKhamBenhXemTruocKhung() {
        rebuildUi();
    }

    public BenhAnKhamBenhXemTruocKhung(MedicalRecordData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Gắn kết dữ liệu
    public void bindData(MedicalRecordData data) {
        this.duLieuThanhVien = data;
        rebuildUi();
    }

    // Lấy bound dữ liệu
    public MedicalRecordData getBoundData() {
        return duLieuThanhVien;
    }

    /** Trả về Printable chuẩn cho KhungXemTruocInChuan (không có khung viền lồng nhau). */
    public java.awt.print.Printable toPrintable() {
        ENTMedicalRecordSheet sheet = new ENTMedicalRecordSheet();
        sheet.setBorder(new EmptyBorder(28, 36, 28, 36));
        return vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.componentsPrintable(java.util.List.of(sheet));
    }

    /** Tải dữ liệu bệnh án khám bệnh từ CSDL theo mã lượt khám. */
    public static MedicalRecordData loadFromDatabase(int visitId) {
        return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getPhieuInLamSangHandler()).getBenhAn(visitId);
    }

    // Lấy giá trị an toàn
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    // Dựng lại giao diện
    private void rebuildUi() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. THANH CÔNG CỤ ĐỈNH KÈM BANNER BỆNH NHÂN GÓC PHẢI
        add(buildTopToolBar(), BorderLayout.NORTH);

        // 2. KHUNG TRUNG TÂM: CỘT BÊN TRÁI + VÙNG XEM TÀI LIỆU
        JPanel pnlInKhamBenhBenhAnKhamBenhGiua = new JPanel(new BorderLayout());
        pnlInKhamBenhBenhAnKhamBenhGiua.setBackground(new Color(90, 98, 110));

        // Cột bên trái: Các nút Ký, Duyệt, Lưu, Hủy, Xuất PDF
        pnlInKhamBenhBenhAnKhamBenhGiua.add(buildLeftSidebar(), BorderLayout.WEST);

        // Vùng xem trước trang giấy in A4
        cmpInKhamBenhBenhAnKhamBenhTrangTinh = buildDocumentSheetView();
        JScrollPane scrInKhamBenhBenhAnKhamBenhCuon = new JScrollPane(cmpInKhamBenhBenhAnKhamBenhTrangTinh);
        scrInKhamBenhBenhAnKhamBenhCuon.getViewport().setBackground(new Color(105, 115, 128));
        scrInKhamBenhBenhAnKhamBenhCuon.setBorder(BorderFactory.createEmptyBorder());
        scrInKhamBenhBenhAnKhamBenhCuon.getVerticalScrollBar().setUnitIncrement(16);

        pnlInKhamBenhBenhAnKhamBenhGiua.add(scrInKhamBenhBenhAnKhamBenhCuon, BorderLayout.CENTER);

        add(pnlInKhamBenhBenhAnKhamBenhGiua, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Dựng nổi bật tool thanh
    private JPanel buildTopToolBar() {
        JPanel pnlInKhamBenhBenhAnKhamBenhKhung = new JPanel(new BorderLayout());
        pnlInKhamBenhBenhAnKhamBenhKhung.setBackground(new Color(242, 246, 252));
        pnlInKhamBenhBenhAnKhamBenhKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 215, 228)));
        pnlInKhamBenhBenhAnKhamBenhKhung.setPreferredSize(new Dimension(1000, 48));

        // Cụm trái: In tài liệu, Loại chữ ký, Hiệu lực, Kiểm tra
        JPanel pnlInKhamBenhBenhAnKhamBenhTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        pnlInKhamBenhBenhAnKhamBenhTrai.setOpaque(false);

        JButton btnInKhamBenhBenhAnKhamBenhInTaiLieu = new JButton(" In Tài Liệu", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.printer(18, 18));
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.setBackground(Color.WHITE);
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.setFocusPainted(false);
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.setPreferredSize(new Dimension(105, 34));
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        btnInKhamBenhBenhAnKhamBenhInTaiLieu.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để in.", "In Tài Liệu", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                    EMR_PRINT,
                    VISIT,
                    null);
            vn.clinicmanagement.desktop.core.print.PhieuInUi.printComponent(this, cmpInKhamBenhBenhAnKhamBenhTrangTinh, "HoSoBenhAn");
        });

        pnlInKhamBenhBenhAnKhamBenhTrai.add(btnInKhamBenhBenhAnKhamBenhInTaiLieu);

        // Cụm phải: Banner thông tin bệnh nhân góc phải
        JPanel pnlInKhamBenhBenhAnKhamBenhPhai = new JPanel(new BorderLayout(0, 0));
        pnlInKhamBenhBenhAnKhamBenhPhai.setOpaque(false);
        pnlInKhamBenhBenhAnKhamBenhPhai.setBorder(new EmptyBorder(2, 6, 2, 8));

        JPanel pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao = new JPanel(new GridLayout(3, 1, 0, 0));
        pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao.setOpaque(false);
        pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao.setBorder(new EmptyBorder(0, 0, 0, 8));

        JLabel lblInKhamBenhBenhAnKhamBenhL1 = new JLabel(patientBannerText(), SwingConstants.RIGHT);
        lblInKhamBenhBenhAnKhamBenhL1.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhBenhAnKhamBenhL1.setForeground(new Color(130, 20, 20));

        JLabel lblInKhamBenhBenhAnKhamBenhL2 = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.bhyt()), SwingConstants.RIGHT);
        lblInKhamBenhBenhAnKhamBenhL2.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhBenhAnKhamBenhL2.setForeground(new Color(130, 20, 20));

        JLabel lblInKhamBenhBenhAnKhamBenhL3 = new JLabel(value(duLieuThanhVien == null ? null : duLieuThanhVien.diaChi()), SwingConstants.RIGHT);
        lblInKhamBenhBenhAnKhamBenhL3.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhBenhAnKhamBenhL3.setForeground(new Color(130, 20, 20));

        pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao.add(lblInKhamBenhBenhAnKhamBenhL1);
        pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao.add(lblInKhamBenhBenhAnKhamBenhL2);
        pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao.add(lblInKhamBenhBenhAnKhamBenhL3);

        JLabel lblInKhamBenhBenhAnKhamBenh80 = new JLabel("<html><center><font color='#800000'><b>BHYT</b></font><br><font color='#0044CC'><b>80%</b></font></center></html>", SwingConstants.CENTER);
        lblInKhamBenhBenhAnKhamBenh80.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhBenhAnKhamBenh80.setBorder(new EmptyBorder(0, 6, 0, 4));

        pnlInKhamBenhBenhAnKhamBenhPhai.add(pnlInKhamBenhBenhAnKhamBenhVanBanBangThongBao, BorderLayout.CENTER);
        pnlInKhamBenhBenhAnKhamBenhPhai.add(lblInKhamBenhBenhAnKhamBenh80, BorderLayout.EAST);

        pnlInKhamBenhBenhAnKhamBenhKhung.add(pnlInKhamBenhBenhAnKhamBenhTrai, BorderLayout.WEST);
        pnlInKhamBenhBenhAnKhamBenhKhung.add(pnlInKhamBenhBenhAnKhamBenhPhai, BorderLayout.EAST);
        return pnlInKhamBenhBenhAnKhamBenhKhung;
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInKhamBenhBenhAnKhamBenhKhung2 = new JPanel();
        pnlInKhamBenhBenhAnKhamBenhKhung2.setLayout(new BoxLayout(pnlInKhamBenhBenhAnKhamBenhKhung2, BoxLayout.Y_AXIS));
        pnlInKhamBenhBenhAnKhamBenhKhung2.setPreferredSize(new Dimension(110, 600));
        pnlInKhamBenhBenhAnKhamBenhKhung2.setBackground(new Color(240, 243, 248));
        pnlInKhamBenhBenhAnKhamBenhKhung2.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 215, 226)));

        pnlInKhamBenhBenhAnKhamBenhKhung2.add(Box.createVerticalStrut(10));

        // Nhãn "Xuất file..."
        JLabel lblInKhamBenhBenhAnKhamBenhXuatFile = new JLabel("Xuất file...");
        lblInKhamBenhBenhAnKhamBenhXuatFile.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhBenhAnKhamBenhXuatFile.setForeground(new Color(50, 60, 70));
        lblInKhamBenhBenhAnKhamBenhXuatFile.setAlignmentX(Component.CENTER_ALIGNMENT);
        pnlInKhamBenhBenhAnKhamBenhKhung2.add(lblInKhamBenhBenhAnKhamBenhXuatFile);
        pnlInKhamBenhBenhAnKhamBenhKhung2.add(Box.createVerticalStrut(4));

        // Cụm nút Xuất file: [PDF]
        JPanel pnlInKhamBenhBenhAnKhamBenhNhomXuat = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        pnlInKhamBenhBenhAnKhamBenhNhomXuat.setOpaque(false);
        pnlInKhamBenhBenhAnKhamBenhNhomXuat.setMaximumSize(new Dimension(100, 32));

        JButton btnInKhamBenhBenhAnKhamBenhPDF = new JButton("PDF", vn.clinicmanagement.desktop.core.print.PhieuInBieuTuong.pdf(18, 18));
        btnInKhamBenhBenhAnKhamBenhPDF.setFont(new Font(UngDungPhongChu.HO_PHONG_CHU, Font.BOLD, 10));
        btnInKhamBenhBenhAnKhamBenhPDF.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhBenhAnKhamBenhPDF.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhBenhAnKhamBenhPDF.setPreferredSize(new Dimension(54, 34));
        btnInKhamBenhBenhAnKhamBenhPDF.setBackground(Color.WHITE);
        btnInKhamBenhBenhAnKhamBenhPDF.setFocusPainted(false);
        btnInKhamBenhBenhAnKhamBenhPDF.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhBenhAnKhamBenhPDF.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnInKhamBenhBenhAnKhamBenhPDF.addActionListener(e -> {
            if (!hasRecordData()) {
                JOptionPane.showMessageDialog(this, "Chưa có dữ liệu bệnh án để xuất PDF.", "Xuất PDF", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String ma = (duLieuThanhVien != null && duLieuThanhVien.maBenhNhan() != null && !duLieuThanhVien.maBenhNhan().isBlank()) ? duLieuThanhVien.maBenhNhan() : "BenhAn";
            if (vn.clinicmanagement.desktop.core.print.PhieuInUi.exportComponentAsPdf(this, cmpInKhamBenhBenhAnKhamBenhTrangTinh, "BenhAn_" + ma + ".pdf")) {
                vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop.logAction(
                        EMR_EXPORT_PDF,
                        VISIT,
                        null);
            }
        });


        pnlInKhamBenhBenhAnKhamBenhNhomXuat.add(btnInKhamBenhBenhAnKhamBenhPDF);
        pnlInKhamBenhBenhAnKhamBenhKhung2.add(pnlInKhamBenhBenhAnKhamBenhNhomXuat);

        pnlInKhamBenhBenhAnKhamBenhKhung2.add(Box.createVerticalGlue());

        return pnlInKhamBenhBenhAnKhamBenhKhung2;
    }

    // Tạo thanh bên nút bấm
    private JButton createSidebarButton(String text, Icon icon, boolean isEnabled) {
        JButton btnInKhamBenhBenhAnKhamBenhThaoTac = new JButton(text, icon);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setIconTextGap(3);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setPreferredSize(new Dimension(98, 44));
        btnInKhamBenhBenhAnKhamBenhThaoTac.setMaximumSize(new Dimension(98, 44));
        btnInKhamBenhBenhAnKhamBenhThaoTac.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setFocusPainted(false);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setEnabled(isEnabled);
        btnInKhamBenhBenhAnKhamBenhThaoTac.setCursor(new Cursor(isEnabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));

        if (isEnabled) {
            btnInKhamBenhBenhAnKhamBenhThaoTac.setBackground(Color.WHITE);
            btnInKhamBenhBenhAnKhamBenhThaoTac.setForeground(new Color(30, 40, 55));
            btnInKhamBenhBenhAnKhamBenhThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(175, 188, 205), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        } else {
            btnInKhamBenhBenhAnKhamBenhThaoTac.setBackground(new Color(245, 247, 250));
            btnInKhamBenhBenhAnKhamBenhThaoTac.setForeground(new Color(160, 168, 178));
            btnInKhamBenhBenhAnKhamBenhThaoTac.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(220, 226, 235), 1),
                    new EmptyBorder(2, 4, 2, 4)
            ));
        }
        return btnInKhamBenhBenhAnKhamBenhThaoTac;
    }

    // Dựng document sheet khung hiển thị
    private JPanel buildDocumentSheetView() {
        JPanel pnlInKhamBenhBenhAnKhamBenhBao = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 20));
        pnlInKhamBenhBenhAnKhamBenhBao.setOpaque(false);

        ENTMedicalRecordSheet cmpInKhamBenhBenhAnKhamBenhTrangTinh2 = new ENTMedicalRecordSheet();
        pnlInKhamBenhBenhAnKhamBenhBao.add(cmpInKhamBenhBenhAnKhamBenhTrangTinh2);
        return pnlInKhamBenhBenhAnKhamBenhBao;
    }

    // Kiểm tra có tồn tại hồ sơ dữ liệu
    private boolean hasRecordData() {
        return duLieuThanhVien != null && (!value(duLieuThanhVien.tenBenhNhan()).isEmpty()
                || !value(duLieuThanhVien.maBenhNhan()).isEmpty()
                || !value(duLieuThanhVien.tienSuBenh()).isEmpty()
                || !value(duLieuThanhVien.chanDoan()).isEmpty()
                || !value(duLieuThanhVien.keHoachDieuTri()).isEmpty());
    }

    // Xử lý bệnh nhân dải tiêu đề nội dung chữ
    private String patientBannerText() {
        if (duLieuThanhVien == null) return "";
        return String.join(" | ", java.util.stream.Stream.of(
                value(duLieuThanhVien.tenBenhNhan()), value(duLieuThanhVien.maBenhNhan()), value(duLieuThanhVien.namSinh()), value(duLieuThanhVien.gioiTinh())
        ).filter(text -> !text.isEmpty()).toList());
    }

    // Ghi nhận accessible nội dung chữ
    private String recordAccessibleText() {
        if (duLieuThanhVien == null) return "Chưa có dữ liệu bệnh án.";
        return (patientBannerText() + " " + value(duLieuThanhVien.bhyt()) + " "
                + value(duLieuThanhVien.tienSuBenh()) + " " + value(duLieuThanhVien.tienSuBanThan()) + " "
                + value(duLieuThanhVien.tienSuGiaDinh()) + " " + value(duLieuThanhVien.khamBenh()) + " "
                + value(duLieuThanhVien.chanDoan()) + " " + value(duLieuThanhVien.keHoachDieuTri())).trim();
    }

    // Lấy giá trị
    private static String value(String text) {
        return Objects.requireNonNullElse(text, "");
    }

    // =========================================================================
    // TRANG GIẤY IN A4: BỆNH ÁN TAI - MŨI - HỌNG (VẼ ĐỒ HỌA CHÍNH XÁC 1:1)
    // =========================================================================

    private class ENTMedicalRecordSheet extends JPanel {
        private final int trangTinhChieuRong = 760;
        private final int trangTinhChieuCao = 1060;

        public ENTMedicalRecordSheet() {
            setPreferredSize(new Dimension(trangTinhChieuRong, trangTinhChieuCao));
            setBackground(Color.WHITE);
            getAccessibleContext().setAccessibleName(recordAccessibleText());
            setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(new Color(140, 150, 165), 1),
                    new EmptyBorder(28, 36, 28, 36)
            ));
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Nền giấy trắng
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (!hasRecordData()) {
                g2.setColor(new Color(90, 98, 110));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
                g2.drawString("Chưa có dữ liệu bệnh án.", 40, 80);
                g2.dispose();
                return;
            }

            Font phongChuCoChan = new Font("Times New Roman", Font.PLAIN, 12);
            Font phongChuCoChanDam = new Font("Times New Roman", Font.BOLD, 12);
            Font phongChuTieuDe = new Font("Times New Roman", Font.BOLD, 16);
            Font phongChuTieuDePhu = new Font("Times New Roman", Font.BOLD, 13);
            Font phongChuNho = new Font("Times New Roman", Font.PLAIN, 11);

            int xL = 36;
            int xR = trangTinhChieuRong - 36;
            int y = 42;

            g2.setColor(Color.BLACK);

            // 1. TIÊU NGỮ TRÁI VÀ SỐ KHÁM BỆNH PHẢI
            var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
            g2.setFont(phongChuCoChan);
            g2.drawString(coSo.upperGoverningBody(), xL, y);
            g2.setFont(phongChuCoChanDam);
            g2.drawString(coSo.upperFacilityName(), xL, y + 15);

            g2.setFont(phongChuCoChan);
            String strSoKB = "Số khám bệnh: " + value(duLieuThanhVien.soBenhAn());
            g2.drawString(strSoKB, xR - g2.getFontMetrics().stringWidth(strSoKB), y);

            // 2. TIÊU ĐỀ CHÍNH GIỮA TRANG
            g2.setFont(phongChuTieuDe);
            drawCenteredText(g2, "KHÁM BỆNH", y + 10, trangTinhChieuRong);

            g2.setFont(phongChuTieuDePhu);
            drawCenteredText(g2, "(CHUYÊN KHOA TAI – MŨI – HỌNG)", y + 32, trangTinhChieuRong);

            // KHOA KHÁM BỆNH [ X ]   BUỒNG CẤP CỨU [   ]
            y += 58;
            g2.setFont(phongChuCoChan);
            String sKhoa = "KHOA KHÁM BỆNH";
            int cx = 220;
            g2.drawString(sKhoa, cx, y);
            drawCheckSquare(g2, cx + 115, y - 11, true);

            String sBuong = "BUỒNG CẤP CỨU";
            g2.drawString(sBuong, cx + 155, y);
            drawCheckSquare(g2, cx + 270, y - 11, false);

            // 3. PHẦN I. HÀNH CHÍNH
            y += 32;
            g2.setFont(phongChuCoChanDam);
            g2.drawString("I. HÀNH CHÍNH", xL, y);

            y += 20;
            g2.setFont(phongChuCoChan);
            g2.drawString("1. Họ và tên (In hoa):", xL, y);
            g2.setFont(phongChuCoChanDam);
            g2.drawString(value(duLieuThanhVien.tenBenhNhan()), xL + 120, y);

            g2.setFont(phongChuCoChan);
            g2.drawString("2. Sinh ngày:", xL + 290, y);
            drawCodeBox(g2, xL + 360, y - 12, new String[]{"", ""});
            drawCodeBox(g2, xL + 400, y - 12, new String[]{"", ""});
            drawCodeBox(g2, xL + 440, y - 12, value(duLieuThanhVien.namSinh()).chars()
                    .mapToObj(character -> String.valueOf((char) character)).toArray(String[]::new));

            g2.drawString("Tuổi", xL + 560, y - 14);
            drawCodeBox(g2, xL + 555, y - 12, new String[2]);

            y += 24;
            g2.drawString("3. Giới:", xL, y);
            g2.drawString("1. Nam", xL + 55, y);
            drawCheckSquare(g2, xL + 95, y - 11, "Nam".equalsIgnoreCase(value(duLieuThanhVien.gioiTinh())));
            g2.drawString("2. Nữ", xL + 125, y);
            drawCheckSquare(g2, xL + 155, y - 11, "Nữ".equalsIgnoreCase(value(duLieuThanhVien.gioiTinh())));

            g2.drawString("4. Nghề nghiệp:", xL + 215, y);

            y += 24;
            g2.drawString("5. Dân tộc:", xL, y);

            g2.drawString("6. Ngoại kiều:", xL + 215, y);

            y += 24;
            g2.drawString("7. Địa chỉ: " + value(duLieuThanhVien.diaChi()), xL, y);

            y += 24;
            g2.drawString("Số thẻ BHYT: " + value(duLieuThanhVien.bhyt()), xL, y);

            // Hàng 6: Nơi làm việc | Đối tượng: 1.BHYT [X] 2.Thu phí [ ] 3.Miễn [ ] 4.Khác [ ]
            y += 24;
            g2.drawString("8. Nơi làm việc:", xL, y);

            g2.drawString("9. Đối tượng:  1.BHYT", xL + 215, y);
            drawCheckSquare(g2, xL + 330, y - 11, !value(duLieuThanhVien.bhyt()).isEmpty());
            g2.drawString("2.Thu phí", xL + 355, y);
            drawCheckSquare(g2, xL + 405, y - 11, false);
            g2.drawString("3.Miễn", xL + 430, y);
            drawCheckSquare(g2, xL + 470, y - 11, false);
            g2.drawString("4.Khác", xL + 495, y);
            drawCheckSquare(g2, xL + 535, y - 11, false);

            y += 24;
            g2.drawString("10. Thời hạn BHYT:", xL, y);

            // Hàng 8: Họ tên, địa chỉ người nhà khi cần báo tin
            y += 24;
            g2.drawString("11. Họ tên, địa chỉ người nhà khi cần báo tin:", xL, y);

            // Hàng 9: Đến khám bệnh lúc 11 giờ 26 phút, Ngày 22 tháng 08 năm 2022
            y += 24;
            g2.drawString("12. Đến khám bệnh lúc 11 giờ 26 phút, Ngày 22 tháng 08 năm 2022", xL, y);

            // Hàng 10: Chẩn đoán của nơi giới thiệu
            y += 24;
            g2.drawString("13. Chẩn đoán của nơi giới thiệu:", xL, y);

            // 4. PHẦN II. LÝ DO VÀO VIỆN
            y += 30;
            g2.setFont(phongChuCoChanDam);
            g2.drawString("II. LÝ DO VÀO VIỆN:", xL, y);
            y += 18;
            g2.setFont(phongChuCoChan);
            g2.drawString(value(duLieuThanhVien.lyDo()), xL, y);

            // 5. PHẦN III. HỎI BỆNH
            y += 28;
            g2.setFont(phongChuCoChanDam);
            g2.drawString("III. HỎI BỆNH:", xL, y);
            y += 20;
            g2.setFont(phongChuCoChan);
            g2.drawString("1. Quá trình bệnh lý: " + value(duLieuThanhVien.tienSuBenh()), xL, y);
            y += 18;
            g2.drawString("2. Tiền sử bản thân: " + value(duLieuThanhVien.tienSuBanThan()), xL, y);
            y += 18;
            g2.drawString("3. Tiền sử gia đình: " + value(duLieuThanhVien.tienSuGiaDinh()), xL, y);

            // 6. PHẦN IV. KHÁM XÉT
            y += 34;
            g2.setFont(phongChuCoChanDam);
            g2.drawString("IV. KHÁM XÉT:", xL, y);

            y += 30;
            g2.setFont(phongChuCoChan);
            g2.drawString("Khám lâm sàng: " + value(duLieuThanhVien.khamBenh()), xL, y);

            y += 28;
            g2.drawString("Chẩn đoán: " + value(duLieuThanhVien.chanDoan()), xL, y);

            y += 48;
            g2.drawString("Hướng điều trị: " + value(duLieuThanhVien.keHoachDieuTri()), xL, y);

            y += 48;
            g2.drawString("TAI - MŨI - HỌNG:", xL + 120, y);

            g2.dispose();
        }

        // Vẽ căn giữa nội dung chữ
        private void drawCenteredText(Graphics2D g2, String text, int y, int width) {
            FontMetrics fm = g2.getFontMetrics();
            int x = (width - fm.stringWidth(text)) / 2;
            g2.drawString(text, x, y);
        }

        // Vẽ kiểm tra square
        private void drawCheckSquare(Graphics2D g2, int x, int y, boolean isChecked) {
            g2.drawRect(x, y, 13, 13);
            if (isChecked) {
                Font cuF = g2.getFont();
                g2.setFont(new Font("Arial", Font.BOLD, 10));
                g2.drawString("X", x + 2, y + 10);
                g2.setFont(cuF);
            }
        }

        // Vẽ mã hộp
        private void drawCodeBox(Graphics2D g2, int startX, int y, String[] codes) {
            int boxW = 14;
            int boxH = 15;
            for (int i = 0; i < codes.length; i++) {
                int bx = startX + i * boxW;
                g2.drawRect(bx, y, boxW, boxH);
                if (codes[i] != null && !codes[i].isEmpty()) {
                    FontMetrics fm = g2.getFontMetrics();
                    int giaoDich = bx + (boxW - fm.stringWidth(codes[i])) / 2;
                    int ty = y + fm.getAscent() + 1;
                    g2.drawString(codes[i], giaoDich, ty);
                }
            }
        }

        // Vẽ thẻ hộp
        private void drawCardBox(Graphics2D g2, int startX, int y, String[] segments, int[] widths) {
            int cx = startX;
            int boxH = 15;
            for (int i = 0; i < segments.length; i++) {
                int w = widths[i];
                g2.drawRect(cx, y, w, boxH);
                if (segments[i] != null) {
                    FontMetrics fm = g2.getFontMetrics();
                    int giaoDich = cx + (w - fm.stringWidth(segments[i])) / 2;
                    int ty = y + fm.getAscent() + 1;
                    g2.drawString(segments[i], giaoDich, ty);
                }
                cx += w;
            }
        }
    }

    // =========================================================================
    // VECTOR ICONS KHỚP 100% ẢNH MẪU
    // =========================================================================

    private static class PrinterVectorIcon implements Icon {
        private final int chieuRongThanhVien, chieuCaoThanhVien;
        public PrinterVectorIcon(int w, int h) { this.chieuRongThanhVien = w; this.chieuCaoThanhVien = h; }
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return chieuRongThanhVien; }
        @Override public int getIconHeight() { return chieuCaoThanhVien; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 65, 75));
            g2.fillRect(x + 3, y + 1, 12, 4);
            g2.fillRoundRect(x + 1, y + 5, 16, 8, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 3, y + 9, 12, 6);
            g2.setColor(new Color(90, 95, 105));
            g2.drawRect(x + 3, y + 9, 12, 6);
            g2.dispose();
        }
    }

    private static class CheckmarkMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 160, 75));
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 11);
            g2.drawLine(x + 5, y + 11, x + 12, y + 3);
            g2.dispose();
        }
    }

    private static class PenSignatureIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(235, 180, 50));
            g2.fillRect(x + 2, y + 2, 10, 14);
            g2.setColor(new Color(60, 70, 85));
            g2.drawRect(x + 2, y + 2, 10, 14);
            // Cây bút chéo
            g2.setColor(new Color(65, 115, 215));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawLine(x + 15, y + 3, x + 8, y + 13);
            g2.dispose();
        }
    }

    private static class ApproveCheckIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(175, 185, 195));
            g2.drawRect(x + 2, y + 2, 14, 14);
            g2.drawLine(x + 4, y + 9, x + 8, y + 13);
            g2.drawLine(x + 8, y + 13, x + 14, y + 5);
            g2.dispose();
        }
    }

    private static class FloppyDiskMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(125, 45, 140));
            g2.fillRoundRect(x + 2, y + 2, 14, 14, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 5, y + 3, 8, 5);
            g2.fillRect(x + 4, y + 10, 10, 5);
            g2.dispose();
        }
    }

    private static class GreyCrossIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(170, 180, 190));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(x + 4, y + 4, x + 14, y + 14);
            g2.drawLine(x + 14, y + 4, x + 4, y + 14);
            g2.dispose();
        }
    }
}
