package vn.clinicmanagement.desktop.modules.cabinet;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Bang;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.desktop.modules.dashboard.BangDieuKhienDieuHuongChinhSach;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class TuTrucVatTuManHinhTest {
    static {System.setProperty("java.awt.headless","true");}
    @BeforeEach void login(){PhienThuNganKiemThu.login("PHARMACIST");}
    @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
    static class Read implements ITuTrucRepository {
        List<Kho> cacTuTrucThanhVien=List.of(new Kho(3,"Hóa chất khoa sinh hóa"));
        List<Phieu> cacPhieuThanhVien=List.of(ticket("000587","Nhập bù","DA_NHAN_HANG"));
        volatile int daLuuThanhVien;
        public List<Kho> getDanhSachTuTruc(int f){assertEquals(1,f);return cacTuTrucThanhVien;}
        public List<Kho> getDanhSachKhoCapVatTu(int f){assertEquals(1,f);return List.of(new Kho(1,"Kho vật tư tổng"));}
        public List<Phieu> getDanhSachPhieuTuTruc(int f,int k,LocalDateTime from,LocalDateTime until){assertEquals(1,f);assertEquals(3,k);assertTrue(from.isBefore(until));return cacPhieuThanhVien;}
        public List<Lo> getDanhSachLoTonKho(int f,int k){assertEquals(1,f);return List.of(new Lo(12,121,"VT001","Ống nghiệm","Cái","LOT01",LocalDate.now().plusYears(1),BigDecimal.TEN,"VAT_TU"));}
        public Bang getChiTietPhieuTuTruc(int f,int k,Phieu p){return new Bang(List.of("Tên vật tư","Số lượng"),List.of(List.of("Ống nghiệm",1)));}
        public KetQua<String> createYeuCauNhapBuTuTruc(YeuCau request){assertEquals(3,request.idTuTruc());assertEquals(1,request.idKhoNguon());assertEquals(121,request.cacDong().get(0).idMatHang());assertEquals(1,request.nguCanh().idCoSo());daLuuThanhVien++;return KetQua.success("NB-TEST");}
    }
    static Phieu ticket(String code,String type,String status){return new Phieu(587,"XUAT_KHO",status,LocalDate.of(2021,9,14).atTime(9,56),LocalDate.of(2021,9,14).atStartOfDay(),code,"",type,"","Khoa Hóa Sinh","Hóa chất khoa sinh hóa");}
    static TuTrucVatTuManHinh view(Read data)throws Exception{var ketQua=new TuTrucVatTuManHinh[1];SwingUtilities.invokeAndWait(()->{ketQua[0]=new TuTrucVatTuManHinh(data);ketQua[0].refreshData();});await(()->ketQua[0].moHinhThanhVien.getRowCount()==data.cacPhieuThanhVien.size()&&ketQua[0].cmpTuTrucVatTuTuTruc.getItemCount()==data.cacTuTrucThanhVien.size());return ketQua[0];}

    @Test void referenceLayoutRendersRealSwingAt1586AndKeepsGridBelowData()throws Exception{
        var khungHienThi=view(new Read());
        SwingUtilities.invokeAndWait(()->{
            khungHienThi.setSize(1586,828);layout(khungHienThi);layout(khungHienThi);
            assertEquals(62,khungHienThi.cmpTuTrucVatTuCongCu.getHeight());assertTrue(Math.abs(khungHienThi.splTuTrucVatTuCot.getDividerLocation()-250)<=2);
            assertTrue(khungHienThi.tblTuTrucVatTuNgay.getTableHeader().getHeight()>0);assertEquals(10,khungHienThi.tblTuTrucVatTuNgay.getColumnCount());assertEquals(24,khungHienThi.tblTuTrucVatTuNgay.getRowHeight());
            assertEquals("Đã nhập tủ",khungHienThi.moHinhThanhVien.getValueAt(0,1));assertEquals("09:56 14/09/2021",khungHienThi.moHinhThanhVien.getValueAt(0,2));
            assertEquals("Mã Phiếu TH",khungHienThi.tblTuTrucVatTuNgay.getColumnName(5));assertFalse(khungHienThi.pnlTuTrucVatTuDuoi.isVisible());assertFalse(khungHienThi.tblTuTrucVatTuNgay.isCellEditable(0,1));
            var hinhAnh=new BufferedImage(1586,828,BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();khungHienThi.paint(g);g.dispose();
            try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-tu-truc-preview.png"));}catch(Exception ex){throw new RuntimeException(ex);}
            khungHienThi.setSize(1280,720);layout(khungHienThi);layout(khungHienThi);
            assertTrue(khungHienThi.cmpTuTrucVatTuCongCu.txtTuTrucChinhMa.getX()>=0);assertEquals(62,khungHienThi.cmpTuTrucVatTuCongCu.getHeight());
        });
    }
    @Test void quickSearchAndTypeFilterDoNotChangeCatalogCounts()throws Exception{
        Read duLieu=new Read();duLieu.cacPhieuThanhVien=List.of(ticket("NB-01","Nhập bù","CHO_DUYET"),ticket("XUAT-02","Xuất sử dụng","DA_XUAT"));var khungHienThi=view(duLieu);
        SwingUtilities.invokeAndWait(()->{
            khungHienThi.txtTuTrucVatTuTimKiem.setText("xuat su dung");assertEquals(1,khungHienThi.moHinhThanhVien.getRowCount());assertEquals("XUAT-02",khungHienThi.moHinhThanhVien.getValueAt(0,4));
            assertTrue(khungHienThi.btnTuTrucVatTuTatCaPhieu0.getText().contains("(2)"));khungHienThi.txtTuTrucVatTuTimKiem.setText("");khungHienThi.treTuTrucVatTuDanhMuc2.setSelectionRow(1);
            assertEquals(1,khungHienThi.moHinhThanhVien.getRowCount());assertEquals("NB-01",khungHienThi.moHinhThanhVien.getValueAt(0,4));
            khungHienThi.btnTuTrucVatTuTatCaPhieu0.doClick();assertEquals(2,khungHienThi.moHinhThanhVien.getRowCount());khungHienThi.cmpTuTrucVatTuCongCu.txtTuTrucChinhMa.setText("missing");assertEquals(0,khungHienThi.moHinhThanhVien.getRowCount());
        });
    }
    @Test
    void newLabConsumptionRefreshesTheListOnceAndKeepsTheCurrentSelection() throws Exception {
        var thoiGian = LocalDate.now().atTime(9, 0);
        var cuPhieu = new Phieu(12, "TIEU_HAO_CLS", "DA_XUAT", thoiGian, thoiGian,
                "TH-0012", "XN-12", "Tiêu hao CLS", "", "Khoa CLS", "Tủ CLS");
        var moiPhieu = new Phieu(11, "TIEU_HAO_CLS", "DA_XUAT", thoiGian, thoiGian,
                "TH-0011", "XN-11", "Tiêu hao CLS", "", "Khoa CLS", "Tủ CLS");
        var boSung = ticket("NB-01", "Nhập bù", "CHO_DUYET");
        var cuThongBao = new HaoPhiXetNghiem(12, "XN-12", "Glucose");
        var moiThongBao = new HaoPhiXetNghiem(11, "XN-11", "Công thức máu");
        class LiveRead extends Read {
            volatile List<Phieu> dangHoatDongCacPhieu = List.of(cuPhieu, boSung);
            volatile List<HaoPhiXetNghiem> cacThongBaoThanhVien = List.of(cuThongBao);
            final AtomicInteger danhSachCacLanDoc = new AtomicInteger();
            final AtomicInteger thongBaoCacLanDoc = new AtomicInteger();

            @Override
            public List<Phieu> getDanhSachPhieuTuTruc(int facility, int cabinet, LocalDateTime from, LocalDateTime until) {
                danhSachCacLanDoc.incrementAndGet();
                return dangHoatDongCacPhieu;
            }

            @Override
            public List<HaoPhiXetNghiem> getTieuHaoXetNghiemDaGhiSoGanDay(
                    PhanQuyenNguCanh context, int department, int cabinet) {
                assertEquals(3, cabinet);
                thongBaoCacLanDoc.incrementAndGet();
                return cacThongBaoThanhVien;
            }
        }

        var duLieu = new LiveRead();
        var bangDieuKhien = new TuTrucVatTuManHinh[1];
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhien[0] = new TuTrucVatTuManHinh(duLieu, 100);
            bangDieuKhien[0].onShow();
        });
        var khungHienThi = bangDieuKhien[0];
        try {
            await(() -> duLieu.danhSachCacLanDoc.get() >= 2 && khungHienThi.moHinhThanhVien.getRowCount() == 2);
            SwingUtilities.invokeAndWait(() -> {
                assertFalse(khungHienThi.lblTuTrucVatTuXetNghiemTieuHaoThongBao.isVisible());
                khungHienThi.treTuTrucVatTuDanhMuc2.setSelectionRow(2);
                assertEquals(1, khungHienThi.moHinhThanhVien.getRowCount());
            });
            duLieu.dangHoatDongCacPhieu = List.of(moiPhieu, cuPhieu, boSung);
            duLieu.cacThongBaoThanhVien = List.of(moiThongBao, cuThongBao);

            await(() -> khungHienThi.lblTuTrucVatTuXetNghiemTieuHaoThongBao.isVisible() && khungHienThi.moHinhThanhVien.getRowCount() == 2);
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(khungHienThi.lblTuTrucVatTuXetNghiemTieuHaoThongBao.getText().contains("XN-11"));
                assertEquals("TH-0011", khungHienThi.moHinhThanhVien.getValueAt(0, 4));
                assertEquals("TH-0012", khungHienThi.tblTuTrucVatTuNgay.getValueAt(khungHienThi.tblTuTrucVatTuNgay.getSelectedRow(), 4));
            });
            int danhSachCacLanDocSauThongBao = duLieu.danhSachCacLanDoc.get();
            int thongBaoCacLanDocSauThongBao = duLieu.thongBaoCacLanDoc.get();
            await(() -> duLieu.thongBaoCacLanDoc.get() >= thongBaoCacLanDocSauThongBao + 2);
            assertEquals(danhSachCacLanDocSauThongBao, duLieu.danhSachCacLanDoc.get());
        } finally {
            SwingUtilities.invokeAndWait(khungHienThi::onHide);
        }
    }
    @Test void noCabinetsDoesNotInsertScreenshotSampleOrFallbackWarehouse()throws Exception{
        Read duLieu=new Read();duLieu.cacTuTrucThanhVien=List.of();duLieu.cacPhieuThanhVien=List.of();var khungHienThi=view(duLieu);
        SwingUtilities.invokeAndWait(()->{assertEquals(0,khungHienThi.cmpTuTrucVatTuTuTruc.getItemCount());assertEquals(0,khungHienThi.moHinhThanhVien.getRowCount());assertEquals(0,khungHienThi.selectedCabinetId());});
    }
    @Test void selectedTicketDetailsOpenBelowListAndPreserveBothMainColumns()throws Exception{
        var khungHienThi=view(new Read());var trai=khungHienThi.splTuTrucVatTuCot.getLeftComponent();var tren=khungHienThi.splTuTrucVatTuDong.getTopComponent();
        SwingUtilities.invokeAndWait(() -> khungHienThi.tblTuTrucVatTuNgay.setRowSelectionInterval(0, 0));
        SwingUtilities.invokeAndWait(()->khungHienThi.tblTuTrucVatTuNgay.getActionMap().get("details").actionPerformed(new java.awt.event.ActionEvent(khungHienThi.tblTuTrucVatTuNgay,0,"details")));
        await(()->khungHienThi.pnlTuTrucVatTuDuoi.isVisible());SwingUtilities.invokeAndWait(()->{
            assertSame(trai,khungHienThi.splTuTrucVatTuCot.getLeftComponent());assertSame(tren,khungHienThi.splTuTrucVatTuDong.getTopComponent());assertEquals(1,khungHienThi.moHinhThanhVien.getRowCount());
            assertEquals(1,khungHienThi.cmpTuTrucVatTuTuTruc.getItemCount());assertEquals(2,khungHienThi.pnlTuTrucVatTuDuoi.getComponentCount());
        });
    }
    @Test void lateTicketResponseCannotReplaceNewlySelectedCabinet()throws Exception{
        var congKiemTra=new CountDownLatch(1);Read duLieu=new Read(){
            @Override public List<Phieu> getDanhSachPhieuTuTruc(int f,int k,LocalDateTime from,LocalDateTime until){
                if(k==3)try{congKiemTra.await(3,TimeUnit.SECONDS);}catch(InterruptedException ex){Thread.currentThread().interrupt();}
                return List.of(ticket(k==3?"OLD":"NEW","Nhập bù","CHO_DUYET"));
            }
        };duLieu.cacTuTrucThanhVien=List.of(new Kho(3,"Tủ A"),new Kho(4,"Tủ B"));
        TuTrucVatTuManHinh[] bangDieuKhien={null};SwingUtilities.invokeAndWait(()->{bangDieuKhien[0]=new TuTrucVatTuManHinh(duLieu);bangDieuKhien[0].refreshData();});
        await(()->bangDieuKhien[0].cmpTuTrucVatTuTuTruc.getItemCount()==2);
        SwingUtilities.invokeAndWait(()->bangDieuKhien[0].cmpTuTrucVatTuTuTruc.setSelectedIndex(1));await(()->bangDieuKhien[0].moHinhThanhVien.getRowCount()==1);
        congKiemTra.countDown();Thread.sleep(150);SwingUtilities.invokeAndWait(()->assertEquals("NEW",bangDieuKhien[0].moHinhThanhVien.getValueAt(0,4)));
    }
    @Test void dateRangeRejectsReversedAndInvalidDates()throws Exception{
        SwingUtilities.invokeAndWait(()->{var thanhCongCu=new TuTrucThanhCongCu();thanhCongCu.spnTuTrucChinhTuNgay.setValue(java.sql.Timestamp.valueOf("2026-11-21 00:00:00"));thanhCongCu.spnTuTrucChinhDenVien2.setValue(java.sql.Timestamp.valueOf("2026-11-20 23:59:00"));
            assertThrows(IllegalArgumentException.class,thanhCongCu::range);
            ((JSpinner.DateEditor)thanhCongCu.spnTuTrucChinhTuNgay.getEditor()).getTextField().setText("00:00 31/02/2026");assertThrows(IllegalArgumentException.class,thanhCongCu::range);
        });
    }
    @Test void hiddenViewIgnoresLateCabinetResponse()throws Exception{
        var congKiemTra=new CountDownLatch(1);Read duLieu=new Read(){@Override public List<Kho> getDanhSachTuTruc(int f){try{congKiemTra.await(3,TimeUnit.SECONDS);}catch(InterruptedException ex){Thread.currentThread().interrupt();}return super.getDanhSachTuTruc(f);}};
        TuTrucVatTuManHinh[] bangDieuKhien={null};SwingUtilities.invokeAndWait(()->{bangDieuKhien[0]=new TuTrucVatTuManHinh(duLieu);bangDieuKhien[0].refreshData();bangDieuKhien[0].onHide();});
        congKiemTra.countDown();Thread.sleep(150);SwingUtilities.invokeAndWait(()->assertEquals(0,bangDieuKhien[0].cmpTuTrucVatTuTuTruc.getItemCount()));
    }
    @Test void cabinetRouteRequiresInventoryGrant(){assertTrue(new BangDieuKhienDieuHuongChinhSach(Set.of("INVENTORY")).canOpen("cabinet"));
        assertFalse(new BangDieuKhienDieuHuongChinhSach(Set.of("SYSTEM")).canOpen("cabinet"));assertFalse(new BangDieuKhienDieuHuongChinhSach(Set.of("PRESCRIPTION")).canOpen("cabinet"));
        assertFalse(new BangDieuKhienDieuHuongChinhSach(Set.of()).canOpen("cabinet"));}
    @Test void createMenuDoesNotEmbedTheReplenishmentFormInTheTicketList()throws Exception{
        Read duLieu=new Read();var khungHienThi=view(duLieu);
        SwingUtilities.invokeAndWait(()->{
            var trinhDon=khungHienThi.cmpTuTrucVatTuCongCu.getCreateTicketMenu();
            for(var con:trinhDon.getComponents())if(con instanceof JMenuItem phanTu&&!phanTu.getText().equals("Nhập Bù Cơ Số Tủ Trực")){
                phanTu.doClick();assertFalse(khungHienThi.pnlTuTrucVatTuDuoi.isVisible(),phanTu.getText());assertEquals(0,duLieu.daLuuThanhVien);
            }
            assertEquals(1,khungHienThi.moHinhThanhVien.getRowCount());assertEquals(1,khungHienThi.cmpTuTrucVatTuTuTruc.getItemCount());
            menuItem(trinhDon,"Nhập Bù Cơ Số Tủ Trực").doClick();assertFalse(khungHienThi.pnlTuTrucVatTuDuoi.isVisible());
            assertEquals(0,duLieu.daLuuThanhVien); // Opening a menu/editor never writes an inventory request.
            khungHienThi.onHide();
        });
    }
    @Test
    void returnWarehousePickerRequiresAChoiceWhenMultipleWarehousesAreEligible() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var trungTam = new Kho(42, "Kho vật tư");
            var chung = new Kho(43, "Kho tổng");
            assertEquals(trungTam, TuTrucVatTuManHinh.returnWarehousePicker(List.of(trungTam)).getSelectedItem());
            var nhieu = TuTrucVatTuManHinh.returnWarehousePicker(List.of(trungTam, chung));
            assertNull(nhieu.getSelectedItem());
            nhieu.setSelectedIndex(1);
            assertEquals(chung, nhieu.getSelectedItem());
            assertNull(TuTrucVatTuManHinh.returnWarehousePicker(List.of()).getSelectedItem());
        });
    }

    @Test
    void returnQuantityUsesTheSameDecimalConventionAsCabinetReplenishment() {
        assertEquals(new java.math.BigDecimal("1.5"), TuTrucVatTuManHinh.parseAdjustmentQuantity("1,5"));
        assertEquals(new java.math.BigDecimal("1.2345"), TuTrucVatTuManHinh.parseAdjustmentQuantity("1.2345"));
        assertThrows(NumberFormatException.class, () -> TuTrucVatTuManHinh.parseAdjustmentQuantity("1,23456"));
        assertThrows(NumberFormatException.class, () -> TuTrucVatTuManHinh.parseAdjustmentQuantity("0"));
    }

    @Test void createPopupHighlightsTriggerAndDisablesActionsWhenSessionIsUnavailable()throws Exception{
        var khungHienThi=view(new Read());
        SwingUtilities.invokeAndWait(()->{
            khungHienThi.setSize(1586,828);layout(khungHienThi);layout(khungHienThi);
            var trinhDon=khungHienThi.cmpTuTrucVatTuCongCu.getCreateTicketMenu();trinhDon.setSize(trinhDon.getPreferredSize());layout(trinhDon);
            var suKien=new javax.swing.event.PopupMenuEvent(trinhDon);
            for(var boLangNghe:trinhDon.getPopupMenuListeners())boLangNghe.popupMenuWillBecomeVisible(suKien);
            assertEquals(Boolean.TRUE,khungHienThi.cmpTuTrucVatTuCongCu.btnTuTrucChinhTaoPhieu.getClientProperty("tuTrucMenuMo"));
            assertTrue(menuItem(trinhDon,"Nhập Bù Cơ Số Tủ Trực").isEnabled());
            var hinhAnh=new BufferedImage(1586,828,BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();khungHienThi.paint(g);
            Point diemNeo=SwingUtilities.convertPoint(khungHienThi.cmpTuTrucVatTuCongCu.btnTuTrucChinhTaoPhieu,-12,khungHienThi.cmpTuTrucVatTuCongCu.btnTuTrucChinhTaoPhieu.getHeight(),khungHienThi);
            g.translate(diemNeo.x,diemNeo.y);trinhDon.paint(g);g.dispose();
            try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File("/tmp/clinic-tu-truc-menu-preview.png"));}catch(Exception e){throw new RuntimeException(e);}
            NguoiDungPhien.getInstance().clearSession();
            for(var boLangNghe:trinhDon.getPopupMenuListeners())boLangNghe.popupMenuWillBecomeVisible(suKien);
            for(var con:trinhDon.getComponents())if(con instanceof JMenuItem phanTu)assertFalse(phanTu.isEnabled());
            menuItem(trinhDon,"Nhập Bù Cơ Số Tủ Trực").doClick();assertFalse(khungHienThi.pnlTuTrucVatTuDuoi.isVisible());
            for(var boLangNghe:trinhDon.getPopupMenuListeners())boLangNghe.popupMenuCanceled(suKien);
            assertEquals(Boolean.FALSE,khungHienThi.cmpTuTrucVatTuCongCu.btnTuTrucChinhTaoPhieu.getClientProperty("tuTrucMenuMo"));
        });
    }
    static JMenuItem menuItem(JPopupMenu menu,String text){return Arrays.stream(menu.getComponents()).filter(c->c instanceof JMenuItem phanTu&&phanTu.getText().equals(text)).map(c->(JMenuItem)c).findFirst().orElseThrow();}
    static void await(BooleanSupplier check)throws Exception{for(int i=0;i<150;i++){Thread.sleep(20);boolean[] sanSang={false};SwingUtilities.invokeAndWait(()->sanSang[0]=check.getAsBoolean());if(sanSang[0])return;}fail("Background load did not complete");}
    static void layout(Container c){c.doLayout();for(var con:c.getComponents())if(con instanceof Container box)layout(box);}
}
