package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong;


import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.OrderItem;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;


import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamPdf;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.print.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import static vn.clinicmanagement.desktop.modules.print.khambenh.dungchung.ToDieuTriBieuTuong.Kind.*;

/** CLS document viewer. Coordinates use the 1586 x 964 reference content area. */
public class PhieuChiDinhCanLamSangXemTruocKhung extends JPanel {
    private static final DateTimeFormatter THOI_GIAN_CHI_DINH_TIENG_VIET =
            DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy");

    /** Tạo dữ liệu phiếu chỉ định cận lâm sàng từ thông tin bệnh nhân & danh sách chỉ định thật. */
    public static ClinicalOrderData fromVisitOrders(
            AdminPatientItem patient,
            List<DichVuYeuCauDTO> orders,
            Map<Integer, String> serviceGroupById) {
        String maBenhNhan = patient != null ? safeStr(patient.maThanhVien) : "";
        String tenBenhNhan = patient != null ? safeStr(patient.tenThanhVien) : "";
        String namSinhBenhNhanNam = patient != null ? safeStr(patient.namSinhThanhVien) : "";
        String tuoiBenhNhan = patient != null ? safeStr(patient.hangDoiTuoi) : "";
        String gioiTinhBenhNhan = patient != null ? safeStr(patient.gioiTinhThanhVien) : "";
        String loaiYeuCau = patient != null && !safeStr(patient.loaiYeuCauThanhVien).isEmpty()
                ? patient.loaiYeuCauThanhVien.trim() : "Viện phí";
        boolean coBhyt = loaiYeuCau.toUpperCase(Locale.ROOT).contains("BH")
                || (patient != null && !safeStr(patient.soBhytThanhVien).isEmpty());
        String pBhyt = "";
        if (coBhyt) {
            pBhyt = patient != null && !safeStr(patient.soBhytThanhVien).isEmpty()
                    ? patient.soBhytThanhVien.trim()
                    : (patient != null && patient.tyLeBhytThanhVien > 0 ? "BHYT " + patient.tyLeBhytThanhVien + "%" : loaiYeuCau);
        }
        String diaChiBenhNhan = patient != null
                ? (!safeStr(patient.bangThongBaoDiaChi).isEmpty() ? patient.bangThongBaoDiaChi : safeStr(patient.diaChiThanhVien))
                : "";
        String pDept = patient != null
                ? (!safeStr(patient.phongKhamTenPhong).isEmpty() ? patient.phongKhamTenPhong
                : (!safeStr(patient.tenKhoaThanhVien).isEmpty() ? patient.tenKhoaThanhVien : safeStr(patient.khoaThanhVien)))
                : "";
        String chanDoanBenhNhan = patient != null ? safeStr(patient.chanDoanThanhVien) : "";
        String benhAnBenhNhan = patient != null ? safeStr(patient.maBenhAnBanGhi) : "";
        String hoaDonBenhNhan = patient != null ? safeStr(patient.maHoaDonThanhVien) : "";
        String doiTuongHuyHieu = coBhyt
                ? (patient != null && patient.tyLeBhytThanhVien > 0 ? "BHYT " + patient.tyLeBhytThanhVien + "%" : loaiYeuCau)
                : "Viện phí";

        List<OrderItem> cacPhanTuDaAnhXa = new ArrayList<>();
        LocalDateTime moiNhatDaChiDinhTai = null;
        if (orders != null) {
            for (DichVuYeuCauDTO o : orders) {
                if (o == null || "DA_HUY".equalsIgnoreCase(safeStr(o.trangThai()))) {
                    continue;
                }
                if (isExamFeeType(o.loaiDichVu(), o.maDichVu())) {
                    continue;
                }
                if (o.thoiDiemChiDinh() != null && (moiNhatDaChiDinhTai == null || o.thoiDiemChiDinh().isAfter(moiNhatDaChiDinhTai))) {
                    moiNhatDaChiDinhTai = o.thoiDiemChiDinh();
                }
                String nhomPhu = serviceGroupById != null ? safeStr(serviceGroupById.get(o.idDichVu())) : "";
                String nhanNhom = formatOrderGroupHeader(o.loaiDichVu(), o.maDichVu(), nhomPhu);
                String qty = o.soLuong() != null ? o.soLuong().stripTrailingZeros().toPlainString() : "1";
                String performed = List.of("DA_CO_KET_QUA", "DA_DUYET_KET_QUA").contains(safeStr(o.trangThai()).toUpperCase(Locale.ROOT)) ? "Đã thực hiện" : "";
                String ten = !safeStr(o.tenDichVu()).isEmpty() ? o.tenDichVu() : safeStr(o.maDichVu());
                cacPhanTuDaAnhXa.add(new OrderItem(nhanNhom, ten, qty, "Lần", "",
                        formatOrderGroupHeader(o.loaiDichVu(), o.maDichVu(), ""), nhomPhu, "", "", "", performed));
            }
        }
        String chiDinhThoiGianChuoi = moiNhatDaChiDinhTai == null ? "" : moiNhatDaChiDinhTai.format(THOI_GIAN_CHI_DINH_TIENG_VIET);

        return new ClinicalOrderData(
                maBenhNhan,
                tenBenhNhan,
                namSinhBenhNhanNam,
                tuoiBenhNhan,
                gioiTinhBenhNhan,
                pBhyt,
                "",
                diaChiBenhNhan,
                pDept,
                chanDoanBenhNhan,
                benhAnBenhNhan,
                maBenhNhan,
                hoaDonBenhNhan,
                doiTuongHuyHieu,
                chiDinhThoiGianChuoi,
                cacPhanTuDaAnhXa
        );
    }

    // Kiểm tra xem có phải khám bệnh phí loại
    private static boolean isExamFeeType(String serviceType, String serviceCode) {
        String loaiChuanHoa = safeStr(serviceType).toUpperCase(Locale.ROOT);
        if ("KHAM".equals(loaiChuanHoa) || "KHAM_BENH".equals(loaiChuanHoa)) {
            return true;
        }
        return loaiChuanHoa.isEmpty() && safeStr(serviceCode).toUpperCase(Locale.ROOT).startsWith("DV_KHAM");
    }

    // Định dạng chỉ định nhóm phần đầu
    private static String formatOrderGroupHeader(String serviceType, String serviceCode, String subGroup) {
        String chuanHoa = safeStr(serviceType).toUpperCase(Locale.ROOT);
        String ma = safeStr(serviceCode).toUpperCase(Locale.ROOT);
        String tieuDeKhoa;
        if ("CDHA".equals(chuanHoa) || "CHAN_DOAN_HINH_ANH".equals(chuanHoa) || ma.startsWith("CDHA")) {
            tieuDeKhoa = "PHÒNG CHẨN ĐOÁN HÌNH ẢNH";
        } else if ("DVKHAC".equals(chuanHoa) || "DICH_VU_KY_THUAT".equals(chuanHoa)) {
            tieuDeKhoa = "PHÒNG THỦ THUẬT / KỸ THUẬT";
        } else {
            tieuDeKhoa = "PHÒNG XÉT NGHIỆM";
        }
        return subGroup.isEmpty() ? tieuDeKhoa : tieuDeKhoa + " - " + subGroup;
    }

    // Lấy giá trị an toàn str
    static String safeStr(String s) { return s == null ? "" : s.trim(); }
    private ClinicalOrderData gioiHanDuLieu;
    private PhieuChiDinhCanLamSangTrangIn cmpInKhamBenhPhieuChiDinhCanTaiLieu;
    private JPanel pnlInKhamBenhPhieuChiDinhCanBen, pnlInKhamBenhPhieuChiDinhCanCongCu, pnlInKhamBenhPhieuChiDinhCanHanhDong, pnlInKhamBenhPhieuChiDinhCanBoNoiDung, pnlInKhamBenhPhieuChiDinhCanDuoiVien2;
    private JScrollPane scrInKhamBenhPhieuChiDinhCan;
    private final Map<JButton,ToDieuTriBieuTuong.Kind> cacNutThanhVien = new LinkedHashMap<>();
    private double tyLeThanhVien = 1;

    public PhieuChiDinhCanLamSangXemTruocKhung() { this(null); }
    public PhieuChiDinhCanLamSangXemTruocKhung(ClinicalOrderData data) { bindData(data); }
    // Lấy bound dữ liệu
    public ClinicalOrderData getBoundData() { return gioiHanDuLieu; }
    // Lấy document
    public PhieuChiDinhCanLamSangTrangIn getDocument() { return cmpInKhamBenhPhieuChiDinhCanTaiLieu; }
    // Gắn kết dữ liệu
    public final void bindData(ClinicalOrderData data) {
        gioiHanDuLieu=data;removeAll();cacNutThanhVien.clear();setLayout(new BorderLayout());setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1586,964));
        cmpInKhamBenhPhieuChiDinhCanTaiLieu=new PhieuChiDinhCanLamSangTrangIn(data);
        pnlInKhamBenhPhieuChiDinhCanBen=new JPanel(new BorderLayout());pnlInKhamBenhPhieuChiDinhCanBen.setBackground(new Color(250,250,250));
        pnlInKhamBenhPhieuChiDinhCanBen.setBorder(new MatteBorder(0,0,0,1,new Color(160,160,160)));pnlInKhamBenhPhieuChiDinhCanBen.setName("cls.sidebar");
        ReferencePanel cmpInKhamBenhPhieuChiDinhCanTrai=new ReferencePanel(198,210);pnlInKhamBenhPhieuChiDinhCanHanhDong=cmpInKhamBenhPhieuChiDinhCanTrai;
        cmpInKhamBenhPhieuChiDinhCanTrai.place(label("Xuất file...",UngDungPhongChu.TO_DIEU_TRI_BANG_THONG_BAO),8,14,180,24);
        JButton btnInKhamBenhPhieuChiDinhCanPDF=button("PDF",PDF,true);btnInKhamBenhPhieuChiDinhCanPDF.addActionListener(e->issuePdfPhieuChiDinhCanLamSang());cmpInKhamBenhPhieuChiDinhCanTrai.place(btnInKhamBenhPhieuChiDinhCanPDF,9,45,178,77);
        JButton btnInKhamBenhPhieuChiDinhCanTrinhDon=button("",MENU,false);cmpInKhamBenhPhieuChiDinhCanTrai.place(btnInKhamBenhPhieuChiDinhCanTrinhDon,68,132,62,39);
        JPopupMenu pumInKhamBenhPhieuChiDinhCanCuaSoBatLen=new JPopupMenu();JMenuItem mniInKhamBenhPhieuChiDinhCanInTaiLieu=new JMenuItem("In tài liệu");mniInKhamBenhPhieuChiDinhCanInTaiLieu.addActionListener(e->printPhieuChiDinhCanLamSang());pumInKhamBenhPhieuChiDinhCanCuaSoBatLen.add(mniInKhamBenhPhieuChiDinhCanInTaiLieu);
        JMenuItem mniInKhamBenhPhieuChiDinhCanDong=new JMenuItem("Đóng");mniInKhamBenhPhieuChiDinhCanDong.addActionListener(e->{Window w=SwingUtilities.getWindowAncestor(this);if(w instanceof PhieuChiDinhCanLamSangInHopThoai)w.dispose();});pumInKhamBenhPhieuChiDinhCanCuaSoBatLen.add(mniInKhamBenhPhieuChiDinhCanDong);
        btnInKhamBenhPhieuChiDinhCanTrinhDon.addActionListener(e->pumInKhamBenhPhieuChiDinhCanCuaSoBatLen.show(btnInKhamBenhPhieuChiDinhCanTrinhDon,0,btnInKhamBenhPhieuChiDinhCanTrinhDon.getHeight()));pnlInKhamBenhPhieuChiDinhCanBen.add(cmpInKhamBenhPhieuChiDinhCanTrai,BorderLayout.NORTH);
        add(pnlInKhamBenhPhieuChiDinhCanBen,BorderLayout.WEST);
        pnlInKhamBenhPhieuChiDinhCanCongCu=buildToolbar();pnlInKhamBenhPhieuChiDinhCanCongCu.setName("cls.toolbar");
        pnlInKhamBenhPhieuChiDinhCanBoNoiDung=new JPanel(null) {
            @Override public Dimension getPreferredSize() {return new Dimension(cmpInKhamBenhPhieuChiDinhCanTaiLieu.getPreferredSize().width+48,cmpInKhamBenhPhieuChiDinhCanTaiLieu.getPreferredSize().height);}
            @Override public void doLayout(){Dimension d=cmpInKhamBenhPhieuChiDinhCanTaiLieu.getPreferredSize();cmpInKhamBenhPhieuChiDinhCanTaiLieu.setBounds(Math.max(0,(getWidth()-d.width)/2-px(24)),0,d.width,d.height);}
        };
        pnlInKhamBenhPhieuChiDinhCanBoNoiDung.setBackground(new Color(85,85,85));pnlInKhamBenhPhieuChiDinhCanBoNoiDung.add(cmpInKhamBenhPhieuChiDinhCanTaiLieu);
        scrInKhamBenhPhieuChiDinhCan=new JScrollPane(pnlInKhamBenhPhieuChiDinhCanBoNoiDung);scrInKhamBenhPhieuChiDinhCan.setName("cls.scroll");scrInKhamBenhPhieuChiDinhCan.setBorder(null);
        scrInKhamBenhPhieuChiDinhCan.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhPhieuChiDinhCan.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        scrInKhamBenhPhieuChiDinhCan.getVerticalScrollBar().setUnitIncrement(24);
        JPanel pnlInKhamBenhPhieuChiDinhCanWorkspace=new JPanel(new BorderLayout());pnlInKhamBenhPhieuChiDinhCanWorkspace.add(pnlInKhamBenhPhieuChiDinhCanCongCu,BorderLayout.NORTH);pnlInKhamBenhPhieuChiDinhCanWorkspace.add(scrInKhamBenhPhieuChiDinhCan);add(pnlInKhamBenhPhieuChiDinhCanWorkspace);
        pnlInKhamBenhPhieuChiDinhCanDuoiVien2=new JPanel();pnlInKhamBenhPhieuChiDinhCanDuoiVien2.setBackground(new Color(0,198,211));add(pnlInKhamBenhPhieuChiDinhCanDuoiVien2,BorderLayout.SOUTH);
        boolean khaDung=data!=null&&!data.cacMatHang().isEmpty();btnInKhamBenhPhieuChiDinhCanPDF.setEnabled(khaDung);mniInKhamBenhPhieuChiDinhCanInTaiLieu.setEnabled(khaDung);
        revalidate();repaint();
    }
    // Dựng thanh công cụ
    private JPanel buildToolbar() {
        ReferencePanel cmpInKhamBenhPhieuChiDinhCanDieuKhien=new ReferencePanel(1388,68);cmpInKhamBenhPhieuChiDinhCanDieuKhien.setOpaque(true);cmpInKhamBenhPhieuChiDinhCanDieuKhien.setBackground(new Color(250,250,250));
        cmpInKhamBenhPhieuChiDinhCanDieuKhien.setBorder(new MatteBorder(0,0,1,0,Color.GRAY));
        JButton btnInKhamBenhPhieuChiDinhCanInTaiLieu=button("In Tài Liệu",PRINT,false);btnInKhamBenhPhieuChiDinhCanInTaiLieu.addActionListener(e->printPhieuChiDinhCanLamSang());btnInKhamBenhPhieuChiDinhCanInTaiLieu.setEnabled(gioiHanDuLieu!=null&&!gioiHanDuLieu.cacMatHang().isEmpty());cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(btnInKhamBenhPhieuChiDinhCanInTaiLieu,1,0,96,67);
        cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(divider(),97,0,1,68);
        ClinicalOrderData d=gioiHanDuLieu;
        String benhNhan=d==null?"":safeStr(d.tenBenhNhan())+" | "+safeStr(d.maBenhNhan())+" | "+safeStr(d.namSinhBenhNhan())+" ("+safeStr(d.tuoiBenhNhan())+" tuổi) | "+safeStr(d.gioiTinhBenhNhan());
        cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(right(benhNhan,true),110,0,1196,24);
        cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(right(d==null?"":"Hồ VP : "+safeStr(d.maHoaDon())+" | "+cmpInKhamBenhPhieuChiDinhCanTaiLieu.subject(),false),110,24,1196,22);
        cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(right(d==null?"":safeStr(d.diaChiBenhNhan()),false),110,46,1196,20);
        cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(divider(),1312,0,1,68);
        JLabel lblInKhamBenhPhieuChiDinhCanHuyHieu=label("<html><center>"+(d==null?"":cmpInKhamBenhPhieuChiDinhCanTaiLieu.subject().startsWith("BHYT")?cmpInKhamBenhPhieuChiDinhCanTaiLieu.subject().replace(" ","<br>"):"Viện<br>phí")+"</center></html>",UngDungPhongChu.TO_DIEU_TRI_BANG_THONG_BAO);
        lblInKhamBenhPhieuChiDinhCanHuyHieu.setForeground(Color.RED);lblInKhamBenhPhieuChiDinhCanHuyHieu.setHorizontalAlignment(SwingConstants.CENTER);cmpInKhamBenhPhieuChiDinhCanDieuKhien.place(lblInKhamBenhPhieuChiDinhCanHuyHieu,1314,0,74,68);return cmpInKhamBenhPhieuChiDinhCanDieuKhien;
    }
    @Override public void doLayout() {
        tyLeThanhVien=Math.max(.45,getWidth()/1586.0);
        pnlInKhamBenhPhieuChiDinhCanBen.setPreferredSize(new Dimension(px(198),0));pnlInKhamBenhPhieuChiDinhCanHanhDong.setPreferredSize(new Dimension(0,px(210)));
        pnlInKhamBenhPhieuChiDinhCanCongCu.setPreferredSize(new Dimension(0,px(68)));pnlInKhamBenhPhieuChiDinhCanDuoiVien2.setPreferredSize(new Dimension(0,px(13)));
        scaleFonts(this);cacNutThanhVien.forEach((btnInKhamBenhPhieuChiDinhCanThaoTac2,k)->btnInKhamBenhPhieuChiDinhCanThaoTac2.setIcon(new ToDieuTriBieuTuong(k,px(k==PRINT?32:36))));
        scrInKhamBenhPhieuChiDinhCan.getVerticalScrollBar().setPreferredSize(new Dimension(px(19),0));scrInKhamBenhPhieuChiDinhCan.getHorizontalScrollBar().setPreferredSize(new Dimension(0,px(17)));
        cmpInKhamBenhPhieuChiDinhCanTaiLieu.setDisplayScale(tyLeThanhVien);super.doLayout();
    }
    // Xử lý px
    private int px(int n){return Math.max(1,(int)Math.round(n*tyLeThanhVien));}
    // Tạo nút
    private JButton button(String text,ToDieuTriBieuTuong.Kind kind,boolean border) {
        JButton btnInKhamBenhPhieuChiDinhCanThaoTac=new JButton(text);cacNutThanhVien.put(btnInKhamBenhPhieuChiDinhCanThaoTac,kind);btnInKhamBenhPhieuChiDinhCanThaoTac.setIcon(new ToDieuTriBieuTuong(kind,36));
        btnInKhamBenhPhieuChiDinhCanThaoTac.setFont(border?UngDungPhongChu.TO_DIEU_TRI_NUT:UngDungPhongChu.TO_DIEU_TRI_CONG_CU);
        btnInKhamBenhPhieuChiDinhCanThaoTac.setVerticalTextPosition(SwingConstants.BOTTOM);btnInKhamBenhPhieuChiDinhCanThaoTac.setHorizontalTextPosition(SwingConstants.CENTER);btnInKhamBenhPhieuChiDinhCanThaoTac.setIconTextGap(2);
        btnInKhamBenhPhieuChiDinhCanThaoTac.setFocusPainted(false);btnInKhamBenhPhieuChiDinhCanThaoTac.setContentAreaFilled(border);btnInKhamBenhPhieuChiDinhCanThaoTac.setBackground(new Color(247,247,247));
        btnInKhamBenhPhieuChiDinhCanThaoTac.setBorder(border?new LineBorder(new Color(0,0,160)):new EmptyBorder(0,0,0,0));return btnInKhamBenhPhieuChiDinhCanThaoTac;
    }
    // Xử lý scale fonts
    private void scaleFonts(Component c) {
        if(c instanceof JComponent cmpInKhamBenhPhieuChiDinhCanJc){Font f=(Font)cmpInKhamBenhPhieuChiDinhCanJc.getClientProperty("cls.font");if(f==null&&cmpInKhamBenhPhieuChiDinhCanJc.getFont()!=null){f=cmpInKhamBenhPhieuChiDinhCanJc.getFont();cmpInKhamBenhPhieuChiDinhCanJc.putClientProperty("cls.font",f);}if(f!=null)cmpInKhamBenhPhieuChiDinhCanJc.setFont(f.deriveFont((float)(f.getSize2D()*tyLeThanhVien)));}
        if(c instanceof Container ct)for(Component con:ct.getComponents())scaleFonts(con);
    }
    // Xử lý divider
    private static JPanel divider(){JPanel pnlInKhamBenhPhieuChiDinhCanKhung=new JPanel();pnlInKhamBenhPhieuChiDinhCanKhung.setBackground(new Color(165,165,165));return pnlInKhamBenhPhieuChiDinhCanKhung;}
    // Tạo nhãn
    private static JLabel label(String text,Font font){JLabel lblInKhamBenhPhieuChiDinhCanThongTin2=new JLabel(text);lblInKhamBenhPhieuChiDinhCanThongTin2.setFont(font);return lblInKhamBenhPhieuChiDinhCanThongTin2;}
    // Xử lý bên phải
    private static JLabel right(String text,boolean bold){JLabel lblInKhamBenhPhieuChiDinhCanThongTin=label(text,bold?UngDungPhongChu.TO_DIEU_TRI_BANG_THONG_BAO:UngDungPhongChu.TO_DIEU_TRI_CONG_CU);lblInKhamBenhPhieuChiDinhCanThongTin.setForeground(new Color(135,0,0));lblInKhamBenhPhieuChiDinhCanThongTin.setHorizontalAlignment(SwingConstants.RIGHT);return lblInKhamBenhPhieuChiDinhCanThongTin;}
    // In document
    private void printPhieuChiDinhCanLamSang(){
        if(gioiHanDuLieu==null||gioiHanDuLieu.cacMatHang().isEmpty()||GraphicsEnvironment.isHeadless())return;
        PrinterJob congViec=PrinterJob.getPrinterJob();congViec.setJobName("PhieuChiDinhCLS_"+safeStr(gioiHanDuLieu.maBenhNhan()));congViec.setPrintable(cmpInKhamBenhPhieuChiDinhCanTaiLieu,cmpInKhamBenhPhieuChiDinhCanTaiLieu.pageFormat());
        if(congViec.printDialog())try{congViec.print();}catch(PrinterException ex){JOptionPane.showMessageDialog(this,"Không thể in phiếu chỉ định: "+ex.getMessage(),"Lỗi in",JOptionPane.ERROR_MESSAGE);}
    }
    // Xuất file PDF
    private void issuePdfPhieuChiDinhCanLamSang(){
        if(gioiHanDuLieu==null||gioiHanDuLieu.cacMatHang().isEmpty()||GraphicsEnvironment.isHeadless())return;
        JFileChooser fchInKhamBenhPhieuChiDinhCanBoChon=new JFileChooser();fchInKhamBenhPhieuChiDinhCanBoChon.setDialogTitle("Xuất phiếu chỉ định CLS ra PDF");fchInKhamBenhPhieuChiDinhCanBoChon.setSelectedFile(new java.io.File("PhieuChiDinhCLS_"+safeStr(gioiHanDuLieu.maBenhNhan()).replaceAll("[^a-zA-Z0-9_-]","_")+".pdf"));
        if(fchInKhamBenhPhieuChiDinhCanBoChon.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path daChon=fchInKhamBenhPhieuChiDinhCanBoChon.getSelectedFile().toPath();Path dich=daChon.toString().toLowerCase(Locale.ROOT).endsWith(".pdf")?daChon:Path.of(daChon+".pdf");
        if(Files.exists(dich)&&JOptionPane.showConfirmDialog(this,"Thay thế tệp PDF đã tồn tại?","Lưu PDF",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        PhieuChiDinhCanLamSangTrangIn cmpInKhamBenhPhieuChiDinhCanAnhChup=cmpInKhamBenhPhieuChiDinhCanTaiLieu;setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void,Void>() {
            @Override protected Void doInBackground() throws Exception {int[] cacTrang=java.util.stream.IntStream.range(0,cmpInKhamBenhPhieuChiDinhCanAnhChup.pageCount()).toArray();PhieuDangKyKhamPdf.write(cmpInKhamBenhPhieuChiDinhCanAnhChup,cmpInKhamBenhPhieuChiDinhCanAnhChup.pageCount(),dich,cacTrang,cmpInKhamBenhPhieuChiDinhCanAnhChup.pageFormat());return null;}
            @Override protected void done(){setCursor(Cursor.getDefaultCursor());try{get();JOptionPane.showMessageDialog(PhieuChiDinhCanLamSangXemTruocKhung.this,"Đã lưu PDF: "+dich,"Xuất PDF",JOptionPane.INFORMATION_MESSAGE);}catch(Exception ex){JOptionPane.showMessageDialog(PhieuChiDinhCanLamSangXemTruocKhung.this,"Không thể lưu PDF. Kiểm tra đường dẫn và thử lại.","Lỗi xuất PDF",JOptionPane.ERROR_MESSAGE);}}
        }.execute();
    }
    private static final class ReferencePanel extends JPanel {
        private final int chieuRongThanhVien,chieuCaoThanhVien;private final Map<Component,Rectangle> cacViTri=new LinkedHashMap<>();
        ReferencePanel(int w,int h){super(null);chieuRongThanhVien=w;chieuCaoThanhVien=h;setOpaque(false);}
        // Đặt vị trí
        void place(Component c,int x,int y,int w,int h){cacViTri.put(c,new Rectangle(x,y,w,h));add(c);}
        @Override public void doLayout(){double sx=getWidth()/(double)chieuRongThanhVien,sy=getHeight()/(double)chieuCaoThanhVien;cacViTri.forEach((c,r)->c.setBounds((int)Math.round(r.x*sx),(int)Math.round(r.y*sy),(int)Math.round(r.width*sx),(int)Math.round(r.height*sy)));}
    }
}
