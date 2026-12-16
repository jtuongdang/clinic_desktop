package vn.clinicmanagement.application.inventory;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import vn.clinicmanagement.application.catalog.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.VatTuHaoPhi;

/** Các trường danh mục thật; giữ tên khóa tương thích với biểu mẫu hiện có. */
public final class VatTuHoaChatCauHinh {
    public static final String VERSION="_itemVersion";
    public static final Set<String> EDITABLE_FIELDS=Set.of(
            "maThuoc","tenThuoc","donViTinh","tenHoatChat","hamLuong","nuocSanXuat","hangSanXuat",
            "soDangKy","quyCach","loaiDichVu","nhomBHYT","nongDo","theTich","maTuongDuong",
            "giaMua","giaBan","canhBaoTon","khoa");
    public static String catalogType(Map<String,String> fields){
        return VatTuHaoPhi.inferItemType(fields.get("loaiItem"),fields.get("maThuoc"),fields.get("loaiDichVu"),"");
    }
    public static BigDecimal number(Map<String,String> fields,String key){
        var value=DichVuCauHinh.number(fields.get(key));return value==null?BigDecimal.ZERO:value;
    }
    public static void validate(Map<String,String> fields){
        if(fields==null)throw new IllegalArgumentException("Thiếu thông tin vật tư / hóa chất.");
        if(!Set.of("VAT_TU","HOA_CHAT").contains(fields.getOrDefault("loaiItem","")))throw new IllegalArgumentException("Chọn loại vật tư hoặc hóa chất hợp lệ.");
        for(String key:Set.of("maThuoc","tenThuoc","donViTinh"))if(fields.getOrDefault(key,"").isBlank())throw new IllegalArgumentException("Nhập mã, tên và đơn vị tính vật tư / hóa chất.");
        for(var entry:Map.ofEntries(Map.entry("maThuoc",50),Map.entry("tenThuoc",255),Map.entry("donViTinh",50),
                Map.entry("tenHoatChat",255),Map.entry("hamLuong",100),Map.entry("nuocSanXuat",100),Map.entry("hangSanXuat",255),
                Map.entry("soDangKy",50),Map.entry("quyCach",255),Map.entry("loaiDichVu",100),Map.entry("nongDo",100),
                Map.entry("theTich",100),Map.entry("maTuongDuong",100)).entrySet())
            if(fields.getOrDefault(entry.getKey(),"").length()>entry.getValue())throw new IllegalArgumentException("Thông tin vật tư / hóa chất vượt quá độ dài cho phép.");
        for(String key:Set.of("giaMua","giaBan")){
            var n=number(fields,key);if(n.signum()<0||n.precision()-n.scale()>16||n.stripTrailingZeros().scale()>2)throw new IllegalArgumentException("Giá phải không âm, tối đa 2 chữ số thập phân.");
        }
        var minimum=number(fields,"canhBaoTon");
        if(minimum.signum()<0||minimum.stripTrailingZeros().scale()>0||minimum.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE))>0)throw new IllegalArgumentException("Cảnh báo tồn kho phải là số nguyên không âm.");
        if(!Set.of("Chưa xác định","Trong danh mục BHYT","Ngoài danh mục BHYT","").contains(fields.getOrDefault("nhomBHYT","")))throw new IllegalArgumentException("Chọn nhóm BHYT hợp lệ.");
    }
    private VatTuHoaChatCauHinh(){}
}
