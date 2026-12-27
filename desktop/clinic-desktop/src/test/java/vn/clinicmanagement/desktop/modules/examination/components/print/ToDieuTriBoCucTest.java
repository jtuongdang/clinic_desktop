package vn.clinicmanagement.desktop.modules.examination.components.print;

import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriTrangIn;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.prescription.*;
import vn.clinicmanagement.domain.common.enums.*;
import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ToDieuTriBoCucTest {
    @Test void fillsOwnerMonitorWithoutCoveringSystemBars() {
        assertEquals(new Rectangle(0,25,1440,830),ToDieuTriInHopThoai.usableBounds(new Rectangle(0,0,1440,900),new Insets(25,0,45,0)));
        assertEquals(new Rectangle(-1920,0,1920,1040),ToDieuTriInHopThoai.usableBounds(new Rectangle(-1920,0,1920,1080),new Insets(0,0,40,0)));
    }
    @Test void keepsPaperCenteredAndReadableAtReferenceAndLaptopSizes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ToDieuTriXemTruocKhung boXem=new ToDieuTriXemTruocKhung(data("Diễn biến minh họa"));
            for(int[] kichThuoc:new int[][]{{1586,959},{1366,736},{1440,824}}) {
                boXem.setSize(kichThuoc[0],kichThuoc[1]);layout(boXem);
                JPanel giay=boXem.getPaperPanel();
                assertTrue(giay.getWidth() >= 600 && giay.getWidth() <= 844);
                assertTrue(giay.getX() >= 0); assertTrue(giay.getWidth() <= giay.getParent().getWidth());
                assertEquals((giay.getParent().getWidth()-giay.getWidth())/2,giay.getX(),1);
                assertEquals(0,giay.getY());
            }
        });
    }
    @Test void longColumnsWrapAndExtendPageRatherThanOverlapSignatures() {
        ToDieuTriTrangIn nganTuoiBenhNhan=new ToDieuTriTrangIn(data("Diễn biến minh họa"));
        ToDieuTriTrangIn daiTuoiBenhNhan=new ToDieuTriTrangIn(data("Nội dung dài cần xuống dòng trong cột. ".repeat(140)));
        assertEquals(1194,nganTuoiBenhNhan.referenceHeight());
        assertTrue(daiTuoiBenhNhan.referenceHeight()>1194);
        assertTrue(daiTuoiBenhNhan.leftSignatureBounds().getY()>nganTuoiBenhNhan.leftSignatureBounds().getY());
        assertTrue(daiTuoiBenhNhan.leftSignatureBounds().getMaxY()+30<daiTuoiBenhNhan.referenceHeight());
        assertTrue(daiTuoiBenhNhan.leftSignatureBounds().getMaxX()<=daiTuoiBenhNhan.rightSignatureBounds().getX());
    }
    @Test void mapsSuppliesSeparatelyAndExcludesCancelledOrders() {
        LuotKham luotKham=new LuotKham();luotKham.setId(77);
        DonThuoc hoatDong=new DonThuoc();hoatDong.setChiTietDonThuocs(List.of(line(LoaiMatHang.THUOC,"Thuốc tổng hợp"),line(LoaiMatHang.VAT_TU,"Vật tư tổng hợp")));
        DonThuoc cancelled=new DonThuoc();cancelled.setTrangThai(TrangThaiDonThuoc.HUY);cancelled.setChiTietDonThuocs(List.of(line(LoaiMatHang.THUOC,"Đơn đã hủy")));
        luotKham.setDonThuocs(List.of(hoatDong,cancelled));
        var duLieu=ToDieuTriXemTruocKhung.fromVisit(luotKham,null);
        assertEquals(1,duLieu.medicationLines().size());assertEquals(1,duLieu.supplyLines().size());
        assertTrue(duLieu.supplyLines().get(0).contains("Vật tư tổng hợp"));
        assertFalse(duLieu.medicationLines().get(0).contains("Đơn đã hủy"));
        assertEquals("",duLieu.sheetNumber());assertEquals("77",duLieu.visitId());
    }
    private static ChiTietDonThuoc line(LoaiMatHang type,String name) {
        MatHang matHang=new MatHang();matHang.setLoaiItem(type);matHang.setTenItem(name);
        ChiTietDonThuoc dongChiTiet=new ChiTietDonThuoc();dongChiTiet.setItem(matHang);dongChiTiet.setSoLuongKe(BigDecimal.ONE);return dongChiTiet;
    }
    private static ToDieuTriXemTruocKhung.TreatmentSheetData data(String progress) {
        return new ToDieuTriXemTruocKhung.TreatmentSheetData("","77","SYNTHETIC","BỆNH NHÂN TỔNG HỢP","25","Nữ","Viện phí","Địa chỉ tổng hợp",
                "Khoa tổng hợp","","","Chẩn đoán tổng hợp","19/11/2026","Lý do tổng hợp",progress,"","","",
                List.of("Thuốc tổng hợp"),List.of("Vật tư tổng hợp"),List.of("Dịch vụ tổng hợp"),"Bác sĩ tổng hợp");
    }
    private static void layout(Container container) {container.doLayout();for(Component c:container.getComponents())if(c instanceof Container nested)layout(nested);}
}
