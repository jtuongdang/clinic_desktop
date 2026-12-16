package vn.clinicmanagement.desktop.modules.print.examination;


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
public class PhieuKhamVaoVienPrintDesktop extends JPanel {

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

    private final AdmissionFormData data;
    private List<JComponent> printablePages;
    private JLabel lblBannerRight1;
    private JLabel lblBannerRight2;
    private JLabel lblBannerRight3;

    public PhieuKhamVaoVienPrintDesktop(AdmissionFormData data) {
        this.data = data;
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
        String code = bn != null && bn.getMaBenhNhanFormat() != null ? bn.getMaBenhNhanFormat() : safe(fallbackCode);
        String name = bn != null && bn.getHoTen() != null ? bn.getHoTen() : safe(fallbackName);
        LocalDate dob = bn != null ? bn.getNgaySinh() : null;
        String dobDigits = dob != null ? dob.format(DateTimeFormatter.ofPattern("ddMMyyyy")) : "";
        String age = dob != null ? String.valueOf(Math.max(0, LocalDate.now().getYear() - dob.getYear())) : safe(fallbackAge);
        String gender = bn != null && bn.getGioiTinh() != null
                ? ("NAM".equalsIgnoreCase(bn.getGioiTinh().name()) || "M".equalsIgnoreCase(bn.getGioiTinh().name()) ? "Nam" : "Nữ")
                : safe(fallbackGender);
        String address = bn != null && bn.getDiaChi() != null ? bn.getDiaChi() : safe(fallbackAddress);
        String bhyt = "";
        String subject = visit != null && visit.getDoiTuongKham() != null ? visit.getDoiTuongKham().getDescription() : "Viện phí";
        String room = visit != null && visit.getPhongKham() != null && visit.getPhongKham().getTenPhong() != null
                ? visit.getPhongKham().getTenPhong() : (safe(fallbackRoom).isEmpty() ? "PK Khám Bệnh" : fallbackRoom);
        LocalDateTime arr = visit != null && visit.getThoiGianTiepNhan() != null ? visit.getThoiGianTiepNhan() : LocalDateTime.now();
        String arrText = String.format("%02d giờ %02d phút, Ngày %02d tháng %02d năm %d",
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
                code,
                name.toUpperCase(),
                dobDigits,
                age,
                gender,
                bn != null ? safe(bn.getNgheNghiep()) : "",
                bn != null && bn.getDanToc() != null ? bn.getDanToc() : "Kinh",
                bn != null && bn.getQuocTich() != null ? bn.getQuocTich() : "Việt Nam",
                address,
                bn != null ? safe(bn.getNoiLamViec()) : "",
                subject,
                bhyt,
                "",
                bn != null ? safe(bn.getNguoiLienHeTen()) : "",
                visit != null ? String.valueOf(visit.getId()) : "",
                room,
                arrText,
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

        printablePages = PhieuKhamVaoVienTrangIn.pages(data);
        JPanel pages = new JPanel();
        pages.setOpaque(false);
        pages.setLayout(new BoxLayout(pages, BoxLayout.Y_AXIS));
        for (JComponent page : printablePages) {
            page.setAlignmentX(Component.CENTER_ALIGNMENT);
            pages.add(page);
            pages.add(Box.createVerticalStrut(16));
        }
        JScrollPane scroll = PhieuInKhungHoTro.wrapPaperViewport(pages);
        add(scroll, BorderLayout.CENTER);
    }

    // Dựng bên trái thanh bên
    private JPanel buildLeftSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(108, 600));
        sidebar.setBackground(new Color(242, 244, 248));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(200, 208, 220)));

        JLabel lblHeader = new JLabel("Xuất file...", SwingConstants.CENTER);
        lblHeader.setFont(UngDungPhongChu.SMALL_BOLD);
        lblHeader.setBorder(new EmptyBorder(8, 4, 8, 4));
        sidebar.add(lblHeader, BorderLayout.NORTH);

        JPanel btnList = new JPanel(new GridLayout(1, 1, 0, 6));
        btnList.setOpaque(false);
        btnList.setBorder(new EmptyBorder(6, 8, 6, 8));

        JButton btnPdf = createSidebarBtn("PDF", new Color(25, 125, 55));
        btnPdf.addActionListener(e -> PhieuInKhungHoTro.exportPagesAsPdf(
                this, printablePages, "PhieuKhamBenhVaoVien_" + data.patientCode()));
        btnList.add(btnPdf);

        JPanel topWrap = new JPanel(new BorderLayout());
        topWrap.setOpaque(false);
        topWrap.add(btnList, BorderLayout.NORTH);
        sidebar.add(topWrap, BorderLayout.CENTER);
        return sidebar;
    }

    // Dựng nổi bật thanh công cụ
    private JPanel buildTopToolbar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(new Color(245, 247, 250));
        bar.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 208, 220)),
                new EmptyBorder(6, 12, 6, 14)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);

        JButton btnPrint = new JButton("In Tài Liệu");
        btnPrint.setFont(UngDungPhongChu.SMALL_BOLD);
        btnPrint.setBackground(Color.WHITE);
        btnPrint.setFocusPainted(false);
        btnPrint.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPrint.setBorder(new CompoundBorder(new LineBorder(new Color(180, 190, 205), 1), new EmptyBorder(6, 12, 6, 12)));
        btnPrint.addActionListener(e -> printPaper());

        left.add(btnPrint);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setOpaque(false);

        lblBannerRight1 = new JLabel(data.patientName() + " | " + data.patientCode() + " | " + data.ageText() + " tuổi | " + data.gender());
        lblBannerRight1.setFont(UngDungPhongChu.BODY_BOLD);
        lblBannerRight1.setForeground(new Color(150, 25, 25));
        lblBannerRight1.setAlignmentX(Component.RIGHT_ALIGNMENT);

        lblBannerRight2 = new JLabel("Mã VP : " + data.visitId() + " | " + data.subjectType());
        lblBannerRight2.setFont(UngDungPhongChu.SMALL_BOLD);
        lblBannerRight2.setForeground(new Color(150, 25, 25));
        lblBannerRight2.setAlignmentX(Component.RIGHT_ALIGNMENT);

        lblBannerRight3 = new JLabel(data.address());
        lblBannerRight3.setFont(UngDungPhongChu.SMALL);
        lblBannerRight3.setForeground(new Color(150, 25, 25));
        lblBannerRight3.setAlignmentX(Component.RIGHT_ALIGNMENT);

        right.add(lblBannerRight1);
        right.add(lblBannerRight2);
        right.add(lblBannerRight3);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    public List<JComponent> getPrintablePages() {
        return List.copyOf(printablePages);
    }

    private void printPaper() {
        PhieuInKhungHoTro.printPages(this, printablePages, "PhieuKhamBenhVaoVien_" + data.patientCode(), () -> true);
    }

    // Tạo thanh bên nút
    private static JButton createSidebarBtn(String text, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(UngDungPhongChu.SMALL_BOLD);
        btn.setForeground(fg);
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(92, 46));
        btn.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        return btn;
    }

    // Lấy giá trị an toàn
    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
