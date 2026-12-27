package vn.clinicmanagement.application.catalog.dto;

import java.math.BigDecimal;

/** Catalog material; warehouse 0 means no warehouse restriction. Absent tariffs stay null. */
public record VatTuHaoPhi(int id,String ma,String ten,String donVi,String quyCachDongGoi,String nhom,
        int idKho,String tenKho,BigDecimal giaBaoHiem,BigDecimal giaBenhVien,BigDecimal giaDichVu,
        String loaiMatHang) {
    public VatTuHaoPhi(int id,String code,String name,String unit,String packing,String group,
            int warehouseId,String warehouseName,BigDecimal insurancePrice,BigDecimal hospitalPrice,BigDecimal servicePrice) {
        this(id,code,name,unit,packing,group,warehouseId,warehouseName,insurancePrice,hospitalPrice,servicePrice,
                inferItemType("",code,group,warehouseName));
    }

    public VatTuHaoPhi {
        loaiMatHang=inferItemType(loaiMatHang,ma,nhom,tenKho);
    }

    public boolean isChemical() { return "HOA_CHAT".equals(loaiMatHang); }
    public String typeLabel() { return isChemical()?"Hóa chất":"Vật tư"; }

    public static String inferItemType(String itemType,String code,String group,String warehouseName) {
        String loai=itemType==null?"":itemType.trim().toUpperCase(java.util.Locale.ROOT);
        if(loai.contains("HOA_CHAT")||loai.contains("HOACHAT"))return "HOA_CHAT";
        boolean cuHoaChat=(code!=null&&code.regionMatches(true,0,"HC",0,2))
                ||hasChemicalMarker(group)||hasChemicalMarker(warehouseName);
        return cuHoaChat?"HOA_CHAT":(loai.isBlank()?"VAT_TU":loai);
    }

    private static boolean hasChemicalMarker(String value) {
        if(value==null)return false;
        String normalized=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(java.util.Locale.ROOT);
        return normalized.contains("hoa chat");
    }

    @Override public String toString(){return "["+typeLabel()+"] "+ten;}
}
