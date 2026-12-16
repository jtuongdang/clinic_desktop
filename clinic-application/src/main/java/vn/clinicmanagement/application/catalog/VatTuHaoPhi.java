package vn.clinicmanagement.application.catalog;

import java.math.BigDecimal;

/** Catalog material; warehouse 0 means no warehouse restriction. Absent tariffs stay null. */
public record VatTuHaoPhi(int id,String code,String name,String unit,String packing,String group,
        int warehouseId,String warehouseName,BigDecimal insurancePrice,BigDecimal hospitalPrice,BigDecimal servicePrice,
        String itemType) {
    public VatTuHaoPhi(int id,String code,String name,String unit,String packing,String group,
            int warehouseId,String warehouseName,BigDecimal insurancePrice,BigDecimal hospitalPrice,BigDecimal servicePrice) {
        this(id,code,name,unit,packing,group,warehouseId,warehouseName,insurancePrice,hospitalPrice,servicePrice,
                inferItemType("",code,group,warehouseName));
    }

    public VatTuHaoPhi {
        itemType=inferItemType(itemType,code,group,warehouseName);
    }

    public boolean isChemical() { return "HOA_CHAT".equals(itemType); }
    public String typeLabel() { return isChemical()?"Hóa chất":"Vật tư"; }

    public static String inferItemType(String itemType,String code,String group,String warehouseName) {
        String type=itemType==null?"":itemType.trim().toUpperCase(java.util.Locale.ROOT);
        if(type.contains("HOA_CHAT")||type.contains("HOACHAT"))return "HOA_CHAT";
        boolean legacyChemical=(code!=null&&code.regionMatches(true,0,"HC",0,2))
                ||hasChemicalMarker(group)||hasChemicalMarker(warehouseName);
        return legacyChemical?"HOA_CHAT":(type.isBlank()?"VAT_TU":type);
    }

    private static boolean hasChemicalMarker(String value) {
        if(value==null)return false;
        String normalized=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(java.util.Locale.ROOT);
        return normalized.contains("hoa chat");
    }

    @Override public String toString(){return "["+typeLabel()+"] "+name;}
}
