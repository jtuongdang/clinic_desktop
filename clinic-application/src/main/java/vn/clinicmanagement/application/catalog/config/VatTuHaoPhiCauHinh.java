package vn.clinicmanagement.application.catalog.config;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

/** A service consumption definition; selecting chemicals or supplies never issues physical stock. */
public record VatTuHaoPhiCauHinh(Stage giaiDoan,boolean lamTron,List<Line> cacDong) {
    public enum Stage {
        NONE(""),ORDER("Kê khi chỉ định"),START("Kê khi bắt đầu thực hiện"),RESULT("Kê khi trả kết quả"),
        ISSUE("Kê khi xuất kho"),EXECUTION_TIME("Kê khi nhập thời gian thực hiện");
        private final String tieuDeThanhVien;Stage(String title){this.tieuDeThanhVien=title;}public String title(){return tieuDeThanhVien;}
    }
    public record Line(int idMatHang,int idKho,String ma,String ten,String donVi,String quyCachDongGoi,String tenKho,BigDecimal soLuong,String loaiMatHang){
        public Line(int itemId,int warehouseId,String code,String name,String unit,String packing,String warehouseName,BigDecimal quantity){
            this(itemId,warehouseId,code,name,unit,packing,warehouseName,quantity,inferItemType("",code,warehouseName));
        }
        public Line {
            loaiMatHang=inferItemType(loaiMatHang,ma,tenKho);
            if(idMatHang<=0||idKho<0||soLuong==null||soLuong.signum()<=0||soLuong.scale()>4||soLuong.precision()-soLuong.scale()>16)throw new IllegalArgumentException("Hóa chất/vật tư và số lượng hao phí không hợp lệ.");
        }
        public String typeLabel(){return "HOA_CHAT".equals(loaiMatHang)?"Hóa chất":"Vật tư";}
        private static String inferItemType(String itemType,String code,String warehouseName){
            String loai=itemType==null?"":itemType.trim().toUpperCase(Locale.ROOT);
            if(loai.contains("HOA_CHAT")||loai.contains("HOACHAT"))return "HOA_CHAT";
            String viTri=warehouseName==null?"":Normalizer.normalize(warehouseName,Normalizer.Form.NFD)
                    .replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT);
            boolean cuHoaChat=(code!=null&&code.regionMatches(true,0,"HC",0,2))||viTri.contains("hoa chat");
            return cuHoaChat?"HOA_CHAT":(loai.isBlank()?"VAT_TU":loai);
        }
    }
    public VatTuHaoPhiCauHinh {
        giaiDoan=giaiDoan==null?Stage.NONE:giaiDoan;cacDong=List.copyOf(cacDong);
        if(cacDong.size()>100||cacDong.stream().map(l->l.idMatHang()+":"+l.idKho()).distinct().count()!=cacDong.size())throw new IllegalArgumentException("Danh sách có vật tư trùng hoặc quá 100 dòng.");
    }
    /** Warehouse 0 denotes a system definition; the execution department resolves stock later. */
    public boolean laCauHinhCapHeThong(){return cacDong.stream().allMatch(l->l.idKho()==0);}
    public static VatTuHaoPhiCauHinh empty(){return new VatTuHaoPhiCauHinh(Stage.NONE,false,List.of());}
    public void kiemTraCauHinhVatTuHaoPhi(){if(!cacDong.isEmpty()&&giaiDoan==Stage.NONE)throw new IllegalArgumentException("Chọn thời điểm kê vật tư hao phí.");}
    public String chuyenCauHinhSangChuoi(){
        Properties p=new Properties();p.setProperty("version","2");p.setProperty("stage",giaiDoan.name());p.setProperty("rounding",String.valueOf(lamTron));p.setProperty("count",String.valueOf(cacDong.size()));
        for(int i=0;i<cacDong.size();i++){var l=cacDong.get(i);String khoa="line."+i+".";
            p.setProperty(khoa+"item",String.valueOf(l.idMatHang()));p.setProperty(khoa+"warehouse",String.valueOf(l.idKho()));p.setProperty(khoa+"code",l.ma());p.setProperty(khoa+"name",l.ten());
            p.setProperty(khoa+"unit",l.donVi());p.setProperty(khoa+"packing",l.quyCachDongGoi());p.setProperty(khoa+"warehouseName",l.tenKho());p.setProperty(khoa+"quantity",l.soLuong().toPlainString());p.setProperty(khoa+"type",l.loaiMatHang());
        }
        try(var bytes=new ByteArrayOutputStream()){p.storeToXML(bytes,"Vật tư hao phí",StandardCharsets.UTF_8);return bytes.toString(StandardCharsets.UTF_8);}
        catch(IOException ex){throw new IllegalStateException("Không tạo được cấu hình hao phí.",ex);}
    }
    public static VatTuHaoPhiCauHinh docCauHinhVatTuHaoPhi(String value){
        if(value==null||value.isBlank())return empty();Properties p=new Properties();
        try(var bytes=new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8))){p.loadFromXML(bytes);
            String phienBan=p.getProperty("version");if(!"1".equals(phienBan)&&!"2".equals(phienBan))throw new IllegalArgumentException("Phiên bản cấu hình chưa hỗ trợ.");
            int soLuong=Integer.parseInt(p.getProperty("count"));if(soLuong<0||soLuong>100)throw new IllegalArgumentException("Số dòng không hợp lệ.");
            List<Line> cacDongChiTiet=new ArrayList<>();for(int i=0;i<soLuong;i++){String k="line."+i+".";cacDongChiTiet.add(new Line(Integer.parseInt(p.getProperty(k+"item")),Integer.parseInt(p.getProperty(k+"warehouse")),p.getProperty(k+"code",""),p.getProperty(k+"name",""),p.getProperty(k+"unit",""),p.getProperty(k+"packing",""),p.getProperty(k+"warehouseName",""),new BigDecimal(p.getProperty(k+"quantity")),p.getProperty(k+"type","")));}
            return new VatTuHaoPhiCauHinh(Stage.valueOf(p.getProperty("stage")),Boolean.parseBoolean(p.getProperty("rounding")),cacDongChiTiet);
        }catch(IOException|RuntimeException ex){throw new IllegalArgumentException("Không đọc được cấu hình vật tư hao phí. Nội dung cũ được giữ nguyên.",ex);}
    }
    public String displaySummary(){
        return String.join("; ",cacDong.stream().map(l->l.ten()+" ("+l.soLuong().stripTrailingZeros().toPlainString()+" "+l.donVi()+")").toList());
    }
    public String tomTatCauHinhVatTuHaoPhi(){
        if(cacDong.isEmpty())return "";
        String co=switch(giaiDoan){case ORDER->"KeKhiChiDinh";case START->"KeKhiBatDauThucHien";case RESULT->"KeKhiTraKetQua";case ISSUE->"KeKhiXuatKho";case EXECUTION_TIME->"KeKhiNhapThoiGianThucHien";default->"ChuaChonThoiDiem";};
        return "{\""+co+"\":1,\"WarehouseID\":"+cacDong.get(0).idKho()+",\"LamTron\":"+(lamTron?1:0)+",\"Items\":["+
                String.join(",",cacDong.stream().map(l->"{\"ItemID\":"+l.idMatHang()+",\"WarehouseID\":"+l.idKho()+",\"Quantity\":"+l.soLuong().toPlainString()+"}").toList())+"]}";
    }
}
