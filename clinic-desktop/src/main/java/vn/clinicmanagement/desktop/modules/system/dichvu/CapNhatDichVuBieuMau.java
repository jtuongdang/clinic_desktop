package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;
import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;

import vn.clinicmanagement.desktop.modules.system.vattu.VatTuHaoPhiHopThoai;

import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/** Giữ bố cục dịch vụ, chỉ cho sửa thiết lập có lưu và có nghiệp vụ sử dụng. */
public final class CapNhatDichVuBieuMau extends JPanel {
    private static final String[] CAC_THE={"Thông Tin Dịch Vụ","Bảng Giá Yêu Cầu","Kết quả CLS","Chỉ số CLS","Hóa Chất Xét Nghiệm","Thông Tin Khác"};
    private static final Set<String> CAC_MUC_GIA=Set.of("insurancePrice","hospitalPrice","servicePrice","foreignPrice");
    private final DichVuDanhMucNguon nguonThanhVien;
    private final DichVuHang phanTuThanhVien;
    private final Consumer<DichVuCauHinh> daLuuThanhVien;
    @FunctionalInterface interface MaterialEditor {
        void open(String definition,String legacy,Consumer<vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh> accepted);
    }
    private final MaterialEditor vatTuBoChinhSua;
    final Map<String,JButton> cacBoChon=new LinkedHashMap<>();
    final JTabbedPane tabHeThongCapNhatDichVuThe=new JTabbedPane();
    final Form cmpHeThongCapNhatDichVuBieuMau=new Form();
    private final JScrollPane scrHeThongCapNhatDichVuBieuMauKhungCuon;
    private final CauHinhChiSoCanLamSangKhung cmpHeThongCapNhatDichVuXetNghiemChiSo=new CauHinhChiSoCanLamSangKhung();
    private final CapNhatDichVuTheBieuMau cmpHeThongCapNhatDichVuMucGia;
    private final CapNhatDichVuTheBieuMau cmpHeThongCapNhatDichVuKhacThongTin;
    private final CauHinhKetQuaCanLamSangKhung cmpHeThongCapNhatDichVuXetNghiemKetQua;
    private final CauHinhHoaChatXetNghiemKhung cmpHeThongCapNhatDichVuHoaChatXetNghiem;
    final Map<String,JComponent> cacTruongThanhVien=new LinkedHashMap<>();
    final JButton btnHeThongCapNhatDichVuLuu=new JButton("Lưu",saveIcon(24));
    final JLabel lblHeThongCapNhatDichVuDangTaiThongTinDich=new JLabel("Đang tải thông tin dịch vụ…");
    private DichVuCauHinh daTaiThanhVien;
    private Map<String,String> duongCoSo=Map.of();
    private boolean dangTaiThanhVien=true,dangLuu,daGiaiPhong;

    public CapNhatDichVuBieuMau(DichVuHang item,DichVuDanhMucNguon source,Consumer<DichVuCauHinh> saved){
        this(item,source,saved,null);
    }
    CapNhatDichVuBieuMau(DichVuHang item,DichVuDanhMucNguon source,Consumer<DichVuCauHinh> saved,MaterialEditor materialEditor){
        super(new BorderLayout());this.phanTuThanhVien=item;this.nguonThanhVien=source;this.daLuuThanhVien=saved;
        this.vatTuBoChinhSua=materialEditor!=null?materialEditor:(definition,legacy,accepted)->{
            if(!GraphicsEnvironment.isHeadless())new VatTuHaoPhiHopThoai(SwingUtilities.getWindowAncestor(this),source,definition,legacy,accepted).setVisible(true);
        };
        setName("serviceConfiguration");setBackground(DichVuCauHinhGiaoDien.NEN);buildForm();
        cmpHeThongCapNhatDichVuXetNghiemKetQua=new CauHinhKetQuaCanLamSangKhung(cacTruongThanhVien);
        cmpHeThongCapNhatDichVuHoaChatXetNghiem=new CauHinhHoaChatXetNghiemKhung(this::openHopThoaiSuaVatTuHaoPhiDichVu);
        cmpHeThongCapNhatDichVuMucGia=CapNhatDichVuTheBieuMau.prices(cacTruongThanhVien);cmpHeThongCapNhatDichVuKhacThongTin=CapNhatDichVuTheBieuMau.otherInformation(cacTruongThanhVien);
        tabHeThongCapNhatDichVuThe.setUI(new ReferenceTabs());tabHeThongCapNhatDichVuThe.setFont(UngDungPhongChu.THAN_DAM);
        scrHeThongCapNhatDichVuBieuMauKhungCuon=DichVuCauHinhGiaoDien.scrollPane(cmpHeThongCapNhatDichVuBieuMau);
        tabHeThongCapNhatDichVuThe.addTab(CAC_THE[0],scrHeThongCapNhatDichVuBieuMauKhungCuon);
        tabHeThongCapNhatDichVuThe.addTab(CAC_THE[1],cmpHeThongCapNhatDichVuMucGia);tabHeThongCapNhatDichVuThe.addTab(CAC_THE[2],cmpHeThongCapNhatDichVuXetNghiemKetQua);tabHeThongCapNhatDichVuThe.addTab(CAC_THE[3],cmpHeThongCapNhatDichVuXetNghiemChiSo);tabHeThongCapNhatDichVuThe.addTab(CAC_THE[4],cmpHeThongCapNhatDichVuHoaChatXetNghiem);tabHeThongCapNhatDichVuThe.addTab(CAC_THE[5],cmpHeThongCapNhatDichVuKhacThongTin);
        add(tabHeThongCapNhatDichVuThe,BorderLayout.CENTER);
        JPanel pnlHeThongCapNhatDichVuChanTrang=new JPanel(new BorderLayout());pnlHeThongCapNhatDichVuChanTrang.setBackground(DichVuCauHinhGiaoDien.NEN);
        pnlHeThongCapNhatDichVuChanTrang.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(180,185,190)));pnlHeThongCapNhatDichVuChanTrang.setPreferredSize(new Dimension(100,48));
        lblHeThongCapNhatDichVuDangTaiThongTinDich.setFont(UngDungPhongChu.THAN);lblHeThongCapNhatDichVuDangTaiThongTinDich.setForeground(new Color(170,45,25));lblHeThongCapNhatDichVuDangTaiThongTinDich.setBorder(new EmptyBorder(4,14,4,10));pnlHeThongCapNhatDichVuChanTrang.add(lblHeThongCapNhatDichVuDangTaiThongTinDich,BorderLayout.CENTER);
        btnHeThongCapNhatDichVuLuu.setName("saveServiceConfiguration");btnHeThongCapNhatDichVuLuu.setFont(UngDungPhongChu.THAN_DAM);btnHeThongCapNhatDichVuLuu.setContentAreaFilled(false);
        btnHeThongCapNhatDichVuLuu.setBorder(new EmptyBorder(4,12,4,20));btnHeThongCapNhatDichVuLuu.setIconTextGap(8);btnHeThongCapNhatDichVuLuu.setPreferredSize(new Dimension(112,46));btnHeThongCapNhatDichVuLuu.setFocusPainted(false);btnHeThongCapNhatDichVuLuu.setEnabled(false);
        btnHeThongCapNhatDichVuLuu.addActionListener(e->saveCauHinhDichVuKyThuat());pnlHeThongCapNhatDichVuChanTrang.add(btnHeThongCapNhatDichVuLuu,BorderLayout.EAST);add(pnlHeThongCapNhatDichVuChanTrang,BorderLayout.SOUTH);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control S"),"saveService");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("meta S"),"saveService");
        getActionMap().put("saveService",new AbstractAction(){public void actionPerformed(ActionEvent e){saveCauHinhDichVuKyThuat();}});
        setControlsEnabled(false);load();
    }

    // Giữ bố cục đầy đủ; các trường chưa có nghiệp vụ được khóa bởi DieuKhienTruongCauHinhDichVu.
    private void buildForm(){
        cacTruongThanhVien.put("consumedMaterialsDefinition",new JTextField());cacTruongThanhVien.put("consumedMaterialsLegacy",new JTextField());
        int dong=0;
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(text("code","Mã dịch vụ"),1),cell(text("shortcut","Phím tắt"),1),cell(text("name","Tên dịch vụ bệnh viện"),4),cell(text("serviceNumber","STT dịch vụ"),1),cell(text("unit","Đơn vị tính"),1),cell(text("insuranceCode","Mã dịch vụ BHYT"),1),cell(text("specialtyCode","Mã khám CK"),1));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(text("insuranceMaterialCode","Mã vật tư đi kèm BHYT"),2),cell(text("insuranceName","Tên dịch vụ BHYT"),2),cell(text("insuranceNumber","STT dịch vụ BHYT"),1),cell(text("sortNumber","STT sắp xếp"),1),cell(combo("category","Nhóm dịch vụ","Khám bệnh","Xét nghiệm","Chẩn đoán hình ảnh","Chuyên khoa"),2),cell(combo("group","Loại dịch vụ"),2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(text("indexCode","Mã chỉ số"),1),cell(text("indexName","Tên chỉ số"),3),spacer(6));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(combo("ministryType","Loại dịch vụ (Bộ y tế)"),2),cell(combo("forcedPatientType","Luôn chọn đối tượng này khi chỉ định"),2),cell(combo("insuranceCostGroup","Nhóm chi phí BHYT"),2),cell(combo("reportGroup","Nhóm báo cáo"),2),cell(combo("accountGroup","Nhóm tài khoản thu tiền"),2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(text("note","Ghi chú"),2),cell(combo("effectiveDate","Ngày áp giá"),2),cell(combo("priceBasis","Hình thức áp giá","Ngày nhập viện","Ngày chỉ định","Ngày thực hiện"),2),cell(picker("paymentExemptServices","Miễn thanh toán khi có chỉ định dịch vụ"),2),cell(picker("insuredPatientTypes","Chỉ đối tượng này mới được BHTT"),2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(text("insurancePrice","Giá BHYT"),1),cell(text("hospitalPrice","Giá viện phí"),1),cell(text("servicePrice","Giá dịch vụ"),1),cell(text("foreignPrice","Giá nước ngoài"),1),cell(text("inNetworkPercent","% TT đúng tuyến"),1),cell(text("outNetworkPercent","% TT trái tuyến"),1),cell(text("insuranceLimit","Định mức BH trả"),1),cell(text("materialLimit","Định mức vật tư"),1),cell(text("drugLimit","Định mức thuốc"),1),spacer(1));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(picker("blockedPatientConversion","Không cho phép chuyển đối tượng sau"),2),cell(text("defaultQuantity","Số lượng mặc định"),1),cell(text("filmQuantity","Số lượng phim"),1),cell(text("reuseDays","Số ngày tái sử dụng"),1),cell(textWithUnit("duration","Thời gian thực hiện","phút"),1),cell(textWithUnit("minimumDuration","Thời gian tối thiểu","phút"),1),cell(combo("icd9","Mã ICD9"),1),spacer(2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(picker("orderRooms","Phòng chỉ định"),2),cell(picker("executionRooms","Phòng thực hiện"),2),cell(picker("receptionRooms","Phòng đón tiếp, lấy mẫu, tiêm xạ hình"),2),cell(combo("executionArea","Khu thực hiện"),2),cell(picker("bundledServices","Dịch vụ đi kèm (thanh toán gộp)"),2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(picker("separateServices","Dịch vụ đi kèm (thanh toán riêng)"),2),cell(picker("consumedDrugs","Thuốc hao phí"),2),cell(picker("separateDrugs","Thuốc đi kèm (thanh toán riêng)"),2),cell(picker("consumedMaterials","Hóa chất / vật tư hao phí"),2),cell(picker("separateMaterials","Vật tư đi kèm (thanh toán riêng)"),2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(combo("surgeryType","Loại phẫu thuật, thủ thuật"),2),cell(combo("surgeryLevel","Tuyến phẫu thuật, thủ thuật"),2),cell(combo("surgeryTeam","Ê-Kíp phẫu thuật, thủ thuật"),2),cell(combo("profitGroup","Nhóm chia lợi nhuận","(Không chia)"),2),cell(combo("referralGroup","Nhóm chia hoa hồng người giới thiệu","(Không chia)"),2));
        cmpHeThongCapNhatDichVuBieuMau.addRow(dong++,cell(picker("orderTemplate","Mẫu phiếu chỉ định"),2),cell(picker("resultTemplate","Mẫu phiếu trả kết quả"),2),cell(combo("resultType","Loại mẫu kết quả","Mặc định"),2),cell(text("imagingName","Tên CĐHA"),1.1),cell(text("labAbbreviation","Viết tắt XN"),.9),cell(picker("serviceStages","Công đoạn dịch vụ"),2));
        cmpHeThongCapNhatDichVuBieuMau.addSection(buildOptionsPanel(),dong++,0);cmpHeThongCapNhatDichVuBieuMau.addBottomGlue(dong);
        for(String khoa2:List.of("insurancePrice","hospitalPrice","servicePrice","foreignPrice","inNetworkPercent","outNetworkPercent","insuranceLimit","materialLimit","drugLimit","defaultQuantity","filmQuantity","reuseDays","duration","minimumDuration"))((JTextField)cacTruongThanhVien.get(khoa2)).setHorizontalAlignment(SwingConstants.RIGHT);
        for(String khoa2:List.of("insurancePrice","hospitalPrice","servicePrice","foreignPrice","inNetworkPercent","outNetworkPercent")){var txtHeThongCapNhatDichVuDauVao2=(JTextField)cacTruongThanhVien.get(khoa2);txtHeThongCapNhatDichVuDauVao2.putClientProperty("regularPrice",true);txtHeThongCapNhatDichVuDauVao2.setFont(UngDungPhongChu.THAN);txtHeThongCapNhatDichVuDauVao2.setForeground(new Color(90,90,90));}
    }
    private JPanel buildOptionsPanel(){
        var pnlHeThongCapNhatDichVuNoiDung=new JPanel(new GridBagLayout());pnlHeThongCapNhatDichVuNoiDung.setOpaque(false);
        pnlHeThongCapNhatDichVuNoiDung.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,DichVuCauHinhGiaoDien.MAU_MUC_VIEN),new EmptyBorder(8,0,0,0)));
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("servicePackage","Gói dịch vụ kỹ thuật"),0,0,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("noSeparateResult","Không in phiếu kết quả riêng"),1,0,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("editExecutionQuantity","Cho sửa số lượng ở phòng thực hiện"),2,0,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("editPriceAtOrder","Cho sửa giá dịch vụ khi chỉ định"),3,0,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,checkPair(check("birthCertificate","Cấp giấy chứng sinh"),check("allowReplacement","Cho thay thế dịch vụ")),4,0,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("printOnTreatment","In trên phiếu điều trị"),0,1,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("editPriceAtExecution","Cho sửa giá dịch vụ khi thực hiện"),1,1,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("allowDiscount","Cho phép miễn giảm"),2,1,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("dischargeBeforeResults","Cho phép xử trí ra viện khi chưa có kết quả"),3,1,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("blockCancellation","Không cho phép hủy dịch vụ khi đã chỉ định"),4,1,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("allowLateResults","Cho phép thời gian trả kết quả lớn hơn thời gian ra viện"),0,2,2);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,checkPair(check("multiplePayments","Thu tiền nhiều lần"),check("consultation","Cần hội chẩn")),2,2,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("quantityByDuration","Tính số lượng theo thời gian thực hiện"),3,2,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("requireResultImages","Chặn trả kết quả khi chưa có hình ảnh"),4,2,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("consultationRecord","Yêu cầu biên bản hội chẩn"),0,3,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("epidemiology","Cho phép nhập thông tin dịch tễ"),1,3,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("biometricReception","Yêu cầu xác thực sinh trắc khi đón tiếp"),2,3,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,check("skipTimeOverlapCheck","Không kiểm tra trùng thời gian thực hiện"),3,3,1);
        placeCheck(pnlHeThongCapNhatDichVuNoiDung,checkPair(check("locked","Khóa dịch vụ"),check("covidTest","Test COVID19")),4,3,1);
        return pnlHeThongCapNhatDichVuNoiDung;
    }
    private static JPanel checkPair(JCheckBox chkHeThongCapNhatDichVuTrai,JCheckBox chkHeThongCapNhatDichVuPhai){var pnlHeThongCapNhatDichVuCap=new JPanel(new FlowLayout(FlowLayout.LEADING,0,0));pnlHeThongCapNhatDichVuCap.setOpaque(false);pnlHeThongCapNhatDichVuCap.add(chkHeThongCapNhatDichVuTrai);pnlHeThongCapNhatDichVuCap.add(Box.createHorizontalStrut(12));pnlHeThongCapNhatDichVuCap.add(chkHeThongCapNhatDichVuPhai);return pnlHeThongCapNhatDichVuCap;}
    private static void placeCheck(JPanel pnlHeThongCapNhatDichVuKhung2,JComponent cmpHeThongCapNhatDichVuThanhPhan,int col,int row,int span){var gbc=new GridBagConstraints();gbc.gridx=col;gbc.gridy=row;gbc.gridwidth=span;gbc.weightx=span;gbc.fill=GridBagConstraints.HORIZONTAL;gbc.anchor=GridBagConstraints.WEST;gbc.insets=new Insets(3,col==0?0:10,3,0);pnlHeThongCapNhatDichVuKhung2.add(cmpHeThongCapNhatDichVuThanhPhan,gbc);}

    // Xử lý chuỗi hiển thị
    private JPanel text(String key,String title){
        JTextField txtHeThongCapNhatDichVuDauVao3=createTextField(key,title);
        return DichVuCauHinhGiaoDien.labeled(title,txtHeThongCapNhatDichVuDauVao3,txtHeThongCapNhatDichVuDauVao3);
    }
    // Xử lý chuỗi hiển thị với đơn vị tính
    private JPanel textWithUnit(String key,String title,String unit){
        JTextField txtHeThongCapNhatDichVuDauVao=createTextField(key,title);
        var lblHeThongCapNhatDichVuHauDen=DichVuCauHinhGiaoDien.caption(unit);
        var pnlHeThongCapNhatDichVuBoNoiDung=new JPanel(new BorderLayout(4,0));pnlHeThongCapNhatDichVuBoNoiDung.setOpaque(false);
        pnlHeThongCapNhatDichVuBoNoiDung.add(txtHeThongCapNhatDichVuDauVao,BorderLayout.CENTER);pnlHeThongCapNhatDichVuBoNoiDung.add(lblHeThongCapNhatDichVuHauDen,BorderLayout.EAST);
        return DichVuCauHinhGiaoDien.labeled(title,txtHeThongCapNhatDichVuDauVao,pnlHeThongCapNhatDichVuBoNoiDung);
    }
    // Tạo nội dung chữ ô nhập
    private JTextField createTextField(String key,String title){
        JTextField txtHeThongCapNhatDichVuDauVao5=new JTextField();
        DichVuCauHinhGiaoDien.styleTextField(txtHeThongCapNhatDichVuDauVao5);
        txtHeThongCapNhatDichVuDauVao5.setName(key);txtHeThongCapNhatDichVuDauVao5.getAccessibleContext().setAccessibleName(title);
        cacTruongThanhVien.put(key,txtHeThongCapNhatDichVuDauVao5);return txtHeThongCapNhatDichVuDauVao5;
    }
    // Xử lý hộp chọn
    private JPanel combo(String key,String title,String...options){
        JComboBox<String> cmpHeThongCapNhatDichVuDauVao=new JComboBox<>();cmpHeThongCapNhatDichVuDauVao.addItem("");for(String tuyChon:options)cmpHeThongCapNhatDichVuDauVao.addItem(tuyChon);
        cmpHeThongCapNhatDichVuDauVao.setEditable(!key.equals("category"));DichVuCauHinhGiaoDien.styleComboBox(cmpHeThongCapNhatDichVuDauVao);
        cmpHeThongCapNhatDichVuDauVao.setName(key);cmpHeThongCapNhatDichVuDauVao.getAccessibleContext().setAccessibleName(title);
        cacTruongThanhVien.put(key,cmpHeThongCapNhatDichVuDauVao);
        return DichVuCauHinhGiaoDien.labeled(title,null,cmpHeThongCapNhatDichVuDauVao);
    }
    // Xử lý picker
    private JPanel picker(String key,String title){
        JTextField txtHeThongCapNhatDichVuDauVao4=createTextField(key,title);
        JButton btnHeThongCapNhatDichVuThem=new JButton("…");btnHeThongCapNhatDichVuThem.setFont(UngDungPhongChu.THAN_DAM);
        btnHeThongCapNhatDichVuThem.setName(key+"Picker");cacBoChon.put(key,btnHeThongCapNhatDichVuThem);
        btnHeThongCapNhatDichVuThem.setMargin(new Insets(0,0,0,0));btnHeThongCapNhatDichVuThem.setFocusable(false);
        btnHeThongCapNhatDichVuThem.setPreferredSize(new Dimension(DichVuCauHinhGiaoDien.CHIEU_RONG_BO_CHON,DichVuCauHinhGiaoDien.CHIEU_CAO_DAU_VAO));
        btnHeThongCapNhatDichVuThem.setMinimumSize(new Dimension(DichVuCauHinhGiaoDien.CHIEU_RONG_BO_CHON,DichVuCauHinhGiaoDien.CHIEU_CAO_DAU_VAO));
        btnHeThongCapNhatDichVuThem.setToolTipText("Chỉnh sửa "+title.toLowerCase(Locale.ROOT));
        if("consumedMaterials".equals(key))btnHeThongCapNhatDichVuThem.addActionListener(e->openHopThoaiSuaVatTuHaoPhiDichVu());
        txtHeThongCapNhatDichVuDauVao4.setEditable(false);
        var pnlHeThongCapNhatDichVuBoNoiDung2=new JPanel(new BorderLayout(2,0));pnlHeThongCapNhatDichVuBoNoiDung2.setOpaque(false);
        pnlHeThongCapNhatDichVuBoNoiDung2.add(txtHeThongCapNhatDichVuDauVao4,BorderLayout.CENTER);pnlHeThongCapNhatDichVuBoNoiDung2.add(btnHeThongCapNhatDichVuThem,BorderLayout.EAST);
        return DichVuCauHinhGiaoDien.labeled(title,txtHeThongCapNhatDichVuDauVao4,pnlHeThongCapNhatDichVuBoNoiDung2);
    }
    // Xử lý ô
    private static RowCell cell(JComponent cmpHeThongCapNhatDichVuThanhPhan5,double weight){return new RowCell(cmpHeThongCapNhatDichVuThanhPhan5,weight);}
    // Xử lý spacer
    private static RowCell spacer(double weight){var pnlHeThongCapNhatDichVuKhung=new JPanel();pnlHeThongCapNhatDichVuKhung.setOpaque(false);return new RowCell(pnlHeThongCapNhatDichVuKhung,weight);}
    private record RowCell(JComponent cmpHeThongCapNhatDichVuThanhPhan2,double weight){}

    // Mở material bộ sửa ô
    private void openHopThoaiSuaVatTuHaoPhiDichVu() {
        if (dangTaiThanhVien || dangLuu || daGiaiPhong || !nguonThanhVien.canSaveDetail()) return;
        var txtHeThongCapNhatDichVuDinhNghia = (JTextField) cacTruongThanhVien.get("consumedMaterialsDefinition");
        var txtHeThongCapNhatDichVuCu = (JTextField) cacTruongThanhVien.get("consumedMaterialsLegacy");
        var txtHeThongCapNhatDichVuTongHop = (JTextField) cacTruongThanhVien.get("consumedMaterials");
        String tongHopCu = txtHeThongCapNhatDichVuCu.getText().isBlank() ? txtHeThongCapNhatDichVuTongHop.getText() : txtHeThongCapNhatDichVuCu.getText();
        vatTuBoChinhSua.open(txtHeThongCapNhatDichVuDinhNghia.getText(), tongHopCu, value -> {
            if (txtHeThongCapNhatDichVuDinhNghia.getText().isBlank() && txtHeThongCapNhatDichVuCu.getText().isBlank() && !txtHeThongCapNhatDichVuTongHop.getText().isBlank()) {
                txtHeThongCapNhatDichVuCu.setText(txtHeThongCapNhatDichVuTongHop.getText());
            }
            txtHeThongCapNhatDichVuDinhNghia.setText(value.chuyenCauHinhSangChuoi());
            txtHeThongCapNhatDichVuTongHop.setText(value.displaySummary());
            txtHeThongCapNhatDichVuTongHop.setToolTipText(value.displaySummary());
            txtHeThongCapNhatDichVuTongHop.setCaretPosition(0);
            lamMoiDanhSachHoaChatDichVu();
            long cacHoaChat=value.cacDong().stream().filter(line->"HOA_CHAT".equals(line.loaiMatHang())).count();
            long vatTu=value.cacDong().size()-cacHoaChat;
            lblHeThongCapNhatDichVuDangTaiThongTinDich.setText("Đã chọn " + cacHoaChat + " hóa chất và " + vatTu + " vật tư hao phí. Nhấn Lưu dịch vụ để ghi nhận cấu hình.");
        });
    }
    // Làm mới hóa chất xét nghiệm
    private void lamMoiDanhSachHoaChatDichVu() {
        var txtHeThongCapNhatDichVuDinhNghia2 = (JTextField) cacTruongThanhVien.get("consumedMaterialsDefinition");
        var txtHeThongCapNhatDichVuCu2 = (JTextField) cacTruongThanhVien.get("consumedMaterialsLegacy");
        var txtHeThongCapNhatDichVuTongHop3 = (JTextField) cacTruongThanhVien.get("consumedMaterials");
        cmpHeThongCapNhatDichVuHoaChatXetNghiem.hienThiDinhNghiaHoaChatXetNghiem(txtHeThongCapNhatDichVuDinhNghia2.getText(), txtHeThongCapNhatDichVuCu2.getText().isBlank() ? txtHeThongCapNhatDichVuTongHop3.getText() : txtHeThongCapNhatDichVuCu2.getText());
    }
    // Kiểm tra
    private JCheckBox check(String key,String title){
        JCheckBox chkHeThongCapNhatDichVuDauVao=new JCheckBox(title);DichVuCauHinhGiaoDien.styleCheckBox(chkHeThongCapNhatDichVuDauVao);
        chkHeThongCapNhatDichVuDauVao.setIcon(checkIcon(false));chkHeThongCapNhatDichVuDauVao.setSelectedIcon(checkIcon(true));chkHeThongCapNhatDichVuDauVao.setIconTextGap(6);
        chkHeThongCapNhatDichVuDauVao.setName(key);cacTruongThanhVien.put(key,chkHeThongCapNhatDichVuDauVao);return chkHeThongCapNhatDichVuDauVao;
    }
    // Tải dữ liệu giao diện
    private void load(){
        new SwingWorker<DichVuCauHinh,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected DichVuCauHinh doInBackground(){return nguonThanhVien.loadDetail(phanTuThanhVien);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(daGiaiPhong)return;try{daTaiThanhVien=get();apply(daTaiThanhVien);dangTaiThanhVien=false;setControlsEnabled(true);btnHeThongCapNhatDichVuLuu.setEnabled(nguonThanhVien.canSaveDetail());lblHeThongCapNhatDichVuDangTaiThongTinDich.setText(" ");
                    SwingUtilities.invokeLater(()->scrHeThongCapNhatDichVuBieuMauKhungCuon.getViewport().setViewPosition(new Point(0,0)));}
                catch(Exception ex){dangTaiThanhVien=false;lblHeThongCapNhatDichVuDangTaiThongTinDich.setText("Không tải được cấu hình. Đóng và mở lại dịch vụ để thử lại.");}}
        }.execute();
    }
    // Áp dụng
    private void apply(DichVuCauHinh value){
        cmpHeThongCapNhatDichVuXetNghiemChiSo.load(value);
        for(var banGhi:cacTruongThanhVien.entrySet()){
            String vanBan=value.value(banGhi.getKey());JComponent cmpHeThongCapNhatDichVuPhan=banGhi.getValue();
            if(CAC_MUC_GIA.contains(banGhi.getKey())&&!vanBan.isBlank()){
                var so=NumberFormat.getNumberInstance(Locale.US);so.setMaximumFractionDigits(2);vanBan=so.format(DichVuCauHinh.number(vanBan));
            }
            if(cmpHeThongCapNhatDichVuPhan instanceof JTextComponent txtHeThongCapNhatDichVuDauVao7){txtHeThongCapNhatDichVuDauVao7.setText(vanBan);txtHeThongCapNhatDichVuDauVao7.setCaretPosition(0);}
            else if(cmpHeThongCapNhatDichVuPhan instanceof JComboBox<?> cboHeThongCapNhatDichVuDauVao)((JComboBox<String>)cboHeThongCapNhatDichVuDauVao).setSelectedItem(vanBan);
            else if(cmpHeThongCapNhatDichVuPhan instanceof JCheckBox chkHeThongCapNhatDichVuDauVao2)chkHeThongCapNhatDichVuDauVao2.setSelected(Boolean.parseBoolean(vanBan));
        }
        if(!value.value("consumedMaterialsDefinition").isBlank()){
            var hienThi=vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(value.value("consumedMaterialsDefinition")).displaySummary();
            var txtHeThongCapNhatDichVuTongHop2=(JTextField)cacTruongThanhVien.get("consumedMaterials");txtHeThongCapNhatDichVuTongHop2.setText(hienThi);txtHeThongCapNhatDichVuTongHop2.setToolTipText(hienThi);txtHeThongCapNhatDichVuTongHop2.setCaretPosition(0);
        }
        lamMoiDanhSachHoaChatDichVu();
        duongCoSo=snapshotValues();
    }
    // Xử lý snapshot các giá trị
    Map<String,String> snapshotValues(){
        Map<String,String> cacGiaTri=new LinkedHashMap<>(daTaiThanhVien==null?Map.of():daTaiThanhVien.cacGiaTri());
        cacTruongThanhVien.forEach((key,cmpHeThongCapNhatDichVuThanhPhan3)->{
            if(!DieuKhienTruongCauHinhDichVu.supports(key))return;
            String vanBan=cmpHeThongCapNhatDichVuThanhPhan3 instanceof JTextComponent txtHeThongCapNhatDichVuDauVao6?txtHeThongCapNhatDichVuDauVao6.getText():cmpHeThongCapNhatDichVuThanhPhan3 instanceof JCheckBox chkHeThongCapNhatDichVuKiemTra?String.valueOf(chkHeThongCapNhatDichVuKiemTra.isSelected()):Objects.toString(((JComboBox<?>)cmpHeThongCapNhatDichVuThanhPhan3).isEditable()?((JComboBox<?>)cmpHeThongCapNhatDichVuThanhPhan3).getEditor().getItem():((JComboBox<?>)cmpHeThongCapNhatDichVuThanhPhan3).getSelectedItem(),"");
            if (!(cmpHeThongCapNhatDichVuThanhPhan3 instanceof JTextArea) || !vanBan.isBlank() || cacGiaTri.containsKey(key)) cacGiaTri.put(key,vanBan.trim());
        });
        cmpHeThongCapNhatDichVuXetNghiemChiSo.copyValuesTo(cacGiaTri);
        String dinhNghia=cacGiaTri.getOrDefault("consumedMaterialsDefinition","");
        if(!dinhNghia.isBlank())cacGiaTri.put("consumedMaterials",vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(dinhNghia).tomTatCauHinhVatTuHaoPhi());
        return cacGiaTri;
    }
    // Lưu dữ liệu giao diện
    public void saveCauHinhDichVuKyThuat(){
        if(dangTaiThanhVien||dangLuu||daGiaiPhong||daTaiThanhVien==null||!nguonThanhVien.canSaveDetail())return;
        DichVuCauHinh giaTri=new DichVuCauHinh(daTaiThanhVien.id(),daTaiThanhVien.phienBan(),snapshotValues());
        try{giaTri.checkCauHinhDichVu();}catch(IllegalArgumentException ex){lblHeThongCapNhatDichVuDangTaiThongTinDich.setText(ex.getMessage());return;}
        var nguoiThucHien=KhamBenhPhienNguCanh.current();dangLuu=true;btnHeThongCapNhatDichVuLuu.setEnabled(false);setControlsEnabled(false);lblHeThongCapNhatDichVuDangTaiThongTinDich.setText("Đang lưu cấu hình…");
        new SwingWorker<vn.clinicmanagement.application.common.KetQua<DichVuCauHinh>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected vn.clinicmanagement.application.common.KetQua<DichVuCauHinh> doInBackground(){return nguonThanhVien.saveDetail(giaTri,nguoiThucHien);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){if(daGiaiPhong)return;dangLuu=false;setControlsEnabled(true);btnHeThongCapNhatDichVuLuu.setEnabled(nguonThanhVien.canSaveDetail());
                try{var ketQua=get();if(ketQua.isSuccess()){daTaiThanhVien=ketQua.valueOrThrow();apply(daTaiThanhVien);lblHeThongCapNhatDichVuDangTaiThongTinDich.setText("Đã lưu thông tin dịch vụ.");daLuuThanhVien.accept(daTaiThanhVien);}
                    else lblHeThongCapNhatDichVuDangTaiThongTinDich.setText(ketQua.getError().orElseThrow().thongDiep());}
                catch(Exception ex){lblHeThongCapNhatDichVuDangTaiThongTinDich.setText("Không lưu được cấu hình. Nội dung đang nhập vẫn được giữ.");}
            }
        }.execute();
    }
    // Gán controls cho phép thao tác
    private void setControlsEnabled(boolean enabled){
        boolean coTheGhi=enabled&&nguonThanhVien.canSaveDetail();
        cacTruongThanhVien.forEach((key,cmpHeThongCapNhatDichVuThanhPhan4)->DieuKhienTruongCauHinhDichVu.setEditable(cmpHeThongCapNhatDichVuThanhPhan4,key,coTheGhi));
        cacBoChon.forEach((key,btnHeThongCapNhatDichVuThaoTac)->DieuKhienTruongCauHinhDichVu.setEditable(btnHeThongCapNhatDichVuThaoTac,key,coTheGhi));
        cmpHeThongCapNhatDichVuMucGia.setEditable(coTheGhi);cmpHeThongCapNhatDichVuKhacThongTin.setEditable(coTheGhi);cmpHeThongCapNhatDichVuXetNghiemChiSo.setEditable(coTheGhi);
        cmpHeThongCapNhatDichVuXetNghiemKetQua.setEditable(coTheGhi);
        cmpHeThongCapNhatDichVuHoaChatXetNghiem.setEditable(coTheGhi);
    }
    // Kiểm tra xem có phải có thay đổi chưa lưu
    public boolean isDirty(){return daTaiThanhVien!=null&&!duongCoSo.equals(snapshotValues());}
    // Kiểm tra có được phép đóng
    public boolean canClose(){
        if(dangLuu){lblHeThongCapNhatDichVuDangTaiThongTinDich.setText("Đang lưu cấu hình. Vui lòng chờ hoàn tất.");return false;}
        return !isDirty()||(!GraphicsEnvironment.isHeadless()&&JOptionPane.showConfirmDialog(this,"Đóng và bỏ những thay đổi chưa lưu?","Cập Nhật Dịch Vụ",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION);
    }
    // Đóng cửa sổ và giải phóng tài nguyên
    public void dispose(){daGiaiPhong=true;}

    static final class Form extends DichVuCauHinhGiaoDien.ScrollableColumn {
        // Thêm dòng
        void addRow(int row,RowCell...cells){
            var pnlHeThongCapNhatDichVuDongChiTiet=new JPanel(new GridBagLayout());
            pnlHeThongCapNhatDichVuDongChiTiet.setOpaque(false);
            for(int i=0;i<cells.length;i++){
                var gbc=new GridBagConstraints();
                gbc.gridx=i;gbc.gridy=0;gbc.weightx=cells[i].weight();gbc.weighty=0;
                gbc.fill=GridBagConstraints.HORIZONTAL;gbc.anchor=GridBagConstraints.NORTH;
                gbc.insets=new Insets(0,i==0?0:8,0,0);
                cells[i].cmpHeThongCapNhatDichVuThanhPhan2().setPreferredSize(new Dimension(0,cells[i].cmpHeThongCapNhatDichVuThanhPhan2().getPreferredSize().height));
                cells[i].cmpHeThongCapNhatDichVuThanhPhan2().setMinimumSize(new Dimension(0,cells[i].cmpHeThongCapNhatDichVuThanhPhan2().getPreferredSize().height));
                pnlHeThongCapNhatDichVuDongChiTiet.add(cells[i].cmpHeThongCapNhatDichVuThanhPhan2(),gbc);
            }
            var rangBuocBoCucDong=new GridBagConstraints();
            rangBuocBoCucDong.gridx=0;rangBuocBoCucDong.gridy=row;rangBuocBoCucDong.weightx=1.0;rangBuocBoCucDong.weighty=0;
            rangBuocBoCucDong.fill=GridBagConstraints.HORIZONTAL;rangBuocBoCucDong.anchor=GridBagConstraints.NORTH;
            rangBuocBoCucDong.insets=new Insets(row==0?0:6,0,0,0);
            add(pnlHeThongCapNhatDichVuDongChiTiet,rangBuocBoCucDong);
        }
    }
    private static final class ReferenceTabs extends BasicTabbedPaneUI {
        @Override protected void installDefaults(){super.installDefaults();tabInsets=new Insets(6,14,6,14);contentBorderInsets=new Insets(0,0,0,0);tabAreaInsets=new Insets(4,0,0,0);selectedTabPadInsets=new Insets(0,0,0,0);}
        @Override protected int calculateTabWidth(int placement,int index,FontMetrics metrics){return super.calculateTabWidth(placement,index,metrics)+(index==0?20:0);}
        @Override protected void paintTabBackground(Graphics graphics,int placement,int index,int x,int y,int w,int h,boolean selected){
            Graphics2D g=(Graphics2D)graphics.create();g.setPaint(new GradientPaint(0,y,selected?new Color(250,252,254):new Color(222,239,253),0,y+h,new Color(177,205,228)));
            if(index==0)g.fillPolygon(new int[]{x,x+22,x+w,x+w},new int[]{y+h,y,y,y+h+6},4);
            else g.fillRoundRect(x,y,w,h+6,9,9);g.dispose();
        }
        @Override protected void paintTabBorder(Graphics g,int placement,int index,int x,int y,int w,int h,boolean selected){g.setColor(new Color(125,151,172));
            if(index==0){g.drawLine(x,y+h,x+22,y);g.drawLine(x+22,y,x+w-1,y);g.drawLine(x+w-1,y,x+w-1,y+h);}
            else g.drawRoundRect(x,y,w-1,h+6,9,9);}
        @Override protected void paintContentBorder(Graphics g,int placement,int selected){g.setColor(new Color(142,160,174));g.drawLine(0,calculateTabAreaHeight(placement,runCount,maxTabHeight),tabPane.getWidth(),calculateTabAreaHeight(placement,runCount,maxTabHeight));}
    }
    // Kiểm tra biểu tượng
    private static Icon checkIcon(boolean selected){return new Icon(){public int getIconWidth(){return 14;}public int getIconHeight(){return 14;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics g,int x,int y){g.setColor(Color.WHITE);g.fillRect(x,y,13,13);g.setColor(new Color(145,145,145));g.drawRect(x,y,13,13);
            if(selected){Graphics2D banSao=(Graphics2D)g.create();banSao.setColor(Color.BLACK);banSao.setStroke(new BasicStroke(2));banSao.drawLine(x+2,y+7,x+5,y+11);banSao.drawLine(x+5,y+11,x+12,y+2);banSao.dispose();}}};}
    // Lưu biểu tượng
    public static Icon saveIcon(){return saveIcon(38);}
    // Lưu biểu tượng
    public static Icon saveIcon(int size){return new Icon(){public int getIconWidth(){return size;}public int getIconHeight(){return size;}
        // Vẽ biểu tượng trên giao diện
        public void paintIcon(Component c,Graphics graphics,int x,int y){Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);double s=size/38.0;g.scale(s,s);
            g.setColor(new Color(112,55,145));g.fillRoundRect(2,2,34,34,2,2);
            g.setColor(Color.WHITE);g.fillRect(8,3,19,12);g.fillRect(8,22,22,12);g.setColor(new Color(112,55,145));g.fillRect(20,5,4,8);g.dispose();}};}
}
