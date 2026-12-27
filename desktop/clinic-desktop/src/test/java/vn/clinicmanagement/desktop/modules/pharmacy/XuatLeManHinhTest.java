package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.desktop.modules.pharmacy.phieu.XuatLeThuocBieuMau;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class XuatLeManHinhTest {
    @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
    @Test void selectLotAddLineAndSaveOnceAtLaptopSize() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        var cacLanGoi=new AtomicInteger();var refreshed=new CountDownLatch(1);
        var dichVu=new IPhieuXuatLeRepository(){
            public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh a){return List.of(new Warehouse(7,"Nhà thuốc kiểm thử"));}
            public List<Lot> getDanhSachLoTon(int warehouse,PhanQuyenNguCanh a){return List.of(new Lot(3,1,"TH01","Thuốc kiểm thử","Viên","10 mg","","","","",
                    "L01",LocalDate.now().plusYears(1),BigDecimal.TEN,BigDecimal.ONE,BigDecimal.valueOf(100),BigDecimal.TEN,"12345",""));}
            public KetQua<String> savePhieuXuatLe(Ticket t,PhanQuyenNguCanh a){
                assertEquals(7,t.idKho());assertEquals(0,t.calculateTongTien().compareTo(BigDecimal.valueOf(220)));
                cacLanGoi.incrementAndGet();return KetQua.success(t.number());
            }
        };
        XuatLeThuocBieuMau[] bieuMau={null};
        SwingUtilities.invokeAndWait(()->bieuMau[0]=new XuatLeThuocBieuMau(dichVu,7,refreshed::countDown));
        for(int lanThu=0;lanThu<100;lanThu++){
            boolean[] sanSang={false};
            SwingUtilities.invokeAndWait(()->sanSang[0]=component(bieuMau[0],JButton.class,"…").isEnabled()
                    && component(bieuMau[0],JLabel.class,"Đang tải kho thuốc…")==null
                    && component(bieuMau[0],JLabel.class,"Đang tải lô thuốc…")==null);
            if(sanSang[0])break;
            Thread.sleep(20);
        }
        SwingUtilities.invokeAndWait(()->{
            var p=bieuMau[0];p.setSize(1280,680);ThemThuocManHinhTest.layout(p);ThemThuocManHinhTest.layout(p);
            var quet=component(p,JTextField.class,"Mã vạch");quet.setText("12345");quet.postActionEvent();
            component(p,JTextField.class,"Số lượng").setText("2");
            component(p,JButton.class,"Cập Nhật (Ctrl+A)").doClick();
            var bang=ThemThuocManHinhTest.find(p,JTable.class);
            assertEquals(12,bang.getColumnCount());assertEquals(1,bang.getRowCount());assertEquals("220",bang.getValueAt(0,7));
            assertEquals(((JViewport)bang.getParent()).getWidth(),bang.getColumnModel().getTotalColumnWidth());
            assertTrue(bang.getHeight()>300);assertNotNull(component(p,JLabel.class,"220đ"));
            var hinhAnh=new BufferedImage(1280,680,BufferedImage.TYPE_INT_RGB);
            var g=hinhAnh.createGraphics();p.paint(g);g.dispose();
            try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-xuat-le-preview.png"));}catch(Exception ex){throw new RuntimeException(ex);}
            var nut=component(p,JButton.class,"Lưu (F8)");nut.doClick();nut.doClick();
        });
        assertTrue(refreshed.await(5,TimeUnit.SECONDS));assertEquals(1,cacLanGoi.get());
        SwingUtilities.invokeAndWait(()->assertTrue(component(bieuMau[0],JButton.class,"In lại (F9)").isEnabled()));
    }

    @Test void convertsBlisterUnitChecksStockAndSavesBaseQuantity() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        var daLuuPhieu = new java.util.concurrent.atomic.AtomicReference<IPhieuXuatLeRepository.Ticket>();
        var refreshed = new CountDownLatch(1);
        var dichVu = new IPhieuXuatLeRepository() {
            public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh a) { return List.of(new Warehouse(7, "Nhà thuốc kiểm thử")); }
            public List<Lot> getDanhSachLoTon(int warehouse, PhanQuyenNguCanh a) {
                return List.of(new Lot(3, 1, "TH01", "Thuốc kiểm thử", "Viên", "10 mg", "", "", "", "",
                        "L01", LocalDate.now().plusYears(1), BigDecimal.valueOf(50), BigDecimal.ONE, BigDecimal.valueOf(1500),
                        BigDecimal.TEN, "12345", "",
                        List.of(
                                new UnitOption("Viên", BigDecimal.ONE, BigDecimal.valueOf(1500), true),
                                new UnitOption("Vỉ", BigDecimal.TEN, BigDecimal.valueOf(14000), false))));
            }
            public KetQua<String> savePhieuXuatLe(Ticket t, PhanQuyenNguCanh a) {
                daLuuPhieu.set(t);
                return KetQua.success(t.number());
            }
        };
        XuatLeThuocBieuMau[] bieuMau = {null};
        SwingUtilities.invokeAndWait(() -> bieuMau[0] = new XuatLeThuocBieuMau(dichVu, 7, refreshed::countDown));
        for (int lanThu = 0; lanThu < 100; lanThu++) {
            boolean[] sanSang = {false};
            SwingUtilities.invokeAndWait(() -> sanSang[0] = component(bieuMau[0], JButton.class, "…").isEnabled()
                    && component(bieuMau[0], JLabel.class, "Đang tải kho thuốc…") == null
                    && component(bieuMau[0], JLabel.class, "Đang tải lô thuốc…") == null);
            if (sanSang[0]) break;
            Thread.sleep(20);
        }
        SwingUtilities.invokeAndWait(() -> {
            var p = bieuMau[0];
            p.setSize(1280, 680);
            var quet = component(p, JTextField.class, "Mã vạch");
            quet.setText("12345");
            quet.postActionEvent();
            var donViHopChon = component(p, JComboBox.class, "Đơn vị");
            assertNotNull(donViHopChon);
            assertEquals(2, donViHopChon.getItemCount());
            donViHopChon.setSelectedIndex(1); // Vỉ (×10)
            assertEquals("14000", component(p, JTextField.class, "Giá bán").getText());
            // 6 Vỉ = 60 Viên > tồn 50 Viên -> bị chặn
            component(p, JTextField.class, "Số lượng").setText("6");
            component(p, JButton.class, "Cập Nhật (Ctrl+A)").doClick();
            var bang = ThemThuocManHinhTest.find(p, JTable.class);
            assertEquals(0, bang.getRowCount());
            // 2 Vỉ = 20 Viên <= tồn 50 Viên -> hợp lệ
            component(p, JTextField.class, "Số lượng").setText("2");
            component(p, JButton.class, "Cập Nhật (Ctrl+A)").doClick();
            assertEquals(1, bang.getRowCount());
            assertEquals("Vỉ", bang.getValueAt(0, 3));
            assertEquals("14000", bang.getValueAt(0, 5));
            component(p, JButton.class, "Lưu (F8)").doClick();
        });
        assertTrue(refreshed.await(5, TimeUnit.SECONDS));
        assertNotNull(daLuuPhieu.get());
        var dongChiTiet = daLuuPhieu.get().cacDong().get(0);
        assertEquals("Vỉ", dongChiTiet.donViBan());
        assertEquals(0, BigDecimal.TEN.compareTo(dongChiTiet.tyLeQuyDoi()));
        assertEquals(0, BigDecimal.valueOf(2).compareTo(dongChiTiet.soLuong()));
        assertEquals(0, BigDecimal.valueOf(20).compareTo(dongChiTiet.calculateSoLuongQuyDoiCoSo()));
        assertEquals(0, new BigDecimal("30800.00").compareTo(daLuuPhieu.get().calculateTongTien()));
    }
    private static <T> T component(Container c,Class<T> type,String name){
        for(var con:c.getComponents()){
            String vanBan=con instanceof AbstractButton b?b.getText():con instanceof JLabel l?l.getText():con.getName();
            if(type.isInstance(con) && name.equals(vanBan))return type.cast(con);
            if(con instanceof Container nested){T ketQua=component(nested,type,name);if(ketQua!=null)return ketQua;}
        }
        return null;
    }
}
