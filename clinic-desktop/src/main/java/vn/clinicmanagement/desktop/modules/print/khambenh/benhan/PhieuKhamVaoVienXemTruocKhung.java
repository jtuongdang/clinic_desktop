package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.examination.ChanDoan;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.SinhHieu;
import vn.clinicmanagement.domain.patient.BenhNhan;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Giao diện xem trước & ký/in "PHIẾU KHÁM BỆNH VÀO VIỆN" (MS: 43BV-01)
 * khi bác sĩ xử trí "Nhập viện" tại màn hình Khám Bệnh.
 */
public class PhieuKhamVaoVienXemTruocKhung extends JPanel {

    public record AdmissionFormData(
            String patientCode,
            String patientName,
            String birthDateDigits,
            String ageText,
            String gender,
            String occupation,
            String ethnicity,
            String nationality,
            String address,
            String workplace,
            String subjectType,
            String bhytNumber,
            String bhytExpiry,
            String relativeInfo,
            String visitId,
            String clinicRoom,
            String arrivalTimeText,
            String referralDiagnosis,
            String admissionReason,
            String diseaseProgress,
            String personalHistory,
            String familyHistory,
            String fullBodyExam,
            String organExam,
            String mach,
            String nhietDo,
            String huyetAp,
            String nhipTho,
            String canNang,
            String bmi,
            String clsSummary,
            String initialDiagnosis,
            String treatedSummary,
            String targetDepartment
    ) {}

    private final AdmissionFormData duLieuThanhVien;
    private List<JComponent> inDuocCacTrang;
    private JLabel lblInKhamBenhPhieuKhamVaoVienThongTinPhai1;
    private JLabel lblInKhamBenhPhieuKhamVaoVienThongTinPhai2;
    private JLabel lblInKhamBenhPhieuKhamVaoVienThongTinPhai3;

    public PhieuKhamVaoVienXemTruocKhung(AdmissionFormData data) {
        this.duLieuThanhVien = data;
        initUI();
    }

    // Tạo từ lượt khám
    public static AdmissionFormData fromVisit(
            LuotKham visit,
            String fallbackCode,
            String fallbackName,
            String fallbackAge,
            String fallbackGender,
            String fallbackAddress,
            String fallbackDiagnosis,
            String targetDepartment,
            String fallbackRoom) {
        BenhNhan bn = visit != null ? visit.getBenhNhan() : null;
        String ma = bn != null && bn.getMaBenhNhanFormat() != null ? bn.getMaBenhNhanFormat() : safe(fallbackCode);
        String ten = bn != null && bn.getHoTen() != null ? bn.getHoTen() : safe(fallbackName);
        LocalDate ngaySinh = bn != null ? bn.getNgaySinh() : null;
        String ngaySinhCacChuSo = ngaySinh != null ? ngaySinh.format(DateTimeFormatter.ofPattern("ddMMyyyy")) : "";
        String tuoi = ngaySinh != null ? String.valueOf(Math.max(0, LocalDate.now().getYear() - ngaySinh.getYear())) : safe(fallbackAge);
        String gioiTinh = bn != null && bn.getGioiTinh() != null
                ? ("NAM".equalsIgnoreCase(bn.getGioiTinh().name()) || "M".equalsIgnoreCase(bn.getGioiTinh().name()) ? "Nam" : "Nữ")
                : safe(fallbackGender);
        String diaChi = bn != null && bn.getDiaChi() != null ? bn.getDiaChi() : safe(fallbackAddress);
        String bhyt = "";
        String doiTuong = visit != null && visit.getDoiTuongKham() != null ? visit.getDoiTuongKham().getDescription() : "Viện phí";
        String phong = visit != null && visit.getPhongKham() != null && visit.getPhongKham().getTenPhong() != null
                ? visit.getPhongKham().getTenPhong() : (safe(fallbackRoom).isEmpty() ? "PK Khám Bệnh" : fallbackRoom);
        LocalDateTime arr = visit != null && visit.getThoiGianTiepNhan() != null ? visit.getThoiGianTiepNhan() : LocalDateTime.now();
        String vanBanMang = String.format("%02d giờ %02d phút, Ngày %02d tháng %02d năm %d",
                arr.getHour(), arr.getMinute(), arr.getDayOfMonth(), arr.getMonthValue(), arr.getYear());

        String diag = safe(fallbackDiagnosis);
        if (visit != null && visit.getChanDoans() != null) {
            for (ChanDoan cd : visit.getChanDoans()) {
                if (cd != null && !cd.isDeleted() && cd.isLaChinh()) {
                    String icd = cd.getIcd() != null && cd.getIcd().getMaICD() != null ? cd.getIcd().getMaICD() + " - " : "";
                    diag = icd + safe(cd.getChanDoanText());
                    break;
                }
            }
        }

        String mach = "", nhietDo = "", huyetAp = "", nhipTho = "", canNang = "", bmi = "";
        if (visit != null && visit.getSinhHieus() != null && !visit.getSinhHieus().isEmpty()) {
            SinhHieu sh = visit.getSinhHieus().get(visit.getSinhHieus().size() - 1);
            if (sh.getMach() != null) mach = String.valueOf(sh.getMach());
            if (sh.getNhietDo() != null) nhietDo = sh.getNhietDo().toPlainString();
            if (sh.getHuyetApTamThu() != null || sh.getHuyetApTamTruong() != null) {
                huyetAp = (sh.getHuyetApTamThu() != null ? sh.getHuyetApTamThu() : "") + "/"
                        + (sh.getHuyetApTamTruong() != null ? sh.getHuyetApTamTruong() : "");
            }
            if (sh.getNhipTho() != null) nhipTho = String.valueOf(sh.getNhipTho());
            if (sh.getCanNang() != null) canNang = sh.getCanNang().toPlainString();
            if (sh.getBmi() != null) bmi = sh.getBmi().toPlainString();
        }

        return new AdmissionFormData(
                ma,
                ten.toUpperCase(),
                ngaySinhCacChuSo,
                tuoi,
                gioiTinh,
                bn != null ? safe(bn.getNgheNghiep()) : "",
                bn != null && bn.getDanToc() != null ? bn.getDanToc() : "Kinh",
                bn != null && bn.getQuocTich() != null ? bn.getQuocTich() : "Việt Nam",
                diaChi,
                bn != null ? safe(bn.getNoiLamViec()) : "",
                doiTuong,
                bhyt,
                "",
                bn != null ? safe(bn.getNguoiLienHeTen()) : "",
                visit != null ? String.valueOf(visit.getId()) : "",
                phong,
                vanBanMang,
                "",
                visit != null ? safe(visit.getLyDoKham()) : "",
                visit != null ? safe(visit.getQuaTrinhBenhLy()) : "",
                visit != null ? safe(visit.getTienSuBanThan()) : "",
                visit != null ? safe(visit.getTienSuGiaDinh()) : "",
                visit != null ? safe(visit.getKhamToanThan()) : "",
                visit != null ? safe(visit.getKhamBoPhan()) : "",
                mach, nhietDo, huyetAp, nhipTho, canNang, bmi,
                "",
                diag,
                visit != null ? safe(visit.getLoiDanBacSi()) : "",
                safe(targetDepartment).isEmpty() ? "Khoa Nội" : targetDepartment
        );
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(new Color(120, 125, 132));

        add(buildLeftSidebar(), BorderLayout.WEST);
        add(buildTopToolbar(), BorderLayout.NORTH);

        inDuocCacTrang = PhieuKhamVaoVienTrangIn.pages(duLieuThanhVien);
        JPanel pnlInKhamBenhPhieuKhamVaoVienTrang = new JPanel();
        pnlInKhamBenhPhieuKhamVaoVienTrang.setOpaque(false);
        pnlInKhamBenhPhieuKhamVaoVienTrang.setLayout(new BoxLayout(pnlInKhamBenhPhieuKhamVaoVienTrang, BoxLayout.Y_AXIS));
        for (JComponent cmpInKhamBenhPhieuKhamVaoVienTuoiBenhNhan : inDuocCacTrang) {
            cmpInKhamBenhPhieuKhamVaoVienTuoiBenhNhan.setAlignmentX(Component.CENTER_ALIGNMENT);
            pnlInKhamBenhPhieuKhamVaoVienTrang.add(cmpInKhamBenhPhieuKhamVaoVienTuoiBenhNhan);
            pnlInKhamBenhPhieuKhamVaoVienTrang.add(Box.createVerticalStrut(16));
        }
        JScrollPane scrInKhamBenhPhieuKhamVaoVienCuon = PhieuInKhungHoTro.wrapPaperViewport(pnlInKhamBenhPhieuKhamVaoVienTrang);
        add(scrInKhamBenhPhieuKhamVaoVienCuon, BorderLayout.CENTER);
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel pnlInKhamBenhPhieuKhamVaoVienThanhBen = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuKhamVaoVienThanhBen.setPreferredSize(new Dimension(108, 600));
        pnlInKhamBenhPhieuKhamVaoVienThanhBen.setBackground(new Color(242, 244, 248));
        pnlInKhamBenhPhieuKhamVaoVienThanhBen.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(200, 208, 220)));

        JLabel lblInKhamBenhPhieuKhamVaoVienXuatFile = new JLabel("Xuất file...", SwingConstants.CENTER);
        lblInKhamBenhPhieuKhamVaoVienXuatFile.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuKhamVaoVienXuatFile.setBorder(new EmptyBorder(8, 4, 8, 4));
        pnlInKhamBenhPhieuKhamVaoVienThanhBen.add(lblInKhamBenhPhieuKhamVaoVienXuatFile, BorderLayout.NORTH);

        JPanel pnlInKhamBenhPhieuKhamVaoVienDanhSach = new JPanel(new GridLayout(1, 1, 0, 6));
        pnlInKhamBenhPhieuKhamVaoVienDanhSach.setOpaque(false);
        pnlInKhamBenhPhieuKhamVaoVienDanhSach.setBorder(new EmptyBorder(6, 8, 6, 8));

        JButton btnInKhamBenhPhieuKhamVaoVienPDF = createSidebarBtn("PDF", new Color(25, 125, 55));
        btnInKhamBenhPhieuKhamVaoVienPDF.addActionListener(e -> PhieuInKhungHoTro.exportPagesAsPdf(
                this, inDuocCacTrang, "PhieuKhamBenhVaoVien_" + duLieuThanhVien.patientCode()));
        pnlInKhamBenhPhieuKhamVaoVienDanhSach.add(btnInKhamBenhPhieuKhamVaoVienPDF);

        JPanel pnlInKhamBenhPhieuKhamVaoVienTrenBaoLai = new JPanel(new BorderLayout());
        pnlInKhamBenhPhieuKhamVaoVienTrenBaoLai.setOpaque(false);
        pnlInKhamBenhPhieuKhamVaoVienTrenBaoLai.add(pnlInKhamBenhPhieuKhamVaoVienDanhSach, BorderLayout.NORTH);
        pnlInKhamBenhPhieuKhamVaoVienThanhBen.add(pnlInKhamBenhPhieuKhamVaoVienTrenBaoLai, BorderLayout.CENTER);
        return pnlInKhamBenhPhieuKhamVaoVienThanhBen;
    }

    // Dựng nổi bật thanh công cụ
    private JPanel buildTopToolbar() {
        JPanel pnlInKhamBenhPhieuKhamVaoVienKhung = new JPanel(new BorderLayout(10, 0));
        pnlInKhamBenhPhieuKhamVaoVienKhung.setBackground(new Color(245, 247, 250));
        pnlInKhamBenhPhieuKhamVaoVienKhung.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 208, 220)),
                new EmptyBorder(6, 12, 6, 14)));

        JPanel pnlInKhamBenhPhieuKhamVaoVienTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pnlInKhamBenhPhieuKhamVaoVienTrai.setOpaque(false);

        JButton btnInKhamBenhPhieuKhamVaoVienInTaiLieu = new JButton("In Tài Liệu");
        btnInKhamBenhPhieuKhamVaoVienInTaiLieu.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhPhieuKhamVaoVienInTaiLieu.setBackground(Color.WHITE);
        btnInKhamBenhPhieuKhamVaoVienInTaiLieu.setFocusPainted(false);
        btnInKhamBenhPhieuKhamVaoVienInTaiLieu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhPhieuKhamVaoVienInTaiLieu.setBorder(new CompoundBorder(new LineBorder(new Color(180, 190, 205), 1), new EmptyBorder(6, 12, 6, 12)));
        btnInKhamBenhPhieuKhamVaoVienInTaiLieu.addActionListener(e -> inPhieuKhamVaoVien());

        pnlInKhamBenhPhieuKhamVaoVienTrai.add(btnInKhamBenhPhieuKhamVaoVienInTaiLieu);

        JPanel pnlInKhamBenhPhieuKhamVaoVienPhai = new JPanel();
        pnlInKhamBenhPhieuKhamVaoVienPhai.setLayout(new BoxLayout(pnlInKhamBenhPhieuKhamVaoVienPhai, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuKhamVaoVienPhai.setOpaque(false);

        lblInKhamBenhPhieuKhamVaoVienThongTinPhai1 = new JLabel(duLieuThanhVien.patientName() + " | " + duLieuThanhVien.patientCode() + " | " + duLieuThanhVien.ageText() + " tuổi | " + duLieuThanhVien.gender());
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai1.setFont(UngDungPhongChu.THAN_DAM);
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai1.setForeground(new Color(150, 25, 25));
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai1.setAlignmentX(Component.RIGHT_ALIGNMENT);

        lblInKhamBenhPhieuKhamVaoVienThongTinPhai2 = new JLabel("Mã VP : " + duLieuThanhVien.visitId() + " | " + duLieuThanhVien.subjectType());
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai2.setFont(UngDungPhongChu.NHO_DAM);
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai2.setForeground(new Color(150, 25, 25));
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai2.setAlignmentX(Component.RIGHT_ALIGNMENT);

        lblInKhamBenhPhieuKhamVaoVienThongTinPhai3 = new JLabel(duLieuThanhVien.address());
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai3.setFont(UngDungPhongChu.NHO);
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai3.setForeground(new Color(150, 25, 25));
        lblInKhamBenhPhieuKhamVaoVienThongTinPhai3.setAlignmentX(Component.RIGHT_ALIGNMENT);

        pnlInKhamBenhPhieuKhamVaoVienPhai.add(lblInKhamBenhPhieuKhamVaoVienThongTinPhai1);
        pnlInKhamBenhPhieuKhamVaoVienPhai.add(lblInKhamBenhPhieuKhamVaoVienThongTinPhai2);
        pnlInKhamBenhPhieuKhamVaoVienPhai.add(lblInKhamBenhPhieuKhamVaoVienThongTinPhai3);

        pnlInKhamBenhPhieuKhamVaoVienKhung.add(pnlInKhamBenhPhieuKhamVaoVienTrai, BorderLayout.WEST);
        pnlInKhamBenhPhieuKhamVaoVienKhung.add(pnlInKhamBenhPhieuKhamVaoVienPhai, BorderLayout.EAST);
        return pnlInKhamBenhPhieuKhamVaoVienKhung;
    }

    public List<JComponent> getPrintablePages() {
        return List.copyOf(inDuocCacTrang);
    }

    private void inPhieuKhamVaoVien() {
        PhieuInKhungHoTro.printPages(this, inDuocCacTrang, "PhieuKhamBenhVaoVien_" + duLieuThanhVien.patientCode(), () -> true);
    }

    // Tạo thanh bên nút
    private static JButton createSidebarBtn(String text, Color fg) {
        JButton btnInKhamBenhPhieuKhamVaoVienThaoTac = new JButton(text);
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setForeground(fg);
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setBackground(Color.WHITE);
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setFocusPainted(false);
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setPreferredSize(new Dimension(92, 46));
        btnInKhamBenhPhieuKhamVaoVienThaoTac.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        return btnInKhamBenhPhieuKhamVaoVienThaoTac;
    }

    // Lấy giá trị an toàn
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
