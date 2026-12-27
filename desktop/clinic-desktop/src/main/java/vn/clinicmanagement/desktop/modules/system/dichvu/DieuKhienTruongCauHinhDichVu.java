package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.desktop.modules.system.dichvu.DieuKhienTruongCauHinhDichVu;


import java.awt.Color;
import java.util.Set;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Trường có nguồn lưu và có nơi sử dụng; các thiết lập dự kiến chỉ được xem. */
public final class DieuKhienTruongCauHinhDichVu {
    private static final Set<String> DUOC_HO_TRO=Set.of(
            "code","name","category","group","unit","insuranceCode","note","locked",
            "insurancePrice","hospitalPrice","servicePrice","foreignPrice",
            "consumedMaterials","consumedMaterialsDefinition","consumedMaterialsLegacy",
            "blockCancellation","noSeparateResult","labUnit","labNormalText","labSpecimenType",
            "clsReportInstructions","clsResultFormat","clsConclusionTemplate");
    public static boolean supports(String key){return DUOC_HO_TRO.contains(key);}
    public static void setEditable(JComponent cmpHeThongDichVuCauHinhThanhPhan,String key,boolean writable){
        boolean enabled=writable&&supports(key);
        cmpHeThongDichVuCauHinhThanhPhan.setEnabled(enabled);cmpHeThongDichVuCauHinhThanhPhan.setFocusable(enabled);
        if(!supports(key))cmpHeThongDichVuCauHinhThanhPhan.setToolTipText("Chưa có dữ liệu danh mục hoặc chức năng sử dụng thiết lập này.");
        if(cmpHeThongDichVuCauHinhThanhPhan instanceof JTextComponent txtHeThongDichVuCauHinhDauVao2){
            txtHeThongDichVuCauHinhDauVao2.setEditable(enabled&&!"consumedMaterials".equals(key));
            txtHeThongDichVuCauHinhDauVao2.setBackground(enabled?Color.WHITE:new Color(225,228,232));
            txtHeThongDichVuCauHinhDauVao2.setDisabledTextColor(new Color(105,110,116));
        }else if(cmpHeThongDichVuCauHinhThanhPhan instanceof JComboBox<?> cboHeThongDichVuCauHinhLuaChon){
            cboHeThongDichVuCauHinhLuaChon.setBackground(enabled?Color.WHITE:new Color(225,228,232));
            if(cboHeThongDichVuCauHinhLuaChon.isEditable()&&cboHeThongDichVuCauHinhLuaChon.getEditor().getEditorComponent() instanceof JTextComponent txtHeThongDichVuCauHinhDauVao){
                txtHeThongDichVuCauHinhDauVao.setEnabled(enabled);txtHeThongDichVuCauHinhDauVao.setEditable(enabled);txtHeThongDichVuCauHinhDauVao.setBackground(cboHeThongDichVuCauHinhLuaChon.getBackground());
                txtHeThongDichVuCauHinhDauVao.setDisabledTextColor(new Color(105,110,116));
            }
        }
    }
    private DieuKhienTruongCauHinhDichVu(){}
}
