package vn.clinicmanagement.desktop.modules.pharmacy.thuoc;


import vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Biểu mẫu thuốc đầy đủ, các nhóm cùng nằm trên một màn hình laptop. */
public final class ThongTinThuocBieuMau extends JPanel {
    private static final Font VAN_BAN=new Font("Arial",Font.PLAIN,12);
    private final Map<String,JComponent> cacTruongThanhVien=new LinkedHashMap<>();
    private final JButton btnNhaThuocThongTinThuocLuu2=new JButton("▣  Lưu (F2)");
    private final JLabel lblNhaThuocThongTinThuocTrangThaiVien2=new JLabel(" ");
    @FunctionalInterface public interface SaveAction {
        KetQua<CreateMatHangBienNhan> save(Integer id,Map<String,String> fields,vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh actor);
    }
    private final SaveAction luuHanhDong;
    private final boolean cacVatTuThanhVien;
    private final Integer chinhSuaMaMatHang;
    private final Runnable daLuuThanhVien;
    private final Map<String,String> banGocCacGiaTri;
    private final boolean docDuoc;
    private JButton btnNhaThuocThongTinThuocMaDatLai;
    private boolean dangLuu;
    private final JPanel pnlNhaThuocThongTinThuocBieuMau=new JPanel();
    public ThongTinThuocBieuMau(CreateThuocDayDuHandler handler,Runnable saved){
        this(handler,null,null,saved);
    }
    public ThongTinThuocBieuMau(CreateThuocDayDuHandler handler,Integer editItemId,Map<String,String> initialValues,Runnable saved){
        this(handler==null?null:(id,fields,actor)->id==null?handler.handle(fields,actor):handler.handleUpdate(id,fields,actor),editItemId,initialValues,saved,false);
    }
    public static ThongTinThuocBieuMau forMaterials(SaveAction action,Integer editItemId,Map<String,String> initialValues,Runnable saved){
        return new ThongTinThuocBieuMau(action,editItemId,initialValues,saved,true);
    }
    private ThongTinThuocBieuMau(SaveAction action,Integer editItemId,Map<String,String> initialValues,Runnable saved,boolean materials){
        super(new BorderLayout());this.luuHanhDong=action;this.cacVatTuThanhVien=materials;this.chinhSuaMaMatHang=editItemId;this.daLuuThanhVien=saved;
        this.banGocCacGiaTri=initialValues==null?Map.of():Map.copyOf(initialValues);
        docDuoc=editItemId==null||(!banGocCacGiaTri.getOrDefault("maThuoc","").isBlank()&&!banGocCacGiaTri.getOrDefault("tenThuoc","").isBlank()&&!banGocCacGiaTri.getOrDefault("donViTinh","").isBlank()&&(!materials||Set.of("VAT_TU","HOA_CHAT").contains(banGocCacGiaTri.getOrDefault("loaiItem",""))));
        setPreferredSize(new Dimension(1280,680));setBackground(new Color(249,249,249));
        pnlNhaThuocThongTinThuocBieuMau.setLayout(new BoxLayout(pnlNhaThuocThongTinThuocBieuMau,BoxLayout.Y_AXIS));pnlNhaThuocThongTinThuocBieuMau.setBackground(getBackground());pnlNhaThuocThongTinThuocBieuMau.setBorder(new EmptyBorder(4,7,4,7));
        pnlNhaThuocThongTinThuocBieuMau.add(section("Thông tin cơ bản về thuốc"));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("maThuoc","Mã thuốc","code",1),field("maThuocBHYT","Mã thuốc BHYT","text",1),field("tenThuoc","Tên thuốc","text",4),field("donViTinh","Đơn vị tính","unit",1),field("donViSuDung","Đơn vị sử dụng","combo",1),field("hamLuong","Hàm lượng","text",1),field("nongDo","Nồng độ","text",1),field("theTich","Thể tích","text",1),field("dungMoi","Dung môi","combo",1)));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("maHoatChat","Mã hoạt chất","text",2),field("tenHoatChat","Tên hoạt chất","combo",4),field("duongDung","Đường dùng","combo",2),field("huongDan","Hướng dẫn sử dụng","text",4)));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("nuocSanXuat","Nước sản xuất","combo",2),field("hangSanXuat","Hãng sản xuất","combo",2),field("soDangKy","Số đăng ký","text",2),field("quyCach","Quy cách đóng gói","text",2),field("bietDuoc","Biệt dược","combo",1),field("soLoNhap","Số lô nhập","text",1),field("hanSuDung","Hạn sử dụng","date",2)));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("maVach","Mã vạch","text",1),field("maATC","Mã ATC","text",1),field("soQuyetDinh","Số quyết định trúng thầu","text",2),field("soGoiThau","Số gói thầu","text",2),field("nhomThau","Nhóm thầu","text",1),field("namThau","Năm thầu","text",1),field("maDuocQuocGia","Mã dược quốc gia","text",2),field("maTuongDuong","Mã tương đương","text",1),field("maDanhMucYHCT","Mã danh mục YHCT","text",1)));
        pnlNhaThuocThongTinThuocBieuMau.add(section("Thông tin kế toán, xuất nhập kho"));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("nhomDichVu","Nhóm dịch vụ","drug",2),field("loaiDichVu","Loại dịch vụ","group",2),field("nhomBHYT","Nhóm chi phí BHYT","insurance",2),field("nhomTaiKhoan","Nhóm tài khoản thu tiền","combo",2),field("nhomBaoCao","Nhóm báo cáo","combo",2),field("doiTuongMacDinh","Luôn chọn đối tượng khi chỉ định","combo",2)));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("giaBHYT","Giá BHYT","number",1),field("giaVienPhi","Giá viện phí","number",1),field("giaYeuCau","Giá yêu cầu","number",1),field("giaNuocNgoai","Giá nước ngoài","number",1),field("tyLeDungTuyen","Tỷ lệ thanh toán đúng tuyến (%)","percent",2),field("tyLeTraiTuyen","Tỷ lệ thanh toán trái tuyến (%)","percent",2),space(4)));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("giaMua","Giá mua","number",1),field("vatMua","Giá mua VAT (%)","number",1),field("giaBan","Giá bán","number",1),field("vatBan","Giá bán VAT (%)","number",1),field("canhBaoHSD","Cảnh báo HSD","integer",1),field("canhBaoTon","Cảnh báo tồn kho","integer",1),field("canhBaoKhaDung","Cảnh báo khả dụng","integer",2),field("canhBaoNgay","Cảnh báo sử dụng sau số ngày","integer",2),field("nhomHoaHong","Nhóm hoa hồng người giới thiệu","share",2)));
        pnlNhaThuocThongTinThuocBieuMau.add(section("Thông tin lâm sàng"));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("nhomQuanLy","Nhóm quản lý","combo",2),field("nhomNghienCuu","Nhóm nghiên cứu","combo",2),field("nhomBenhLy","Nhóm bệnh lý","combo",2),field("nhomPhacDo","Nhóm phác đồ","combo",2),field("nhomABCVEN","Nhóm ABC/VEN","combo",2),space(2)));
        pnlNhaThuocThongTinThuocBieuMau.add(row(field("nhomDuocLy","Nhóm dược lý","combo",2),field("tieuNhomDuocLy","Tiểu nhóm dược lý","combo",2),field("nhomQuyChe","Nhóm quy chế","combo",2),field("nhomLoiNhuan","Nhóm chia lợi nhuận","share",2),field("thuocDiKem","Thuốc đi kèm","text",2),field("hoatChatDiKem","Hoạt chất đi kèm","text",2)));
        pnlNhaThuocThongTinThuocBieuMau.add(section("Thông tin khác"));
        pnlNhaThuocThongTinThuocBieuMau.add(checkRow(new String[][]{{"khangSinh","Thuốc kháng sinh"},{"tanDuoc","Thuốc tân dược"},{"keDon","Thuốc kê đơn"},{"keDonTreEm","Thuốc kê đơn trẻ em"},{"viThuocYHCT","Vị thuốc y học cổ truyền"},{"chePhamYHCT","Chế phẩm y học cổ truyền"}}));
        pnlNhaThuocThongTinThuocBieuMau.add(checkRow(new String[][]{{"danhSTT","Đánh STT trong tờ điều trị"},{"thucPhamChucNang","Thực phẩm chức năng"},{"taiTro","Thuốc tài trợ"},{"lamTron","Tự động làm tròn số lượng"},{"keTheoLieu","Kê theo liều dùng/thể tích"}}));
        pnlNhaThuocThongTinThuocBieuMau.add(checkRow(new String[][]{{"keTheTichDiKem","Kê theo thể tích cho dịch truyền đi kèm"},{"khoa","Khóa"}}));
        JPanel pnlNhaThuocThongTinThuocTren=new JPanel(new BorderLayout());pnlNhaThuocThongTinThuocTren.setBackground(getBackground());pnlNhaThuocThongTinThuocTren.add(pnlNhaThuocThongTinThuocBieuMau,BorderLayout.NORTH);
        JScrollPane scrNhaThuocThongTinThuocCuon=new JScrollPane(pnlNhaThuocThongTinThuocTren);scrNhaThuocThongTinThuocCuon.setBorder(null);scrNhaThuocThongTinThuocCuon.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);scrNhaThuocThongTinThuocCuon.getVerticalScrollBar().setUnitIncrement(24);add(scrNhaThuocThongTinThuocCuon,BorderLayout.CENTER);
        JPanel pnlNhaThuocThongTinThuocChanTrang=new JPanel(new BorderLayout());pnlNhaThuocThongTinThuocChanTrang.setOpaque(false);pnlNhaThuocThongTinThuocChanTrang.setPreferredSize(new Dimension(100,43));pnlNhaThuocThongTinThuocChanTrang.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,new Color(180,180,190)),new EmptyBorder(4,7,4,7)));
        JButton btnNhaThuocThongTinThuocTrinhDon=new JButton("☰");btnNhaThuocThongTinThuocTrinhDon.setForeground(new Color(35,110,190));btnNhaThuocThongTinThuocTrinhDon.setFont(VAN_BAN.deriveFont(22f));btnNhaThuocThongTinThuocTrinhDon.setBorderPainted(false);btnNhaThuocThongTinThuocTrinhDon.setContentAreaFilled(false);pnlNhaThuocThongTinThuocChanTrang.add(btnNhaThuocThongTinThuocTrinhDon,BorderLayout.WEST);
        lblNhaThuocThongTinThuocTrangThaiVien2.setName("drugFormStatus");lblNhaThuocThongTinThuocTrangThaiVien2.setFont(VAN_BAN);pnlNhaThuocThongTinThuocChanTrang.add(lblNhaThuocThongTinThuocTrangThaiVien2,BorderLayout.CENTER);btnNhaThuocThongTinThuocLuu2.setFont(VAN_BAN.deriveFont(Font.BOLD,14f));btnNhaThuocThongTinThuocLuu2.addActionListener(e->save());btnNhaThuocThongTinThuocLuu2.setEnabled(luuHanhDong!=null);pnlNhaThuocThongTinThuocChanTrang.add(btnNhaThuocThongTinThuocLuu2,BorderLayout.EAST);add(pnlNhaThuocThongTinThuocChanTrang,BorderLayout.SOUTH);
        JPopupMenu pumNhaThuocThongTinThuocHanhDong=new JPopupMenu();JMenuItem mniNhaThuocThongTinThuocDong=new JMenuItem("Đóng");mniNhaThuocThongTinThuocDong.addActionListener(e->{Window cuaSo=SwingUtilities.getWindowAncestor(this);if(cuaSo!=null)cuaSo.dispose();});pumNhaThuocThongTinThuocHanhDong.add(mniNhaThuocThongTinThuocDong);btnNhaThuocThongTinThuocTrinhDon.addActionListener(e->{if(btnNhaThuocThongTinThuocTrinhDon.isShowing())pumNhaThuocThongTinThuocHanhDong.show(btnNhaThuocThongTinThuocTrinhDon,0,-pumNhaThuocThongTinThuocHanhDong.getPreferredSize().height);});
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("F2"),"save");getActionMap().put("save",new AbstractAction(){public void actionPerformed(java.awt.event.ActionEvent e){save();}});
        if(!banGocCacGiaTri.isEmpty())applyValues(banGocCacGiaTri);
        if(materials&&editItemId!=null&&!banGocCacGiaTri.isEmpty())((JComboBox<?>)cacTruongThanhVien.get("nhomDichVu")).setSelectedItem(
                "HOA_CHAT".equals(vn.clinicmanagement.application.inventory.config.VatTuHoaChatCauHinh.catalogType(banGocCacGiaTri))?"Hóa chất":"Vật tư");
        if(!docDuoc)lblNhaThuocThongTinThuocTrangThaiVien2.setText("Không tải được thông tin "+itemLabel()+". Đóng và mở lại để thử lại.");
        updateControls();
    }
    // Áp dụng các giá trị
    private void applyValues(Map<String,String> values){
        cacTruongThanhVien.forEach((key,cmpNhaThuocThongTinThuocNhapLieu3)->{
            if(!values.containsKey(key))return;
            String val=Objects.toString(values.get(key),"");
            if(cmpNhaThuocThongTinThuocNhapLieu3 instanceof JTextField txtNhaThuocThongTinThuocVanBan2)txtNhaThuocThongTinThuocVanBan2.setText(val);
            else if(cmpNhaThuocThongTinThuocNhapLieu3 instanceof JComboBox<?> cboNhaThuocThongTinThuocLuaChon2){
                if(cboNhaThuocThongTinThuocLuaChon2.isEditable())cboNhaThuocThongTinThuocLuaChon2.getEditor().setItem(val);
                else cboNhaThuocThongTinThuocLuaChon2.setSelectedItem(val);
            }else if(cmpNhaThuocThongTinThuocNhapLieu3 instanceof JCheckBox chkNhaThuocThongTinThuocTuyChon)chkNhaThuocThongTinThuocTuyChon.setSelected(Boolean.parseBoolean(val));
        });
    }
    // Tạo mục
    private JLabel section(String title){JLabel lblNhaThuocThongTinThuocThongTin=new JLabel(caption(title));lblNhaThuocThongTinThuocThongTin.setFont(VAN_BAN.deriveFont(Font.BOLD,16f));lblNhaThuocThongTinThuocThongTin.setBorder(new EmptyBorder(3,0,2,0));lblNhaThuocThongTinThuocThongTin.setAlignmentX(LEFT_ALIGNMENT);lblNhaThuocThongTinThuocThongTin.setMaximumSize(new Dimension(Integer.MAX_VALUE,25));lblNhaThuocThongTinThuocThongTin.setPreferredSize(new Dimension(100,25));return lblNhaThuocThongTinThuocThongTin;}
    private record Cell(JPanel pnlNhaThuocThongTinThuocKhung,int width){}
    // Xử lý space
    private Cell space(int width){JPanel pnlNhaThuocThongTinThuocTrong2=new JPanel();pnlNhaThuocThongTinThuocTrong2.setOpaque(false);return new Cell(pnlNhaThuocThongTinThuocTrong2,width);}
    // Tạo ô nhập
    private Cell field(String key,String title,String type,int width){
        JPanel pnlNhaThuocThongTinThuocKhung2=new JPanel(new BorderLayout(0,2));pnlNhaThuocThongTinThuocKhung2.setOpaque(false);pnlNhaThuocThongTinThuocKhung2.setBorder(new EmptyBorder(0,2,2,3));JLabel lblNhaThuocThongTinThuocThongTin2=new JLabel(caption(title));lblNhaThuocThongTinThuocThongTin2.setFont(VAN_BAN);pnlNhaThuocThongTinThuocKhung2.add(lblNhaThuocThongTinThuocThongTin2,BorderLayout.NORTH);
        JComponent cmpNhaThuocThongTinThuocDauVao;
        if(Set.of("combo","unit","group","insurance","share","drug").contains(type)){
            String[] cacGiaTri=switch(type){
                case "unit"->new String[]{"","Viên","Gói","Ống","Lọ","Chai","Hộp","Vỉ","ml","mg"};
                case "group"->cacVatTuThanhVien?new String[]{"","Vật tư y tế","Vật tư tiêu hao","Vật tư hóa chất","Vật tư nhà thuốc","Vật tư khác"}:new String[]{"","Thuốc viên","Thuốc khác","Thuốc Hen","Thuốc Hô Hấp","Thuốc Kháng Viêm","Thuốc Hạ Nhiệt - Giảm Đau","Thuốc Nhỏ Mũi","Thuốc Nhỏ Tai","Thuốc Dị Ứng","Thuốc Tiêu Hóa","Thuốc Kháng Sinh"};
                case "insurance"->new String[]{"Chưa xác định","Trong danh mục BHYT","Ngoài danh mục BHYT"};
                case "share"->new String[]{"(Không chia)"};
                case "drug"->cacVatTuThanhVien?new String[]{"Vật tư","Hóa chất"}:new String[]{"Thuốc"};
                default->"duongDung".equals(key)?new String[]{"","Uống","Tiêm tĩnh mạch","Tiêm bắp","Tiêm dưới da","Bôi ngoài da","Nhỏ mắt","Nhỏ mũi","Nhỏ tai","Xịt / Hít","Đặt","Ngậm dưới lưỡi"}
                        :"donViSuDung".equals(key)?new String[]{"","Viên","Gói","Ống","Lọ","ml","mg","Giọt","Liều","Nhát xịt"}
                        :new String[]{""};
            };
            JComboBox<String> cmpNhaThuocThongTinThuocDieuKhien=new JComboBox<>(cacGiaTri);cmpNhaThuocThongTinThuocDieuKhien.setEditable(!Set.of("insurance","drug").contains(type));cmpNhaThuocThongTinThuocDieuKhien.setFont(VAN_BAN.deriveFont(13f));cmpNhaThuocThongTinThuocDauVao=cmpNhaThuocThongTinThuocDieuKhien;
        }else{
            JTextField txtNhaThuocThongTinThuocVanBan=new JTextField();txtNhaThuocThongTinThuocVanBan.setFont(VAN_BAN.deriveFont(13f));
            if(Set.of("number","percent","integer").contains(type)){txtNhaThuocThongTinThuocVanBan.setHorizontalAlignment(SwingConstants.RIGHT);txtNhaThuocThongTinThuocVanBan.setText("percent".equals(type)?"100.00":"integer".equals(type)?"0":"0.00");}
            if("code".equals(type)){txtNhaThuocThongTinThuocVanBan.setText(nextCode());txtNhaThuocThongTinThuocVanBan.setForeground(new Color(190,0,0));txtNhaThuocThongTinThuocVanBan.setFont(VAN_BAN.deriveFont(Font.BOLD,13f));}
            if("date".equals(type))txtNhaThuocThongTinThuocVanBan.setToolTipText("dd/MM/yyyy");
            if("hamLuong".equals(key))txtNhaThuocThongTinThuocVanBan.setBackground(new Color(255,255,190));
            cmpNhaThuocThongTinThuocDauVao=txtNhaThuocThongTinThuocVanBan;
        }
        cmpNhaThuocThongTinThuocDauVao.setName(key);cmpNhaThuocThongTinThuocDauVao.setMinimumSize(new Dimension(0,24));cmpNhaThuocThongTinThuocDauVao.setPreferredSize(new Dimension(80,24));cmpNhaThuocThongTinThuocDauVao.getAccessibleContext().setAccessibleName(caption(title));cacTruongThanhVien.put(key,cmpNhaThuocThongTinThuocDauVao);
        if("code".equals(type)){JPanel pnlNhaThuocThongTinThuocBoChinhSua=new JPanel(new BorderLayout(1,0));pnlNhaThuocThongTinThuocBoChinhSua.setOpaque(false);JButton btnNhaThuocThongTinThuocDatLai=new JButton("↻");btnNhaThuocThongTinThuocMaDatLai=btnNhaThuocThongTinThuocDatLai;btnNhaThuocThongTinThuocDatLai.setName("resetDrugCode");btnNhaThuocThongTinThuocDatLai.setFont(VAN_BAN.deriveFont(14f));btnNhaThuocThongTinThuocDatLai.setMargin(new Insets(0,0,0,0));btnNhaThuocThongTinThuocDatLai.setPreferredSize(new Dimension(22,24));btnNhaThuocThongTinThuocDatLai.setToolTipText("Tạo mã "+itemLabel()+" mới");btnNhaThuocThongTinThuocDatLai.addActionListener(e->((JTextField)cmpNhaThuocThongTinThuocDauVao).setText(nextCode()));pnlNhaThuocThongTinThuocBoChinhSua.add(cmpNhaThuocThongTinThuocDauVao,BorderLayout.CENTER);pnlNhaThuocThongTinThuocBoChinhSua.add(btnNhaThuocThongTinThuocDatLai,BorderLayout.EAST);pnlNhaThuocThongTinThuocKhung2.add(pnlNhaThuocThongTinThuocBoChinhSua,BorderLayout.CENTER);}
        else pnlNhaThuocThongTinThuocKhung2.add(cmpNhaThuocThongTinThuocDauVao,BorderLayout.CENTER);
        return new Cell(pnlNhaThuocThongTinThuocKhung2,width);
    }
    // Xử lý dòng
    private JPanel row(Cell...cells){
        JPanel pnlNhaThuocThongTinThuocDong22=new JPanel(new GridBagLayout());pnlNhaThuocThongTinThuocDong22.setOpaque(false);pnlNhaThuocThongTinThuocDong22.setAlignmentX(LEFT_ALIGNMENT);pnlNhaThuocThongTinThuocDong22.setPreferredSize(new Dimension(100,46));pnlNhaThuocThongTinThuocDong22.setMaximumSize(new Dimension(Integer.MAX_VALUE,46));pnlNhaThuocThongTinThuocDong22.setMinimumSize(new Dimension(0,46));
        int x=0;for(Cell o:cells){GridBagConstraints c=new GridBagConstraints();c.gridx=x;c.gridy=0;c.gridwidth=o.width();c.weightx=o.width();c.weighty=1;c.fill=GridBagConstraints.BOTH;o.pnlNhaThuocThongTinThuocKhung().setMinimumSize(new Dimension(0,42));pnlNhaThuocThongTinThuocDong22.add(o.pnlNhaThuocThongTinThuocKhung(),c);x+=o.width();}return pnlNhaThuocThongTinThuocDong22;
    }
    // Kiểm tra dòng
    private JPanel checkRow(String[][] items){
        JPanel pnlNhaThuocThongTinThuocDong2=new JPanel(new GridLayout(1,items.length==2?3:6,3,0));pnlNhaThuocThongTinThuocDong2.setOpaque(false);pnlNhaThuocThongTinThuocDong2.setAlignmentX(LEFT_ALIGNMENT);pnlNhaThuocThongTinThuocDong2.setMaximumSize(new Dimension(Integer.MAX_VALUE,26));pnlNhaThuocThongTinThuocDong2.setPreferredSize(new Dimension(100,26));
        for(String[] phanTu:items){JCheckBox chkNhaThuocThongTinThuocDauVao=new JCheckBox(phanTu[1]);chkNhaThuocThongTinThuocDauVao.setFont(VAN_BAN);chkNhaThuocThongTinThuocDauVao.setOpaque(false);chkNhaThuocThongTinThuocDauVao.setName(phanTu[0]);chkNhaThuocThongTinThuocDauVao.setToolTipText(phanTu[1]);cacTruongThanhVien.put(phanTu[0],chkNhaThuocThongTinThuocDauVao);pnlNhaThuocThongTinThuocDong2.add(chkNhaThuocThongTinThuocDauVao);}
        for(int i=items.length;i<(items.length==2?3:6);i++)pnlNhaThuocThongTinThuocDong2.add(new JLabel());return pnlNhaThuocThongTinThuocDong2;
    }
    // Xử lý tiếp theo mã
    private String nextCode(){return (cacVatTuThanhVien?"VT":"THU")+java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyMMddHHmmssSSS"));}
    // Lấy các giá trị
    public Map<String,String> collectValues(){
        Map<String,String> ketQua=new LinkedHashMap<>(banGocCacGiaTri);cacTruongThanhVien.forEach((key,cmpNhaThuocThongTinThuocNhapLieu2)->{
            if(!DieuKhienTruongCauHinhThuoc.supports(key,cacVatTuThanhVien)||cacVatTuThanhVien&&"nhomDichVu".equals(key))return;
            String giaTri=cmpNhaThuocThongTinThuocNhapLieu2 instanceof JTextField txtNhaThuocThongTinThuocVanBan3?txtNhaThuocThongTinThuocVanBan3.getText():cmpNhaThuocThongTinThuocNhapLieu2 instanceof JComboBox<?> cboNhaThuocThongTinThuocLuaChon?Objects.toString(cboNhaThuocThongTinThuocLuaChon.isEditable()?cboNhaThuocThongTinThuocLuaChon.getEditor().getItem():cboNhaThuocThongTinThuocLuaChon.getSelectedItem(),""):cmpNhaThuocThongTinThuocNhapLieu2 instanceof JCheckBox chkNhaThuocThongTinThuocTuyChon2?Boolean.toString(chkNhaThuocThongTinThuocTuyChon2.isSelected()):"";ketQua.put(key,giaTri.trim());
        });
        if(cacVatTuThanhVien)ketQua.put("loaiItem",chinhSuaMaMatHang==null
                ?("Hóa chất".equals(((JComboBox<?>)cacTruongThanhVien.get("nhomDichVu")).getSelectedItem())?"HOA_CHAT":"VAT_TU")
                :banGocCacGiaTri.getOrDefault("loaiItem",""));
        return Map.copyOf(ketQua);
    }
    // Lưu dữ liệu giao diện
    private void save(){
        if(dangLuu||luuHanhDong==null||!docDuoc)return;Map<String,String> cacGiaTri=collectValues();var auth=KhamBenhPhienNguCanh.current();dangLuu=true;updateControls();lblNhaThuocThongTinThuocTrangThaiVien2.setText("Đang lưu "+itemLabel()+"...");
        new SwingWorker<KetQua<CreateMatHangBienNhan>,Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected KetQua<CreateMatHangBienNhan> doInBackground(){return luuHanhDong.save(chinhSuaMaMatHang,cacGiaTri,auth);}
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done(){
                try{var ketQua=get();if(ketQua.isFailure()){lblNhaThuocThongTinThuocTrangThaiVien2.setForeground(new Color(170,0,0));lblNhaThuocThongTinThuocTrangThaiVien2.setText(ketQua.getError().orElseThrow().thongDiep());}
                    else{if(daLuuThanhVien!=null)daLuuThanhVien.run();Window cuaSo=SwingUtilities.getWindowAncestor(ThongTinThuocBieuMau.this);if(cuaSo!=null)cuaSo.dispose();lblNhaThuocThongTinThuocTrangThaiVien2.setForeground(new Color(0,120,0));lblNhaThuocThongTinThuocTrangThaiVien2.setText("Đã lưu "+itemLabel()+" "+cacGiaTri.get("maThuoc"));}}
                catch(Exception ex){lblNhaThuocThongTinThuocTrangThaiVien2.setForeground(new Color(170,0,0));lblNhaThuocThongTinThuocTrangThaiVien2.setText("Không thể hoàn tất lưu "+itemLabel()+". Vui lòng kiểm tra danh mục trước khi thử lại.");}
                finally{dangLuu=false;updateControls();}
            }
        }.execute();
    }
    private void updateControls(){
        boolean coTheGhi=luuHanhDong!=null&&docDuoc&&!dangLuu;
        cacTruongThanhVien.forEach((key,cmpNhaThuocThongTinThuocNhapLieu)->DieuKhienTruongCauHinhThuoc.apply(cmpNhaThuocThongTinThuocNhapLieu,key,coTheGhi,cacVatTuThanhVien));
        if(cacVatTuThanhVien&&chinhSuaMaMatHang!=null){
            var cmpNhaThuocThongTinThuocLoai=cacTruongThanhVien.get("nhomDichVu");DieuKhienTruongCauHinhThuoc.apply(cmpNhaThuocThongTinThuocLoai,"nhomDichVu",false,true);cmpNhaThuocThongTinThuocLoai.setToolTipText("Loại danh mục của mặt hàng đã tạo được giữ nguyên.");
        }
        if(btnNhaThuocThongTinThuocMaDatLai!=null)btnNhaThuocThongTinThuocMaDatLai.setEnabled(coTheGhi);
        btnNhaThuocThongTinThuocLuu2.setEnabled(coTheGhi);
    }
    private String itemLabel(){return cacVatTuThanhVien?"vật tư / hóa chất":"thuốc";}
    private String caption(String title){
        if(!cacVatTuThanhVien)return title;
        return switch(title){
            case "Thông tin cơ bản về thuốc"->"Thông tin cơ bản về vật tư / hóa chất";
            case "Mã thuốc"->"Mã vật tư / hóa chất";case "Tên thuốc"->"Tên vật tư / hóa chất";
            case "Mã thuốc BHYT"->"Mã vật tư BHYT";case "Nhóm dịch vụ"->"Loại danh mục";case "Loại dịch vụ"->"Nhóm vật tư / hóa chất";
            default->title;
        };
    }
    // Lấy ô nhập
    public JComponent getField(String key){return cacTruongThanhVien.get(key);}
    // Lấy biểu mẫu
    public JPanel getForm(){return pnlNhaThuocThongTinThuocBieuMau;}
    // Lấy lưu nút bấm
    public JButton getSaveButton(){return btnNhaThuocThongTinThuocLuu2;}
}
