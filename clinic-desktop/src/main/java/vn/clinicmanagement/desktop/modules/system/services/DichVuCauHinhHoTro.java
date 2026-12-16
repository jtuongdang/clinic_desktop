package vn.clinicmanagement.desktop.modules.system.services;

import java.awt.Color;
import java.util.Set;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Trường có nguồn lưu và có nơi sử dụng; các thiết lập dự kiến chỉ được xem. */
final class DichVuCauHinhHoTro {
    private static final Set<String> SUPPORTED=Set.of(
            "code","name","category","group","unit","insuranceCode","note","locked",
            "insurancePrice","hospitalPrice","servicePrice","foreignPrice",
            "consumedMaterials","consumedMaterialsDefinition","consumedMaterialsLegacy",
            "blockCancellation","noSeparateResult","labUnit","labNormalText","labSpecimenType",
            "clsReportInstructions","clsResultFormat","clsConclusionTemplate");
    static boolean supports(String key){return SUPPORTED.contains(key);}
    static void setEditable(JComponent component,String key,boolean writable){
        boolean enabled=writable&&supports(key);
        component.setEnabled(enabled);component.setFocusable(enabled);
        if(!supports(key))component.setToolTipText("Chưa có dữ liệu danh mục hoặc chức năng sử dụng thiết lập này.");
        if(component instanceof JTextComponent input){
            input.setEditable(enabled&&!"consumedMaterials".equals(key));
            input.setBackground(enabled?Color.WHITE:new Color(225,228,232));
            input.setDisabledTextColor(new Color(105,110,116));
        }else if(component instanceof JComboBox<?> combo){
            combo.setBackground(enabled?Color.WHITE:new Color(225,228,232));
            if(combo.isEditable()&&combo.getEditor().getEditorComponent() instanceof JTextComponent input){
                input.setEnabled(enabled);input.setEditable(enabled);input.setBackground(combo.getBackground());
                input.setDisabledTextColor(new Color(105,110,116));
            }
        }
    }
    private DichVuCauHinhHoTro(){}
}
