package vn.clinicmanagement.application.inventory.config;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;

/** Các trường danh mục thật; giữ tên khóa tương thích với biểu mẫu hiện có. */
public final class VatTuHoaChatCauHinh {
    public static final String PHIEN_BAN="_itemVersion";
    public static final Set<String> SUA_DUOC_CAC_TRUONG=Set.of(
            "maThuoc","maThuocBHYT","tenThuoc","donViTinh","tenHoatChat","hamLuong","nuocSanXuat","hangSanXuat",
            "soDangKy","quyCach","maVach","loaiDichVu","nhomBHYT","nongDo","theTich","maTuongDuong",
            "giaMua","vatMua","giaBan","canhBaoHSD","canhBaoTon","khoa");
    public static String catalogType(Map<String,String> fields){
        return VatTuHaoPhi.inferItemType(fields.get("loaiItem"),fields.get("maThuoc"),fields.get("loaiDichVu"),"");
    }
    public static BigDecimal number(Map<String,String> fields,String key){
        var giaTri=DichVuCauHinh.number(fields.get(key));return giaTri==null?BigDecimal.ZERO:giaTri;
    }
    public static void checkCauHinhVatTuHoaChat(Map<String,String> fields){
        if(fields==null)throw new IllegalArgumentException("Thiếu thông tin vật tư / hóa chất.");
        if(!Set.of("VAT_TU","HOA_CHAT").contains(fields.getOrDefault("loaiItem","")))throw new IllegalArgumentException("Chọn loại vật tư hoặc hóa chất hợp lệ.");
        for(String khoa2:Set.of("maThuoc","tenThuoc","donViTinh"))if(fields.getOrDefault(khoa2,"").isBlank())throw new IllegalArgumentException("Nhập mã, tên và đơn vị tính vật tư / hóa chất.");
        for(var banGhi:Map.ofEntries(Map.entry("maThuoc",50),Map.entry("maThuocBHYT",100),Map.entry("tenThuoc",255),Map.entry("donViTinh",50),
                Map.entry("tenHoatChat",255),Map.entry("hamLuong",100),Map.entry("nuocSanXuat",100),Map.entry("hangSanXuat",255),
                Map.entry("soDangKy",50),Map.entry("quyCach",255),Map.entry("maVach",100),Map.entry("loaiDichVu",100),Map.entry("nongDo",100),
                Map.entry("theTich",100),Map.entry("maTuongDuong",100)).entrySet())
            if(fields.getOrDefault(banGhi.getKey(),"").length()>banGhi.getValue())throw new IllegalArgumentException("Thông tin vật tư / hóa chất vượt quá độ dài cho phép.");
        for(String khoa2:Set.of("giaMua","giaBan")){
            var n=number(fields,khoa2);if(n.signum()<0||n.precision()-n.scale()>16||n.stripTrailingZeros().scale()>2)throw new IllegalArgumentException("Giá phải không âm, tối đa 2 chữ số thập phân.");
        }
        var vatMua=number(fields,"vatMua");
        if(vatMua.signum()<0||vatMua.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException("VAT giá mua phải từ 0 đến 100%.");
        for(String khoa2:Set.of("canhBaoTon","canhBaoHSD")){
            var toiThieu=number(fields,khoa2);
            if(toiThieu.signum()<0||toiThieu.stripTrailingZeros().scale()>0||toiThieu.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE))>0)throw new IllegalArgumentException("Cảnh báo tồn kho / HSD phải là số nguyên không âm.");
        }
        if(!Set.of("Chưa xác định","Trong danh mục BHYT","Ngoài danh mục BHYT","").contains(fields.getOrDefault("nhomBHYT","")))throw new IllegalArgumentException("Chọn nhóm BHYT hợp lệ.");
    }
    private VatTuHoaChatCauHinh(){}
}
