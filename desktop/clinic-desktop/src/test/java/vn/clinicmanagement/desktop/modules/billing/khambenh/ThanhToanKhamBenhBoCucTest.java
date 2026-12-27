package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDongDTO;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import javax.swing.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.desktop.modules.billing.khambenh.ThanhToanKhamBenhDuLieu.*;

class ThanhToanKhamBenhBoCucTest {
    static BigDecimal n(String s){return new BigDecimal(s);}
    static ThanhToanKhamBenhDuLieu sample(){
        var at=LocalDateTime.of(2026,11,19,15,49);
        var cacDong=List.of(new Dong(1,at,"23.00367.1515","Định lượng Folate (Máu)","","Thu phí","",n("86200"),"Lần",BigDecimal.ONE,n("86200"),n("86200"),"Xét nghiệm","Khoa khám bệnh","Bác sĩ kiểm thử",false),
                new Dong(2,at,"","Siêu âm 2D [YC - Siêu âm thai nhi trong 3 tháng giữa]","","Thu phí","",BigDecimal.ZERO,"Lần",BigDecimal.ONE,n("153000"),n("153000"),"Chẩn đoán hình ảnh","Khoa khám bệnh","Bác sĩ kiểm thử",false),
                new Dong(3,at,"18.0071.0028","Chụp Xquang Hertz [số hóa 1 phim]","","BHYT","",n("65400"),"Lần",BigDecimal.ONE,n("65400"),n("65400"),"Chẩn đoán hình ảnh","Khoa khám bệnh","Bác sĩ kiểm thử",true),
                new Dong(4,at,"","Kiếm chuyên khoa tim mạch","","Hao phí khác","",BigDecimal.ZERO,"Lần",BigDecimal.ONE,BigDecimal.ZERO,BigDecimal.ZERO,"Thăm khám","Khoa khám bệnh","Bác sĩ kiểm thử",true),
                new Dong(5,at.minusMinutes(12),"18.1896","Khám ngoại","Khám lần 1","BHYT","",n("38700"),"Lần",BigDecimal.ONE,n("38700"),n("38700"),"Thăm khám","Khoa khám bệnh","Bác sĩ kiểm thử",true));
        return new ThanhToanKhamBenhDuLieu("BỆNH NHÂN KIỂM THỬ","22000308","1999","27","Nữ","Thị trấn Phú Mẫn, H. Quế Võ, Bắc Ninh","DN4-01-0337378888",80,"Còn 875 ngày","214332",invoice(),cacDong,Map.of(),"");
    }
    static HoaDonDTO invoice(){return new HoaDonDTO(1,"214332",1,2,1,LocalDateTime.now(),n("343300"),n("104100"),n("200000"),BigDecimal.ZERO,BigDecimal.ZERO,"",n("239200"),BigDecimal.ZERO,n("39200"),TrangThaiHoaDon.CHO_THANH_TOAN,"",List.of(),List.of());}
    @Test void geometrySearchGroupsAndContextMenu() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            com.formdev.flatlaf.FlatLightLaf.setup();var bangDieuKhien=new ThanhToanVienPhiBieuMau(sample());
            for(int[] kichThuoc:new int[][]{{1586,962},{1366,736},{1440,824}}){bangDieuKhien.setSize(kichThuoc[0],kichThuoc[1]);layout(bangDieuKhien);layout(bangDieuKhien);
                assertEquals(238,find(bangDieuKhien,"payment.sidebar").getWidth(),2);assertEquals(62,find(bangDieuKhien,"payment.toolbar").getHeight(),2);
                assertEquals(5,bangDieuKhien.getServiceTable().getRowCount());assertEquals(9,bangDieuKhien.getServiceTable().getColumnCount());assertTrue(bangDieuKhien.getServiceTable().getTableHeader().getHeight()>20);
                bangDieuKhien.getServiceTable().setRowSelectionInterval(4,4);var hinhAnh=new BufferedImage(kichThuoc[0],kichThuoc[1],BufferedImage.TYPE_INT_RGB);var g=hinhAnh.createGraphics();bangDieuKhien.paint(g);
                if(kichThuoc[0]==1586){JPopupMenu cuaSoBatLen=bangDieuKhien.getServicePopup();cuaSoBatLen.setSize(cuaSoBatLen.getPreferredSize());layout(cuaSoBatLen);Graphics2D trinhDon=(Graphics2D)g.create();trinhDon.translate(700,244);cuaSoBatLen.printAll(trinhDon);trinhDon.dispose();}
                g.dispose();try{ImageIO.write(hinhAnh,"png",Path.of("/tmp/payment-preview-"+kichThuoc[0]+".png").toFile());}catch(Exception ex){throw new RuntimeException(ex);}
            }
            bangDieuKhien.getSearchField().setText("sieu am");assertEquals(1,bangDieuKhien.getServiceTable().getRowCount());bangDieuKhien.getSearchField().setText("");
            JTree cay=bangDieuKhien.getCostTree();var goc=(DefaultMutableTreeNode)cay.getModel().getRoot();var danhMuc=(DefaultMutableTreeNode)goc.getChildAt(1);cay.setSelectionPath(new TreePath(((DefaultMutableTreeNode)danhMuc.getChildAt(1)).getPath()));assertEquals(2,bangDieuKhien.getServiceTable().getRowCount());
            assertFalse(bangDieuKhien.getServiceTable().isCellEditable(0,0));assertEquals(10,bangDieuKhien.getServicePopup().getComponentCount());
            bangDieuKhien.bindData(null);assertEquals(0,bangDieuKhien.getServiceTable().getRowCount());
        });
    }
    @Test void mappingDoesNotAllocateAggregateInsuranceToIndividualLines(){
        var nguon=invoice();var hoaDon=new HoaDonDTO(nguon.id(),nguon.soHoaDon(),nguon.idLuotKham(),nguon.idBenhNhan(),nguon.idCoSo(),nguon.ngayHoaDon(),nguon.tongSoTien(),nguon.soTienBaoHiemDaTra(),nguon.soTienTamUng(),nguon.soTienGiamGia(),nguon.phanTramGiamGia(),nguon.lyDoGiamGia(),nguon.soTienBenhNhanDaTra(),nguon.soTienDaThanhToan(),nguon.soTienConLai(),nguon.trangThai(),nguon.ghiChu(),List.of(new HoaDonDongDTO(3,"DICH_VU_CLS",10,"Xét nghiệm",BigDecimal.ONE,n("10000"),n("10000"))),List.of());
        var mapped=mapRows(hoaDon,Map.of(),"BHYT");assertEquals("Chưa phân bổ",mapped.get(0).subject());assertNull(mapped.get(0).insurancePrice());assertEquals("",mapped.get(0).unit());
        assertEquals("Thu phí",mapRows(hoaDon,Map.of(),"THU_PHI").get(0).subject());assertEquals(n("10000"),mapped.get(0).amount());
    }
    @Test void missingDoctorAppearsInTreeUnderFallbackNode() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var at=LocalDateTime.of(2026,11,19,21,52);
            var cacDong=List.of(
                    new Dong(1,at,"DV_KHAM_NOI","Khám Nội tổng quát","Khám bệnh","Thu phí","Bệnh nhân tự trả",n("39000"),"Lần",BigDecimal.ONE,n("100000"),n("100000"),"Thăm khám","Khoa Khám Bệnh","",true),
                    new Dong(2,at,"XN_CTM","Xét nghiệm máu","Xét nghiệm","Thu phí","Bệnh nhân tự trả",n("42000"),"Lần",BigDecimal.ONE,n("85000"),n("85000"),"Xét nghiệm","Khoa Khám Bệnh","Đặng J Tường",true));
            var inv=new HoaDonDTO(1,"VP-2",1,2,1,at,n("185000"),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,"",n("185000"),n("185000"),BigDecimal.ZERO,TrangThaiHoaDon.DA_THANH_TOAN,"",List.of(),List.of());
            var duLieu=new ThanhToanKhamBenhDuLieu("BN TEST","BN-1","2000","26","Nữ","","",0,"","VP-2",inv,cacDong,Map.of(),"");
            var bangDieuKhien=new ThanhToanVienPhiBieuMau(duLieu);
            JTree cay=bangDieuKhien.getCostTree();var goc=(DefaultMutableTreeNode)cay.getModel().getRoot();
            var bacSiNutCay=(DefaultMutableTreeNode)goc.getChildAt(4);
            assertEquals(2,bacSiNutCay.getChildCount());
            assertEquals("Chưa gán bác sĩ (100,000)",bacSiNutCay.getChildAt(0).toString());
            assertEquals("Đặng J Tường (85,000)",bacSiNutCay.getChildAt(1).toString());
            cay.setSelectionPath(new TreePath(((DefaultMutableTreeNode)bacSiNutCay.getChildAt(0)).getPath()));
            assertEquals(1,bangDieuKhien.getServiceTable().getRowCount());
            assertEquals("Khám Nội tổng quát",bangDieuKhien.getServiceTable().getValueAt(0,3));
        });
    }
    @Test void contextMenuSwitchesLinePayerBetweenThuPhiBhytAndMienPhi() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var bangDieuKhien=new ThanhToanVienPhiBieuMau(sample());
            bangDieuKhien.getServiceTable().setRowSelectionInterval(0,0);
            assertEquals("Thu phí",bangDieuKhien.getServiceTable().getValueAt(0,5));
            bangDieuKhien.doiThuNganThanhToanDoiTuongDongDaChon("BHYT","Chuyển đối tượng BHYT");
            assertEquals("BHYT",bangDieuKhien.getServiceTable().getValueAt(0,5));
            bangDieuKhien.getServiceTable().setRowSelectionInterval(0,0);
            bangDieuKhien.doiThuNganThanhToanDoiTuongDongDaChon("MIEN_PHI","Miễn phí dịch vụ");
            assertEquals("Miễn phí",bangDieuKhien.getServiceTable().getValueAt(0,5));
            bangDieuKhien.getServiceTable().setRowSelectionInterval(0,0);
            bangDieuKhien.doiThuNganThanhToanDoiTuongDongDaChon("THU_PHI","Thu phí dịch vụ");
            assertEquals("Thu phí",bangDieuKhien.getServiceTable().getValueAt(0,5));
        });
    }
    static void layout(Container c){c.doLayout();for(Component con:c.getComponents())if(con instanceof Container box)layout(box);}
    static Component find(Container box,String name){for(Component con:box.getComponents()){if(name.equals(con.getName()))return con;if(con instanceof Container ct){Component timThay=find(ct,name);if(timThay!=null)return timThay;}}return null;}
}
