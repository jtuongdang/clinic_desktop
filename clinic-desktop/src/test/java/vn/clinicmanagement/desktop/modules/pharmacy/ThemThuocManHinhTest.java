package vn.clinicmanagement.desktop.modules.pharmacy;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.pharmacy.components.ThemThuocDesktop;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;
class ThemThuocManHinhTest {
 static {System.setProperty("java.awt.headless","true");}
 @Test void allFieldsAndSaveAreVisibleOnLaptopAndCollectValues()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var panel=new ThemThuocDesktop(null,null);
   ((JTextField)panel.getField("maThuoc")).setText("THU-TEST");((JTextField)panel.getField("tenThuoc")).setText("Thuốc kiểm thử");
   var unit=(JComboBox<?>)panel.getField("donViTinh");unit.getEditor().setItem("Viên");
   ((JTextField)panel.getField("giaBan")).setText("25000.00");((JCheckBox)panel.getField("thucPhamChucNang")).setSelected(true);
   assertEquals("Viên",panel.collectValues().get("donViTinh"));assertEquals("true",panel.collectValues().get("thucPhamChucNang"));
   assertTrue(countFields(panel,panel)>=65);
   assertFalse(panel.collectValues().containsKey("giaYeuCau"));assertFalse(panel.collectValues().containsKey("keDon"));
   for(var size:java.util.List.of(new Dimension(1280,680),new Dimension(1366,700))){
    panel.setSize(size);layout(panel);layout(panel);
    for(String key:panel.collectValues().keySet()){
     var input=panel.getField(key);var rectangle=SwingUtilities.convertRectangle(input.getParent(),input.getBounds(),panel);
     assertTrue(rectangle.x>=0&&rectangle.y>=0&&rectangle.x+rectangle.width<=size.width&&rectangle.y+rectangle.height<=size.height,"Trường bị khuất: "+key+" "+rectangle);
     assertTrue(input.getWidth()>35,"Trường quá hẹp: "+key);
    }
    assertFalse(find(panel,JScrollPane.class).getVerticalScrollBar().isVisible());
    assertTrue(panel.getSaveButton().isVisible());assertEquals(43,panel.getSaveButton().getParent().getHeight());
    BufferedImage image=new BufferedImage(size.width,size.height,BufferedImage.TYPE_INT_RGB);var graphics=image.createGraphics();panel.printAll(graphics);graphics.dispose();
    try{javax.imageio.ImageIO.write(image,"png",new java.io.File("/tmp/clinic-them-thuoc-"+size.width+".png"));}catch(Exception ex){throw new RuntimeException(ex);}
   }
  });
 }
 @Test void unsupportedFieldsRemainVisibleAndCannotOverwriteExistingMetadata()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var initial=new java.util.LinkedHashMap<String,String>(java.util.Map.of("maThuoc","THUOC025","tenThuoc","Vitamin C 500mg","donViTinh","Viên","giaBan","1000","keDon","true","nhomDuocLy","Nhóm đã lưu","unseenField","keep me"));
   var panel=new ThemThuocDesktop(new Fixture().handler,37,initial,null);
   for(String key:java.util.List.of("maHoatChat","duongDung","donViSuDung","giaYeuCau","giaNuocNgoai","vatMua","tyLeDungTuyen","canhBaoHSD","soLoNhap","hanSuDung","nhomDuocLy","keDon","lamTron")){
    var field=panel.getField(key);assertNotNull(field);assertFalse(field.isEnabled(),key);
    if(field instanceof JTextField text){assertFalse(text.isEditable());assertEquals(new Color(225,228,232),text.getBackground());}
   }
   assertTrue(panel.getField("tenThuoc").isEnabled());assertTrue(panel.getField("giaBan").isEnabled());assertTrue(panel.getField("vatBan").isEnabled());
   ((JCheckBox)panel.getField("keDon")).setSelected(false);((JComboBox<?>)panel.getField("nhomDuocLy")).getEditor().setItem("must not overwrite");
   assertEquals("true",panel.collectValues().get("keDon"));assertEquals("Nhóm đã lưu",panel.collectValues().get("nhomDuocLy"));assertEquals("keep me",panel.collectValues().get("unseenField"));
   assertFalse(panel.collectValues().containsKey("giaYeuCau"));assertFalse(panel.collectValues().containsKey("hanSuDung"));
  });
 }
 @Test void readOnlyAndFailedEditLoadDisableEveryInputAndCodeReset()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var values=java.util.Map.of("maThuoc","THUOC025","tenThuoc","Vitamin C","donViTinh","Viên");
   for(var panel:java.util.List.of(new ThemThuocDesktop(null,37,values,null),new ThemThuocDesktop(new Fixture().handler,37,java.util.Map.of(),null))){
    assertFalse(panel.getField("tenThuoc").isEnabled());assertFalse(panel.getField("giaBan").isEnabled());assertFalse(panel.getSaveButton().isEnabled());
    assertFalse(findButton(panel,"resetDrugCode").isEnabled());
   }
  });
 }
 @Test void savingLocksFormAndFailureRestoresOnlySupportedControls()throws Exception{
  vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("ADMIN");
  Fixture fixture=new Fixture();fixture.failSave=true;var panelRef=new ThemThuocDesktop[1];
  try{
   SwingUtilities.invokeAndWait(()->{
    var panel=new ThemThuocDesktop(fixture.handler,37,java.util.Map.of("maThuoc","THUOC025","tenThuoc","Vitamin C","donViTinh","Viên","keDon","true"),null);panelRef[0]=panel;
    panel.getSaveButton().doClick();assertFalse(panel.getField("tenThuoc").isEnabled());assertFalse(findButton(panel,"resetDrugCode").isEnabled());
   });
   await(()->panelRef[0].getSaveButton().isEnabled());
   SwingUtilities.invokeAndWait(()->{
    assertTrue(panelRef[0].getField("tenThuoc").isEnabled());assertFalse(panelRef[0].getField("keDon").isEnabled());
    assertNotNull(fixture.savedFields,statusText(panelRef[0]));assertEquals("true",fixture.savedFields.get("keDon"));assertEquals("Vitamin C",((JTextField)panelRef[0].getField("tenThuoc")).getText());
   });
  }finally{vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().clearSession();}
 }
 static String statusText(Container parent){for(var child:parent.getComponents()){
  if(child instanceof JLabel label&&"drugFormStatus".equals(label.getName()))return label.getText();
  if(child instanceof Container nested){String found=statusText(nested);if(found!=null)return found;}
 }return null;}
 static int countFields(Container parent,ThemThuocDesktop panel){int count=0;for(var child:parent.getComponents()){
  if(child instanceof JComponent input&&input.getName()!=null&&panel.getField(input.getName())==input)count++;
  if(child instanceof Container nested)count+=countFields(nested,panel);
 }return count;}
 static JButton findButton(Container parent,String name){for(var child:parent.getComponents()){
  if(child instanceof JButton button&&name.equals(button.getName()))return button;
  if(child instanceof Container nested){var found=findButton(nested,name);if(found!=null)return found;}
 }return null;}
 static void await(java.util.function.BooleanSupplier ready)throws Exception{for(int i=0;i<150;i++){Thread.sleep(20);boolean[] done={false};SwingUtilities.invokeAndWait(()->done[0]=ready.getAsBoolean());if(done[0])return;}fail("Background save did not finish");}
 static class Fixture {
  volatile java.util.Map<String,String> savedFields;boolean failSave;
  final vn.clinicmanagement.domain.inventory.MatHang item=new vn.clinicmanagement.domain.inventory.MatHang();
  final vn.clinicmanagement.domain.repositories.IKhoRepository inventory=(vn.clinicmanagement.domain.repositories.IKhoRepository)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{vn.clinicmanagement.domain.repositories.IKhoRepository.class},(p,m,a)->switch(m.getName()){
   case "getItemById"->java.util.Optional.of(item);case "getItemByCode"->java.util.Optional.empty();case "saveItem"->{item.setId(37);yield item;}default->throw new UnsupportedOperationException(m.getName());});
  final vn.clinicmanagement.application.inventory.NhaThuocDanhSachReadConnection details=new vn.clinicmanagement.application.inventory.NhaThuocDanhSachReadConnection(){
   public java.util.List<Phieu> getTickets(int f,java.time.LocalDateTime a,java.time.LocalDateTime b){return java.util.List.of();}
   public Bang getList(DanhSach d,int f,Integer w,java.time.LocalDateTime a,java.time.LocalDateTime b){return new Bang(java.util.List.of(),java.util.List.of());}
   public void saveDrugForm(Thuoc drug,java.util.Map<String,String> fields,int f,int e){savedFields=fields;if(failSave)throw new IllegalStateException("Synthetic failure");}
  };
  final vn.clinicmanagement.application.common.TransactionBoundary tx=new vn.clinicmanagement.application.common.TransactionBoundary(){public <T>vn.clinicmanagement.application.common.KetQua<T> inTransaction(java.util.function.Supplier<vn.clinicmanagement.application.common.KetQua<T>> op){return op.get();}};
  final vn.clinicmanagement.application.audit.KiemToanWriteConnection audit=(vn.clinicmanagement.application.audit.KiemToanWriteConnection)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{vn.clinicmanagement.application.audit.KiemToanWriteConnection.class},(p,m,a)->null);
  final vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler handler=new vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler(inventory,details,tx,audit);
 }
 static void layout(Container c){c.doLayout();for(var child:c.getComponents())if(child instanceof Container box)layout(box);}
 static <T>T find(Container c,Class<T> type){for(var child:c.getComponents()){if(type.isInstance(child))return type.cast(child);if(child instanceof Container box){var found=find(box,type);if(found!=null)return found;}}return null;}
}
