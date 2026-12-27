package vn.clinicmanagement.desktop.modules.pharmacy;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.DanhSachThuocTrongKhoKhung;
import vn.clinicmanagement.desktop.core.session.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class DanhSachThuocTrongKhoTest {
 static {System.setProperty("java.awt.headless","true");}
 @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
 @Test void catalogSearchFiltersAndSummaryUseActualRowsAndRenderReferenceRatio()throws Exception{
  PhienThuNganKiemThu.login("PHARMACIST");
  var doc=new INhaThuocDanhSachRepository(){
   public List<Phieu> getDanhSachPhieu(int f,LocalDateTime from,LocalDateTime to){return List.of();}
   public Bang getDanhSachGiaoDichThuocVatTu(DanhSach d,int f,Integer w,LocalDateTime from,LocalDateTime to){return new Bang(List.of(),List.of());}
   public List<Thuoc> getDanhMucThuoc(int facility,Integer warehouse){assertEquals(1,facility);return List.of(
       drug(1,"TH159","Thuốc kiểm thử A","Thuốc Hô Hấp",true,"LO-1","10"),
       drug(1,"TH159","Thuốc kiểm thử A","Thuốc Hô Hấp",true,"LO-2","15"),
       drug(2,"TH160","Thuốc kiểm thử B","Thuốc Kháng Sinh",null,"LO-3","20"));}
  };
  DanhSachThuocTrongKhoKhung[] boChua=new DanhSachThuocTrongKhoKhung[1];
  SwingUtilities.invokeAndWait(()->boChua[0]=new DanhSachThuocTrongKhoKhung(doc,NhaThuocCompositionRoot.createDefault(),null));
  for(int i=0;i<100;i++){Thread.sleep(20);SwingUtilities.invokeAndWait(()->{});if(boChua[0].getTable().getRowCount()==3)break;}
  SwingUtilities.invokeAndWait(()->{
   var bangDieuKhien=boChua[0];assertEquals(3,bangDieuKhien.getTable().getRowCount());
   assertNotNull(label(bangDieuKhien.getSidebar(),"Tất Cả Thuốc (2)"));assertNotNull(label(bangDieuKhien.getSidebar(),"Thuốc Hô Hấp (1)"));
   bangDieuKhien.getSearchField().setText("thuoc kiem thu B");assertEquals(1,bangDieuKhien.getTable().getRowCount());assertEquals("TH160",bangDieuKhien.getTable().getValueAt(0,0));bangDieuKhien.getSearchField().setText("");
   bangDieuKhien.getSummaryCheckBox().doClick();assertEquals(2,bangDieuKhien.getTable().getRowCount());assertEquals(0,new BigDecimal("25").compareTo((BigDecimal)bangDieuKhien.getTable().getValueAt(0,11)));
   var coBaoHiem=label(bangDieuKhien.getSidebar(),"Trong danh mục BHYT (1)");click(coBaoHiem);assertEquals(1,bangDieuKhien.getTable().getRowCount());
   click(label(bangDieuKhien.getSidebar(),"Tất Cả Thuốc (2)"));bangDieuKhien.getSummaryCheckBox().doClick();assertEquals(3,bangDieuKhien.getTable().getRowCount());
   for(Dimension kichThuoc:List.of(new Dimension(1366,768),new Dimension(1280,720))){
    bangDieuKhien.setSize(kichThuoc);layout(bangDieuKhien);layout(bangDieuKhien);
    assertTrue(bangDieuKhien.getSidebar().getWidth()<=245);
    assertEquals(22,bangDieuKhien.getTable().getRowHeight());
    var khungNhin=(JViewport)bangDieuKhien.getTable().getParent();
    assertEquals(khungNhin.getWidth(),bangDieuKhien.getTable().getColumnModel().getTotalColumnWidth());
    assertFalse(((JScrollPane)khungNhin.getParent()).getHorizontalScrollBar().isVisible());
    assertEquals(13,bangDieuKhien.getTable().getColumnCount());
    var hinhAnh=new BufferedImage(kichThuoc.width,kichThuoc.height,BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();bangDieuKhien.printAll(g);g.dispose();
    try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-drug-directory-"+kichThuoc.width+".png"));}catch(Exception ex){throw new RuntimeException(ex);}
   }
  });
 }
 static INhaThuocDanhSachRepository.Thuoc drug(int id,String code,String name,String group,Boolean insured,String batch,String stock){return new INhaThuocDanhSachRepository.Thuoc(id,0,code,"",name,"Hoạt chất kiểm thử","10 mg","","","Viên",group,insured,"","Kho kiểm thử",batch,LocalDate.of(2030,1,1),new BigDecimal(stock));}
 static JLabel label(Container c,String text){for(var con:c.getComponents()){if(con instanceof JLabel nhan&&text.equals(nhan.getText()))return nhan;if(con instanceof Container box){var ketQua=label(box,text);if(ketQua!=null)return ketQua;}}return null;}
 static void click(JLabel label){assertNotNull(label);for(var boLangNghe:label.getMouseListeners())boLangNghe.mousePressed(new java.awt.event.MouseEvent(label,java.awt.event.MouseEvent.MOUSE_PRESSED,0,0,5,5,1,false));}
 static void layout(Container c){c.doLayout();for(var con:c.getComponents())if(con instanceof Container box)layout(box);}
}
