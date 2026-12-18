package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.application.billing.ports.ThanhToanDichVuReadConnection;
import vn.clinicmanagement.application.billing.ports.VienPhiManHinhReadConnection;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamHandler;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.domain.billing.*;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ThanhToanKhamBenhNguonDuLieuTest {
    static AdminPatientItem patient(){return new AdminPatientItem("1","KIỂM THỬ","TEST-001","Viện phí","26",false,"Nam","2000","26 tuổi","26 tuổi","2000-01-01","Địa chỉ","Địa chỉ","","BA1","","Khám bệnh","","","VP-1");}
    static PhanQuyenNguCanh auth(String role){return new PhanQuyenNguCanh(1,1,role,1,1,UUID.randomUUID());}
    static VienPhiManHinhReadConnection.ThongTin info(){return new VienPhiManHinhReadConnection.ThongTin("TEST-001","KIỂM THỬ",null,"M","Địa chỉ","","Khám bệnh","Phòng 1","THU_PHI","DANG_KHAM",null,null,Map.of());}
    static VienPhiCompositionRoot.Services services(HoaDon invoice){
        IHoaDonRepository khoLuuTru=(IHoaDonRepository)Proxy.newProxyInstance(IHoaDonRepository.class.getClassLoader(),new Class[]{IHoaDonRepository.class},(p,m,a)->switch(m.getName()){case "getByLuotKham"->Optional.ofNullable(invoice);case "getPhieuThuByHoaDon","getPhieuHoanTraByHoaDon"->List.of();default->throw new UnsupportedOperationException(m.getName());});
        var kiemToan=(KiemToanWriteConnection)Proxy.newProxyInstance(KiemToanWriteConnection.class.getClassLoader(),new Class[]{KiemToanWriteConnection.class},(p,m,a)->null);
        var cacMacDinh=VienPhiCompositionRoot.createDefault();return new VienPhiCompositionRoot.Services(cacMacDinh.createInvoice(),new GetHoaDonTheoLuotKhamHandler(khoLuuTru,kiemToan),cacMacDinh.recordPayment(),cacMacDinh.patientDebt());
    }
    static HoaDon invoice(int facility){HoaDon hoaDon=new HoaDon();hoaDon.setId(1);hoaDon.setSoHoaDon("VP-1");hoaDon.setMaLuotKham(1);hoaDon.setMaBenhNhan(2);hoaDon.setMaCoSo(facility);hoaDon.setNgayLap(LocalDateTime.now());ChiTietHoaDon dong=new ChiTietHoaDon();dong.setId(10);dong.setLoaiDoiTuong("DICH_VU_KHAM");dong.setMaDoiTuong(2);dong.setMoTa("Khám bệnh kiểm thử");dong.setSoLuong(BigDecimal.ONE);dong.setDonGia(new BigDecimal("120000"));hoaDon.addChiTiet(dong);hoaDon.recalculateCharges();return hoaDon;}
    @Test void loadsOnlyRequestedInvoiceAndFacility(){
        var ketQua=ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("DOCTOR"),services(invoice(1)),(invoice,visit,facility)->{assertEquals(1,invoice);assertEquals(1,visit);assertEquals(1,facility);return Map.of();},info(),null);
        assertEquals(1,ketQua.rows().size());assertEquals("Khám bệnh kiểm thử",ketQua.rows().get(0).description());assertEquals("Thu phí",ketQua.rows().get(0).subject());assertEquals(0,new BigDecimal("120000").compareTo(ketQua.invoice().tongSoTien()));
    }
    @Test void rejectsOtherFacilityAndUnauthorizedRoleBeforeReadingDetails(){
        ThanhToanDichVuReadConnection noDoc=(i,v,f)->{fail("Không được đọc chi tiết ngoài phạm vi.");return Map.of();};
        assertThrows(IllegalStateException.class,()->ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("DOCTOR"),services(invoice(2)),noDoc,info(),null));
        assertThrows(IllegalStateException.class,()->ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("NURSE"),services(invoice(1)),noDoc,info(),null));
    }
    @Test void missingInvoiceDoesNotCreateOrFabricateCharges(){
        var ketQua=ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("DOCTOR"),services(null),(i,v,f)->{fail("Chưa có hóa đơn để đọc.");return Map.of();},info(),null);
        assertNull(ketQua.invoice());assertTrue(ketQua.rows().isEmpty());assertEquals("Lượt khám chưa có hóa đơn.",ketQua.message());
    }
}
