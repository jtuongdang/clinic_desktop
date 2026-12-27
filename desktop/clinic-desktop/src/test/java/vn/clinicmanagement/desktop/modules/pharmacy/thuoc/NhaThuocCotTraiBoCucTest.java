package vn.clinicmanagement.desktop.modules.pharmacy.thuoc;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
class NhaThuocCotTraiBoCucTest {
 static {System.setProperty("java.awt.headless","true");}
 @Test void groupsCollapseIndependentlyAndStatusSelectionClearsTypeFilter()throws Exception{
  SwingUtilities.invokeAndWait(()->{
   var bangDieuKhien=new CayDanhMucKhoThuoc();bangDieuKhien.setWarehouseTitle("Nhà thuốc test");bangDieuKhien.updateTicketCounts(4,2,1,1);bangDieuKhien.updateStatusCounts(3,1,3,1,1);
   var danhMuc=new AtomicReference<String>();var trangThai=new AtomicReference<String>();
   bangDieuKhien.setOnCategorySelected(value->danhMuc.set(value.ticketType()));bangDieuKhien.setOnStatusSelected(trangThai::set);
   bangDieuKhien.selectRow(2);assertEquals("XUAT_LE",danhMuc.get());
   bangDieuKhien.getGroupToggle("Loại Phiếu").doClick();assertFalse(bangDieuKhien.isGroupExpanded("Loại Phiếu"));assertTrue(bangDieuKhien.isGroupExpanded("Trạng thái"));
   bangDieuKhien.getGroupToggle("Loại Phiếu").doClick();assertTrue(bangDieuKhien.isGroupExpanded("Loại Phiếu"));
   var cancelled=findLabel(bangDieuKhien,"Đã hủy (1)");assertNotNull(cancelled);
   for(var boLangNghe:cancelled.getMouseListeners())boLangNghe.mousePressed(new java.awt.event.MouseEvent(cancelled,java.awt.event.MouseEvent.MOUSE_PRESSED,0,0,10,10,1,false));
   assertEquals("ALL",danhMuc.get());assertEquals("CANCELLED",trangThai.get());
   bangDieuKhien.selectRow(0);bangDieuKhien.setSize(318,693);layout(bangDieuKhien);layout(bangDieuKhien);
   assertEquals(43,bangDieuKhien.getLblTitle().getHeight());assertEquals(34,bangDieuKhien.getRowAllTickets().getHeight());assertEquals(32,bangDieuKhien.getRowImport().getHeight());
   var hinhAnh=new BufferedImage(318,505,BufferedImage.TYPE_INT_RGB);var doHoa=hinhAnh.createGraphics();bangDieuKhien.printAll(doHoa);doHoa.dispose();
   try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-pharmacy-sidebar.png"));}catch(Exception ex){throw new RuntimeException(ex);}
  });
 }
 static JLabel findLabel(Container c,String value){for(var con:c.getComponents()){if(con instanceof JLabel nhan&&value.equals(nhan.getText()))return nhan;if(con instanceof Container box){var timThay=findLabel(box,value);if(timThay!=null)return timThay;}}return null;}
 static void layout(Container c){c.doLayout();for(var con:c.getComponents())if(con instanceof Container box)layout(box);}
}
