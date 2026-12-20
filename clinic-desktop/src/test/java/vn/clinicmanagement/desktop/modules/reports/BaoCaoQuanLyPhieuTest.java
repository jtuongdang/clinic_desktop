package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.application.reports.print.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.*;
import vn.clinicmanagement.desktop.modules.reports.catalog.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;

/** Approved design: both catalog columns remain, data expands below the right-hand list. */
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class BaoCaoQuanLyPhieuTest {
    @TempDir Path tamThanhVien;
    static PhanQuyenNguCanh auth(){return PhanQuyenDesktopFixture.nguCanh(1,1,"ADMIN",1,1,UUID.randomUUID());}
    static BaoCaoMau report(String name){return new BaoCaoMau(name,"Điện tiếp",name,name,"sample.doc","1001","");}
    static List<Phieu> sample(){List<Phieu> cacDong=new ArrayList<>();for(int i=1;i<=3;i++)cacDong.add(new Phieu(Loai.KHAM_BENH,5000+i,5000+i,String.valueOf(5000+i),LocalDateTime.of(2026,11,20,9,i),i==1?"HOAN_THANH":"DANG_KHAM","BN-MP-00"+i,"BỆNH NHÂN MÔ PHỎNG 0"+i,"090000000"+i,"Khoa Khám Bệnh","Bác sĩ kiểm thử",null,null,Map.of("Xử trí","CHO_VE_TOA","Đã khóa bệnh án",i==1?"Đã khóa":"Chưa khóa")));
        cacDong.add(new Phieu(Loai.DON_THUOC,1,5001,"DT-MP-001",LocalDateTime.of(2026,11,20,10,0),"DA_DUYET","BN-MP-001","BỆNH NHÂN MÔ PHỎNG 01","0900000001","Khoa Khám Bệnh","Bác sĩ kiểm thử",null,null,Map.of("Lời dặn","Lời dặn kiểm thử")));
        return List.copyOf(cacDong);}
    DanhSachBaoCaoManHinh panel(IPhieuBaoCaoRepository source){
        var phien = auth();
        return new DanhSachBaoCaoManHinh(new BaoCaoDanhMucLuuTru(tamThanhVien.resolve("catalog.xml")), source,
                new BaoCaoPhieuTaiChinhDichVu(source, request -> PhanQuyenQuyetDinh.allow()), () -> phien);
    }
    @Test void clickOpensBelowCatalogWithoutChangingEitherColumnOrCreatingWindows()throws Exception{
        int cacCuaSo=Window.getWindows().length;DanhSachBaoCaoManHinh[] ref=new DanhSachBaoCaoManHinh[1];Object[] dinhDanh=new Object[2];Rectangle[] trai=new Rectangle[1];int[] daChon=new int[1];
        SwingUtilities.invokeAndWait(()->{com.formdev.flatlaf.FlatLightLaf.setup();var bangDieuKhien=panel(q->sample());ref[0]=bangDieuKhien;bangDieuKhien.setSize(1440,900);layout(bangDieuKhien);layout(bangDieuKhien);var ui=bangDieuKhien.getCatalogUi();dinhDanh[0]=ui.treBaoCaoDanhMuc.getModel();dinhDanh[1]=ui.tblBaoCaoDanhMuc.getModel();trai[0]=ui.splBaoCaoDanhMucTach.getLeftComponent().getBounds();assertFalse(ui.isDetailsVisible());int dong=bangDieuKhien.getCatalogModel().indexOf("builtin-0");daChon[0]=dong;ui.tblBaoCaoDanhMuc.setRowSelectionInterval(dong,dong);Rectangle o=ui.tblBaoCaoDanhMuc.getCellRect(dong,0,true);ui.tblBaoCaoDanhMuc.dispatchEvent(new MouseEvent(ui.tblBaoCaoDanhMuc,MouseEvent.MOUSE_CLICKED,System.currentTimeMillis(),0,o.x+100,o.y+8,1,false,MouseEvent.BUTTON1));});await(ref[0]);
        SwingUtilities.invokeAndWait(()->{var bangDieuKhien=ref[0];var ui=bangDieuKhien.getCatalogUi();assertTrue(ui.isDetailsVisible());assertSame(dinhDanh[0],ui.treBaoCaoDanhMuc.getModel());assertSame(dinhDanh[1],ui.tblBaoCaoDanhMuc.getModel());assertEquals(daChon[0],ui.tblBaoCaoDanhMuc.getSelectedRow());assertEquals(3,ui.tblBaoCaoDanhMuc.getColumnCount());assertEquals("Tên Báo Cáo",ui.tblBaoCaoDanhMuc.getColumnName(0));assertEquals(3,bangDieuKhien.getDataPanel().getTable().getRowCount());assertEquals(8,bangDieuKhien.getDataPanel().getTable().getColumnCount());assertEquals("Hoàn thành",bangDieuKhien.getDataPanel().getTable().getValueAt(0,5));assertEquals("Đã khóa",bangDieuKhien.getDataPanel().getTable().getValueAt(0,7));
            for(int[] kichThuoc:new int[][]{{1440,900},{1366,760},{1586,960}}){bangDieuKhien.setSize(kichThuoc[0],kichThuoc[1]);layout(bangDieuKhien);layout(bangDieuKhien);assertEquals(Math.max(220,Math.min(280,(int)Math.round(kichThuoc[0]*0.1875))),ui.splBaoCaoDanhMucTach.getDividerLocation(),2);assertTrue(ui.getDetailSplit().getTopComponent().getHeight()>=100);assertTrue(ui.getDetailSplit().getBottomComponent().getHeight()>=200);var hinhAnh=new BufferedImage(kichThuoc[0],kichThuoc[1],BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();bangDieuKhien.paint(g);g.dispose();try{ImageIO.write(hinhAnh,"png",Path.of("/tmp/report-approved-inline-"+kichThuoc[0]+".png").toFile());}catch(Exception ex){throw new RuntimeException(ex);}}
            bangDieuKhien.setSize(1440,900);layout(bangDieuKhien);layout(bangDieuKhien);assertEquals(trai[0],ui.splBaoCaoDanhMucTach.getLeftComponent().getBounds());assertEquals(cacCuaSo,Window.getWindows().length);bangDieuKhien.getDataPanel().getCloseButton().doClick();layout(bangDieuKhien);assertFalse(ui.isDetailsVisible());assertSame(dinhDanh[0],ui.treBaoCaoDanhMuc.getModel());assertSame(dinhDanh[1],ui.tblBaoCaoDanhMuc.getModel());assertEquals(daChon[0],ui.tblBaoCaoDanhMuc.getSelectedRow());assertEquals(cacCuaSo,Window.getWindows().length);
        });
    }
    @Test void typedSwitchAndSearchAffectOnlyDataAndExport()throws Exception{
        DanhSachBaoCaoManHinh[] ref=new DanhSachBaoCaoManHinh[1];SwingUtilities.invokeAndWait(()->{ref[0]=panel(q->sample());ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu khám"));});await(ref[0]);SwingUtilities.invokeAndWait(()->{var duLieu=ref[0].getDataPanel();duLieu.getKeyword().setText("mo phong 01");assertEquals(1,duLieu.getTable().getRowCount());try{Path csv=tamThanhVien.resolve("visible.csv");duLieu.writeVisibleCsv(csv);String vanBan=Files.readString(csv);assertTrue(vanBan.contains("BN-MP-001"));assertFalse(vanBan.contains("BN-MP-002"));}catch(Exception ex){throw new RuntimeException(ex);}ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Đơn thuốc"));});await(ref[0]);SwingUtilities.invokeAndWait(()->{assertEquals(1,ref[0].getDataPanel().getTable().getRowCount());assertEquals("Mã đơn",ref[0].getDataPanel().getTable().getColumnName(0));assertEquals("Đã duyệt",ref[0].getDataPanel().getTable().getValueAt(0,5));assertEquals(3,ref[0].getCatalogUi().tblBaoCaoDanhMuc.getColumnCount());});
    }
    @Test void validatesDatesBeforeReadAndRestrictsDoctorScope(){var truyVan=DanhSachBaoCaoManHinh.parseRange("00:00 20/11/2026","23:59 20/11/2026",auth());assertEquals(LocalDateTime.of(2026,11,21,0,0),truyVan.denNgayKhongBaoGom());assertEquals(1,truyVan.idKhoa());assertThrows(IllegalArgumentException.class,()->DanhSachBaoCaoManHinh.parseRange("00:00 31/02/2026","23:59 20/11/2026",auth()));var bacSi=PhanQuyenDesktopFixture.nguCanh(1,1,"DOCTOR",2,8,UUID.randomUUID());assertEquals(8,DanhSachBaoCaoManHinh.parseRange("00:00 20/11/2026","23:59 20/11/2026",bacSi).idKhoa());}
    @Test void staleAndCollapsedRequestsCannotOverwriteNewReport()throws Exception{
        AtomicInteger cacLanGoi=new AtomicInteger();CountDownLatch started=new CountDownLatch(1),giaiPhong=new CountDownLatch(1);DanhSachBaoCaoManHinh[] ref=new DanhSachBaoCaoManHinh[1];
        try{SwingUtilities.invokeAndWait(()->{ref[0]=panel(q->{int lanGoi=cacLanGoi.incrementAndGet();if(lanGoi==1){started.countDown();boolean daXong=false;while(!daXong)try{daXong=giaiPhong.await(2,TimeUnit.SECONDS);}catch(InterruptedException ignored){}}return sample();});ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu khám"));});assertTrue(started.await(2,TimeUnit.SECONDS));SwingUtilities.invokeAndWait(()->ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Đơn thuốc")));await(ref[0]);giaiPhong.countDown();Thread.sleep(70);SwingUtilities.invokeAndWait(()->{assertEquals("Mã đơn",ref[0].getDataPanel().getTable().getColumnName(0));assertEquals(1,ref[0].getDataPanel().getTable().getRowCount());ref[0].thuGonBaoCaoDanhSachDuLieu();assertFalse(ref[0].getCatalogUi().isDetailsVisible());});}finally{giaiPhong.countDown();}
    }
    @Test void collapsingWhileQueryRunsNeverReopensDetail()throws Exception{
        CountDownLatch started=new CountDownLatch(1),giaiPhong=new CountDownLatch(1);DanhSachBaoCaoManHinh[] ref=new DanhSachBaoCaoManHinh[1];
        try{SwingUtilities.invokeAndWait(()->{ref[0]=panel(q->{started.countDown();boolean daXong=false;while(!daXong)try{daXong=giaiPhong.await(2,TimeUnit.SECONDS);}catch(InterruptedException ignored){}return sample();});ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu khám"));});assertTrue(started.await(2,TimeUnit.SECONDS));SwingUtilities.invokeAndWait(ref[0]::thuGonBaoCaoDanhSachDuLieu);giaiPhong.countDown();Thread.sleep(70);SwingUtilities.invokeAndWait(()->{assertFalse(ref[0].getCatalogUi().isDetailsVisible());assertEquals(0,ref[0].getDataPanel().getTable().getRowCount());assertFalse(ref[0].getDataPanel().getExportButton().isEnabled());});}finally{giaiPhong.countDown();}
    }
    @Test void failedReloadAndUnsupportedReportClearDataAndDoNotInventRows()throws Exception{
        AtomicInteger cacLanGoi=new AtomicInteger();DanhSachBaoCaoManHinh[] ref=new DanhSachBaoCaoManHinh[1];SwingUtilities.invokeAndWait(()->{ref[0]=panel(q->{if(cacLanGoi.incrementAndGet()>1)throw new IllegalStateException("Offline");return sample();});ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu khám"));});await(ref[0]);SwingUtilities.invokeAndWait(()->ref[0].getDataPanel().loadLaiBaoCaoDuLieuTheoKhoangNgay());await(ref[0]);SwingUtilities.invokeAndWait(()->{assertEquals(0,ref[0].getDataPanel().getTable().getRowCount());assertFalse(ref[0].getDataPanel().getExportButton().isEnabled());assertTrue(ref[0].getDataPanel().getStatus().getText().startsWith("Không tải"));ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu tiêm chủng"));assertTrue(ref[0].getDataPanel().getStatus().getText().contains("chưa được kết nối"));assertEquals(2,cacLanGoi.get());});
    }
    @Test void statisticsAlsoEmbedBelowCatalogWithoutOpeningAnotherWindow()throws Exception{int cacCuaSo=Window.getWindows().length;SwingUtilities.invokeAndWait(()->{var bangDieuKhien=panel(q->sample());bangDieuKhien.openBaoCaoThongKeTaiCho();assertTrue(bangDieuKhien.getCatalogUi().isDetailsVisible());assertEquals(3,bangDieuKhien.getCatalogUi().tblBaoCaoDanhMuc.getColumnCount());assertEquals(cacCuaSo,Window.getWindows().length);bangDieuKhien.thuGonBaoCaoDanhSachDuLieu();assertFalse(bangDieuKhien.getCatalogUi().isDetailsVisible());});}
    @Test void exportsUnicodeAndEscapesCsv()throws Exception{Path tep=tamThanhVien.resolve("report.csv");DanhSachBaoCaoManHinh.writeCsv(tep,List.of("Họ tên","Ghi chú"),List.of(List.of("Kiểm thử","  =1+1"),List.of("Tên, có dấu","Dòng \"mới\"")));String csv=Files.readString(tep);assertTrue(csv.startsWith("\ufeff"));assertTrue(csv.contains("\"'  =1+1\""));assertTrue(csv.contains("\"Dòng \"\"mới\"\"\""));}
    @Test void financialVoucherRowsHaveAnIndividualPreviewAction()throws Exception{
        assertEquals(Optional.of(Loai.PHIEU_THU),vn.clinicmanagement.desktop.modules.reports.components.DuLieuBaoCaoKhung.typeFor(report("Phiếu thu tiền")));
        assertEquals(Optional.of(Loai.PHIEU_THU),vn.clinicmanagement.desktop.modules.reports.components.DuLieuBaoCaoKhung.typeFor(report("Nhật ký thu chi")));
        assertEquals(Optional.of(Loai.PHIEU_HOAN_TRA),vn.clinicmanagement.desktop.modules.reports.components.DuLieuBaoCaoKhung.typeFor(report("Phiếu hoàn tiền")));
        assertEquals(Optional.of(Loai.HOA_DON),vn.clinicmanagement.desktop.modules.reports.components.DuLieuBaoCaoKhung.typeFor(report("Phiếu miễn giảm")));
        DanhSachBaoCaoManHinh[] ref=new DanhSachBaoCaoManHinh[1];
        List<Phieu> cacDong=List.of(
                new Phieu(Loai.PHIEU_THU,10,5015,"PT-10",LocalDateTime.of(2026,11,20,9,0),"TIEN_MAT","BN-1","NGUYỄN VĂN TEST","0900","Khoa Khám Bệnh","Đặng J Tường",new BigDecimal("295000"),new BigDecimal("185000"),Map.of("Số hóa đơn","DK-5015","Ghi chú","Thu đợt 1")),
                new Phieu(Loai.PHIEU_HOAN_TRA,1,5015,"HT-1",LocalDateTime.of(2026,11,20,9,30),"TIEN_MAT","BN-1","NGUYỄN VĂN TEST","0900","Khoa Khám Bệnh","Đặng J Tường",new BigDecimal("234000"),new BigDecimal("92200"),Map.of("Số hóa đơn","DK-5015","Lý do","Hoàn BHYT")));
        SwingUtilities.invokeAndWait(()->{ref[0]=panel(q->cacDong);ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu thu tiền"));});await(ref[0]);
        SwingUtilities.invokeAndWait(()->{
            var duLieu=ref[0].getDataPanel();
            assertEquals(1,duLieu.getTable().getRowCount());
            assertEquals("Mã phiếu thu",duLieu.getTable().getColumnName(0));
            assertEquals("PT-10",duLieu.getTable().getValueAt(0,0));
            assertTrue(duLieu.getOpenSlipButton().isEnabled());
            assertNotNull(duLieu.selectedTicket());
            ref[0].openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu hoàn tiền"));
        });await(ref[0]);
        SwingUtilities.invokeAndWait(()->{
            var duLieu=ref[0].getDataPanel();
            assertEquals(1,duLieu.getTable().getRowCount());
            assertEquals("Mã phiếu hoàn",duLieu.getTable().getColumnName(0));
            assertEquals("HT-1",duLieu.getTable().getValueAt(0,0));
            assertTrue(duLieu.getOpenSlipButton().isEnabled());
        });
    }
    @Test
    void changingSessionInvalidatesThePreviouslyLoadedRowsForExport() throws Exception {
        var phien = new AtomicReference<>(auth());
        IPhieuBaoCaoRepository nguon = query -> sample();
        var bangDieuKhien = new DanhSachBaoCaoManHinh(new BaoCaoDanhMucLuuTru(tamThanhVien.resolve("catalog.xml")), nguon,
                new BaoCaoPhieuTaiChinhDichVu(nguon, request -> PhanQuyenQuyetDinh.allow()), phien::get);
        SwingUtilities.invokeAndWait(() -> bangDieuKhien.openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu khám")));
        await(bangDieuKhien);
        SwingUtilities.invokeAndWait(() -> {
            var duLieu = bangDieuKhien.getDataPanel();
            assertTrue(duLieu.getOpenSlipButton().isEnabled());
            phien.set(auth());
            Path csv = tamThanhVien.resolve("old-session.csv");
            assertThrows(IllegalStateException.class, () -> duLieu.writeVisibleCsv(csv));
            assertFalse(Files.exists(csv));
        });
    }

    @Test
    void financialViewDenialStopsTheReadBeforeItReachesTheRepository() throws Exception {
        var nguoiThucHien = auth();
        AtomicInteger cacLanDoc = new AtomicInteger();
        IPhieuBaoCaoRepository nguon = query -> {
            cacLanDoc.incrementAndGet();
            return List.of();
        };
        var truyCap = new BaoCaoPhieuTaiChinhDichVu(nguon,
                req -> PhanQuyenQuyetDinh.deny(PhanQuyenQuyetDinh.ReasonCode.PERMISSION_MISSING));
        var bangDieuKhien = new DanhSachBaoCaoManHinh(new BaoCaoDanhMucLuuTru(tamThanhVien.resolve("catalog.xml")),
                nguon, truyCap, () -> nguoiThucHien);
        SwingUtilities.invokeAndWait(() -> bangDieuKhien.openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu hoàn tiền")));
        await(bangDieuKhien);
        SwingUtilities.invokeAndWait(() -> {
            var duLieu = bangDieuKhien.getDataPanel();
            assertEquals(0, cacLanDoc.get());
            assertEquals(0, duLieu.getTable().getRowCount());
            assertFalse(duLieu.getPrintButton().isEnabled());
            assertTrue(duLieu.getStatus().getText().contains("không có quyền xem"));
        });
    }

    @Test
    void financialPrintButtonRechecksViewAndPrintOnWorkerForTheLoadedScope() throws Exception {
        var nguoiThucHien = auth();
        List<HanhDongQuyen> cacHanhDong = new java.util.concurrent.CopyOnWriteArrayList<>();
        var truyVanDaTai = new AtomicReference<TruyVan>();
        IPhieuBaoCaoRepository nguon = query -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            truyVanDaTai.set(query);
            return List.of(new Phieu(Loai.PHIEU_THU, 10, 15, "PT-10",
                    LocalDateTime.of(2026, 11, 20, 9, 0), "TIEN_MAT", "BN-QA", "Bệnh nhân QA",
                    "", "Khoa A", "Quản trị QA", new BigDecimal("295000"), new BigDecimal("185000"),
                    Map.of("Số hóa đơn", "HD-QA")));
        };
        var truyCap = new BaoCaoPhieuTaiChinhDichVu(nguon, req -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            assertEquals("BAO_CAO", req.maPhanHe());
            assertEquals(nguoiThucHien.idCoSo(), req.idCoSoDichDen());
            assertEquals(nguoiThucHien.idKhoa(), req.idKhoaDichDen());
            cacHanhDong.add(req.hanhDong());
            return req.hanhDong() == HanhDongQuyen.XEM ? PhanQuyenQuyetDinh.allow()
                    : PhanQuyenQuyetDinh.deny(PhanQuyenQuyetDinh.ReasonCode.PERMISSION_MISSING);
        });
        var bangDieuKhien = new DanhSachBaoCaoManHinh(new BaoCaoDanhMucLuuTru(tamThanhVien.resolve("catalog.xml")),
                nguon, truyCap, () -> nguoiThucHien);
        SwingUtilities.invokeAndWait(() -> bangDieuKhien.openBaoCaoDanhSachBaoCaoDaChon(report("Phiếu thu tiền")));
        await(bangDieuKhien);

        SwingUtilities.invokeAndWait(() -> {
            var duLieu = bangDieuKhien.getDataPanel();
            assertEquals(List.of(HanhDongQuyen.XEM,HanhDongQuyen.XEM_BAO_CAO_TOAN_CO_SO), cacHanhDong);
            assertEquals(nguoiThucHien.idKhoa(),truyVanDaTai.get().idKhoa(), "Whole-facility access requires its own matrix grant");
            assertEquals(nguoiThucHien.idCoSo(), truyVanDaTai.get().idCoSo());
            assertEquals("185,000đ", duLieu.getTable().getValueAt(0, 5));
            duLieu.getPrintButton().doClick(0);
            assertFalse(duLieu.getPrintButton().isEnabled());
            duLieu.getPrintButton().doClick(0);
        });
        await(bangDieuKhien);
        SwingUtilities.invokeAndWait(() -> {
            var duLieu = bangDieuKhien.getDataPanel();
            assertEquals(List.of(HanhDongQuyen.XEM,HanhDongQuyen.XEM_BAO_CAO_TOAN_CO_SO, HanhDongQuyen.XEM, HanhDongQuyen.IN), cacHanhDong);
            assertTrue(duLieu.getStatus().getText().contains("không có quyền in"));
            assertEquals(1, duLieu.getTable().getRowCount());
        });
    }

    static void await(DanhSachBaoCaoManHinh panel)throws Exception{for(int i=0;i<150;i++){boolean[] dangBan={true};SwingUtilities.invokeAndWait(()->dangBan[0]=panel.isLoading());if(!dangBan[0])return;Thread.sleep(20);}fail("Query did not finish.");}
    static void layout(Container root){root.doLayout();for(Component con:root.getComponents())if(con instanceof Container box)layout(box);}
}
