package vn.clinicmanagement.desktop.modules.pharmacy;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.ThongTinThuocBieuMau;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;
class ThemThuocManHinhTest {
 static {System.setProperty("java.awt.headless","true");}
 @Test void allFieldsAndSaveAreVisibleOnLaptopAndCollectValues()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var bangDieuKhien=new ThongTinThuocBieuMau(null,null);
   ((JTextField)bangDieuKhien.getField("maThuoc")).setText("THU-TEST");((JTextField)bangDieuKhien.getField("tenThuoc")).setText("Thuốc kiểm thử");
   var donVi=(JComboBox<?>)bangDieuKhien.getField("donViTinh");donVi.getEditor().setItem("Viên");
   ((JTextField)bangDieuKhien.getField("giaBan")).setText("25000.00");((JCheckBox)bangDieuKhien.getField("thucPhamChucNang")).setSelected(true);
   assertEquals("Viên",bangDieuKhien.collectValues().get("donViTinh"));assertEquals("true",bangDieuKhien.collectValues().get("thucPhamChucNang"));
   assertTrue(countFields(bangDieuKhien,bangDieuKhien)>=65);
   assertFalse(bangDieuKhien.collectValues().containsKey("giaYeuCau"));assertFalse(bangDieuKhien.collectValues().containsKey("keDon"));
   for(var kichThuoc:java.util.List.of(new Dimension(1280,680),new Dimension(1366,700))){
    bangDieuKhien.setSize(kichThuoc);layout(bangDieuKhien);layout(bangDieuKhien);
    for(String khoa:bangDieuKhien.collectValues().keySet()){
     var dauVao=bangDieuKhien.getField(khoa);var hinhChuNhat=SwingUtilities.convertRectangle(dauVao.getParent(),dauVao.getBounds(),bangDieuKhien);
     assertTrue(hinhChuNhat.x>=0&&hinhChuNhat.y>=0&&hinhChuNhat.x+hinhChuNhat.width<=kichThuoc.width&&hinhChuNhat.y+hinhChuNhat.height<=kichThuoc.height,"Trường bị khuất: "+khoa+" "+hinhChuNhat);
     assertTrue(dauVao.getWidth()>35,"Trường quá hẹp: "+khoa);
    }
    assertFalse(find(bangDieuKhien,JScrollPane.class).getVerticalScrollBar().isVisible());
    assertTrue(bangDieuKhien.getSaveButton().isVisible());assertEquals(43,bangDieuKhien.getSaveButton().getParent().getHeight());
    BufferedImage hinhAnh=new BufferedImage(kichThuoc.width,kichThuoc.height,BufferedImage.TYPE_INT_RGB);var doHoa=hinhAnh.createGraphics();bangDieuKhien.printAll(doHoa);doHoa.dispose();
    try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-them-thuoc-"+kichThuoc.width+".png"));}catch(Exception ex){throw new RuntimeException(ex);}
   }
  });
 }
 @Test void unsupportedFieldsRemainVisibleAndCannotOverwriteExistingMetadata()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var banDau=new java.util.LinkedHashMap<String,String>(java.util.Map.of("maThuoc","THUOC025","tenThuoc","Vitamin C 500mg","donViTinh","Viên","giaBan","1000","keDon","true","nhomDuocLy","Nhóm đã lưu","unseenField","keep me"));
   var bangDieuKhien=new ThongTinThuocBieuMau(new Fixture().boXuLyThanhVien,37,banDau,null);
   for(String khoa:java.util.List.of("maHoatChat","duongDung","donViSuDung","giaYeuCau","giaNuocNgoai","vatMua","tyLeDungTuyen","canhBaoHSD","soLoNhap","hanSuDung","nhomDuocLy","keDon","lamTron")){
    var truong=bangDieuKhien.getField(khoa);assertNotNull(truong);assertFalse(truong.isEnabled(),khoa);
    if(truong instanceof JTextField vanBan){assertFalse(vanBan.isEditable());assertEquals(new Color(225,228,232),vanBan.getBackground());}
   }
   assertTrue(bangDieuKhien.getField("tenThuoc").isEnabled());assertTrue(bangDieuKhien.getField("giaBan").isEnabled());assertTrue(bangDieuKhien.getField("vatBan").isEnabled());
   ((JCheckBox)bangDieuKhien.getField("keDon")).setSelected(false);((JComboBox<?>)bangDieuKhien.getField("nhomDuocLy")).getEditor().setItem("must not overwrite");
   assertEquals("true",bangDieuKhien.collectValues().get("keDon"));assertEquals("Nhóm đã lưu",bangDieuKhien.collectValues().get("nhomDuocLy"));assertEquals("keep me",bangDieuKhien.collectValues().get("unseenField"));
   assertFalse(bangDieuKhien.collectValues().containsKey("giaYeuCau"));assertFalse(bangDieuKhien.collectValues().containsKey("hanSuDung"));
  });
 }
 @Test void readOnlyAndFailedEditLoadDisableEveryInputAndCodeReset()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var cacGiaTri=java.util.Map.of("maThuoc","THUOC025","tenThuoc","Vitamin C","donViTinh","Viên");
   for(var bangDieuKhien:java.util.List.of(new ThongTinThuocBieuMau(null,37,cacGiaTri,null),new ThongTinThuocBieuMau(new Fixture().boXuLyThanhVien,37,java.util.Map.of(),null))){
    assertFalse(bangDieuKhien.getField("tenThuoc").isEnabled());assertFalse(bangDieuKhien.getField("giaBan").isEnabled());assertFalse(bangDieuKhien.getSaveButton().isEnabled());
    assertFalse(findButton(bangDieuKhien,"resetDrugCode").isEnabled());
   }
  });
 }
 @Test void savingLocksFormAndFailureRestoresOnlySupportedControls()throws Exception{
  vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("ADMIN");
  Fixture duLieuKiemThu=new Fixture();duLieuKiemThu.thatBaiLuu=true;var bangDieuKhienThamChieu=new ThongTinThuocBieuMau[1];
  try{
   SwingUtilities.invokeAndWait(()->{
    var bangDieuKhien=new ThongTinThuocBieuMau(duLieuKiemThu.boXuLyThanhVien,37,java.util.Map.of("maThuoc","THUOC025","tenThuoc","Vitamin C","donViTinh","Viên","keDon","true"),null);bangDieuKhienThamChieu[0]=bangDieuKhien;
    bangDieuKhien.getSaveButton().doClick();assertFalse(bangDieuKhien.getField("tenThuoc").isEnabled());assertFalse(findButton(bangDieuKhien,"resetDrugCode").isEnabled());
   });
   await(()->bangDieuKhienThamChieu[0].getSaveButton().isEnabled());
   SwingUtilities.invokeAndWait(()->{
    assertTrue(bangDieuKhienThamChieu[0].getField("tenThuoc").isEnabled());assertFalse(bangDieuKhienThamChieu[0].getField("keDon").isEnabled());
    assertNotNull(duLieuKiemThu.daLuuCacTruong,statusText(bangDieuKhienThamChieu[0]));assertEquals("true",duLieuKiemThu.daLuuCacTruong.get("keDon"));assertEquals("Vitamin C",((JTextField)bangDieuKhienThamChieu[0].getField("tenThuoc")).getText());
   });
  }finally{vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().clearSession();}
 }
 static String statusText(Container parent){for(var con:parent.getComponents()){
  if(con instanceof JLabel nhan&&"drugFormStatus".equals(nhan.getName()))return nhan.getText();
  if(con instanceof Container nested){String timThay=statusText(nested);if(timThay!=null)return timThay;}
 }return null;}
 static int countFields(Container parent,ThongTinThuocBieuMau panel){int soLuong=0;for(var con:parent.getComponents()){
  if(con instanceof JComponent dauVao&&dauVao.getName()!=null&&panel.getField(dauVao.getName())==dauVao)soLuong++;
  if(con instanceof Container nested)soLuong+=countFields(nested,panel);
 }return soLuong;}
 static JButton findButton(Container parent,String name){for(var con:parent.getComponents()){
  if(con instanceof JButton nut&&name.equals(nut.getName()))return nut;
  if(con instanceof Container nested){var timThay=findButton(nested,name);if(timThay!=null)return timThay;}
 }return null;}
 static void await(java.util.function.BooleanSupplier ready)throws Exception{for(int i=0;i<150;i++){Thread.sleep(20);boolean[] daXong={false};SwingUtilities.invokeAndWait(()->daXong[0]=ready.getAsBoolean());if(daXong[0])return;}fail("Background save did not finish");}
 static class Fixture {
  volatile java.util.Map<String,String> daLuuCacTruong;boolean thatBaiLuu;
  final vn.clinicmanagement.domain.inventory.MatHang phanTuThanhVien=new vn.clinicmanagement.domain.inventory.MatHang();
  final vn.clinicmanagement.domain.repositories.IKhoRepository tonKhoThanhVien=(vn.clinicmanagement.domain.repositories.IKhoRepository)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{vn.clinicmanagement.domain.repositories.IKhoRepository.class},(p,m,a)->switch(m.getName()){
   case "getItemById"->java.util.Optional.of(phanTuThanhVien);case "getItemByCode"->java.util.Optional.empty();case "saveItem"->{phanTuThanhVien.setId(37);yield phanTuThanhVien;}default->throw new UnsupportedOperationException(m.getName());});
  final vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection cacChiTietThanhVien=new vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection(){
   public java.util.List<Phieu> getTickets(int f,java.time.LocalDateTime a,java.time.LocalDateTime b){return java.util.List.of();}
   public Bang getList(DanhSach d,int f,Integer w,java.time.LocalDateTime a,java.time.LocalDateTime b){return new Bang(java.util.List.of(),java.util.List.of());}
   public void saveDrugForm(Thuoc drug,java.util.Map<String,String> fields,int f,int e){daLuuCacTruong=fields;if(thatBaiLuu)throw new IllegalStateException("Synthetic failure");}
  };
  final vn.clinicmanagement.application.common.TransactionBoundary giaoDichThanhVien=new vn.clinicmanagement.application.common.TransactionBoundary(){public <T>vn.clinicmanagement.application.common.KetQua<T> inTransaction(java.util.function.Supplier<vn.clinicmanagement.application.common.KetQua<T>> op){return op.get();}};
  final vn.clinicmanagement.application.audit.write.KiemToanWriteConnection kiemToanThanhVien=(vn.clinicmanagement.application.audit.write.KiemToanWriteConnection)java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{vn.clinicmanagement.application.audit.write.KiemToanWriteConnection.class},(p,m,a)->null);
  final vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler boXuLyThanhVien=new vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler(tonKhoThanhVien,cacChiTietThanhVien,giaoDichThanhVien,kiemToanThanhVien);
 }
 static void layout(Container c){c.doLayout();for(var con:c.getComponents())if(con instanceof Container box)layout(box);}
 static <T>T find(Container c,Class<T> type){for(var con:c.getComponents()){if(type.isInstance(con))return type.cast(con);if(con instanceof Container box){var timThay=find(box,type);if(timThay!=null)return timThay;}}return null;}
}
