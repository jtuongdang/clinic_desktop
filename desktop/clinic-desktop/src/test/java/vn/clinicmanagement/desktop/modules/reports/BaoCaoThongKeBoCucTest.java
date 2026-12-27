package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.get.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class BaoCaoThongKeBoCucTest {
    static PhanQuyenNguCanh auth(String role){return PhanQuyenDesktopFixture.nguCanh(1,1,role,1,1,UUID.randomUUID());}
    static BaoCaoCompositionRoot.Services services(AtomicInteger calls){
        var cacMacDinh=BaoCaoCompositionRoot.createDefault();var cacLuotKham=PhanQuyenDesktopFixture.gan(new GetLuotKhamThongKeHandler((from,to,facility,department)->{calls.incrementAndGet();assertEquals(1,facility);assertNull(department);LuotKham luotKham=new LuotKham();luotKham.setId(1);luotKham.setMaBenhNhan(1);luotKham.setMaCoSo(1);luotKham.setMaKhoa(1);luotKham.setNgayKham(LocalDate.of(2026,11,20));luotKham.setThoiGianTiepNhan(LocalDateTime.of(2026,11,20,9,0));luotKham.setTrangThai(TrangThaiLuotKham.HOAN_THANH);return List.of(luotKham);}));return BaoCaoCompositionRoot.create(cacLuotKham,cacMacDinh.getRevenueReportHandler(),cacMacDinh.getInventoryReportHandler());
    }
    @Test void usesSameRegionsAndDensityAsTicketRegister()throws Exception{
        var phien = auth("ADMIN");
        BaoCaoThongKeManHinh[] ref=new BaoCaoThongKeManHinh[1];SwingUtilities.invokeAndWait(()->{com.formdev.flatlaf.FlatLightLaf.setup();ref[0]=new BaoCaoThongKeManHinh(services(new AtomicInteger()),()->phien);ref[0].setRegisterOpener(()->{});ref[0].getTxtFromDate().setText("01/11/2026");ref[0].getTxtToDate().setText("20/11/2026");ref[0].loadBaoCaoThongKeTheoDieuKien();});await(ref[0]);
        SwingUtilities.invokeAndWait(()->{var bangDieuKhien=ref[0];var ui=bangDieuKhien.getReportUi();assertTrue(bangDieuKhien.getTableModel().getRowCount()>0);for(int[] kichThuoc:new int[][]{{1440,760},{1366,680},{1586,900}}){bangDieuKhien.setSize(kichThuoc[0],kichThuoc[1]);layout(bangDieuKhien);layout(bangDieuKhien);assertEquals(58,ui.pnlBaoCaoThongKeCongCu.getHeight());assertEquals(kichThuoc[0]*.1875,ui.splBaoCaoThongKeTach.getDividerLocation(),2);assertEquals(24,ui.tblBaoCaoThongKe.getRowHeight());assertEquals(UngDungPhongChu.THAN,ui.tblBaoCaoThongKe.getFont());assertEquals(7,ui.tblBaoCaoThongKe.getColumnCount());
                Insets in=ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getInsets();Rectangle gioiHan=new Rectangle(in.left,in.top,ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getWidth()-in.left-in.right,ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getHeight()-in.top-in.bottom);
                String chuThich=SwingUtilities.layoutCompoundLabel(ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang,ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getFontMetrics(ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getFont()),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getText(),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getIcon(),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getVerticalAlignment(),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getHorizontalAlignment(),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getVerticalTextPosition(),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getHorizontalTextPosition(),gioiHan,new Rectangle(),new Rectangle(),ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getIconTextGap());assertEquals(ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getText(),chuThich);assertTrue(ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getParent().getX()+ui.lblBaoCaoThongKeChonNhomBaoCaoKhoang.getParent().getWidth()<=ui.pnlBaoCaoThongKeCongCu.getWidth());var hinhAnh=new BufferedImage(kichThuoc[0],kichThuoc[1],BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();bangDieuKhien.paint(g);g.dispose();try{ImageIO.write(hinhAnh,"png",Path.of("/tmp/statistics-report-"+kichThuoc[0]+".png").toFile());}catch(Exception ex){throw new RuntimeException(ex);}}
            ui.txtBaoCaoThongKeTuKhoa.setText("khong co chi tieu nay");assertEquals(0,ui.tblBaoCaoThongKe.getRowCount());assertFalse(ui.btnBaoCaoThongKeXuatDuLieu.isEnabled());ui.txtBaoCaoThongKeTuKhoa.setText("");assertTrue(ui.tblBaoCaoThongKe.getRowCount()>0);assertTrue(ui.btnBaoCaoThongKeXuatDuLieu.isEnabled());assertFalse(ui.branch(3).isEnabled());AtomicInteger opened=new AtomicInteger();bangDieuKhien.setRegisterOpener(opened::incrementAndGet);ui.btnBaoCaoThongKeDanhSach.doClick();assertEquals(1,opened.get());
        });
    }
    @Test void invalidDatesAndUnsupportedGroupsDoNotQuery()throws Exception{AtomicInteger cacLanGoi=new AtomicInteger();SwingUtilities.invokeAndWait(()->{var bangDieuKhien=new BaoCaoThongKeManHinh(services(cacLanGoi),()->auth("ADMIN"));bangDieuKhien.getTxtFromDate().setText("31/02/2026");bangDieuKhien.loadBaoCaoThongKeTheoDieuKien();assertEquals(0,cacLanGoi.get());assertFalse(bangDieuKhien.getBtnExport().isEnabled());bangDieuKhien.getCboReportType().setSelectedIndex(3);assertEquals(0,cacLanGoi.get());assertEquals(0,bangDieuKhien.getTableModel().getRowCount());assertTrue(bangDieuKhien.getReportUi().lblBaoCaoThongKeChonNhomBaoCaoKhoang.getText().contains("Chưa kết nối"));});}
    @Test void defaultSourceIsNotPresentedAsRealZeroStatistics()throws Exception{SwingUtilities.invokeAndWait(()->{var bangDieuKhien=new BaoCaoThongKeManHinh();bangDieuKhien.loadBaoCaoThongKeTheoDieuKien();assertEquals(0,bangDieuKhien.getTableModel().getRowCount());assertTrue(bangDieuKhien.getReportUi().lblBaoCaoThongKeChonNhomBaoCaoKhoang.getText().contains("Chưa kết nối nguồn thống kê"));assertFalse(bangDieuKhien.getBtnPrint().isEnabled());});}
    @Test void missingSessionDoesNotQuery()throws Exception{AtomicInteger cacLanGoi=new AtomicInteger();SwingUtilities.invokeAndWait(()->{var bangDieuKhien=new BaoCaoThongKeManHinh(services(cacLanGoi),()->null);bangDieuKhien.loadBaoCaoThongKeTheoDieuKien();assertEquals(0,cacLanGoi.get());assertTrue(bangDieuKhien.getReportUi().lblBaoCaoThongKeChonNhomBaoCaoKhoang.getText().contains("Phiên đăng nhập"));});}
    static void await(BaoCaoThongKeManHinh panel)throws Exception{for(int i=0;i<150;i++){boolean[] dangBan={true};SwingUtilities.invokeAndWait(()->dangBan[0]=panel.isLoading());if(!dangBan[0])return;Thread.sleep(20);}fail("Query did not finish.");}
    static void layout(Container root){root.doLayout();for(Component con:root.getComponents())if(con instanceof Container box)layout(box);}
}
