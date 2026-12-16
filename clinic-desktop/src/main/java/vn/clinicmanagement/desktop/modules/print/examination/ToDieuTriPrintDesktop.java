package vn.clinicmanagement.desktop.modules.print.examination;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.AdminPatientItem;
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
import static vn.clinicmanagement.desktop.modules.print.examination.ToDieuTriBieuTuong.Kind.*;

/** Full-window treatment-document viewer measured from the reference image. */
public class ToDieuTriPrintDesktop extends JPanel {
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
    private final TreatmentSheetData data;
    private final ToDieuTriTrangGiay paperPanel;
    private final JPanel sidebar;
    private final JPanel toolbar;
    private final JPanel sidebarActions;
    private final JScrollPane documentScroll;
    private final JButton btnPdf, btnPrint, btnMenu;
    private double referenceScale = 1;

    public ToDieuTriPrintDesktop(TreatmentSheetData data) {
        this.data = java.util.Objects.requireNonNull(data);
        setLayout(new BorderLayout());setBackground(Color.WHITE);setPreferredSize(new Dimension(1120,740));
        btnPdf = button("PDF",PDF,true);
        btnPrint = button("In Tài Liệu",PRINT,false);
        btnMenu = button("Tùy chọn",MENU,false);
        btnPrint.addActionListener(e -> printPaper());btnPdf.addActionListener(e -> printPaper());
        btnPdf.setToolTipText("Mở hộp thoại in; chọn lưu PDF nếu hệ thống hỗ trợ.");
        sidebar = new JPanel(new BorderLayout());sidebar.setBackground(new Color(248,250,252));
        sidebar.setPreferredSize(new Dimension(148,0));
        sidebar.setBorder(new MatteBorder(0,0,0,1,new Color(205,213,225)));
        JPanel left = new JPanel();left.setLayout(new BoxLayout(left,BoxLayout.Y_AXIS));left.setOpaque(false);
        left.setBorder(new EmptyBorder(12,12,12,12));
        sidebarActions = left;
        JLabel lblExport = label("Xuất file...",UngDungPhongChu.BODY_BOLD);
        lblExport.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnPdf.setAlignmentX(Component.LEFT_ALIGNMENT);btnPdf.setMaximumSize(new Dimension(124,62));btnPdf.setPreferredSize(new Dimension(124,62));
        btnMenu.setAlignmentX(Component.LEFT_ALIGNMENT);btnMenu.setMaximumSize(new Dimension(124,46));btnMenu.setPreferredSize(new Dimension(124,46));
        left.add(lblExport);left.add(Box.createVerticalStrut(10));left.add(btnPdf);left.add(Box.createVerticalStrut(10));left.add(btnMenu);
        sidebar.add(left,BorderLayout.NORTH);
        add(sidebar,BorderLayout.WEST);
        toolbar=buildToolbar();
        paperPanel=new ToDieuTriTrangGiay(data);
        JPanel holder=new JPanel(null) {
            @Override public Dimension getPreferredSize() { Dimension paper=paperPanel.getPreferredSize();return new Dimension(paper.width+24,paper.height+24); }
            @Override public void doLayout() {
                Dimension paper=paperPanel.getPreferredSize();paperPanel.setBounds(Math.max(0,(getWidth()-paper.width)/2),0,paper.width,paper.height);
            }
        };
        holder.setBackground(new Color(83,83,83));holder.add(paperPanel);
        documentScroll=new JScrollPane(holder);documentScroll.setBorder(null);
        documentScroll.getViewport().setBackground(new Color(83,83,83));
        documentScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        documentScroll.getVerticalScrollBar().setUnitIncrement(24);
        JPanel workspace=new JPanel(new BorderLayout());workspace.add(toolbar,BorderLayout.NORTH);workspace.add(documentScroll,BorderLayout.CENTER);
        add(workspace,BorderLayout.CENTER);
        JPopupMenu menu=new JPopupMenu();JMenuItem print=new JMenuItem("In tài liệu");print.addActionListener(e -> printPaper());menu.add(print);
        JMenuItem close=new JMenuItem("Đóng");close.addActionListener(e -> {Window window=SwingUtilities.getWindowAncestor(this);if(window instanceof ToDieuTriPrintHopThoai)window.dispose();});menu.add(close);
        btnMenu.addActionListener(e -> menu.show(btnMenu,0,btnMenu.getHeight()));
    }
    // Tạo từ lượt khám
    public static TreatmentSheetData fromVisit(LuotKham visit, AdminPatientItem fallback) {
        BenhNhan bn = visit != null ? visit.getBenhNhan() : null;
        String code = bn != null && bn.getMaBenhNhanFormat() != null ? bn.getMaBenhNhanFormat()
                : (fallback != null ? safe(fallback.code) : "");
        String name = bn != null && bn.getHoTen() != null ? bn.getHoTen()
                : (fallback != null ? safe(fallback.name) : "");
        LocalDate dob = bn != null ? bn.getNgaySinh() : null;
        String age = dob != null ? String.valueOf(Math.max(0, LocalDate.now().getYear() - dob.getYear()))
                : (fallback != null ? safe(fallback.queueAge) : "");
        String gender = bn != null && bn.getGioiTinh() != null
                ? ("NAM".equalsIgnoreCase(bn.getGioiTinh().name()) || "M".equalsIgnoreCase(bn.getGioiTinh().name()) ? "Nam" : "Nữ")
                : (fallback != null ? safe(fallback.gender) : "");
        String address = bn != null && bn.getDiaChi() != null ? bn.getDiaChi()
                : (fallback != null ? safe(fallback.bannerAddress) : "");
        String subject = visit != null && visit.getDoiTuongKham() != null ? visit.getDoiTuongKham().getDescription()
                : (fallback != null ? safe(fallback.requestType) : "Viện phí");
        String dept = visit != null && visit.getKhoa() != null && visit.getKhoa().getTenKhoa() != null
                ? visit.getKhoa().getTenKhoa()
                : (fallback != null && fallback.departmentName != null && !fallback.departmentName.isBlank()
                ? fallback.departmentName : "Khoa khám bệnh");
        String room = visit != null && visit.getPhongKham() != null && visit.getPhongKham().getTenPhong() != null
                ? visit.getPhongKham().getTenPhong()
                : (fallback != null ? safe(fallback.clinicRoomName) : "");

        String diag = fallback != null ? safe(fallback.diagnosis) : "";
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
        List<String> supplies = new ArrayList<>();
        if (visit != null && visit.getDonThuocs() != null) {
            for (DonThuoc dt : visit.getDonThuocs()) {
                if (dt == null || dt.isDeleted() || dt.getTrangThai() == vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc.HUY || dt.getChiTietDonThuocs() == null) continue;
                for (ChiTietDonThuoc ct : dt.getChiTietDonThuocs()) {
                    if (ct == null || ct.isDeleted()) continue;
                    String itemName = ct.getItem() != null && ct.getItem().getTenItem() != null
                            ? ct.getItem().getTenItem() : ("Thuốc #" + ct.getMaItem());
                    String qty = ct.getSoLuongKe() != null ? ct.getSoLuongKe().stripTrailingZeros().toPlainString() : "1";
                    String route = ct.getDuongDung() != null && !ct.getDuongDung().isBlank() ? ", " + ct.getDuongDung() : "";
                    String dose = ct.getLieuDung() != null && !ct.getLieuDung().isBlank() ? ", " + ct.getLieuDung() : "";
                    String line = "- " + itemName + " x " + qty + route + dose;
                    if (ct.getItem() != null && ct.getItem().getLoaiItem() == vn.clinicmanagement.domain.common.enums.LoaiMatHang.VAT_TU) supplies.add("- " + itemName + " x " + qty);
                    else meds.add(line);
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

        LocalDateTime examTime = visit != null && visit.getThoiGianTiepNhan() != null
                ? visit.getThoiGianTiepNhan() : LocalDateTime.now();
        String doc = NguoiDungPhien.getInstance().getUsername();
        if (doc == null || doc.isBlank()) doc = fallback != null ? safe(fallback.doctor) : "Bác sĩ khám";

        return new TreatmentSheetData(
                "",
                visit != null ? String.valueOf(visit.getId()) : (fallback != null ? String.valueOf(fallback.visitId) : ""),
                code,
                name.toUpperCase(),
                age,
                gender,
                subject,
                address,
                dept,
                room,
                "",
                diag,
                examTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                visit != null ? safe(visit.getLyDoKham()) : "",
                visit != null ? safe(visit.getQuaTrinhBenhLy()) : "",
                visit != null ? safe(visit.getTienSuBanThan()) : "",
                visit != null ? safe(visit.getTienSuGiaDinh()) : "",
                visit != null ? safe(visit.getHuongDieuTri()) : "",
                meds,
                supplies,
                cls,
                doc,
                dob != null ? String.valueOf(dob.getYear()) : fallback != null ? safe(fallback.birthYear) : "",
                fallback != null ? safe(fallback.bhytNumber) : "",
                fallback != null ? fallback.bhytRate : 0,
                ""
        );
    }


    // Dựng thanh công cụ chuẩn đồng bộ kích thước hệ thống
    private JPanel buildToolbar() {
        JPanel bar=new JPanel(new BorderLayout(12,0));bar.setOpaque(true);bar.setBackground(new Color(248,250,252));
        bar.setPreferredSize(new Dimension(0,62));
        bar.setBorder(new CompoundBorder(new MatteBorder(0,0,1,0,new Color(205,213,225)),new EmptyBorder(4,8,4,8)));

        btnPrint.setPreferredSize(new Dimension(88,50));
        JPanel leftBox=new JPanel(new FlowLayout(FlowLayout.LEFT,2,0));leftBox.setOpaque(false);
        leftBox.setBorder(new MatteBorder(0,0,0,1,new Color(210,218,228)));
        leftBox.add(btnPrint);
        bar.add(leftBox,BorderLayout.WEST);

        String year=data.birthYear().isBlank()?"":data.birthYear()+" ";
        JLabel patient=right(data.patientName()+" | "+data.patientCode()+" | "+year+"("+data.ageText()+" tuổi) | "+data.gender(),true);
        JLabel insurance=right("Mã VP : "+data.visitId()+" | "+(data.insuranceNumber().isBlank()?data.subjectType():data.insuranceNumber())
                +(data.insuranceRemaining().isBlank()?"":" | "+data.insuranceRemaining()),false);
        JPanel infoBox=new JPanel(new GridLayout(3,1,0,1));infoBox.setOpaque(false);
        infoBox.add(patient);infoBox.add(insurance);infoBox.add(right(data.address(),false));

        JPanel badge=new JPanel(new GridLayout(2,1));badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(82,50));
        badge.setBorder(new CompoundBorder(new MatteBorder(0,1,0,0,new Color(210,218,228)),new EmptyBorder(0,8,0,4)));
        boolean bhyt=data.subjectType().toUpperCase(java.util.Locale.ROOT).contains("BHYT")||data.insuranceRate()>0;
        JLabel type=label(bhyt?"BHYT":"Viện phí",UngDungPhongChu.BODY_BOLD);type.setForeground(new Color(200,0,0));type.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel rate=label(bhyt&&data.insuranceRate()>0?data.insuranceRate()+"%":"",UngDungPhongChu.BODY_BOLD);rate.setForeground(new Color(29,78,216));rate.setHorizontalAlignment(SwingConstants.CENTER);
        badge.add(type);badge.add(rate);

        JPanel rightBox=new JPanel(new BorderLayout(8,0));rightBox.setOpaque(false);
        rightBox.add(infoBox,BorderLayout.CENTER);rightBox.add(badge,BorderLayout.EAST);
        bar.add(rightBox,BorderLayout.EAST);
        return bar;
    }
    @Override public void doLayout() {
        int availableW = Math.max(400, getWidth() - 148 - 36);
        double paperScale = Math.min(1.0, Math.max(0.55, availableW / (double) ToDieuTriTrangGiay.WIDTH));
        paperPanel.setDisplayScale(paperScale);
        super.doLayout();
    }
    // Xử lý px
    private int px(int value) { return Math.max(1,(int)Math.round(value*referenceScale)); }
    // In paper
    private void printPaper() {
        if(GraphicsEnvironment.isHeadless())return;
        PrinterJob job=PrinterJob.getPrinterJob();job.setJobName("ToDieuTri_"+data.patientCode());
        job.setPrintable((graphics,format,index) -> {
            if(index>0)return Printable.NO_SUCH_PAGE;
            Graphics2D g=(Graphics2D)graphics.create();g.translate(format.getImageableX(),format.getImageableY());
            double scale=Math.min(format.getImageableWidth()/paperPanel.getWidth(),format.getImageableHeight()/paperPanel.getHeight());
            g.scale(scale,scale);paperPanel.printAll(g);g.dispose();return Printable.PAGE_EXISTS;
        });
        if(job.printDialog())try{job.print();}catch(PrinterException ex){JOptionPane.showMessageDialog(this,"Không thể in tờ điều trị.","Lỗi in",JOptionPane.ERROR_MESSAGE);}
    }
    // Tạo nút
    private static JButton button(String text,ToDieuTriBieuTuong.Kind kind,boolean bordered) {
        JButton b=new JButton(text,new ToDieuTriBieuTuong(kind,24));
        b.putClientProperty("treatment.kind",kind);b.setFont(bordered?UngDungPhongChu.BODY_BOLD:UngDungPhongChu.SMALL);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);b.setHorizontalTextPosition(SwingConstants.CENTER);b.setIconTextGap(3);
        b.setFocusPainted(false);b.setContentAreaFilled(bordered);b.setBackground(new Color(247,249,252));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(bordered?new LineBorder(new Color(37,99,235)):new EmptyBorder(2,4,2,4));return b;
    }
    // Tạo nhãn
    private static JLabel label(String text,Font font) { JLabel label=new JLabel(text);label.setFont(font);return label; }
    // Xử lý bên phải
    private static JLabel right(String text,boolean bold) {
        JLabel label=label(text,bold?UngDungPhongChu.BODY_BOLD:UngDungPhongChu.SMALL);
        label.setForeground(new Color(145,0,0));label.setHorizontalAlignment(SwingConstants.RIGHT);return label;
    }
    // Xử lý scale fonts
    private static void scaleFonts(Component c,double scale) {
        if(c instanceof JComponent jc) {
            Font font=(Font)jc.getClientProperty("treatment.font");
            if(font==null&&jc.getFont()!=null){font=jc.getFont();jc.putClientProperty("treatment.font",font);}
            if(font!=null)jc.setFont(font.deriveFont((float)(font.getSize2D()*scale)));
        }
        if(c instanceof Container container)for(Component child:container.getComponents())scaleFonts(child,scale);
    }
    // Lấy giá trị an toàn
    private static String safe(String text) { return text==null?"":text.trim(); }
    private static final class ReferencePanel extends JPanel {
        private final int referenceWidth,referenceHeight;
        private final Map<Component,Rectangle> positions=new LinkedHashMap<>();
        ReferencePanel(int w,int h){super(null);referenceWidth=w;referenceHeight=h;setOpaque(false);}
        // Đặt vị trí
        void place(Component c,int x,int y,int w,int h){positions.put(c,new Rectangle(x,y,w,h));add(c);}
        @Override public void doLayout(){double sx=getWidth()/(double)referenceWidth,sy=getHeight()/(double)referenceHeight;
            positions.forEach((c,r)->c.setBounds((int)Math.round(r.x*sx),(int)Math.round(r.y*sy),(int)Math.round(r.width*sx),(int)Math.round(r.height*sy)));}
    }
    // Lấy paper khung
    public JPanel getPaperPanel(){return paperPanel;}
}
