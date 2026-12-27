package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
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

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class ThanhToanKhamBenhNguonDuLieuTest {
    static AdminPatientItem patient(){return new AdminPatientItem("1","KIỂM THỬ","TEST-001","Viện phí","26",false,"Nam","2000","26 tuổi","26 tuổi","2000-01-01","Địa chỉ","Địa chỉ","","BA1","","Khám bệnh","","","VP-1");}
    static PhanQuyenNguCanh auth(String role){return PhanQuyenDesktopFixture.nguCanh(1,1,role,1,1,UUID.randomUUID());}
    static IThongTinVienPhiTheoLuotKhamRepository.ThongTin info(){return new IThongTinVienPhiTheoLuotKhamRepository.ThongTin("TEST-001","KIỂM THỬ",null,"M","Địa chỉ","","Khám bệnh","Phòng 1","THU_PHI","DANG_KHAM",null,null,Map.of());}
    static VienPhiCompositionRoot.Services services(HoaDon invoice){
        IHoaDonRepository khoLuuTru=(IHoaDonRepository)Proxy.newProxyInstance(IHoaDonRepository.class.getClassLoader(),new Class[]{IHoaDonRepository.class},(p,m,a)->switch(m.getName()){case "getHoaDonTheoLuotKham"->Optional.ofNullable(invoice);case "getPhieuThuTheoHoaDon","getPhieuHoanTraTheoHoaDon"->List.of();default->throw new UnsupportedOperationException(m.getName());});
        var kiemToan=(IKiemToanWriteRepository)Proxy.newProxyInstance(IKiemToanWriteRepository.class.getClassLoader(),new Class[]{IKiemToanWriteRepository.class},(p,m,a)->null);
        var cacLuotKham = new VienPhiCompositionRoot.InMemoryVisitRepository();
        var luot = new vn.clinicmanagement.domain.examination.LuotKham();
        luot.setId(1); luot.setMaCoSo(1); luot.setMaKhoa(1); luot.setMaBacSi(auth("DOCTOR").idNhanVien());
        cacLuotKham.them(luot);
        var cacMacDinh=VienPhiCompositionRoot.createDefault();return new VienPhiCompositionRoot.Services(cacMacDinh.createInvoice(),PhanQuyenDesktopFixture.gan(new GetHoaDonTheoLuotKhamHandler(khoLuuTru,cacLuotKham,kiemToan)),cacMacDinh.recordPayment(),cacMacDinh.patientDebt());
    }
    static HoaDon invoice(int facility){HoaDon hoaDon=new HoaDon();hoaDon.setId(1);hoaDon.setSoHoaDon("VP-1");hoaDon.setMaLuotKham(1);hoaDon.setMaBenhNhan(2);hoaDon.setMaCoSo(facility);hoaDon.setNgayLap(LocalDateTime.now());ChiTietHoaDon dong=new ChiTietHoaDon();dong.setId(10);dong.setLoaiDoiTuong("DICH_VU_KHAM");dong.setMaDoiTuong(2);dong.setMoTa("Khám bệnh kiểm thử");dong.setSoLuong(BigDecimal.ONE);dong.setDonGia(new BigDecimal("120000"));hoaDon.addChiTiet(dong);hoaDon.recalculateCharges();return hoaDon;}
    @Test void loadsOnlyRequestedInvoiceAndFacility(){
        var ketQua=ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("DOCTOR"),services(invoice(1)),(invoice,visit,facility)->{assertEquals(1,invoice);assertEquals(1,visit);assertEquals(1,facility);return Map.of();},info(),null);
        assertEquals(1,ketQua.rows().size());assertEquals("Khám bệnh kiểm thử",ketQua.rows().get(0).description());assertEquals("Thu phí",ketQua.rows().get(0).subject());assertEquals(0,new BigDecimal("120000").compareTo(ketQua.invoice().tongSoTien()));
    }
    @Test void rejectsOtherFacilityAndUnauthorizedRoleBeforeReadingDetails(){
        IDuLieuThanhToanDichVuRepository noDoc=(i,v,f)->{fail("Không được đọc chi tiết ngoài phạm vi.");return Map.of();};
        assertThrows(IllegalStateException.class,()->ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("DOCTOR"),services(invoice(2)),noDoc,info(),null));
        assertThrows(IllegalStateException.class,()->ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("NURSE"),services(invoice(1)),noDoc,info(),null));
    }
    @Test void missingInvoiceDoesNotCreateOrFabricateCharges(){
        var ketQua=ThanhToanKhamBenhNguonDuLieu.load(patient(),auth("DOCTOR"),services(null),(i,v,f)->{fail("Chưa có hóa đơn để đọc.");return Map.of();},info(),null);
        assertNull(ketQua.invoice());assertTrue(ketQua.rows().isEmpty());assertEquals("Lượt khám chưa có hóa đơn.",ketQua.message());
    }
}
