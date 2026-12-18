package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.desktop.modules.reports.catalog.*;
import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DanhSachBaoCaoBoCucTest {
    @TempDir Path thuMucThanhVien;
    @Test void matchesReferenceRegionsAndColumnsAtThreeWindowSizes() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var bangDieuKhien=new DanhMucMauBaoCaoManHinh(new BaoCaoDanhMucLuuTru(thuMucThanhVien.resolve("catalog.xml")),null);
            var ui=bangDieuKhien.getCatalogUi();
            for(int[] kichThuoc:new int[][]{{1586,960},{1366,680},{1440,760}}){
                bangDieuKhien.setSize(kichThuoc[0],kichThuoc[1]);layout(bangDieuKhien);
                int mongDoiVachNgan=Math.max(220,Math.min(280,(int)Math.round(kichThuoc[0]*0.1875)));
                assertEquals(mongDoiVachNgan,ui.tachThanhVien.getDividerLocation(),2);
                assertEquals(58,ui.thanhCongCuThanhVien.getHeight(),2);assertEquals(24,ui.chanTrangThanhVien.getHeight(),2);
                assertEquals(3,ui.bangThanhVien.getColumnCount());assertEquals("Tên Báo Cáo",ui.bangThanhVien.getColumnName(0));
                assertEquals("Tên Tập Tin",ui.bangThanhVien.getColumnName(1));assertEquals("ID",ui.bangThanhVien.getColumnName(2));
                assertTrue(ui.luuThanhVien.getX()+ui.luuThanhVien.getWidth()<=ui.thanhCongCuThanhVien.getWidth());
                Rectangle vanBan=new Rectangle(),bieuTuong=new Rectangle(),gioiHan=new Rectangle(0,0,ui.luuThanhVien.getWidth(),ui.luuThanhVien.getHeight());
                String chuThich=SwingUtilities.layoutCompoundLabel(ui.luuThanhVien,ui.luuThanhVien.getFontMetrics(ui.luuThanhVien.getFont()),ui.luuThanhVien.getText(),ui.luuThanhVien.getIcon(),
                        ui.luuThanhVien.getVerticalAlignment(),ui.luuThanhVien.getHorizontalAlignment(),ui.luuThanhVien.getVerticalTextPosition(),ui.luuThanhVien.getHorizontalTextPosition(),gioiHan,bieuTuong,vanBan,ui.luuThanhVien.getIconTextGap());
                assertEquals(ui.luuThanhVien.getText(),chuThich);
                assertTrue(ui.tuKhoaThanhVien.getWidth()>500);assertTrue(ui.cayThanhVien.getRowCount()>20);
            }
            assertEquals("report-templates",bangDieuKhien.getViewKey());
            assertTrue(ui.cayThanhVien.getPathForRow(0).toString().contains("("+bangDieuKhien.getCatalogModel().entries().size()+")"));
        });
    }
    @Test void searchRetainsAncestorsAndMatchesVietnameseWithoutAccents() {
        var moHinh=new BaoCaoDanhMucMoHinh();moHinh.replace(List.of(entry("one","Nhóm A","Phiếu khám"),entry("two","Nhóm B","Thu viện phí")));
        moHinh.filter("phieu kham","","");assertEquals(3,moHinh.getRowCount());
        assertEquals(BaoCaoDanhMucMoHinh.Kind.CATEGORY,moHinh.row(0).kind());assertEquals("one",moHinh.row(2).key());
        moHinh.filter("không khớp","","");assertEquals(0,moHinh.getRowCount());
        moHinh.filter("","","Nhóm B");assertEquals("two",moHinh.row(2).key());
    }
    @Test void collapseAndExpandDoNotLoseReports() {
        var moHinh=new BaoCaoDanhMucMoHinh();moHinh.replace(List.of(entry("one","Nhóm A","Phiếu khám")));
        moHinh.toggle(0);assertEquals(1,moHinh.getRowCount());assertEquals(1,moHinh.entries().size());
        moHinh.expandAll();assertEquals(3,moHinh.getRowCount());
    }
    @Test void reorderAndSaveRoundTripKeepsUnicodeAndDistinctKeysForSharedIds() throws Exception {
        var kho=new BaoCaoDanhMucLuuTru(thuMucThanhVien.resolve("catalog.xml"));var moHinh=new BaoCaoDanhMucMoHinh();
        moHinh.replace(List.of(entry("one","Nhóm A","Phiếu đầu"),entry("two","Nhóm A","Phiếu thứ hai"),entry("three","Nhóm B","Phiếu khác")));
        assertTrue(moHinh.move("two",-1));assertEquals("two",moHinh.entries().get(0).maDinhDanh());
        kho.save(moHinh.entries());assertEquals(moHinh.entries(),kho.load());
        moHinh.replace(kho.load());assertTrue(moHinh.move("g:Danh mục/Nhóm B",-1));assertEquals("three",moHinh.entries().get(0).maDinhDanh());
        assertFalse(moHinh.move("three",-1));
    }
    @Test void addingEntryUpdatesActualCountAndRejectsIncompleteMetadata() {
        var moHinh=new BaoCaoDanhMucMoHinh();moHinh.replace(List.of());moHinh.add(entry("one","Nhóm A","Phiếu khám"));
        assertEquals(1,moHinh.entries().size());assertEquals(3,moHinh.getRowCount());
        assertThrows(IllegalArgumentException.class,()->new BaoCaoMau("","","","","","",""));
    }
    private static BaoCaoMau entry(String key,String group,String name){return new BaoCaoMau(key,"Danh mục",group,name,"Mẫu tổng hợp.doc","1001","");}
    private static void layout(Container root){root.doLayout();for(Component c:root.getComponents())if(c instanceof Container con)layout(con);}
}
