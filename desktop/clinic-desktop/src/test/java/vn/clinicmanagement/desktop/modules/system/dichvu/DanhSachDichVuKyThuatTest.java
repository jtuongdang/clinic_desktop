package vn.clinicmanagement.desktop.modules.system.dichvu;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.desktop.modules.system.QuanLyHeThongManHinh;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class DanhSachDichVuKyThuatTest {
    @TempDir Path thuMucThanhVien;
    @Test void systemOpensServiceScreenByItemNameAfterFiltering()throws Exception {
        SwingUtilities.invokeAndWait(()->{
            AtomicInteger cacLanGoi=new AtomicInteger();
            var cha=new QuanLyHeThongManHinh(new QuanLyHeThongManHinh.InMemorySystemRepository(),cacLanGoi::incrementAndGet);
            cha.getSearchField().setText("Dịch Vụ Kỹ Thuật");assertEquals(1,cha.getTable().getRowCount());
            cha.getTable().setRowSelectionInterval(0,0);
            cha.getTable().getActionMap().get("openManagementItem").actionPerformed(new ActionEvent(cha,0,"open"));
            assertEquals(1,cacLanGoi.get());assertFalse(cha.openHeThongMucQuanLy("Mục Không Tồn Tại"));
        });
    }
    @Test void keepsReferenceProportionsAndSevenReadableHeaders()throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var bangDieuKhien=new DanhSachDichVuKyThuatManHinh(List::of,new DichVuThuTuLuuTru(thuMucThanhVien.resolve("order.xml")));
            var ui=bangDieuKhien.getCatalogUi();
            for(int[]kichThuoc:new int[][]{{1586,960},{1366,720},{1440,824}}){
                bangDieuKhien.setSize(kichThuoc[0],kichThuoc[1]);layout(bangDieuKhien);double tyLe=kichThuoc[0]/1586.0;
                assertEquals(312*tyLe,ui.splHeThongDichVuDanhMucTach.getDividerLocation(),2);assertEquals(80*tyLe,ui.pnlHeThongDichVuDanhMucCongCu.getHeight(),2);
                assertEquals(7,ui.tblHeThongDichVuDanhMuc.getColumnCount());assertEquals("Giá Viện Phí",ui.tblHeThongDichVuDanhMuc.getColumnName(5));
                assertTrue(ui.btnHeThongDichVuDanhMucLuuThuTu.getX()+ui.btnHeThongDichVuDanhMucLuuThuTu.getWidth()<=ui.pnlHeThongDichVuDanhMucCongCu.getWidth());assertTrue(ui.txtHeThongDichVuDanhMucTuKhoa.getWidth()>700);
                for(int c=0;c<7;c++){
                    var boVe=ui.tblHeThongDichVuDanhMuc.getTableHeader().getDefaultRenderer();
                    var nhan=(JLabel)boVe.getTableCellRendererComponent(ui.tblHeThongDichVuDanhMuc,ui.tblHeThongDichVuDanhMuc.getColumnName(c),false,false,0,c);
                    assertTrue(nhan.getFontMetrics(nhan.getFont()).stringWidth(nhan.getText())<=ui.tblHeThongDichVuDanhMuc.getColumnModel().getColumn(c).getWidth()-6,"Header clipped: "+nhan.getText());
                }
            }
        });
    }
    @Test void searchKeepsAncestorsAndFiltersCodeEquivalentAndVietnameseNames(){
        var moHinh=new DichVuDanhMucMoHinh();moHinh.replace(List.of(item(1,"XN1","Hóa sinh","Định lượng Urê"),item(2,"XN2","Huyết học","Công thức máu")));
        moHinh.filter("dinh luong ure","","");assertEquals(3,moHinh.getRowCount());assertEquals("XN1",moHinh.getValueAt(2,0));
        moHinh.filter("23.1494","","");assertEquals(5,moHinh.getRowCount());
        moHinh.filter("","Xét nghiệm","Huyết học");assertEquals("XN2",moHinh.getValueAt(2,0));
        moHinh.toggle(0);assertEquals(1,moHinh.getRowCount());moHinh.expandAll();assertEquals(3,moHinh.getRowCount());
    }
    @Test void mapsOnlyAvailableTariffsAndDoesNotInventUnitOrEquivalent(){
        DanhMucDichVu nguon=new DanhMucDichVu();nguon.setId(1);nguon.setMaDichVu("XN1");nguon.setTenDichVu("Xét nghiệm tổng hợp");nguon.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        nguon.setGiaBHYT(new BigDecimal("21500"));nguon.setDonGia(new BigDecimal("25000"));
        var phanTu=DichVuHang.from(nguon);assertEquals(new BigDecimal("21500"),phanTu.insurancePrice());assertEquals(new BigDecimal("25000"),phanTu.servicePrice());
        assertNull(phanTu.hospitalPrice());assertEquals("",phanTu.unit());assertEquals("",phanTu.equivalent());
    }
    @Test void displayOrderPersistsWithoutChangingPrices()throws Exception {
        var moHinh=new DichVuDanhMucMoHinh();DichVuHang dauTien=item(1,"XN1","Hóa sinh","Urê"),thuHai=item(2,"XN2","Hóa sinh","Creatinin");
        moHinh.replace(List.of(dauTien,thuHai));assertTrue(moHinh.move("2",-1));
        var kho=new DichVuThuTuLuuTru(thuMucThanhVien.resolve("order.xml"));kho.save(moHinh.entries());
        assertEquals(List.of(thuHai,dauTien),kho.apply(List.of(dauTien,thuHai)));assertEquals(new BigDecimal("25000"),moHinh.entries().get(0).servicePrice());
    }
    @Test void loadsActualCountsAsynchronouslyAndClearsOldRowsOnReadFailure()throws Exception {
        AtomicInteger lanGoi=new AtomicInteger();var bangDieuKhien=new DanhSachDichVuKyThuatManHinh(()->{
            if(lanGoi.incrementAndGet()>1)throw new IllegalStateException("synthetic failure");return List.of(item(1,"XN1","Hóa sinh","Urê"));
        },new DichVuThuTuLuuTru(thuMucThanhVien.resolve("order.xml")));
        CountDownLatch daTai=new CountDownLatch(1),cleared=new CountDownLatch(1);
        SwingUtilities.invokeAndWait(()->{
            bangDieuKhien.getCatalogModel().addTableModelListener(e->{if(bangDieuKhien.getCatalogModel().entries().size()==1)daTai.countDown();else if(lanGoi.get()>1)cleared.countDown();});bangDieuKhien.refreshData();
        });
        assertTrue(daTai.await(4,TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(()->{assertTrue(bangDieuKhien.getCatalogUi().treHeThongDichVuDanhMuc.getModel().getRoot().toString().contains("(1)"));bangDieuKhien.refreshData();});
        assertTrue(cleared.await(4,TimeUnit.SECONDS));SwingUtilities.invokeAndWait(()->assertEquals(0,bangDieuKhien.getCatalogModel().entries().size()));
    }
    private static DichVuHang item(int id,String code,String group,String name){return new DichVuHang(id,code,"23.1494",name,"Lần",new BigDecimal("21500"),new BigDecimal("21200"),new BigDecimal("25000"),"Xét nghiệm",group);}
    private static void layout(Container root){root.doLayout();for(Component c:root.getComponents())if(c instanceof Container con)layout(con);}
}
