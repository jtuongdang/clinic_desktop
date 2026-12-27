package vn.clinicmanagement.desktop.modules.system.vattu;

import vn.clinicmanagement.desktop.modules.system.vattu.VatTuHaoPhiBieuMau;

import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.*;
import vn.clinicmanagement.desktop.core.session.*;
import javax.swing.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.desktop.modules.system.dichvu.DichVuCauHinhManHinhTest.*;

public class VatTuHaoPhiManHinhTest {
    static {System.setProperty("java.awt.headless","true");com.formdev.flatlaf.FlatLightLaf.setup();vn.clinicmanagement.desktop.core.config.UngDungPhongChu.installGlobally();}
    @BeforeEach void login(){PhienThuNganKiemThu.login("ADMIN");}
    @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
    static final String VAT_TU_THANH_VIEN="UREA/UREA NITROGEN; 4x53ml+4x53ml/ Hộp";
    public static class Materials extends Source {
        public List<VatTuHaoPhi> loadMaterials(){return List.of(new VatTuHaoPhi(8,"897.M21.60",VAT_TU_THANH_VIEN,"ml","4x53ml+4x53ml/ Hộp","Vật tư hóa chất",3,"Hóa chất khoa sinh hóa",new BigDecimal("22050"),new BigDecimal("22050"),new BigDecimal("22050")));}
    }
    public static VatTuHaoPhiCauHinh definition(){return new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(new Line(8,3,"897.M21.60",VAT_TU_THANH_VIEN,"ml","4x53ml+4x53ml/ Hộp","Hóa chất khoa sinh hóa",BigDecimal.ONE)));}
    static VatTuHaoPhiBieuMau selector(Materials source,String definition,java.util.function.Consumer<VatTuHaoPhiCauHinh> accepted)throws Exception{
        VatTuHaoPhiBieuMau[] ketQua={null};SwingUtilities.invokeAndWait(()->ketQua[0]=new VatTuHaoPhiBieuMau(source,definition,"",accepted));await(()->ketQua[0].btnHeThongVatTuHaoPhiLuu.isEnabled());return ketQua[0];
    }
    @Test void restoresMaterialTimingAndQuantityAndRendersReference()throws Exception{
        var bangDieuKhien=selector(new Materials(),definition().chuyenCauHinhSangChuoi(),v->{});
        SwingUtilities.invokeAndWait(()->{bangDieuKhien.setSize(1586,959);layout(bangDieuKhien);layout(bangDieuKhien);assertEquals(320,bangDieuKhien.splHeThongVatTuHaoPhiCot.getDividerLocation(),2);
            assertEquals(8,bangDieuKhien.tblHeThongVatTuHaoPhi.getColumnCount());assertEquals(1,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());assertEquals(VAT_TU_THANH_VIEN,bangDieuKhien.txtHeThongVatTuHaoPhiTen.getText());assertEquals("ml",bangDieuKhien.txtHeThongVatTuHaoPhiDonVi.getText());
            assertEquals(1,bangDieuKhien.moHinhDaChonThanhVien.size());assertEquals(Stage.RESULT,bangDieuKhien.current().giaiDoan());assertTrue(bangDieuKhien.canClose());render(bangDieuKhien,"/tmp/clinic-material-consumption-preview.png");bangDieuKhien.dispose();});
    }
    @Test void invalidQuantityDoesNotAddAndReplacingSameMaterialDoesNotDuplicate()throws Exception{
        var bangDieuKhien=selector(new Materials(),"",v->{});
        SwingUtilities.invokeAndWait(()->{bangDieuKhien.txtHeThongVatTuHaoPhiSoLuongVien2.setText("-1");bangDieuKhien.btnHeThongVatTuHaoPhiThem.doClick();assertEquals(0,bangDieuKhien.moHinhDaChonThanhVien.size());
            bangDieuKhien.txtHeThongVatTuHaoPhiSoLuongVien2.setText("0.5");bangDieuKhien.btnHeThongVatTuHaoPhiThem.doClick();assertEquals(1,bangDieuKhien.moHinhDaChonThanhVien.size());
            bangDieuKhien.txtHeThongVatTuHaoPhiSoLuongVien2.setText("2");bangDieuKhien.btnHeThongVatTuHaoPhiThem.doClick();assertEquals(1,bangDieuKhien.moHinhDaChonThanhVien.size());assertEquals(new BigDecimal("2"),bangDieuKhien.current().cacDong().get(0).soLuong());
            bangDieuKhien.cmpHeThongVatTuHaoPhiDaChon2.setSelectedIndex(0);bangDieuKhien.cmpHeThongVatTuHaoPhiDaChon2.getActionMap().get("remove").actionPerformed(new java.awt.event.ActionEvent(bangDieuKhien.cmpHeThongVatTuHaoPhiDaChon2,0,"remove"));assertEquals(0,bangDieuKhien.moHinhDaChonThanhVien.size());bangDieuKhien.dispose();});
    }
    @Test void childSaveRequiresTimingAndOnlyReturnsConfigurationWithoutWritingCatalog()throws Exception{
        Materials nguon=new Materials();AtomicReference<VatTuHaoPhiCauHinh> daTiepNhan=new AtomicReference<>();var bangDieuKhien=selector(nguon,"",daTiepNhan::set);
        SwingUtilities.invokeAndWait(()->{bangDieuKhien.btnHeThongVatTuHaoPhiThem.doClick();bangDieuKhien.btnHeThongVatTuHaoPhiLuu.doClick();assertNull(daTiepNhan.get());assertEquals(0,nguon.cacLanGhi);
            // Restoring a configured stage exercises the same save path as selecting its radio button.
            for(var c:bangDieuKhien.getComponents())if(c instanceof JPanel chanTrang)selectResult(chanTrang);
            bangDieuKhien.chkHeThongVatTuHaoPhiLamTronLenDinhMuc.setSelected(true);bangDieuKhien.btnHeThongVatTuHaoPhiLuu.doClick();assertNotNull(daTiepNhan.get());assertTrue(daTiepNhan.get().lamTron());assertEquals(Stage.RESULT,daTiepNhan.get().giaiDoan());assertEquals(0,nguon.cacLanGhi);bangDieuKhien.dispose();});
    }
    @Test void noMaterialsDoesNotInventScreenshotRows()throws Exception{
        Materials nguon=new Materials(){public List<VatTuHaoPhi> loadMaterials(){return List.of();}};var bangDieuKhien=selector(nguon,"",v->{});
        SwingUtilities.invokeAndWait(()->{assertEquals(0,bangDieuKhien.moHinhThanhVien.getRowCount());assertFalse(bangDieuKhien.btnHeThongVatTuHaoPhiThem.isEnabled());assertEquals(0,bangDieuKhien.moHinhDaChonThanhVien.size());bangDieuKhien.dispose();});
    }
    @Test void codecPreservesUnicodeFractionsAndRejectsCorruptDefinition(){
        var config=definition();assertEquals(config,VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(config.chuyenCauHinhSangChuoi()));assertThrows(IllegalArgumentException.class,()->VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi("not xml"));
        assertThrows(IllegalArgumentException.class,()->new VatTuHaoPhiCauHinh(Stage.ORDER,false,List.of(config.cacDong().get(0),config.cacDong().get(0))));
        var phanSo=new VatTuHaoPhiCauHinh(Stage.EXECUTION_TIME,true,List.of(new Line(8,3,"VT8","Bơm <5ml> & ống","ml","Hộp","Kho thử",new BigDecimal("0.125"))));
        assertEquals(phanSo,VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(phanSo.chuyenCauHinhSangChuoi()));
    }
    @Test void openingLegacyDefinitionCannotClearItBySavingAnEmptySelection()throws Exception{
        VatTuHaoPhiBieuMau[] bangDieuKhien={null};SwingUtilities.invokeAndWait(()->bangDieuKhien[0]=new VatTuHaoPhiBieuMau(new Materials(),"","{\"RoomID\":289}",v->fail("Legacy configuration must not be cleared implicitly")));
        await(()->bangDieuKhien[0].btnHeThongVatTuHaoPhiLuu.isEnabled());SwingUtilities.invokeAndWait(()->{bangDieuKhien[0].btnHeThongVatTuHaoPhiLuu.doClick();assertTrue(bangDieuKhien[0].lblHeThongVatTuHaoPhiDangTaiDanhMucHoa.getText().contains("Cấu hình cũ được giữ nguyên"));bangDieuKhien[0].dispose();});
    }
    @Test void categorySwitchClearsPreviousItemSearchAndKeepsSelectedTreeNode()throws Exception{
        Materials nguon=new Materials(){public List<VatTuHaoPhi> loadMaterials(){return List.of(
                new VatTuHaoPhi(1,"HC01","Dung dịch Glucose","Test","","Hóa sinh",3,"Tủ khoa A",null,null,null,"HOA_CHAT"),
                new VatTuHaoPhi(2,"HC02","Dung dịch Urea","Test","","Hóa sinh",7,"Tủ khoa B",null,null,null,"HOA_CHAT"),
                new VatTuHaoPhi(3,"VT01","Bơm tiêm","Cái","Hộp","Vật tư",9,"Kho tổng",null,null,null,"VAT_TU"),
                new VatTuHaoPhi(4,"VT02","Gạc vô trùng","Gói","","Vật tư",0,"",null,null,null,"VAT_TU"),
                new VatTuHaoPhi(3,"VT01","Bơm tiêm","Cái","Hộp","Vật tư",10,"Tủ khoa C",null,null,null,"VAT_TU"));}};
        var bangDieuKhien=selector(nguon,"",v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(4,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());assertTrue(bangDieuKhien.btnHeThongVatTuHaoPhiTatCaHoaChatVat.getText().contains("(4)"));
            var moHinhCay=bangDieuKhien.treHeThongVatTuHaoPhi.getModel();var goc=(javax.swing.tree.DefaultMutableTreeNode)moHinhCay.getRoot();
            var hoaChat=(javax.swing.tree.DefaultMutableTreeNode)goc.getChildAt(0);
            var vatTu=(javax.swing.tree.DefaultMutableTreeNode)goc.getChildAt(1);
            var duongDanHoaChat=new javax.swing.tree.TreePath(hoaChat.getPath());var duongDanVatTu=new javax.swing.tree.TreePath(vatTu.getPath());
            bangDieuKhien.treHeThongVatTuHaoPhi.setSelectionPath(duongDanHoaChat);assertEquals(2,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());
            assertSame(moHinhCay,bangDieuKhien.treHeThongVatTuHaoPhi.getModel());assertEquals(duongDanHoaChat,bangDieuKhien.treHeThongVatTuHaoPhi.getSelectionPath());
            bangDieuKhien.tblHeThongVatTuHaoPhi.changeSelection(1,1,false,false);assertEquals("Dung dịch Urea",bangDieuKhien.txtHeThongVatTuHaoPhiTen.getText());
            bangDieuKhien.treHeThongVatTuHaoPhi.setSelectionPath(duongDanVatTu);assertEquals(2,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());
            for(int dong=0;dong<bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount();dong++)assertEquals("Vật tư",bangDieuKhien.tblHeThongVatTuHaoPhi.getValueAt(dong,2));
            assertEquals(duongDanVatTu,bangDieuKhien.treHeThongVatTuHaoPhi.getSelectionPath());
            bangDieuKhien.txtHeThongVatTuHaoPhiTen.setText("gac vo trung");assertEquals(1,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());assertEquals("VT02",bangDieuKhien.tblHeThongVatTuHaoPhi.getValueAt(0,0));
            bangDieuKhien.treHeThongVatTuHaoPhi.setSelectionPath(duongDanHoaChat);assertEquals(2,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());
            bangDieuKhien.txtHeThongVatTuHaoPhiTen.setText("khong co");assertEquals(0,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());assertFalse(bangDieuKhien.btnHeThongVatTuHaoPhiThem.isEnabled());
            bangDieuKhien.btnHeThongVatTuHaoPhiTatCaHoaChatVat.doClick();assertEquals(4,bangDieuKhien.tblHeThongVatTuHaoPhi.getRowCount());assertNull(bangDieuKhien.treHeThongVatTuHaoPhi.getSelectionPath());
            bangDieuKhien.btnHeThongVatTuHaoPhiThem.doClick();assertTrue(bangDieuKhien.current().isCauHinhCapHeThong());assertEquals(0,bangDieuKhien.current().cacDong().get(0).idKho());
            bangDieuKhien.dispose();
        });
    }
    @Test void legacyWarehouseSelectionBecomesOneSystemItemAndDoesNotDuplicateOnAdd()throws Exception{
        var bangDieuKhien=selector(new Materials(),definition().chuyenCauHinhSangChuoi(),v->{});
        SwingUtilities.invokeAndWait(()->{
            assertTrue(bangDieuKhien.current().isCauHinhCapHeThong());assertTrue(bangDieuKhien.canClose());
            bangDieuKhien.btnHeThongVatTuHaoPhiThem.doClick();assertEquals(1,bangDieuKhien.current().cacDong().size());
            var heThong=bangDieuKhien.current();assertEquals(heThong,VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(heThong.chuyenCauHinhSangChuoi()));bangDieuKhien.dispose();
        });
    }
    @Test void legacyItemInTwoWarehousesKeepsTotalQuantityWhenConvertedToSystemSetting()throws Exception{
        var cu=new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(
                new Line(8,3,"HC8",VAT_TU_THANH_VIEN,"ml","","Tủ A",new BigDecimal("0.25"),"HOA_CHAT"),
                new Line(8,7,"HC8",VAT_TU_THANH_VIEN,"ml","","Tủ B",new BigDecimal("0.5"),"HOA_CHAT")));
        var bangDieuKhien=selector(new Materials(),cu.chuyenCauHinhSangChuoi(),v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(1,bangDieuKhien.current().cacDong().size());assertEquals(new BigDecimal("0.75"),bangDieuKhien.current().cacDong().get(0).soLuong());
            assertTrue(bangDieuKhien.current().isCauHinhCapHeThong());assertTrue(bangDieuKhien.canClose());bangDieuKhien.dispose();
        });
    }
    static JTable findReagentTable(java.awt.Container parent){
        for(var thanhPhan:parent.getComponents()){
            if(thanhPhan instanceof JTable bang&&"labReagentRows".equals(bang.getName()))return bang;
            if(thanhPhan instanceof java.awt.Container con){var timThay=findReagentTable(con);if(timThay!=null)return timThay;}
        }return null;
    }
    static void selectResult(java.awt.Container parent){for(var c:parent.getComponents()){if(c instanceof JRadioButton nutLuaChon&&nutLuaChon.getText().equals(Stage.RESULT.title()))nutLuaChon.setSelected(true);else if(c instanceof java.awt.Container con)selectResult(con);}}
}
