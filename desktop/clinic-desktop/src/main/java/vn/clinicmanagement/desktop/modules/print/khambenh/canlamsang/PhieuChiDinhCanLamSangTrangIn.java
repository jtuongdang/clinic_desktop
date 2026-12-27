package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.OrderItem;
import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.awt.geom.Rectangle2D;
import java.awt.print.*;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung.safeStr;

/** A4 renderer shared by preview, printing and PDF; all pagination uses unscaled paper coordinates. */
public final class PhieuChiDinhCanLamSangTrangIn extends JPanel implements Printable {
    public static final int CHIEU_RONG_THANH_VIEN=858, CHIEU_CAO=1214, KHOANG_CACH=18;
    private static final int X=43, CHIEU_RONG_BANG=767, DONG_CHI_TIET=24, TOI_DA_DUOI=1000;
    private static final int[] COT={350,73,76,168,100};
    private static final Font VAN_BAN=UngDungPhongChu.VAN_BAN_CLS, DAM=UngDungPhongChu.CLS_DAM,
            NGHIENG=UngDungPhongChu.CLS_NGHIENG;
    private static final FontRenderContext NGU_CANH_VE_CHU=new FontRenderContext(null,true,true);
    private record Row(int kind,List<List<String>> cells,int height) { }
    private record Page(List<Row> rows) { }
    private record Room(String department,String queue,String barcode,String location) { }
    private final ClinicalOrderData duLieuThanhVien;
    private final List<Page> cacTrangThanhVien=new ArrayList<>();
    private final List<String> cacDongChiTietBenhNhan=new ArrayList<>();
    private final int bangTren,benhNhanTren;
    private double hienThiTyLe=1;

    public PhieuChiDinhCanLamSangTrangIn(ClinicalOrderData data) {
        this.duLieuThanhVien=data;setOpaque(false);setName("cls.paper");
        if(data!=null) {
            cacDongChiTietBenhNhan.addAll(wrap("- Địa chỉ: "+safeStr(data.diaChiBenhNhan()),VAN_BAN,CHIEU_RONG_BANG));
            cacDongChiTietBenhNhan.addAll(wrap("- Đối tượng: "+subject(),VAN_BAN,CHIEU_RONG_BANG));
            cacDongChiTietBenhNhan.addAll(wrap("- Khoa phòng: "+safeStr(data.khoaBenhNhan())+"                 Phòng/Giường: /",VAN_BAN,CHIEU_RONG_BANG));
            cacDongChiTietBenhNhan.addAll(wrap("- Chẩn đoán: "+safeStr(data.chanDoanBenhNhan()),VAN_BAN,CHIEU_RONG_BANG));
            cacDongChiTietBenhNhan.add("- Chẩn đoán kèm theo: -");
        }
        int cacDongChiTietDauTien=data==null?1:Math.max(wrap("- Họ tên người bệnh: "+safeStr(data.tenBenhNhan()),DAM,310).size(),
                Math.max(wrap("NS: "+safeStr(data.namSinhBenhNhan())+" ("+safeStr(data.tuoiBenhNhan())+" tuổi)",VAN_BAN,175).size(),wrap("Giới tính: "+safeStr(data.gioiTinhBenhNhan()),VAN_BAN,205).size()));
        benhNhanTren=239+Math.max(0,cacDongChiTietDauTien-1)*DONG_CHI_TIET;
        bangTren=benhNhanTren+cacDongChiTietBenhNhan.size()*24;paginate();
    }
    // Xử lý subject
    public String subject() {
        if(duLieuThanhVien==null)return "";
        String huyHieu=safeStr(duLieuThanhVien.soNgayConLai());
        if(huyHieu.toUpperCase(java.util.Locale.ROOT).contains("BHYT")||huyHieu.equalsIgnoreCase("Viện phí"))return huyHieu;
        return safeStr(duLieuThanhVien.theBHYTBenhNhan()).isEmpty()?"Viện phí":"BHYT";
    }
    // Xử lý trang số lượng
    public int pageCount(){return cacTrangThanhVien.size();}
    // Gán display scale
    public void setDisplayScale(double value){if(hienThiTyLe!=value){hienThiTyLe=value;revalidate();}}
    // Xử lý paginate
    @Override public Dimension getPreferredSize(){return new Dimension((int)Math.round(CHIEU_RONG_THANH_VIEN*hienThiTyLe),(int)Math.round((CHIEU_CAO*cacTrangThanhVien.size()+KHOANG_CACH*(cacTrangThanhVien.size()-1))*hienThiTyLe));}
    private void paginate() {
        List<Row> cacDong=new ArrayList<>();
        if(duLieuThanhVien!=null){
            Map<Room,Map<String,List<OrderItem>>> cacPhong=new LinkedHashMap<>();
            for(OrderItem phanTu:duLieuThanhVien.cacMatHang()) {
                Room phong=new Room(safeStr(phanTu.khoa()).isEmpty()?safeStr(phanTu.nhom()):safeStr(phanTu.khoa()),safeStr(phanTu.soThuTu()),safeStr(phanTu.maVach()),safeStr(phanTu.viTri()));
                cacPhong.computeIfAbsent(phong,k->new LinkedHashMap<>()).computeIfAbsent(safeStr(phanTu.phanNhom()),k->new ArrayList<>()).add(phanTu);
            }
            int chiSoPhong=0;
            for(var banGhi:cacPhong.entrySet()) {
                Room r=banGhi.getKey();String tieuDe=roman(++chiSoPhong)+". "+r.department();
                if(!r.queue().isEmpty())tieuDe+=", STT [ "+r.queue()+" ]";
                if(!r.barcode().isEmpty())tieuDe+=", Barcode [ "+r.barcode()+" ]";
                if(!r.location().isEmpty())tieuDe+=" ( "+r.location()+" )";
                cacDong.add(merged(0,tieuDe));
                for(var nhomPhu:banGhi.getValue().entrySet()) {
                    if(!nhomPhu.getKey().isEmpty())cacDong.add(merged(1,nhomPhu.getKey()));
                    int i=0;
                    for(OrderItem phanTu:nhomPhu.getValue()) {
                        String[] vanBan={(++i)+". "+safeStr(phanTu.ten()),safeStr(phanTu.donVi()),safeStr(phanTu.soLuong()),safeStr(phanTu.ghiChu()),safeStr(phanTu.daThucHien())};
                        List<List<String>> cacO=new ArrayList<>();int cacDongChiTiet=1;
                        for(int c=0;c<5;c++){List<String> daBao=wrap(vanBan[c],VAN_BAN,COT[c]-14);cacO.add(daBao);cacDongChiTiet=Math.max(cacDongChiTiet,daBao.size());}
                        // Split an exceptionally long service into bounded fragments, retaining every line.
                        for(int doLech=0;doLech<cacDongChiTiet;doLech+=12){List<List<String>> doan=new ArrayList<>();int soLuong=Math.min(12,cacDongChiTiet-doLech);
                            for(List<String> o:cacO)doan.add(doLech>=o.size()?List.of():List.copyOf(o.subList(doLech,Math.min(o.size(),doLech+soLuong))));
                            cacDong.add(new Row(2,doan,soLuong*DONG_CHI_TIET+6));
                        }
                    }
                }
            }
        }
        List<Row> hienTai=new ArrayList<>();int y=bangTren+56;
        for(int i=0;i<cacDong.size();i++) {
            Row dong=cacDong.get(i);int required=dong.height();
            if(dong.kind()<2)for(int j=i+1;j<cacDong.size();j++){required+=cacDong.get(j).height();if(cacDong.get(j).kind()==2)break;}
            if(y+required>TOI_DA_DUOI&&!hienTai.isEmpty()){cacTrangThanhVien.add(new Page(List.copyOf(hienTai)));hienTai.clear();y=bangTren+56;}
            hienTai.add(dong);y+=dong.height();
        }
        cacTrangThanhVien.add(new Page(List.copyOf(hienTai)));
    }
    // Xử lý merged
    private static Row merged(int kind,String text){List<String> cacDongChiTiet=wrap(text,kind==0?DAM:NGHIENG,CHIEU_RONG_BANG-14);return new Row(kind,List.of(cacDongChiTiet),cacDongChiTiet.size()*DONG_CHI_TIET+6);}
    // Bọc giao diện
    static List<String> wrap(String text,Font font,int width) {
        List<String> cacDongChiTiet=new ArrayList<>();
        for(String doanVan:safeStr(text).split("\\R",-1)) {
            if(doanVan.isEmpty()){cacDongChiTiet.add("");continue;}
            AttributedString attributed=new AttributedString(doanVan);attributed.addAttribute(TextAttribute.FONT,font);
            LineBreakMeasurer boNgat=new LineBreakMeasurer(attributed.getIterator(),NGU_CANH_VE_CHU);int ketThuc=doanVan.length();
            while(boNgat.getPosition()<ketThuc){int batDau=boNgat.getPosition();boNgat.nextLayout(Math.max(1,width));cacDongChiTiet.add(doanVan.substring(batDau,boNgat.getPosition()).stripTrailing());}
        }return cacDongChiTiet;
    }
    @Override protected void paintComponent(Graphics graphics){
        Graphics2D g=(Graphics2D)graphics.create();g.scale(hienThiTyLe,hienThiTyLe);
        for(int i=0;i<cacTrangThanhVien.size();i++){Graphics2D tuoiBenhNhan=(Graphics2D)g.create();tuoiBenhNhan.translate(0,i*(CHIEU_CAO+KHOANG_CACH));render(tuoiBenhNhan,i,true);tuoiBenhNhan.dispose();}g.dispose();
    }
    // Hiển thị
    private void render(Graphics2D g,int page,boolean preview) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);g.fillRect(0,0,CHIEU_RONG_THANH_VIEN,CHIEU_CAO);g.setColor(Color.BLACK);
        if(duLieuThanhVien==null){center(g,"Chưa chọn phiếu chỉ định cận lâm sàng",DAM,0,CHIEU_RONG_THANH_VIEN,220);return;}
        // No hospital logo: the upper-left paper area intentionally remains white.
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        center(g, coSo.upperFacilityName(), DAM, 210, 340, 84);
        center(g, coSo.address(), VAN_BAN, 210, 340, 107);
        center(g,"PID: "+safeStr(duLieuThanhVien.maPID()),VAN_BAN,625,185,40);
        ClsMaVach.draw(g,safeStr(duLieuThanhVien.maPID()),638,51,158,33);
        center(g,"Số BA: "+safeStr(duLieuThanhVien.maBenhAn()),VAN_BAN,610,210,112);
        center(g,"PHIẾU CHỈ ĐỊNH CẬN LÂM SÀNG",UngDungPhongChu.TIEU_DE_CLS,0,CHIEU_RONG_THANH_VIEN,172);
        List<String> ten=wrap("- Họ tên người bệnh: "+safeStr(duLieuThanhVien.tenBenhNhan()),DAM,310);
        drawLines(g,ten,DAM,X,204);drawLines(g,wrap("NS: "+safeStr(duLieuThanhVien.namSinhBenhNhan())+" ("+safeStr(duLieuThanhVien.tuoiBenhNhan())+" tuổi)",VAN_BAN,175),VAN_BAN,368,204);
        drawLines(g,wrap("Giới tính: "+safeStr(duLieuThanhVien.gioiTinhBenhNhan()),VAN_BAN,205),VAN_BAN,547,204);
        drawLines(g,cacDongChiTietBenhNhan,VAN_BAN,X,benhNhanTren);
        int y=bangTren;g.setStroke(new BasicStroke(1.3f));
        int x=X;String[] cacTieuDe={"Tên dịch vụ","Đơn vị\ntính","Số\nlượng","Ghi chú","Đã thực\nhiện"};
        for(int c=0;c<5;c++){g.drawRect(x,y,COT[c],56);List<String> cacDongChiTiet=List.of(cacTieuDe[c].split("\n"));for(int dongChiTiet=0;dongChiTiet<cacDongChiTiet.size();dongChiTiet++)center(g,cacDongChiTiet.get(dongChiTiet),DAM,x,COT[c],y+(56-cacDongChiTiet.size()*DONG_CHI_TIET)/2+20+dongChiTiet*DONG_CHI_TIET);x+=COT[c];}
        y+=56;
        for(Row dong:cacTrangThanhVien.get(page).rows()) {
            if(dong.kind()<2){g.drawRect(X,y,CHIEU_RONG_BANG,dong.height());drawLines(g,dong.cells().get(0),dong.kind()==0?DAM:NGHIENG,X+7+(dong.kind()==1?10:0),y+3);}
            else {x=X;for(int c=0;c<5;c++){g.drawRect(x,y,COT[c],dong.height());List<String> cacDongChiTiet=dong.cells().get(c);
                if(c==1||c==2)for(int i=0;i<cacDongChiTiet.size();i++)center(g,cacDongChiTiet.get(i),VAN_BAN,x,COT[c],y+(dong.height()-cacDongChiTiet.size()*DONG_CHI_TIET)/2+20+i*DONG_CHI_TIET);
                else drawLines(g,cacDongChiTiet,VAN_BAN,x+7,y+3);x+=COT[c];}}
            y+=dong.height();
        }
        if(page==cacTrangThanhVien.size()-1) {
            center(g,safeStr(duLieuThanhVien.thoiDiemChiDinh()),NGHIENG,444,357,y+48);
            center(g,"BÁC SĨ CHỈ ĐỊNH",DAM,444,357,y+78);
            center(g,"(Ký, ghi rõ họ tên)",NGHIENG,444,357,y+102);
        }
        if(cacTrangThanhVien.size()>1){g.setColor(Color.BLACK);center(g,"Trang "+(page+1)+" / "+cacTrangThanhVien.size(),VAN_BAN,0,CHIEU_RONG_THANH_VIEN,CHIEU_CAO-24);}
    }
    // Vẽ các dòng
    private static void drawLines(Graphics2D g,List<String> lines,Font font,int x,int y){g.setFont(font);for(int i=0;i<lines.size();i++)g.drawString(lines.get(i),x,y+20+i*DONG_CHI_TIET);}
    // Căn giữa
    private static void center(Graphics2D g,String text,Font font,int x,int width,int baseline){g.setFont(font);g.drawString(text,x+(width-g.getFontMetrics().stringWidth(text))/2,baseline);}
    // Xử lý roman
    private static String roman(int n){return n<11?new String[]{"","I","II","III","IV","V","VI","VII","VIII","IX","X"}[n]:String.valueOf(n);}
    // Xử lý trang format
    public PageFormat pageFormat(){Paper giay=new Paper();giay.setSize(595.28,841.89);giay.setImageableArea(0,0,595.28,841.89);PageFormat dinhDang=new PageFormat();dinhDang.setPaper(giay);return dinhDang;}
    @Override public int print(Graphics graphics,PageFormat format,int index) {
        if(index<0||index>=cacTrangThanhVien.size())return NO_SUCH_PAGE;
        Graphics2D g=(Graphics2D)graphics.create();g.translate(format.getImageableX(),format.getImageableY());double vuaKhung=Math.min(format.getImageableWidth()/CHIEU_RONG_THANH_VIEN,format.getImageableHeight()/CHIEU_CAO);g.scale(vuaKhung,vuaKhung);render(g,index,false);g.dispose();return PAGE_EXISTS;
    }
}
