package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh.*;

import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;

import vn.clinicmanagement.desktop.modules.system.vattu.VatTuHaoPhiManHinhTest;

import vn.clinicmanagement.desktop.modules.system.vattu.VatTuHaoPhiBieuMau;


import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.desktop.core.session.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.function.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

public class DichVuCauHinhManHinhTest {
    static {System.setProperty("java.awt.headless","true");com.formdev.flatlaf.FlatLightLaf.setup();vn.clinicmanagement.desktop.core.config.UngDungPhongChu.installGlobally();}
    @TempDir Path thuMucThanhVien;
    @BeforeEach void login(){PhienThuNganKiemThu.login("ADMIN");}
    @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
    public static DichVuCauHinh reference(){
        Map<String,String> v=new LinkedHashMap<>();
        v.put("code","XN0046");v.put("name","Định lượng Urê [Máu]");v.put("insuranceName","Định lượng Urê [Máu]");
        v.put("category","Xét nghiệm");v.put("group","Hóa sinh");v.put("unit","Lần");v.put("insuranceCode","23.0166.1494");
        v.put("insuranceNumber","37.1E03.1494");v.put("sortNumber","16");v.put("insuranceCostGroup","Xét nghiệm");v.put("accountGroup","Hóa sinh");v.put("priceBasis","Ngày nhập viện");
        v.put("insurancePrice","21500");v.put("hospitalPrice","21200");v.put("servicePrice","35000");v.put("foreignPrice","0");
        for(String khoa:List.of("inNetworkPercent","outNetworkPercent"))v.put(khoa,"100.00");
        for(String khoa:List.of("insuranceLimit","materialLimit","drugLimit"))v.put(khoa,"-1.00");
        v.put("defaultQuantity","0.00");v.put("filmQuantity","0");v.put("reuseDays","0.00");v.put("duration","5.00");v.put("minimumDuration","5.00");
        v.put("executionRooms","XÉT NGHIỆM HÓA SINH");v.put("receptionRooms","Lấy mẫu sinh hóa");v.put("executionArea","Hóa Sinh");
        v.put("consumedMaterials","{\"KeKhiTraKetQua\":1,\"RoomID\":289}");v.put("profitGroup","(Không chia)");v.put("referralGroup","(Không chia)");v.put("resultType","Mặc định");
        v.put("skipTimeOverlapCheck","true");v.put("unseenSetting","preserve me");return new DichVuCauHinh(1,7,v);
    }
    public static class Source implements DichVuDanhMucNguon {
        public final DichVuCauHinh banGocThanhVien=reference();public volatile int cacLanGhi;public DichVuCauHinh cuoiThanhVien;public boolean xungDot,thatBaiTai;
        public List<DichVuHang> load(){return List.of(DichVuHang.from(banGocThanhVien));}
        public DichVuCauHinh loadDetail(DichVuHang item){if(thatBaiTai)throw new IllegalStateException("read failure");return banGocThanhVien;}
        public boolean canSaveDetail(){return true;}
        public KetQua<DichVuCauHinh> saveDetail(DichVuCauHinh value,PhanQuyenNguCanh actor){assertEquals("ADMIN",actor.maVaiTro());cacLanGhi++;cuoiThanhVien=value;
            return xungDot?KetQua.failure("CONFLICT","Dịch vụ đã được người khác sửa."):KetQua.success(new DichVuCauHinh(value.id(),value.phienBan()+1,value.cacGiaTri()));}
    }
    static CapNhatDichVuBieuMau panel(Source source,Consumer<DichVuCauHinh> saved)throws Exception{
        var box=new CapNhatDichVuBieuMau[1];SwingUtilities.invokeAndWait(()->box[0]=new CapNhatDichVuBieuMau(DichVuHang.from(source.banGocThanhVien),source,saved));
        await(()->source.thatBaiTai?box[0].lblHeThongCapNhatDichVuDangTaiThongTinDich.getText().startsWith("Không tải"):box[0].btnHeThongCapNhatDichVuLuu.isEnabled());return box[0];
    }
    @Test void renderReferenceAndKeepEveryFieldAccessibleAtSmallerScreen()throws Exception{
        var bangDieuKhien=panel(new Source(),v->{});
        SwingUtilities.invokeAndWait(()->{
            bangDieuKhien.setSize(1440,820);layout(bangDieuKhien);layout(bangDieuKhien);
            assertEquals(6,bangDieuKhien.tabHeThongCapNhatDichVuThe.getTabCount());assertEquals("Thông Tin Dịch Vụ",bangDieuKhien.tabHeThongCapNhatDichVuThe.getTitleAt(0));
            assertEquals("21,500",((JTextField)bangDieuKhien.cacTruongThanhVien.get("insurancePrice")).getText());
            assertTrue(bangDieuKhien.cacTruongThanhVien.get("name").getWidth()>bangDieuKhien.cacTruongThanhVien.get("code").getWidth()*2);
            assertTrue(((JCheckBox)bangDieuKhien.cacTruongThanhVien.get("skipTimeOverlapCheck")).isSelected());assertFalse(bangDieuKhien.isDirty());
            assertEquals(22,bangDieuKhien.cacTruongThanhVien.values().stream().filter(c->c instanceof JCheckBox).count());
            for(int i=0;i<bangDieuKhien.tabHeThongCapNhatDichVuThe.getTabCount();i++){
                bangDieuKhien.tabHeThongCapNhatDichVuThe.setSelectedIndex(i);layout(bangDieuKhien);layout(bangDieuKhien);
                render(bangDieuKhien,"/tmp/clinic-service-config-tab-"+i+".png");
                assertCompactTextFields((Container)bangDieuKhien.tabHeThongCapNhatDichVuThe.getComponentAt(i));
            }
            bangDieuKhien.tabHeThongCapNhatDichVuThe.setSelectedIndex(0);
            for(int[] kichThuoc:new int[][]{{1586,959},{1440,820},{1200,700}}){bangDieuKhien.setSize(kichThuoc[0],kichThuoc[1]);layout(bangDieuKhien);layout(bangDieuKhien);
                for(var c:bangDieuKhien.cacTruongThanhVien.values()){
                    if(!c.isShowing()&&c.getParent()==null)continue;
                    if(SwingUtilities.isDescendingFrom(c,bangDieuKhien.cmpHeThongCapNhatDichVuBieuMau)){
                        var gioiHan=SwingUtilities.convertRectangle(c.getParent(),c.getBounds(),bangDieuKhien.cmpHeThongCapNhatDichVuBieuMau);
                        assertTrue(gioiHan.x+gioiHan.width<=bangDieuKhien.cmpHeThongCapNhatDichVuBieuMau.getWidth()+1,c.getName());
                        assertTrue(gioiHan.width>0&&gioiHan.height>0,c.getName());
                    }
                }
                assertTrue(bangDieuKhien.btnHeThongCapNhatDichVuLuu.getWidth()>0);assertTrue(bangDieuKhien.cmpHeThongCapNhatDichVuBieuMau.getPreferredSize().height>0);
            }
            bangDieuKhien.dispose();
        });
    }
    private static void assertCompactTextFields(Container root){
        for(var c:root.getComponents()){
            if(c instanceof JTextField tf&&tf.getWidth()>0){
                assertTrue(tf.getHeight()<=34,"Text field stretched vertically: "+tf.getName()+" height="+tf.getHeight());
            } else if(c instanceof Container con) assertCompactTextFields(con);
        }
    }
    @Test void savePreservesUnknownSettingsAndCorrectServiceVersion()throws Exception{
        Source nguon=new Source();AtomicReference<DichVuCauHinh> daLuu=new AtomicReference<>();var bangDieuKhien=panel(nguon,daLuu::set);
        SwingUtilities.invokeAndWait(()->{((JTextField)bangDieuKhien.cacTruongThanhVien.get("name")).setText("Urê đã cập nhật");((JTextField)bangDieuKhien.cacTruongThanhVien.get("servicePrice")).setText("39,000");
            ((JCheckBox)bangDieuKhien.cacTruongThanhVien.get("noSeparateResult")).setSelected(true);assertTrue(bangDieuKhien.isDirty());bangDieuKhien.btnHeThongCapNhatDichVuLuu.doClick();assertFalse(bangDieuKhien.btnHeThongCapNhatDichVuLuu.isEnabled());});
        await(()->daLuu.get()!=null);
        SwingUtilities.invokeAndWait(()->{assertEquals(1,nguon.cuoiThanhVien.id());assertEquals(7,nguon.cuoiThanhVien.phienBan());assertEquals("preserve me",nguon.cuoiThanhVien.value("unseenSetting"));
            assertEquals("true",nguon.cuoiThanhVien.value("noSeparateResult"));assertEquals(8,daLuu.get().phienBan());assertFalse(bangDieuKhien.isDirty());assertEquals(1,nguon.cacLanGhi);bangDieuKhien.dispose();});
    }
    @Test void unavailableSettingsStayVisibleDimAndLockedAcrossEveryTabAndAfterSave()throws Exception{
        Source nguon=new Source();var bangDieuKhien=panel(nguon,v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(6,bangDieuKhien.tabHeThongCapNhatDichVuThe.getTabCount());
            for(String khoa:List.of("executionRooms","serviceStages","consumedDrugs","allowDiscount","requireResultImages","skipTimeOverlapCheck","priceBasis")){
                var truong=bangDieuKhien.cacTruongThanhVien.get(khoa);assertNotNull(truong);assertFalse(truong.isEnabled(),khoa);
                if(truong instanceof javax.swing.text.JTextComponent dauVao){assertFalse(dauVao.isEditable());assertEquals(new Color(225,228,232),dauVao.getBackground());}
            }
            bangDieuKhien.cacBoChon.forEach((key,button)->assertEquals(key.equals("consumedMaterials"),button.isEnabled(),key));
            assertTrue(bangDieuKhien.cacTruongThanhVien.get("name").isEnabled());assertTrue(bangDieuKhien.cacTruongThanhVien.get("blockCancellation").isEnabled());
            assertTrue(bangDieuKhien.cacTruongThanhVien.get("noSeparateResult").isEnabled());
            ((JTextField)bangDieuKhien.cacTruongThanhVien.get("executionRooms")).setText("must not overwrite stored value");
            ((JCheckBox)bangDieuKhien.cacTruongThanhVien.get("skipTimeOverlapCheck")).setSelected(false);
            assertEquals(nguon.banGocThanhVien.value("executionRooms"),bangDieuKhien.snapshotValues().get("executionRooms"));
            assertEquals("true",bangDieuKhien.snapshotValues().get("skipTimeOverlapCheck"));
            ((JTextField)bangDieuKhien.cacTruongThanhVien.get("name")).setText("Updated");bangDieuKhien.saveCauHinhDichVuKyThuat();
        });
        await(()->bangDieuKhien.btnHeThongCapNhatDichVuLuu.isEnabled());SwingUtilities.invokeAndWait(()->{
            assertFalse(bangDieuKhien.cacTruongThanhVien.get("executionRooms").isEnabled());assertFalse(bangDieuKhien.cacBoChon.get("executionRooms").isEnabled());
            assertEquals(nguon.banGocThanhVien.value("executionRooms"),nguon.cuoiThanhVien.value("executionRooms"));bangDieuKhien.dispose();
        });
    }
    @Test void invalidPriceDoesNotWriteAndConflictKeepsDraft()throws Exception{
        Source nguon=new Source();nguon.xungDot=true;var bangDieuKhien=panel(nguon,v->fail("Conflict must not notify success"));
        SwingUtilities.invokeAndWait(()->{((JTextField)bangDieuKhien.cacTruongThanhVien.get("servicePrice")).setText("-10");bangDieuKhien.saveCauHinhDichVuKyThuat();assertEquals(0,nguon.cacLanGhi);
            ((JTextField)bangDieuKhien.cacTruongThanhVien.get("servicePrice")).setText("40,000");bangDieuKhien.saveCauHinhDichVuKyThuat();});
        await(()->bangDieuKhien.btnHeThongCapNhatDichVuLuu.isEnabled());SwingUtilities.invokeAndWait(()->{assertEquals(1,nguon.cacLanGhi);assertEquals("40,000",((JTextField)bangDieuKhien.cacTruongThanhVien.get("servicePrice")).getText());assertTrue(bangDieuKhien.isDirty());assertTrue(bangDieuKhien.lblHeThongCapNhatDichVuDangTaiThongTinDich.getText().contains("người khác"));bangDieuKhien.dispose();});
    }
    @Test void failedReadDisablesSavingRatherThanOpeningBlankWritableRecord()throws Exception{
        Source nguon=new Source();nguon.thatBaiTai=true;var bangDieuKhien=panel(nguon,v->fail());SwingUtilities.invokeAndWait(()->{bangDieuKhien.saveCauHinhDichVuKyThuat();assertEquals(0,nguon.cacLanGhi);assertFalse(bangDieuKhien.btnHeThongCapNhatDichVuLuu.isEnabled());bangDieuKhien.dispose();});
    }
    @Test void doubleClickUsesClickedServiceAndSaveUpdatesThatCatalogRow()throws Exception{
        Source nguon=new Source();AtomicReference<DichVuHang> opened=new AtomicReference<>();AtomicReference<Consumer<DichVuCauHinh>> hamGoiLai=new AtomicReference<>();
        var danhSach=new DanhSachDichVuKyThuatManHinh(nguon,new DichVuThuTuLuuTru(thuMucThanhVien.resolve("order.xml")),(item,saved)->{opened.set(item);hamGoiLai.set(saved);});
        SwingUtilities.invokeAndWait(()->danhSach.refreshData());await(()->danhSach.getCatalogModel().entries().size()==1);
        SwingUtilities.invokeAndWait(()->{danhSach.setSize(1586,960);layout(danhSach);var bang=danhSach.getCatalogUi().tblHeThongDichVuDanhMuc;int dong=danhSach.getCatalogModel().indexOf("1");Rectangle gioiHan=bang.getCellRect(dong,2,true);
            var suKien=new MouseEvent(bang,MouseEvent.MOUSE_CLICKED,System.currentTimeMillis(),0,gioiHan.x+8,gioiHan.y+4,2,false,MouseEvent.BUTTON1);
            for(var boLangNghe:bang.getMouseListeners())boLangNghe.mouseClicked(suKien);assertEquals(1,opened.get().id());
            var cacGiaTri=new LinkedHashMap<>(reference().cacGiaTri());cacGiaTri.put("name","Tên mới");cacGiaTri.put("servicePrice","42000");hamGoiLai.get().accept(new DichVuCauHinh(1,8,cacGiaTri));
            assertEquals("Tên mới",danhSach.getCatalogModel().entries().get(0).name());assertEquals(new BigDecimal("42000"),danhSach.getCatalogModel().entries().get(0).servicePrice());
        });
    }
    @Test void usableAreaAccountsForMenuBarDockAndSecondMonitor(){
        assertEquals(new Rectangle(-1920,24,1920,1006),CapNhatDichVuHopThoai.usableBounds(new Rectangle(-1920,0,1920,1080),new Insets(24,0,50,0)));
    }
    public static void render(JComponent panel,String path){var hinhAnh=new BufferedImage(panel.getWidth(),panel.getHeight(),BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS,java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        var boQuanLy=RepaintManager.currentManager(panel);boolean buffering=boQuanLy.isDoubleBufferingEnabled();boQuanLy.setDoubleBufferingEnabled(false);
        panel.printAll(g);boQuanLy.setDoubleBufferingEnabled(buffering);g.dispose();try{javax.imageio.ImageIO.write(hinhAnh,"png",new java.io.File(path));}catch(Exception ex){throw new RuntimeException(ex);}}
    public static void await(BooleanSupplier condition)throws Exception{for(int i=0;i<150;i++){Thread.sleep(20);boolean[] daXong={false};SwingUtilities.invokeAndWait(()->daXong[0]=condition.getAsBoolean());if(daXong[0])return;}fail("Background work did not finish");}
    public static void layout(Container box){box.doLayout();for(var c:box.getComponents())if(c instanceof Container con)layout(con);}

    @Test void materialEllipsisOpensSelectorAndParentSaveRetainsStructuredChoice()throws Exception{
        VatTuHaoPhiManHinhTest.Materials nguon=new VatTuHaoPhiManHinhTest.Materials();AtomicReference<DichVuCauHinh> daLuu=new AtomicReference<>();AtomicReference<String> tho=new AtomicReference<>();CapNhatDichVuBieuMau[] cha={null};
        SwingUtilities.invokeAndWait(()->cha[0]=new CapNhatDichVuBieuMau(DichVuHang.from(nguon.banGocThanhVien),nguon,daLuu::set,(encoded,legacy,accepted)->{tho.set(legacy);accepted.accept(VatTuHaoPhiManHinhTest.definition());}));await(()->cha[0].btnHeThongCapNhatDichVuLuu.isEnabled());
        SwingUtilities.invokeAndWait(()->{var bangDieuKhien=cha[0];bangDieuKhien.cacBoChon.get("consumedMaterials").doClick();assertEquals(nguon.banGocThanhVien.value("consumedMaterials"),tho.get());assertEquals(0,nguon.cacLanGhi);
            assertFalse(((JTextField)bangDieuKhien.cacTruongThanhVien.get("consumedMaterials")).isEditable());assertTrue(bangDieuKhien.isDirty());bangDieuKhien.btnHeThongCapNhatDichVuLuu.doClick();});await(()->daLuu.get()!=null);
        SwingUtilities.invokeAndWait(()->{var giaTri=daLuu.get();var restored=VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(giaTri.value("consumedMaterialsDefinition"));assertEquals(VatTuHaoPhiManHinhTest.definition(),restored);
            assertEquals(nguon.banGocThanhVien.value("consumedMaterials"),giaTri.value("consumedMaterialsLegacy"));assertEquals(VatTuHaoPhiManHinhTest.definition().tomTatCauHinhVatTuHaoPhi(),giaTri.value("consumedMaterials"));assertEquals(1,nguon.cacLanGhi);cha[0].dispose();});
    }


    @Test void configuredMaterialsAppearAsNamesAndQuantitiesWhenServiceOpens()throws Exception{
        var dinhNghia=new VatTuHaoPhiCauHinh(Stage.RESULT,false,List.of(
                new Line(8,0,"HC001","Hóa chất pha loãng","Test","","",BigDecimal.ONE,"HOA_CHAT"),
                new Line(9,0,"VT001","Bơm tiêm 5ml","Cái","Hộp","",BigDecimal.ONE,"VAT_TU")));
        VatTuHaoPhiManHinhTest.Materials nguon=new VatTuHaoPhiManHinhTest.Materials(){public DichVuCauHinh loadDetail(DichVuHang item){
            var cacTruong=new LinkedHashMap<>(banGocThanhVien.cacGiaTri());cacTruong.put("consumedMaterialsDefinition",dinhNghia.chuyenCauHinhSangChuoi());cacTruong.put("consumedMaterials",dinhNghia.tomTatCauHinhVatTuHaoPhi());
            return new DichVuCauHinh(banGocThanhVien.id(),banGocThanhVien.phienBan(),cacTruong);
        }};
        var bangDieuKhien=panel(nguon,v->{});
        SwingUtilities.invokeAndWait(()->{
            assertEquals(dinhNghia.displaySummary(),((JTextField)bangDieuKhien.cacTruongThanhVien.get("consumedMaterials")).getText());
            assertEquals(dinhNghia.tomTatCauHinhVatTuHaoPhi(),bangDieuKhien.snapshotValues().get("consumedMaterials"));assertFalse(bangDieuKhien.isDirty());
            bangDieuKhien.tabHeThongCapNhatDichVuThe.setSelectedIndex(4);var bang=findReagentTable((java.awt.Container)bangDieuKhien.tabHeThongCapNhatDichVuThe.getComponentAt(4));
            assertNotNull(bang);assertEquals(2,bang.getRowCount());assertEquals("Hóa chất pha loãng",bang.getValueAt(0,2));
            assertEquals("Bơm tiêm 5ml",bang.getValueAt(1,2));assertEquals(6,bang.getColumnCount());
            bangDieuKhien.tabHeThongCapNhatDichVuThe.setSelectedIndex(0);bangDieuKhien.setSize(1586,959);layout(bangDieuKhien);layout(bangDieuKhien);render(bangDieuKhien,"/tmp/clinic-service-existing-materials-preview.png");bangDieuKhien.dispose();
        });
    }


    static JTable findReagentTable(Container parent){
        for(var thanhPhan:parent.getComponents()){
            if(thanhPhan instanceof JTable bang&&"labReagentRows".equals(bang.getName()))return bang;
            if(thanhPhan instanceof Container con){var timThay=findReagentTable(con);if(timThay!=null)return timThay;}
        }return null;
    }

}