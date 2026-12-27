package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.domain.facility.*;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import java.lang.reflect.Proxy;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class TransferPhongDanhSachTest {
    static PhongKham room(int id,int department,int facility,String name){var diaDiem=new CoSo();diaDiem.setId(facility);var dept=new Khoa();dept.setId(department);dept.setMaCoSo(facility);dept.setTenKhoa("Khoa "+department);dept.setCoSo(diaDiem);var phong=new PhongKham();phong.setId(id);phong.setTenPhong(name);phong.setMaKhoa(department);phong.setKhoa(dept);return phong;}
    @Test void identicalRoomNamesStillResolveTheSelectedRoomId(){var dauTien=room(1,10,5,"Phòng khám 1");var thuHai=room(2,11,5,"Phòng khám 1");var tuyChon=List.of(dauTien,thuHai);var moHinh=ChonPhongKhamChuyenDenHopThoai.transferRoomModel(tuyChon);assertEquals("Khoa 10 > Phòng khám 1",moHinh.getElementAt(0));assertEquals("Khoa 11 > Phòng khám 1",moHinh.getElementAt(1));assertSame(thuHai,ChonPhongKhamChuyenDenHopThoai.roomAt(tuyChon,1));assertNull(ChonPhongKhamChuyenDenHopThoai.roomAt(tuyChon,-1));}
    @Test void transferChoicesCanSpanDepartmentsButStayInCurrentFacility(){var dauTien=room(1,10,5,"Phòng 1");var thuHai=room(2,11,5,"Phòng 2");var nuocNgoai=room(3,12,6,"Phòng 3");var ngungHoatDong=room(4,10,5,"Phòng 4");ngungHoatDong.setHoatDong(false);IPhongKhamRepository khoLuuTru=(IPhongKhamRepository)Proxy.newProxyInstance(IPhongKhamRepository.class.getClassLoader(),new Class[]{IPhongKhamRepository.class},(p,m,a)->m.getName().equals("getPhongDangHoatDong")?List.of(dauTien,thuHai,nuocNgoai,ngungHoatDong):null);var hangDoi=new KhamBenhCompositionRoot.InMemoryExamQueuePort(null,khoLuuTru);assertEquals(List.of(dauTien,thuHai),hangDoi.getDanhSachPhongKhamDangHoatDong(5));assertTrue(hangDoi.getDanhSachPhongKhamDangHoatDong(0).isEmpty());}
}
