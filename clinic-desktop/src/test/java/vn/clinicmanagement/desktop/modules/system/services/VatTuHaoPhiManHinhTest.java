package vn.clinicmanagement.desktop.modules.system.services;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.catalog.*;
import vn.clinicmanagement.application.catalog.VatTuHaoPhiCauHinh.*;
import vn.clinicmanagement.desktop.core.session.*;
import javax.swing.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.desktop.modules.system.services.DichVuCauHinhManHinhTest.*;

class VatTuHaoPhiManHinhTest {
    static {System.setProperty("java.awt.headless","true");com.formdev.flatlaf.FlatLightLaf.setup();vn.clinicmanagement.desktop.core.config.UngDungPhongChu.installGlobally();}
    @BeforeEach void login(){PhienThuNganKiemThu.login("ADMIN");}
    @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
    static final String MATERIAL="UREA/UREA NITROGEN; 4x53ml+4x53ml/ Hộp";
    static class Materials extends Source {
        public List<VatTuHaoPhi> loadMaterials(){return List.of(new VatTuHaoPhi(8,"897.M21.60",MATERIAL,"ml","4x53ml+4x53ml/ Hộp","Vật tư hóa chất",3,"Hóa chất khoa sinh hóa",new BigDecimal("22050"),new BigDecimal("22050"),new BigDecimal("22050")));}
    }
    static VatTuHaoPhiCauHinh definition(){return new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(new Line(8,3,"897.M21.60",MATERIAL,"ml","4x53ml+4x53ml/ Hộp","Hóa chất khoa sinh hóa",BigDecimal.ONE)));}
    static VatTuHaoPhiDesktop selector(Materials source,String definition,java.util.function.Consumer<VatTuHaoPhiCauHinh> accepted)throws Exception{
        VatTuHaoPhiDesktop[] result={null};SwingUtilities.invokeAndWait(()->result[0]=new VatTuHaoPhiDesktop(source,definition,"",accepted));await(()->result[0].save.isEnabled());return result[0];
    }
    @Test void restoresMaterialTimingAndQuantityAndRendersReference()throws Exception{
        var panel=selector(new Materials(),definition().encode(),v->{});
        SwingUtilities.invokeAndWait(()->{panel.setSize(1586,959);layout(panel);layout(panel);assertEquals(320,panel.columns.getDividerLocation(),2);
            assertEquals(8,panel.table.getColumnCount());assertEquals(1,panel.table.getRowCount());assertEquals(MATERIAL,panel.name.getText());assertEquals("ml",panel.unit.getText());
            assertEquals(1,panel.chosenModel.size());assertEquals(Stage.RESULT,panel.current().stage());assertTrue(panel.canClose());render(panel,"/tmp/clinic-material-consumption-preview.png");panel.dispose();});
    }
    @Test void invalidQuantityDoesNotAddAndReplacingSameMaterialDoesNotDuplicate()throws Exception{
        var panel=selector(new Materials(),"",v->{});
        SwingUtilities.invokeAndWait(()->{panel.quantity.setText("-1");panel.add.doClick();assertEquals(0,panel.chosenModel.size());
            panel.quantity.setText("0.5");panel.add.doClick();assertEquals(1,panel.chosenModel.size());
            panel.quantity.setText("2");panel.add.doClick();assertEquals(1,panel.chosenModel.size());assertEquals(new BigDecimal("2"),panel.current().lines().get(0).quantity());
            panel.chosen.setSelectedIndex(0);panel.chosen.getActionMap().get("remove").actionPerformed(new java.awt.event.ActionEvent(panel.chosen,0,"remove"));assertEquals(0,panel.chosenModel.size());panel.dispose();});
    }
    @Test void childSaveRequiresTimingAndOnlyReturnsConfigurationWithoutWritingCatalog()throws Exception{
        Materials source=new Materials();AtomicReference<VatTuHaoPhiCauHinh> accepted=new AtomicReference<>();var panel=selector(source,"",accepted::set);
        SwingUtilities.invokeAndWait(()->{panel.add.doClick();panel.save.doClick();assertNull(accepted.get());assertEquals(0,source.writes);
            // Restoring a configured stage exercises the same save path as selecting its radio button.
            for(var c:panel.getComponents())if(c instanceof JPanel footer)selectResult(footer);
            panel.rounding.setSelected(true);panel.save.doClick();assertNotNull(accepted.get());assertTrue(accepted.get().rounding());assertEquals(Stage.RESULT,accepted.get().stage());assertEquals(0,source.writes);panel.dispose();});
    }
    @Test void materialEllipsisOpensSelectorAndParentSaveRetainsStructuredChoice()throws Exception{
        Materials source=new Materials();AtomicReference<DichVuCauHinh> saved=new AtomicReference<>();AtomicReference<String> raw=new AtomicReference<>();DichVuCauHinhDesktop[] parent={null};
        SwingUtilities.invokeAndWait(()->parent[0]=new DichVuCauHinhDesktop(DichVuHang.from(source.original),source,saved::set,(encoded,legacy,accepted)->{raw.set(legacy);accepted.accept(definition());}));await(()->parent[0].save.isEnabled());
        SwingUtilities.invokeAndWait(()->{var panel=parent[0];panel.pickers.get("consumedMaterials").doClick();assertEquals(source.original.value("consumedMaterials"),raw.get());assertEquals(0,source.writes);
            assertFalse(((JTextField)panel.fields.get("consumedMaterials")).isEditable());assertTrue(panel.isDirty());panel.save.doClick();});await(()->saved.get()!=null);
        SwingUtilities.invokeAndWait(()->{var value=saved.get();var restored=VatTuHaoPhiCauHinh.decode(value.value("consumedMaterialsDefinition"));assertEquals(definition(),restored);
            assertEquals(source.original.value("consumedMaterials"),value.value("consumedMaterialsLegacy"));assertEquals(definition().summary(),value.value("consumedMaterials"));assertEquals(1,source.writes);parent[0].dispose();});
    }
    @Test void noMaterialsDoesNotInventScreenshotRows()throws Exception{
        Materials source=new Materials(){public List<VatTuHaoPhi> loadMaterials(){return List.of();}};var panel=selector(source,"",v->{});
        SwingUtilities.invokeAndWait(()->{assertEquals(0,panel.model.getRowCount());assertFalse(panel.add.isEnabled());assertEquals(0,panel.chosenModel.size());panel.dispose();});
    }
    @Test void codecPreservesUnicodeFractionsAndRejectsCorruptDefinition(){
        var config=definition();assertEquals(config,VatTuHaoPhiCauHinh.decode(config.encode()));assertThrows(IllegalArgumentException.class,()->VatTuHaoPhiCauHinh.decode("not xml"));
        assertThrows(IllegalArgumentException.class,()->new VatTuHaoPhiCauHinh(Stage.ORDER,false,List.of(config.lines().get(0),config.lines().get(0))));
        var fraction=new VatTuHaoPhiCauHinh(Stage.EXECUTION_TIME,true,List.of(new Line(8,3,"VT8","Bơm <5ml> & ống","ml","Hộp","Kho thử",new BigDecimal("0.125"))));
        assertEquals(fraction,VatTuHaoPhiCauHinh.decode(fraction.encode()));
    }
    @Test void openingLegacyDefinitionCannotClearItBySavingAnEmptySelection()throws Exception{
        VatTuHaoPhiDesktop[] panel={null};SwingUtilities.invokeAndWait(()->panel[0]=new VatTuHaoPhiDesktop(new Materials(),"","{\"RoomID\":289}",v->fail("Legacy configuration must not be cleared implicitly")));
        await(()->panel[0].save.isEnabled());SwingUtilities.invokeAndWait(()->{panel[0].save.doClick();assertTrue(panel[0].status.getText().contains("Cấu hình cũ được giữ nguyên"));panel[0].dispose();});
    }
    @Test void categorySwitchClearsPreviousItemSearchAndKeepsSelectedTreeNode()throws Exception{
        Materials source=new Materials(){public List<VatTuHaoPhi> loadMaterials(){return List.of(
                new VatTuHaoPhi(1,"HC01","Dung dịch Glucose","Test","","Hóa sinh",3,"Tủ khoa A",null,null,null,"HOA_CHAT"),
                new VatTuHaoPhi(2,"HC02","Dung dịch Urea","Test","","Hóa sinh",7,"Tủ khoa B",null,null,null,"HOA_CHAT"),
                new VatTuHaoPhi(3,"VT01","Bơm tiêm","Cái","Hộp","Vật tư",9,"Kho tổng",null,null,null,"VAT_TU"),
                new VatTuHaoPhi(4,"VT02","Gạc vô trùng","Gói","","Vật tư",0,"",null,null,null,"VAT_TU"),
                new VatTuHaoPhi(3,"VT01","Bơm tiêm","Cái","Hộp","Vật tư",10,"Tủ khoa C",null,null,null,"VAT_TU"));}};
        var panel=selector(source,"",v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(4,panel.table.getRowCount());assertTrue(panel.all.getText().contains("(4)"));
            var treeModel=panel.tree.getModel();var root=(javax.swing.tree.DefaultMutableTreeNode)treeModel.getRoot();
            var chemical=(javax.swing.tree.DefaultMutableTreeNode)root.getChildAt(0);
            var supply=(javax.swing.tree.DefaultMutableTreeNode)root.getChildAt(1);
            var chemicalPath=new javax.swing.tree.TreePath(chemical.getPath());var supplyPath=new javax.swing.tree.TreePath(supply.getPath());
            panel.tree.setSelectionPath(chemicalPath);assertEquals(2,panel.table.getRowCount());
            assertSame(treeModel,panel.tree.getModel());assertEquals(chemicalPath,panel.tree.getSelectionPath());
            panel.table.changeSelection(1,1,false,false);assertEquals("Dung dịch Urea",panel.name.getText());
            panel.tree.setSelectionPath(supplyPath);assertEquals(2,panel.table.getRowCount());
            for(int row=0;row<panel.table.getRowCount();row++)assertEquals("Vật tư",panel.table.getValueAt(row,2));
            assertEquals(supplyPath,panel.tree.getSelectionPath());
            panel.name.setText("gac vo trung");assertEquals(1,panel.table.getRowCount());assertEquals("VT02",panel.table.getValueAt(0,0));
            panel.tree.setSelectionPath(chemicalPath);assertEquals(2,panel.table.getRowCount());
            panel.name.setText("khong co");assertEquals(0,panel.table.getRowCount());assertFalse(panel.add.isEnabled());
            panel.all.doClick();assertEquals(4,panel.table.getRowCount());assertNull(panel.tree.getSelectionPath());
            panel.add.doClick();assertTrue(panel.current().isSystemLevel());assertEquals(0,panel.current().lines().get(0).warehouseId());
            panel.dispose();
        });
    }
    @Test void legacyWarehouseSelectionBecomesOneSystemItemAndDoesNotDuplicateOnAdd()throws Exception{
        var panel=selector(new Materials(),definition().encode(),v->{});
        SwingUtilities.invokeAndWait(()->{
            assertTrue(panel.current().isSystemLevel());assertTrue(panel.canClose());
            panel.add.doClick();assertEquals(1,panel.current().lines().size());
            var system=panel.current();assertEquals(system,VatTuHaoPhiCauHinh.decode(system.encode()));panel.dispose();
        });
    }
    @Test void legacyItemInTwoWarehousesKeepsTotalQuantityWhenConvertedToSystemSetting()throws Exception{
        var old=new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(
                new Line(8,3,"HC8",MATERIAL,"ml","","Tủ A",new BigDecimal("0.25"),"HOA_CHAT"),
                new Line(8,7,"HC8",MATERIAL,"ml","","Tủ B",new BigDecimal("0.5"),"HOA_CHAT")));
        var panel=selector(new Materials(),old.encode(),v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(1,panel.current().lines().size());assertEquals(new BigDecimal("0.75"),panel.current().lines().get(0).quantity());
            assertTrue(panel.current().isSystemLevel());assertTrue(panel.canClose());panel.dispose();
        });
    }
    @Test void configuredMaterialsAppearAsNamesAndQuantitiesWhenServiceOpens()throws Exception{
        var definition=new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(
                new Line(8,0,"HC001","Hóa chất pha loãng","Test","","",BigDecimal.ONE,"HOA_CHAT"),
                new Line(9,0,"VT001","Bơm tiêm 5ml","Cái","Hộp","",BigDecimal.ONE,"VAT_TU")));
        Materials source=new Materials(){public DichVuCauHinh loadDetail(DichVuHang item){
            var fields=new LinkedHashMap<>(original.values());fields.put("consumedMaterialsDefinition",definition.encode());fields.put("consumedMaterials",definition.summary());
            return new DichVuCauHinh(original.id(),original.version(),fields);
        }};
        var panel=panel(source,v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(definition.displaySummary(),((JTextField)panel.fields.get("consumedMaterials")).getText());
            assertEquals(definition.summary(),panel.snapshotValues().get("consumedMaterials"));assertFalse(panel.isDirty());
            panel.tabs.setSelectedIndex(4);var table=findReagentTable((java.awt.Container)panel.tabs.getComponentAt(4));
            assertNotNull(table);assertEquals(2,table.getRowCount());assertEquals("Hóa chất pha loãng",table.getValueAt(0,2));
            assertEquals("Bơm tiêm 5ml",table.getValueAt(1,2));assertEquals(6,table.getColumnCount());
            panel.tabs.setSelectedIndex(0);panel.setSize(1586,959);layout(panel);layout(panel);render(panel,"/tmp/clinic-service-existing-materials-preview.png");panel.dispose();
        });
    }
    static JTable findReagentTable(java.awt.Container parent){
        for(var component:parent.getComponents()){
            if(component instanceof JTable table&&"labReagentRows".equals(table.getName()))return table;
            if(component instanceof java.awt.Container child){var found=findReagentTable(child);if(found!=null)return found;}
        }return null;
    }
    static void selectResult(java.awt.Container parent){for(var c:parent.getComponents()){if(c instanceof JRadioButton radio&&radio.getText().equals(Stage.RESULT.title()))radio.setSelected(true);else if(c instanceof java.awt.Container child)selectResult(child);}}
}
