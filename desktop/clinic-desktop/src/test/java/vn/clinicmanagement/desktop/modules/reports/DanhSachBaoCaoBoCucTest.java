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
                assertEquals(mongDoiVachNgan,ui.splBaoCaoDanhMucTach.getDividerLocation(),2);
                assertEquals(58,ui.pnlBaoCaoDanhMucCongCu.getHeight(),2);assertEquals(24,ui.pnlBaoCaoDanhMucChanTrang.getHeight(),2);
                assertEquals(3,ui.tblBaoCaoDanhMuc.getColumnCount());assertEquals("Tên Báo Cáo",ui.tblBaoCaoDanhMuc.getColumnName(0));
                assertEquals("Tên Tập Tin",ui.tblBaoCaoDanhMuc.getColumnName(1));assertEquals("ID",ui.tblBaoCaoDanhMuc.getColumnName(2));
                assertTrue(ui.btnBaoCaoDanhMucLuuThuTuSapXep.getX()+ui.btnBaoCaoDanhMucLuuThuTuSapXep.getWidth()<=ui.pnlBaoCaoDanhMucCongCu.getWidth());
                Rectangle vanBan=new Rectangle(),bieuTuong=new Rectangle(),gioiHan=new Rectangle(0,0,ui.btnBaoCaoDanhMucLuuThuTuSapXep.getWidth(),ui.btnBaoCaoDanhMucLuuThuTuSapXep.getHeight());
                String chuThich=SwingUtilities.layoutCompoundLabel(ui.btnBaoCaoDanhMucLuuThuTuSapXep,ui.btnBaoCaoDanhMucLuuThuTuSapXep.getFontMetrics(ui.btnBaoCaoDanhMucLuuThuTuSapXep.getFont()),ui.btnBaoCaoDanhMucLuuThuTuSapXep.getText(),ui.btnBaoCaoDanhMucLuuThuTuSapXep.getIcon(),
                        ui.btnBaoCaoDanhMucLuuThuTuSapXep.getVerticalAlignment(),ui.btnBaoCaoDanhMucLuuThuTuSapXep.getHorizontalAlignment(),ui.btnBaoCaoDanhMucLuuThuTuSapXep.getVerticalTextPosition(),ui.btnBaoCaoDanhMucLuuThuTuSapXep.getHorizontalTextPosition(),gioiHan,bieuTuong,vanBan,ui.btnBaoCaoDanhMucLuuThuTuSapXep.getIconTextGap());
                assertEquals(ui.btnBaoCaoDanhMucLuuThuTuSapXep.getText(),chuThich);
                assertTrue(ui.txtBaoCaoDanhMucTuKhoa.getWidth()>500, "Search field must remain usable");
                var entries = bangDieuKhien.getCatalogModel().entries();
                long categories = entries.stream().map(BaoCaoMau::phanLoai).distinct().count();
                long groups = entries.stream().map(e -> List.of(e.phanLoai(), e.nhom())).distinct().count();
                assertEquals(1 + categories + groups, ui.treBaoCaoDanhMuc.getRowCount(),
                        "Expanded tree must expose every category and group in the current catalog");
            }
            assertEquals("report-templates",bangDieuKhien.getViewKey());
            assertTrue(ui.treBaoCaoDanhMuc.getPathForRow(0).toString().contains("("+bangDieuKhien.getCatalogModel().entries().size()+")"));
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
