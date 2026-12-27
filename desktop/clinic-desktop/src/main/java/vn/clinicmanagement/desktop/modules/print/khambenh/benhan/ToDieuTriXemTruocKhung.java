package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong;


import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.domain.examination.ChanDoan;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.print.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import static vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong.Kind.*;

/** Full-window treatment-document viewer measured from the reference image. */
public class ToDieuTriXemTruocKhung extends JPanel {
    public record TreatmentSheetData(
            String sheetNumber, String visitId, String patientCode, String patientName,
            String ageText, String gender, String subjectType, String address,
            String departmentName, String roomName, String bedName, String diagnosisText,
            String examDate, String reasonText, String diseaseProgress, String personalHistory,
            String familyHistory, String treatmentMethod, List<String> medicationLines,
            List<String> supplyLines, List<String> clsLines, String doctorName,
            String birthYear, String insuranceNumber, int insuranceRate, String insuranceRemaining) {
        public TreatmentSheetData(String sheetNumber, String visitId, String patientCode, String patientName,
                String ageText, String gender, String subjectType, String address,
                String departmentName, String roomName, String bedName, String diagnosisText,
                String examDate, String reasonText, String diseaseProgress, String personalHistory,
                String familyHistory, String treatmentMethod, List<String> medicationLines,
                List<String> supplyLines, List<String> clsLines, String doctorName) {
            this(sheetNumber,visitId,patientCode,patientName,ageText,gender,subjectType,address,
                    departmentName,roomName,bedName,diagnosisText,examDate,reasonText,diseaseProgress,
                    personalHistory,familyHistory,treatmentMethod,medicationLines,supplyLines,clsLines,
                    doctorName,"","",0,"");
        }
        public TreatmentSheetData {
            sheetNumber = safe(sheetNumber);
            visitId = safe(visitId);
            patientCode = safe(patientCode);
            patientName = safe(patientName);
            ageText = safe(ageText);
            gender = safe(gender);
            subjectType = safe(subjectType);
            address = safe(address);
            departmentName = safe(departmentName);
            roomName = safe(roomName);
            bedName = safe(bedName);
            diagnosisText = safe(diagnosisText);
            examDate = safe(examDate);
            reasonText = safe(reasonText);
            diseaseProgress = safe(diseaseProgress);
            personalHistory = safe(personalHistory);
            familyHistory = safe(familyHistory);
            treatmentMethod = safe(treatmentMethod);
            doctorName = safe(doctorName);
            birthYear = safe(birthYear);
            insuranceNumber = safe(insuranceNumber);
            insuranceRemaining = safe(insuranceRemaining);

            medicationLines = medicationLines == null ? List.of() : List.copyOf(medicationLines);
            supplyLines = supplyLines == null ? List.of() : List.copyOf(supplyLines);
            clsLines = clsLines == null ? List.of() : List.copyOf(clsLines);
        }
    }
    private final TreatmentSheetData duLieuThanhVien;
    private final ToDieuTriTrangIn cmpInKhamBenhDenDieuTriXemGiay;
    private final JPanel pnlInKhamBenhDenDieuTriXemBen;
    private final JPanel pnlInKhamBenhDenDieuTriXemCongCu;
    private final JPanel pnlInKhamBenhDenDieuTriXemBenHanhDong;
    private final JScrollPane scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon;
    private final JButton btnInKhamBenhDenDieuTriXemPDF, btnInKhamBenhDenDieuTriXemIn, btnInKhamBenhDenDieuTriXemTrinhDon;
    private double thamChieuTyLe = 1;

    public ToDieuTriXemTruocKhung(TreatmentSheetData data) {
        this.duLieuThanhVien = java.util.Objects.requireNonNull(data);
        setLayout(new BorderLayout());setBackground(Color.WHITE);setPreferredSize(new Dimension(1120,740));
        btnInKhamBenhDenDieuTriXemPDF = button("PDF",PDF,true);
        btnInKhamBenhDenDieuTriXemIn = button("In Tài Liệu",PRINT,false);
        btnInKhamBenhDenDieuTriXemTrinhDon = button("Tùy chọn",MENU,false);
        btnInKhamBenhDenDieuTriXemIn.addActionListener(e -> printToDieuTri());btnInKhamBenhDenDieuTriXemPDF.addActionListener(e -> issuePdfToDieuTri());
        btnInKhamBenhDenDieuTriXemPDF.setToolTipText("Mở hộp thoại in; chọn lưu PDF nếu hệ thống hỗ trợ.");
        pnlInKhamBenhDenDieuTriXemBen = new JPanel(new BorderLayout());pnlInKhamBenhDenDieuTriXemBen.setBackground(new Color(248,250,252));
        pnlInKhamBenhDenDieuTriXemBen.setPreferredSize(new Dimension(148,0));
        pnlInKhamBenhDenDieuTriXemBen.setBorder(new MatteBorder(0,0,0,1,new Color(205,213,225)));
        JPanel pnlInKhamBenhDenDieuTriXemTrai = new JPanel();pnlInKhamBenhDenDieuTriXemTrai.setLayout(new BoxLayout(pnlInKhamBenhDenDieuTriXemTrai,BoxLayout.Y_AXIS));pnlInKhamBenhDenDieuTriXemTrai.setOpaque(false);
        pnlInKhamBenhDenDieuTriXemTrai.setBorder(new EmptyBorder(12,12,12,12));
        pnlInKhamBenhDenDieuTriXemBenHanhDong = pnlInKhamBenhDenDieuTriXemTrai;
        JLabel lblInKhamBenhDenDieuTriXemXuatFile = label("Xuất file...",UngDungPhongChu.THAN_DAM);
        lblInKhamBenhDenDieuTriXemXuatFile.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnInKhamBenhDenDieuTriXemPDF.setAlignmentX(Component.LEFT_ALIGNMENT);btnInKhamBenhDenDieuTriXemPDF.setMaximumSize(new Dimension(124,62));btnInKhamBenhDenDieuTriXemPDF.setPreferredSize(new Dimension(124,62));
        btnInKhamBenhDenDieuTriXemTrinhDon.setAlignmentX(Component.LEFT_ALIGNMENT);btnInKhamBenhDenDieuTriXemTrinhDon.setMaximumSize(new Dimension(124,46));btnInKhamBenhDenDieuTriXemTrinhDon.setPreferredSize(new Dimension(124,46));
        pnlInKhamBenhDenDieuTriXemTrai.add(lblInKhamBenhDenDieuTriXemXuatFile);pnlInKhamBenhDenDieuTriXemTrai.add(Box.createVerticalStrut(10));pnlInKhamBenhDenDieuTriXemTrai.add(btnInKhamBenhDenDieuTriXemPDF);pnlInKhamBenhDenDieuTriXemTrai.add(Box.createVerticalStrut(10));pnlInKhamBenhDenDieuTriXemTrai.add(btnInKhamBenhDenDieuTriXemTrinhDon);
        pnlInKhamBenhDenDieuTriXemBen.add(pnlInKhamBenhDenDieuTriXemTrai,BorderLayout.NORTH);
        add(pnlInKhamBenhDenDieuTriXemBen,BorderLayout.WEST);
        pnlInKhamBenhDenDieuTriXemCongCu=buildToolbar();
        cmpInKhamBenhDenDieuTriXemGiay=new ToDieuTriTrangIn(data);
        JPanel pnlInKhamBenhDenDieuTriXemBoNoiDung=new JPanel(null) {
            @Override public Dimension getPreferredSize() { Dimension giay=cmpInKhamBenhDenDieuTriXemGiay.getPreferredSize();return new Dimension(giay.width+24,giay.height+24); }
            @Override public void doLayout() {
                Dimension giay=cmpInKhamBenhDenDieuTriXemGiay.getPreferredSize();cmpInKhamBenhDenDieuTriXemGiay.setBounds(Math.max(0,(getWidth()-giay.width)/2),0,giay.width,giay.height);
            }
        };
        pnlInKhamBenhDenDieuTriXemBoNoiDung.setBackground(new Color(83,83,83));pnlInKhamBenhDenDieuTriXemBoNoiDung.add(cmpInKhamBenhDenDieuTriXemGiay);
        scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon=new JScrollPane(pnlInKhamBenhDenDieuTriXemBoNoiDung);scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon.setBorder(null);
        scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon.getViewport().setBackground(new Color(83,83,83));
        scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon.getVerticalScrollBar().setUnitIncrement(24);
        JPanel pnlInKhamBenhDenDieuTriXemWorkspace=new JPanel(new BorderLayout());pnlInKhamBenhDenDieuTriXemWorkspace.add(pnlInKhamBenhDenDieuTriXemCongCu,BorderLayout.NORTH);pnlInKhamBenhDenDieuTriXemWorkspace.add(scrInKhamBenhDenDieuTriXemTaiLieuKhungCuon,BorderLayout.CENTER);
        add(pnlInKhamBenhDenDieuTriXemWorkspace,BorderLayout.CENTER);
        JPopupMenu pumInKhamBenhDenDieuTriXemTrinhDon=new JPopupMenu();JMenuItem mniInKhamBenhDenDieuTriXemInTaiLieu=new JMenuItem("In tài liệu");mniInKhamBenhDenDieuTriXemInTaiLieu.addActionListener(e -> printToDieuTri());pumInKhamBenhDenDieuTriXemTrinhDon.add(mniInKhamBenhDenDieuTriXemInTaiLieu);
        JMenuItem mniInKhamBenhDenDieuTriXemDong=new JMenuItem("Đóng");mniInKhamBenhDenDieuTriXemDong.addActionListener(e -> {Window cuaSo=SwingUtilities.getWindowAncestor(this);if(cuaSo instanceof ToDieuTriInHopThoai)cuaSo.dispose();});pumInKhamBenhDenDieuTriXemTrinhDon.add(mniInKhamBenhDenDieuTriXemDong);
        btnInKhamBenhDenDieuTriXemTrinhDon.addActionListener(e -> pumInKhamBenhDenDieuTriXemTrinhDon.show(btnInKhamBenhDenDieuTriXemTrinhDon,0,btnInKhamBenhDenDieuTriXemTrinhDon.getHeight()));
    }
    // Tạo từ lượt khám
    public static TreatmentSheetData fromVisit(LuotKham visit, AdminPatientItem fallback) {
        BenhNhan bn = visit != null ? visit.getBenhNhan() : null;
        String ma = bn != null && bn.getMaBenhNhanFormat() != null ? bn.getMaBenhNhanFormat()
                : (fallback != null ? safe(fallback.maThanhVien) : "");
        String ten = bn != null && bn.getHoTen() != null ? bn.getHoTen()
                : (fallback != null ? safe(fallback.tenThanhVien) : "");
        LocalDate ngaySinh = bn != null ? bn.getNgaySinh() : null;
        String tuoi = ngaySinh != null ? String.valueOf(Math.max(0, LocalDate.now().getYear() - ngaySinh.getYear()))
                : (fallback != null ? safe(fallback.hangDoiTuoi) : "");
        String gioiTinh = bn != null && bn.getGioiTinh() != null
                ? ("NAM".equalsIgnoreCase(bn.getGioiTinh().name()) || "M".equalsIgnoreCase(bn.getGioiTinh().name()) ? "Nam" : "Nữ")
                : (fallback != null ? safe(fallback.gioiTinhThanhVien) : "");
        String diaChi = bn != null && bn.getDiaChi() != null ? bn.getDiaChi()
                : (fallback != null ? safe(fallback.bangThongBaoDiaChi) : "");
        String doiTuong = visit != null && visit.getDoiTuongKham() != null ? visit.getDoiTuongKham().getDescription()
                : (fallback != null ? safe(fallback.loaiYeuCauThanhVien) : "Viện phí");
        String dept = visit != null && visit.getKhoa() != null && visit.getKhoa().getTenKhoa() != null
                ? visit.getKhoa().getTenKhoa()
                : (fallback != null && fallback.tenKhoaThanhVien != null && !fallback.tenKhoaThanhVien.isBlank()
                ? fallback.tenKhoaThanhVien : "Khoa khám bệnh");
        String phong = visit != null && visit.getPhongKham() != null && visit.getPhongKham().getTenPhong() != null
                ? visit.getPhongKham().getTenPhong()
                : (fallback != null ? safe(fallback.phongKhamTenPhong) : "");

        String diag = fallback != null ? safe(fallback.chanDoanThanhVien) : "";
        if (visit != null && visit.getChanDoans() != null) {
            for (ChanDoan cd : visit.getChanDoans()) {
                if (cd != null && !cd.isDeleted() && cd.isLaChinh()) {
                    String icd = cd.getIcd() != null && cd.getIcd().getMaICD() != null ? cd.getIcd().getMaICD() + " - " : "";
                    diag = icd + safe(cd.getChanDoanText());
                    break;
                }
            }
        }

        List<String> meds = new ArrayList<>();
        List<String> vatTu = new ArrayList<>();
        if (visit != null && visit.getDonThuocs() != null) {
            for (DonThuoc dt : visit.getDonThuocs()) {
                if (dt == null || dt.isDeleted() || dt.getTrangThai() == vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc.HUY || dt.getChiTietDonThuocs() == null) continue;
                for (ChiTietDonThuoc ct : dt.getChiTietDonThuocs()) {
                    if (ct == null || ct.isDeleted()) continue;
                    String tenMatHang = ct.getItem() != null && ct.getItem().getTenItem() != null
                            ? ct.getItem().getTenItem() : ("Thuốc #" + ct.getMaItem());
                    String qty = ct.getSoLuongKe() != null ? ct.getSoLuongKe().stripTrailingZeros().toPlainString() : "1";
                    String tuyen = ct.getDuongDung() != null && !ct.getDuongDung().isBlank() ? ", " + ct.getDuongDung() : "";
                    String lieuDung = ct.getLieuDung() != null && !ct.getLieuDung().isBlank() ? ", " + ct.getLieuDung() : "";
                    String dongChiTiet = "- " + tenMatHang + " x " + qty + tuyen + lieuDung;
                    if (ct.getItem() != null && ct.getItem().getLoaiItem() == vn.clinicmanagement.domain.common.enums.LoaiMatHang.VAT_TU) vatTu.add("- " + tenMatHang + " x " + qty);
                    else meds.add(dongChiTiet);
                }
            }
        }

        List<String> cls = new ArrayList<>();
        if (visit != null && visit.getChiDinhDichVus() != null) {
            for (ChiDinhDichVu cd : visit.getChiDinhDichVus()) {
                if (cd == null || cd.isDeleted() || cd.getTrangThai() == vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu.DA_HUY) continue;
                if (cd.getDanhMucDichVu() != null && cd.getDanhMucDichVu().getTenDichVu() != null) {
                    cls.add("- " + cd.getDanhMucDichVu().getTenDichVu());
                }
            }
        }

        LocalDateTime thoiGianKham = visit != null && visit.getThoiGianTiepNhan() != null
                ? visit.getThoiGianTiepNhan() : LocalDateTime.now();
        String doc = NguoiDungPhien.getInstance().getUsername();
        if (doc == null || doc.isBlank()) doc = fallback != null ? safe(fallback.bacSiThanhVien) : "Bác sĩ khám";

        return new TreatmentSheetData(
                "",
                visit != null ? String.valueOf(visit.getId()) : (fallback != null ? String.valueOf(fallback.maLuotKhamThanhVien) : ""),
                ma,
                ten.toUpperCase(),
                tuoi,
                gioiTinh,
                doiTuong,
                diaChi,
                dept,
                phong,
                "",
                diag,
                thoiGianKham.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                visit != null ? safe(visit.getLyDoKham()) : "",
                visit != null ? safe(visit.getQuaTrinhBenhLy()) : "",
                visit != null ? safe(visit.getTienSuBanThan()) : "",
                visit != null ? safe(visit.getTienSuGiaDinh()) : "",
                visit != null ? safe(visit.getHuongDieuTri()) : "",
                meds,
                vatTu,
                cls,
                doc,
                ngaySinh != null ? String.valueOf(ngaySinh.getYear()) : fallback != null ? safe(fallback.namSinhThanhVien) : "",
                fallback != null ? safe(fallback.soBhytThanhVien) : "",
                fallback != null ? fallback.tyLeBhytThanhVien : 0,
                ""
        );
    }


    // Dựng thanh công cụ chuẩn đồng bộ kích thước hệ thống
    private JPanel buildToolbar() {
        JPanel pnlInKhamBenhDenDieuTriXemKhung=new JPanel(new BorderLayout(12,0));pnlInKhamBenhDenDieuTriXemKhung.setOpaque(true);pnlInKhamBenhDenDieuTriXemKhung.setBackground(new Color(248,250,252));
        pnlInKhamBenhDenDieuTriXemKhung.setPreferredSize(new Dimension(0,62));
        pnlInKhamBenhDenDieuTriXemKhung.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,new Color(205,213,225)),new EmptyBorder(4,8,4,8)));

        btnInKhamBenhDenDieuTriXemIn.setPreferredSize(new Dimension(88,50));
        JPanel pnlInKhamBenhDenDieuTriXemTraiHop=new JPanel(new FlowLayout(FlowLayout.LEFT,2,0));pnlInKhamBenhDenDieuTriXemTraiHop.setOpaque(false);
        pnlInKhamBenhDenDieuTriXemTraiHop.setBorder(new MatteBorder(0,0,0,1,new Color(210,218,228)));
        pnlInKhamBenhDenDieuTriXemTraiHop.add(btnInKhamBenhDenDieuTriXemIn);
        pnlInKhamBenhDenDieuTriXemKhung.add(pnlInKhamBenhDenDieuTriXemTraiHop,BorderLayout.WEST);

        String nam=duLieuThanhVien.birthYear().isBlank()?"":duLieuThanhVien.birthYear()+" ";
        JLabel lblInKhamBenhDenDieuTriXemBenhNhan=right(duLieuThanhVien.patientName()+" | "+duLieuThanhVien.patientCode()+" | "+nam+"("+duLieuThanhVien.ageText()+" tuổi) | "+duLieuThanhVien.gender(),true);
        JLabel lblInKhamBenhDenDieuTriXemMa=right("Mã VP : "+duLieuThanhVien.visitId()+" | "+(duLieuThanhVien.insuranceNumber().isBlank()?duLieuThanhVien.subjectType():duLieuThanhVien.insuranceNumber())
                +(duLieuThanhVien.insuranceRemaining().isBlank()?"":" | "+duLieuThanhVien.insuranceRemaining()),false);
        JPanel pnlInKhamBenhDenDieuTriXemThongTinBox=new JPanel(new GridLayout(3,1,0,1));pnlInKhamBenhDenDieuTriXemThongTinBox.setOpaque(false);
        pnlInKhamBenhDenDieuTriXemThongTinBox.add(lblInKhamBenhDenDieuTriXemBenhNhan);pnlInKhamBenhDenDieuTriXemThongTinBox.add(lblInKhamBenhDenDieuTriXemMa);pnlInKhamBenhDenDieuTriXemThongTinBox.add(right(duLieuThanhVien.address(),false));

        JPanel pnlInKhamBenhDenDieuTriXemHuyHieu=new JPanel(new GridLayout(2,1));pnlInKhamBenhDenDieuTriXemHuyHieu.setOpaque(false);
        pnlInKhamBenhDenDieuTriXemHuyHieu.setPreferredSize(new Dimension(82,50));
        pnlInKhamBenhDenDieuTriXemHuyHieu.setBorder(new CompoundBorder(new MatteBorder(0,1,0,0,new Color(210,218,228)),new EmptyBorder(0,8,0,4)));
        boolean bhyt=duLieuThanhVien.subjectType().toUpperCase(java.util.Locale.ROOT).contains("BHYT")||duLieuThanhVien.insuranceRate()>0;
        JLabel lblInKhamBenhDenDieuTriXemBHYT=label(bhyt?"BHYT":"Viện phí",UngDungPhongChu.THAN_DAM);lblInKhamBenhDenDieuTriXemBHYT.setForeground(new Color(200,0,0));lblInKhamBenhDenDieuTriXemBHYT.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel lblInKhamBenhDenDieuTriXemTyLe=label(bhyt&&duLieuThanhVien.insuranceRate()>0?duLieuThanhVien.insuranceRate()+"%":"",UngDungPhongChu.THAN_DAM);lblInKhamBenhDenDieuTriXemTyLe.setForeground(new Color(29,78,216));lblInKhamBenhDenDieuTriXemTyLe.setHorizontalAlignment(SwingConstants.CENTER);
        pnlInKhamBenhDenDieuTriXemHuyHieu.add(lblInKhamBenhDenDieuTriXemBHYT);pnlInKhamBenhDenDieuTriXemHuyHieu.add(lblInKhamBenhDenDieuTriXemTyLe);

        JPanel pnlInKhamBenhDenDieuTriXemPhaiHop=new JPanel(new BorderLayout(8,0));pnlInKhamBenhDenDieuTriXemPhaiHop.setOpaque(false);
        pnlInKhamBenhDenDieuTriXemPhaiHop.add(pnlInKhamBenhDenDieuTriXemThongTinBox,BorderLayout.CENTER);pnlInKhamBenhDenDieuTriXemPhaiHop.add(pnlInKhamBenhDenDieuTriXemHuyHieu,BorderLayout.EAST);
        pnlInKhamBenhDenDieuTriXemKhung.add(pnlInKhamBenhDenDieuTriXemPhaiHop,BorderLayout.EAST);
        return pnlInKhamBenhDenDieuTriXemKhung;
    }
    @Override public void doLayout() {
        int khaDungChieuRong = Math.max(400, getWidth() - 148 - 36);
        double giayTyLe = Math.min(1.0, Math.max(0.55, khaDungChieuRong / (double) ToDieuTriTrangIn.CHIEU_RONG_THANH_VIEN));
        cmpInKhamBenhDenDieuTriXemGiay.setDisplayScale(giayTyLe);
        super.doLayout();
    }
    // Xử lý px
    private int px(int value) { return Math.max(1,(int)Math.round(value*thamChieuTyLe)); }
    private void issuePdfToDieuTri() {
        PhieuInUi.exportComponentAsPdf(this, cmpInKhamBenhDenDieuTriXemGiay,
                "ToDieuTri_" + duLieuThanhVien.patientCode());
    }

    /** Trả về Printable chuẩn cho KhungXemTruocInChuan. */
    public Printable toPrintable() {
        cmpInKhamBenhDenDieuTriXemGiay.setDisplayScale(1.0);
        return vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.componentsPrintable(
                List.of(cmpInKhamBenhDenDieuTriXemGiay));
    }

    // In paper
    private void printToDieuTri() {
        if(GraphicsEnvironment.isHeadless())return;
        PrinterJob congViec=PrinterJob.getPrinterJob();congViec.setJobName("ToDieuTri_"+duLieuThanhVien.patientCode());
        congViec.setPrintable((graphics,format,index) -> {
            if(index>0)return Printable.NO_SUCH_PAGE;
            Graphics2D g=(Graphics2D)graphics.create();g.translate(format.getImageableX(),format.getImageableY());
            double tyLe2=Math.min(format.getImageableWidth()/cmpInKhamBenhDenDieuTriXemGiay.getWidth(),format.getImageableHeight()/cmpInKhamBenhDenDieuTriXemGiay.getHeight());
            g.scale(tyLe2,tyLe2);cmpInKhamBenhDenDieuTriXemGiay.printAll(g);g.dispose();return Printable.PAGE_EXISTS;
        });
        if(congViec.printDialog())try{congViec.print();}catch(PrinterException ex){JOptionPane.showMessageDialog(this,"Không thể in tờ điều trị.","Lỗi in",JOptionPane.ERROR_MESSAGE);}
    }
    // Tạo nút
    private static JButton button(String text,ToDieuTriBieuTuong.Kind kind,boolean bordered) {
        JButton btnInKhamBenhDenDieuTriXemThaoTac=new JButton(text,new ToDieuTriBieuTuong(kind,24));
        btnInKhamBenhDenDieuTriXemThaoTac.putClientProperty("treatment.kind",kind);btnInKhamBenhDenDieuTriXemThaoTac.setFont(bordered?UngDungPhongChu.THAN_DAM:UngDungPhongChu.NHO);
        btnInKhamBenhDenDieuTriXemThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);btnInKhamBenhDenDieuTriXemThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);btnInKhamBenhDenDieuTriXemThaoTac.setIconTextGap(3);
        btnInKhamBenhDenDieuTriXemThaoTac.setFocusPainted(false);btnInKhamBenhDenDieuTriXemThaoTac.setContentAreaFilled(bordered);btnInKhamBenhDenDieuTriXemThaoTac.setBackground(new Color(247,249,252));
        btnInKhamBenhDenDieuTriXemThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnInKhamBenhDenDieuTriXemThaoTac.setBorder(bordered?new LineBorder(new Color(37,99,235)):new EmptyBorder(2,4,2,4));return btnInKhamBenhDenDieuTriXemThaoTac;
    }
    // Tạo nhãn
    private static JLabel label(String text,Font font) { JLabel lblInKhamBenhDenDieuTriXemThongTin2=new JLabel(text);lblInKhamBenhDenDieuTriXemThongTin2.setFont(font);return lblInKhamBenhDenDieuTriXemThongTin2; }
    // Xử lý bên phải
    private static JLabel right(String text,boolean bold) {
        JLabel lblInKhamBenhDenDieuTriXemThongTin=label(text,bold?UngDungPhongChu.THAN_DAM:UngDungPhongChu.NHO);
        lblInKhamBenhDenDieuTriXemThongTin.setForeground(new Color(145,0,0));lblInKhamBenhDenDieuTriXemThongTin.setHorizontalAlignment(SwingConstants.RIGHT);return lblInKhamBenhDenDieuTriXemThongTin;
    }
    // Xử lý scale fonts
    private static void scaleFonts(Component c,double scale) {
        if(c instanceof JComponent cmpInKhamBenhDenDieuTriXemJc) {
            Font kieuChu=(Font)cmpInKhamBenhDenDieuTriXemJc.getClientProperty("treatment.font");
            if(kieuChu==null&&cmpInKhamBenhDenDieuTriXemJc.getFont()!=null){kieuChu=cmpInKhamBenhDenDieuTriXemJc.getFont();cmpInKhamBenhDenDieuTriXemJc.putClientProperty("treatment.font",kieuChu);}
            if(kieuChu!=null)cmpInKhamBenhDenDieuTriXemJc.setFont(kieuChu.deriveFont((float)(kieuChu.getSize2D()*scale)));
        }
        if(c instanceof Container khungChua)for(Component con:khungChua.getComponents())scaleFonts(con,scale);
    }
    // Lấy giá trị an toàn
    private static String safe(String text) { return text==null?"":text.trim(); }
    private static final class ReferencePanel extends JPanel {
        private final int chieuRongThamChieu,chieuCaoThamChieu;
        private final Map<Component,Rectangle> cacViTri=new LinkedHashMap<>();
        ReferencePanel(int w,int h){super(null);chieuRongThamChieu=w;chieuCaoThamChieu=h;setOpaque(false);}
        // Đặt vị trí
        void place(Component c,int x,int y,int w,int h){cacViTri.put(c,new Rectangle(x,y,w,h));add(c);}
        @Override public void doLayout(){double sx=getWidth()/(double)chieuRongThamChieu,sy=getHeight()/(double)chieuCaoThamChieu;
            cacViTri.forEach((c,r)->c.setBounds((int)Math.round(r.x*sx),(int)Math.round(r.y*sy),(int)Math.round(r.width*sx),(int)Math.round(r.height*sy)));}
    }
    // Lấy paper khung
    public JPanel getPaperPanel(){return cmpInKhamBenhDenDieuTriXemGiay;}
}
