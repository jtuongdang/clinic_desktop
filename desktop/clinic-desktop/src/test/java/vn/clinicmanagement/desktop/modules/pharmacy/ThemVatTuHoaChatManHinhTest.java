package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.config.VatTuHoaChatCauHinh;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.ThongTinThuocBieuMau;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.desktop.modules.pharmacy.ThemThuocManHinhTest.*;

class ThemVatTuHoaChatManHinhTest {
    static{System.setProperty("java.awt.headless","true");}
    static final ThongTinThuocBieuMau.SaveAction LUU=(id,fields,actor)->{
        VatTuHoaChatCauHinh.checkCauHinhVatTuHoaChat(fields);return KetQua.success(new CreateMatHangBienNhan(id==null?1:id,fields.get("maThuoc"),fields.get("tenThuoc")));
    };
    @Test void originalLayoutRemainsAndUnsupportedDrugFieldsAreDimmed()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var bangDieuKhien=ThongTinThuocBieuMau.forMaterials(LUU,null,null,null);assertTrue(countFields(bangDieuKhien,bangDieuKhien)>=65);
            for(String khoa2:List.of("maHoatChat","donViSuDung","duongDung","huongDan","giaBHYT","giaVienPhi","giaYeuCau","vatBan","soLoNhap","hanSuDung","keDon","thucPhamChucNang","nhomDuocLy","lamTron")){
                var dauVao=bangDieuKhien.getField(khoa2);assertNotNull(dauVao);assertFalse(dauVao.isEnabled(),khoa2);
                if(dauVao instanceof JTextField vanBan){assertFalse(vanBan.isEditable());assertEquals(new Color(225,228,232),vanBan.getBackground());}
            }
            for(String khoa2:List.of("maThuoc","maThuocBHYT","tenThuoc","donViTinh","quyCach","maVach","nhomDichVu","loaiDichVu","giaMua","vatMua","giaBan","canhBaoHSD","canhBaoTon","nhomBHYT","khoa"))assertTrue(bangDieuKhien.getField(khoa2).isEnabled(),khoa2);
            for(var kichThuoc:List.of(new Dimension(1280,680),new Dimension(1366,700))){
                bangDieuKhien.setSize(kichThuoc);layout(bangDieuKhien);layout(bangDieuKhien);
                for(String khoa2:VatTuHoaChatCauHinh.SUA_DUOC_CAC_TRUONG){var dauVao=bangDieuKhien.getField(khoa2);var gioiHan=SwingUtilities.convertRectangle(dauVao.getParent(),dauVao.getBounds(),bangDieuKhien);assertTrue(gioiHan.x+gioiHan.width<=kichThuoc.width&&gioiHan.y+gioiHan.height<=kichThuoc.height,khoa2);}
                assertFalse(find(bangDieuKhien,JScrollPane.class).getVerticalScrollBar().isVisible());assertTrue(bangDieuKhien.getSaveButton().isEnabled());
            }
        });
    }
    @Test void creatingChemicalsUsesChemicalTypeAndOmitsDisabledDefaults()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var bangDieuKhien=ThongTinThuocBieuMau.forMaterials(LUU,null,null,null);
            ((JTextField)bangDieuKhien.getField("maThuoc")).setText("HC-QA");((JTextField)bangDieuKhien.getField("tenThuoc")).setText("Hóa chất thử");
            ((JComboBox<?>)bangDieuKhien.getField("donViTinh")).getEditor().setItem("Test");
            ((JComboBox<?>)bangDieuKhien.getField("nhomDichVu")).setSelectedItem("Hóa chất");
            var cacTruong=bangDieuKhien.collectValues();assertEquals("HOA_CHAT",cacTruong.get("loaiItem"));VatTuHoaChatCauHinh.checkCauHinhVatTuHoaChat(cacTruong);
            for(String khoa2:List.of("giaBHYT","giaYeuCau","vatBan","keDon","nhomDichVu","hanSuDung"))assertFalse(cacTruong.containsKey(khoa2),khoa2);
        });
    }
    @Test void legacyChemicalRetainsStorageTypeAndArchivedDataWhenSaved()throws Exception{
        AtomicReference<Map<String,String>> daLuu=new AtomicReference<>();ThongTinThuocBieuMau[] manHinh={null};
        var banDau=new LinkedHashMap<>(Map.of("maThuoc","HC001","tenThuoc","Hóa chất pha loãng","donViTinh","Test","loaiItem","VAT_TU",VatTuHoaChatCauHinh.PHIEN_BAN,"3","keDon","true","unseen","Giữ nguyên"));
        SwingUtilities.invokeAndWait(()->{
            var bangDieuKhien=ThongTinThuocBieuMau.forMaterials((id,fields,actor)->{assertEquals(62,id);daLuu.set(fields);return LUU.save(id,fields,actor);},62,banDau,null);manHinh[0]=bangDieuKhien;
            assertEquals("Hóa chất",((JComboBox<?>)bangDieuKhien.getField("nhomDichVu")).getSelectedItem());assertFalse(bangDieuKhien.getField("nhomDichVu").isEnabled());
            ((JTextField)bangDieuKhien.getField("giaBan")).setText("18000");((JCheckBox)bangDieuKhien.getField("keDon")).setSelected(false);
            bangDieuKhien.getSaveButton().doClick();assertFalse(bangDieuKhien.getField("giaBan").isEnabled());
        });
        await(()->daLuu.get()!=null&&manHinh[0].getSaveButton().isEnabled());
        assertEquals("VAT_TU",daLuu.get().get("loaiItem"));assertEquals("true",daLuu.get().get("keDon"));assertEquals("Giữ nguyên",daLuu.get().get("unseen"));assertEquals("3",daLuu.get().get(VatTuHoaChatCauHinh.PHIEN_BAN));
    }
    @Test void readOnlyAndMissingDataCannotWriteOrResetCode()throws Exception{
        SwingUtilities.invokeAndWait(()->{
            var cacTruong=Map.of("maThuoc","VT001","tenThuoc","Bơm tiêm","donViTinh","Cái","loaiItem","VAT_TU");
            for(var bangDieuKhien:List.of(ThongTinThuocBieuMau.forMaterials(null,1,cacTruong,null),ThongTinThuocBieuMau.forMaterials(LUU,1,Map.of(),null))){
                assertFalse(bangDieuKhien.getField("tenThuoc").isEnabled());assertFalse(bangDieuKhien.getSaveButton().isEnabled());assertFalse(findButton(bangDieuKhien,"resetDrugCode").isEnabled());
            }
        });
    }
}
