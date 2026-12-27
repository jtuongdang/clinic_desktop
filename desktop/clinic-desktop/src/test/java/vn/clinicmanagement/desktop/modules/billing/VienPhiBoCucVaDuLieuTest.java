package vn.clinicmanagement.desktop.modules.billing;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import org.junit.jupiter.api.*;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.domain.billing.*;
import vn.clinicmanagement.domain.common.enums.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.*;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class VienPhiBoCucVaDuLieuTest {
 @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
 @Test void ratioAndMetadataAndReceiptsMatchSelectedInvoice() throws Exception {
  PhienThuNganKiemThu.login("CASHIER");
  var cacHoaDon=new VienPhiCompositionRoot.InMemoryInvoiceRepository();
  var cacLuotKham=new VienPhiCompositionRoot.InMemoryVisitRepository();
  // Explicit test repositories; no fixture can enter production composition.
  var duPhong=VienPhiCompositionRoot.createDefault();
  var hoaDon=new HoaDon();hoaDon.setId(1);hoaDon.setSoHoaDon("TEST-PREVIEW");hoaDon.setMaLuotKham(1);hoaDon.setMaBenhNhan(2);hoaDon.setMaCoSo(1);
  for(String loai:new String[]{"DICH_VU_KHAM","DICH_VU_CLS","DON_THUOC"}){var dongChiTiet=new ChiTietHoaDon();dongChiTiet.setLoaiDoiTuong(loai);dongChiTiet.setMaDoiTuong(loai.equals("DICH_VU_KHAM")?1:2);dongChiTiet.setMoTa(switch(loai){case "DICH_VU_KHAM"->"Khám chuyên khoa";case "DON_THUOC"->"Vitamin C 500mg";default->"Siêu âm tổng quát";});dongChiTiet.setSoLuong(BigDecimal.ONE);dongChiTiet.setDonGia(new BigDecimal("120000"));hoaDon.addChiTiet(dongChiTiet);}
  hoaDon.recalculateCharges();cacHoaDon.luu(hoaDon);hoaDon.recordPayment(new BigDecimal("120000"),PhuongThucThanhToan.TIEN_MAT,1,"Thu lần 1");cacHoaDon.savePhieuThu(hoaDon.getPhieuThus().get(0));
  var cacDichVu=new VienPhiCompositionRoot.Services(duPhong.createInvoice(),
      PhanQuyenDesktopFixture.gan(new vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamHandler(cacHoaDon,cacLuotKham,new Audit())),
      PhanQuyenDesktopFixture.gan(new vn.clinicmanagement.application.billing.record.RecordThanhToanHandler(cacHoaDon,new Audit())),duPhong.patientDebt())
      .withScreenRead((visit,facility)->Optional.of(new IThongTinVienPhiTheoLuotKhamRepository.ThongTin("TEST-002","BỆNH NHÂN KIỂM THỬ",LocalDate.of(1998,1,1),"M","Địa chỉ thử nghiệm","0900000000","Khoa Khám Bệnh","Phòng 1","THU_PHI","DANG_KHAM",LocalDateTime.now(),null,Map.of(1,"Thu ngân kiểm thử"))));
  DanhSachVienPhiManHinh[] boChua=new DanhSachVienPhiManHinh[1];
  SwingUtilities.invokeAndWait(()->{boChua[0]=new DanhSachVienPhiManHinh(cacDichVu);boChua[0].setVisitIds(java.util.List.of(1));});
  for(int i=0;i<100;i++){Thread.sleep(20);SwingUtilities.invokeAndWait(()->{});if(boChua[0].getInFlightWorkersCount()==0)break;}
  SwingUtilities.invokeAndWait(()->{
   var bangDieuKhien=boChua[0];bangDieuKhien.setSize(1586,832);layout(bangDieuKhien);layout(bangDieuKhien);
   assertEquals("BỆNH NHÂN KIỂM THỬ",bangDieuKhien.getInvoiceTableModel().getValueAt(0,3));
   assertFalse(bangDieuKhien.getInvoiceTableModel().getValueAt(0,12).toString().isBlank());
   assertEquals(8,bangDieuKhien.getDetailTable().getColumnCount());
   assertEquals("Viên",bangDieuKhien.getDetailTable().getValueAt(2,1));
   var vanBanCot0=((JLabel)bangDieuKhien.getDetailTable().getCellRenderer(2,0).getTableCellRendererComponent(bangDieuKhien.getDetailTable(),bangDieuKhien.getDetailTable().getValueAt(2,0),false,false,2,0)).getText();
   assertTrue(vanBanCot0.contains("Thuốc"),()->"Expected Thuốc group heading, got: "+vanBanCot0);
   var tach=find(bangDieuKhien,JSplitPane.class);assertEquals(349,tach.getDividerLocation(),3);
   var cacPhieuThu=find(bangDieuKhien,JList.class);assertEquals(1,cacPhieuThu.getModel().getSize());assertEquals(157,cacPhieuThu.getParent().getParent().getWidth(),5);
   cacPhieuThu.setSelectedIndex(0);assertFalse(bangDieuKhien.getBtnCollect().isEnabled());
   bangDieuKhien.getActionMap().get("cancelPayment").actionPerformed(null);assertTrue(bangDieuKhien.getBtnCollect().isEnabled());
   var hinhAnh=new BufferedImage(1586,832,BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();bangDieuKhien.printAll(g);g.dispose();
   try{ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-billing-ui-preview.png"));}catch(Exception ex){throw new RuntimeException(ex);}
  });
 }
 static void layout(Container c){c.doLayout();for(var con:c.getComponents())if(con instanceof Container box)layout(box);}
 static <T> T find(Container c,Class<T> type){for(var con:c.getComponents()){if(type.isInstance(con))return type.cast(con);if(con instanceof Container box){T timThay=find(box,type);if(timThay!=null)return timThay;}}return null;}
 static class Audit implements IKiemToanWriteRepository {
  public void recordTrongGiaoDichHienTai(vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu e){}
  public void recordDocLap(vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu e){}
  public void recordBenhAnTrongGiaoDichHienTai(vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu e){}
  public void recordBenhAnDocLap(vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu e){}
 }
}
