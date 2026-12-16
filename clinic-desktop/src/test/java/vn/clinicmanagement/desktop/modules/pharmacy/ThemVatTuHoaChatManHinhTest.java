package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.VatTuHoaChatCauHinh;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.desktop.modules.pharmacy.components.ThemThuocDesktop;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.desktop.modules.pharmacy.ThemThuocManHinhTest.*;

class ThemVatTuHoaChatManHinhTest {
    static{System.setProperty("java.awt.headless","true");}
    static final ThemThuocDesktop.SaveAction SAVE=(id,fields,actor)->{
        VatTuHoaChatCauHinh.validate(fields);return KetQua.success(new CreateMatHangBienNhan(id==null?1:id,fields.get("maThuoc"),fields.get("tenThuoc")));
    };
    @Test void originalLayoutRemainsAndUnsupportedDrugFieldsAreDimmed()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var panel=ThemThuocDesktop.forMaterials(SAVE,null,null,null);assertTrue(countFields(panel,panel)>=65);
            for(String key:List.of("maThuocBHYT","maHoatChat","donViSuDung","duongDung","huongDan","giaBHYT","giaVienPhi","giaYeuCau","vatBan","soLoNhap","hanSuDung","keDon","thucPhamChucNang","nhomDuocLy","lamTron")){
                var input=panel.getField(key);assertNotNull(input);assertFalse(input.isEnabled(),key);
                if(input instanceof JTextField text){assertFalse(text.isEditable());assertEquals(new Color(225,228,232),text.getBackground());}
            }
            for(String key:List.of("maThuoc","tenThuoc","donViTinh","quyCach","nhomDichVu","loaiDichVu","giaMua","giaBan","canhBaoTon","nhomBHYT","khoa"))assertTrue(panel.getField(key).isEnabled(),key);
            for(var size:List.of(new Dimension(1280,680),new Dimension(1366,700))){
                panel.setSize(size);layout(panel);layout(panel);
                for(String key:VatTuHoaChatCauHinh.EDITABLE_FIELDS){var input=panel.getField(key);var bounds=SwingUtilities.convertRectangle(input.getParent(),input.getBounds(),panel);assertTrue(bounds.x+bounds.width<=size.width&&bounds.y+bounds.height<=size.height,key);}
                assertFalse(find(panel,JScrollPane.class).getVerticalScrollBar().isVisible());assertTrue(panel.getSaveButton().isEnabled());
            }
        });
    }
    @Test void creatingChemicalsUsesChemicalTypeAndOmitsDisabledDefaults()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var panel=ThemThuocDesktop.forMaterials(SAVE,null,null,null);
            ((JTextField)panel.getField("maThuoc")).setText("HC-QA");((JTextField)panel.getField("tenThuoc")).setText("Hóa chất thử");
            ((JComboBox<?>)panel.getField("donViTinh")).getEditor().setItem("Test");
            ((JComboBox<?>)panel.getField("nhomDichVu")).setSelectedItem("Hóa chất");
            var fields=panel.collectValues();assertEquals("HOA_CHAT",fields.get("loaiItem"));VatTuHoaChatCauHinh.validate(fields);
            for(String key:List.of("giaBHYT","giaYeuCau","vatBan","keDon","nhomDichVu","hanSuDung"))assertFalse(fields.containsKey(key),key);
        });
    }
    @Test void legacyChemicalRetainsStorageTypeAndArchivedDataWhenSaved()throws Exception{
        AtomicReference<Map<String,String>> saved=new AtomicReference<>();ThemThuocDesktop[] screen={null};
        var initial=new LinkedHashMap<>(Map.of("maThuoc","HC001","tenThuoc","Hóa chất pha loãng","donViTinh","Test","loaiItem","VAT_TU",VatTuHoaChatCauHinh.VERSION,"3","keDon","true","unseen","Giữ nguyên"));
        SwingUtilities.invokeAndWait(()->{
            var panel=ThemThuocDesktop.forMaterials((id,fields,actor)->{assertEquals(62,id);saved.set(fields);return SAVE.save(id,fields,actor);},62,initial,null);screen[0]=panel;
            assertEquals("Hóa chất",((JComboBox<?>)panel.getField("nhomDichVu")).getSelectedItem());assertFalse(panel.getField("nhomDichVu").isEnabled());
            ((JTextField)panel.getField("giaBan")).setText("18000");((JCheckBox)panel.getField("keDon")).setSelected(false);
            panel.getSaveButton().doClick();assertFalse(panel.getField("giaBan").isEnabled());
        });
        await(()->saved.get()!=null&&screen[0].getSaveButton().isEnabled());
        assertEquals("VAT_TU",saved.get().get("loaiItem"));assertEquals("true",saved.get().get("keDon"));assertEquals("Giữ nguyên",saved.get().get("unseen"));assertEquals("3",saved.get().get(VatTuHoaChatCauHinh.VERSION));
    }
    @Test void readOnlyAndMissingDataCannotWriteOrResetCode()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var fields=Map.of("maThuoc","VT001","tenThuoc","Bơm tiêm","donViTinh","Cái","loaiItem","VAT_TU");
            for(var panel:List.of(ThemThuocDesktop.forMaterials(null,1,fields,null),ThemThuocDesktop.forMaterials(SAVE,1,Map.of(),null))){
                assertFalse(panel.getField("tenThuoc").isEnabled());assertFalse(panel.getSaveButton().isEnabled());assertFalse(findButton(panel,"resetDrugCode").isEnabled());
            }
        });
    }
}
