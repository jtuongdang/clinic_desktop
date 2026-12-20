package vn.clinicmanagement.desktop.modules.pharmacy;

import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocDanhSachMenu;

import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocDanhSachMenu;
import org.junit.jupiter.api.*;

import vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc.*;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class NhaThuocDanhSachMenuTest {
 static {System.setProperty("java.awt.headless","true");}
 @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
 @Test void menuMatchesReferenceAndDispatchesAllThreeLists(){
  var daChon=new AtomicReference<INhaThuocDanhSachRepository.DanhSach>();var trinhDon=new NhaThuocDanhSachMenu(daChon::set);
  assertEquals(3,trinhDon.getComponentCount());
  String[] cacTieuDe={"Danh Sách Thuốc Trong Kho","Danh Sách Phiếu Xuất Lẻ","Dự Trù Thuốc"};
  for(int i=0;i<3;i++){var phanTu=(JMenuItem)trinhDon.getComponent(i);assertEquals(cacTieuDe[i],phanTu.getText());phanTu.doClick();assertEquals(INhaThuocDanhSachRepository.DanhSach.values()[i],daChon.get());}
 }
 @Test void liveRowsDriveCountsStatusAndListViewsWithoutSampleFallback()throws Exception{
  PhienThuNganKiemThu.login("PHARMACIST");
  var hienTai=LocalDateTime.now();
  var doc=new INhaThuocDanhSachRepository(){
   public List<Phieu> getDanhSachPhieu(int facility,LocalDateTime from,LocalDateTime to){assertEquals(1,facility);return List.of(
    new Phieu(11,"NHAP_KHO","TEST-NHAP","HOAN_THANH",hienTai,hienTai,null,"",1,"Kho kiểm thử","","Nhập nhà cung cấp",new BigDecimal("100000")),
    new Phieu(12,"XUAT_KHO","TEST-HUY","DA_XUAT",hienTai,hienTai,hienTai,"Người hủy thử nghiệm",1,"Kho kiểm thử","","BAN_THUOC",new BigDecimal("50000")));}
   public List<Thuoc> getDanhMucThuoc(int facility,Integer warehouse){return List.of(new Thuoc(1,0,"TEST-THUOC","","Thuốc kiểm thử","","","","","Viên","",null,"","Kho kiểm thử","",null,BigDecimal.TEN));}
   public Bang getDanhSachGiaoDichThuocVatTu(DanhSach type,int facility,Integer warehouse,LocalDateTime from,LocalDateTime to){return new Bang(List.of("Tên thuốc","Tồn kho"),List.of(List.of("Thuốc kiểm thử",BigDecimal.TEN)));}
  };
  KhoNhaThuocManHinh[] bangDieuKhien=new KhoNhaThuocManHinh[1];
  SwingUtilities.invokeAndWait(()->bangDieuKhien[0]=new KhoNhaThuocManHinh(NhaThuocCompositionRoot.createDefault(),doc));
  await(()->bangDieuKhien[0].getTablePanel().getAllTickets().size()==2);
  SwingUtilities.invokeAndWait(()->{assertEquals(2,bangDieuKhien[0].getTreePanel().getAllCount());bangDieuKhien[0].getTablePanel().locNhaThuocDanhSachPhieuTheoTrangThai("CANCELLED");assertEquals(1,bangDieuKhien[0].getTablePanel().getDisplayedRows().size());assertEquals("TEST-HUY",bangDieuKhien[0].getTablePanel().getDisplayedRows().get(0).maThanhVien);bangDieuKhien[0].getTreePanel().selectRow(0);});
  SwingUtilities.invokeAndWait(()->{
   assertEquals("Xuất lẻ (1)",bangDieuKhien[0].getTreePanel().getLblExport().getText());
   assertEquals("Xuất bệnh nhân (0)",bangDieuKhien[0].getTreePanel().getLblPrescription().getText());
   bangDieuKhien[0].getTreePanel().selectRow(2);assertEquals(1,bangDieuKhien[0].getTablePanel().getDisplayedRows().size());
   bangDieuKhien[0].getTreePanel().selectRow(3);assertEquals(0,bangDieuKhien[0].getTablePanel().getDisplayedRows().size());
   bangDieuKhien[0].getTreePanel().selectRow(0);
  });
  JPanel[] tonKho=new JPanel[1];SwingUtilities.invokeAndWait(()->tonKho[0]=bangDieuKhien[0].createListPanel(INhaThuocDanhSachRepository.DanhSach.THUOC_TRONG_KHO));
  await(()->find(tonKho[0],JTable.class).getRowCount()==1);
  SwingUtilities.invokeAndWait(()->{
   assertEquals("TEST-THUOC",find(tonKho[0],JTable.class).getValueAt(0,0));
   var khungHienThi=bangDieuKhien[0];khungHienThi.setSize(1586,765);layout(khungHienThi);layout(khungHienThi);
   var trinhDon=khungHienThi.getSubToolbar().getListMenu();trinhDon.setSize(trinhDon.getPreferredSize());layout(trinhDon);
   khungHienThi.getSubToolbar().getBtnList().putClientProperty("menuTaoPhieuMo",true);
   var hinhAnh=new BufferedImage(1586,765,BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();khungHienThi.printAll(g);
   var diemNeo=SwingUtilities.convertPoint(khungHienThi.getSubToolbar().getBtnList(),0,khungHienThi.getSubToolbar().getBtnList().getHeight(),khungHienThi);g.translate(diemNeo.x,diemNeo.y);trinhDon.printAll(g);g.dispose();
   try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-pharmacy-menu-preview.png"));}catch(Exception e){throw new RuntimeException(e);}
  });
 }
 interface Check{boolean get();}
 static void await(Check check)throws Exception{for(int i=0;i<100;i++){Thread.sleep(20);boolean[] sanSang={false};SwingUtilities.invokeAndWait(()->sanSang[0]=check.get());if(sanSang[0])return;}fail("Background load did not complete");}
 static void layout(Container c){c.doLayout();for(var con:c.getComponents())if(con instanceof Container box)layout(box);}
 static <T> T find(Container c,Class<T> type){for(var con:c.getComponents()){if(type.isInstance(con))return type.cast(con);if(con instanceof Container box){T ketQua=find(box,type);if(ketQua!=null)return ketQua;}}return null;}
}
