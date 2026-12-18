package vn.clinicmanagement.desktop.modules.hr;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.ports.NhanSuReadPort;
import vn.clinicmanagement.application.hr.ports.NhanSuHoSoPort.EmployeeRow;
import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.AttendanceRow;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.hr.components.LichLamViecVaChamCongDieuKhien;
import javax.swing.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class NhanSuChamCongBoLocTest {
    @AfterEach void logout() { NguoiDungPhien.getInstance().clearSession(); }
    private EmployeeRow employee(int id, String code, String dept) {
        return new EmployeeRow(id, code, code, code, "", "", "", "", dept, true);
    }
    private AttendanceRow attendance(String code, LocalDate day, String status) {
        return new AttendanceRow(1, code, code, day, "Hành chính", day.atTime(7,30), day.atTime(17,0), status, new BigDecimal("8"), BigDecimal.ZERO);
    }
    private NhanSuReadPort port() {
        return (NhanSuReadPort) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{NhanSuReadPort.class},
                (p,m,a) -> { if (m.getName().equals("recordCheckInOrOut")) throw new IllegalStateException("Lỗi kiểm tra");
                    if (m.getReturnType()==List.class) return List.of();
                    throw new UnsupportedOperationException(m.getName()); });
    }
    private void data(LichLamViecVaChamCongDieuKhien panel, List<AttendanceRow> rows) throws Exception {
        var f = panel.getClass().getDeclaredField("tatCaChamCong"); f.setAccessible(true); f.set(panel, rows);
    }
    @Test void departmentFilterDoesNotReintroduceOtherDepartmentsAndExcludesOtherMonths() throws Exception {
        SwingUtilities.invokeAndWait(() -> { try {
            var p = new LichLamViecVaChamCongDieuKhien(port(), () -> List.of(employee(1,"A","Khoa Nhi"), employee(2,"B","Khoa Nhi Đồng")), null, null, null);
            data(p, List.of(attendance("A",LocalDate.of(2026,12,16),"DUNG_GIO"), attendance("B",LocalDate.of(2026,12,16),"DUNG_GIO"), attendance("A",LocalDate.of(2026,11,16),"DI_MUON")));
            p.renderAttendance(12,2026,"","Khoa Nhi"); var bang=p.getTblAttendance();
            assertEquals(1,bang.getRowCount()); assertEquals("A",bang.getValueAt(0,1));
            assertEquals(new BigDecimal("8"),bang.getValueAt(0,36)); assertEquals(1,bang.getValueAt(0,34));
        } catch(Exception e) { throw new RuntimeException(e); }});
    }
    @Test void absentAndPendingRecordsAreNotShownAsOnTimeAndBothOnTimeCodesAreCounted() throws Exception {
        SwingUtilities.invokeAndWait(() -> { try {
            var p = new LichLamViecVaChamCongDieuKhien(port(), () -> List.of(employee(1,"A","Khoa Nhi")), null, null, null);
            data(p,List.of(attendance("A",LocalDate.of(2026,12,1),"DI_DUNG_GIO"),attendance("A",LocalDate.of(2026,12,2),"VANG_MAT"),attendance("A",LocalDate.of(2026,12,3),"CHO_XAC_NHAN")));
            p.renderAttendance(12,2026,"","Tất cả khoa"); var t=p.getTblAttendance();
            assertEquals("✓",t.getValueAt(0,3));assertEquals("V",t.getValueAt(0,4));assertEquals("?",t.getValueAt(0,5));assertEquals(1,t.getValueAt(0,34));
        } catch(Exception e) { throw new RuntimeException(e); }});
    }
    @Test void personalModeCannotBypassPermissionsThroughAttendanceContextMenu() throws Exception {
        var coSo=NhanSuCompositionRoot.createDefault();
        var baoLai=NhanSuManHinh.class.getDeclaredMethod("wrapSelfOnlyServices",NhanSuCompositionRoot.Services.class,int.class);baoLai.setAccessible(true);
        var caNhan=(NhanSuCompositionRoot.Services)baoLai.invoke(null,coSo,1);
        assertThrows(SecurityException.class,()->caNhan.readPort().adjustAttendance(1,null,null,"DUNG_GIO",1));
        assertThrows(SecurityException.class,()->caNhan.readPort().deleteSchedule(1,1));
    }
    @Test void failedCheckinDoesNotReportSuccessInHeadlessMode() throws Exception {
        PhienThuNganKiemThu.login("ADMIN"); AtomicReference<String> trangThai=new AtomicReference<>();
        SwingUtilities.invokeAndWait(()->new LichLamViecVaChamCongDieuKhien(port(),List::of,trangThai::set,null,null).recordAttendance(null,false));
        for(int i=0;i<100&&trangThai.get()==null;i++){Thread.sleep(20);SwingUtilities.invokeAndWait(()->{});}
        assertNotNull(trangThai.get());assertTrue(trangThai.get().startsWith("Không thể chấm công:"));
    }
}
