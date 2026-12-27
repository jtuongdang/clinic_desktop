package vn.clinicmanagement.application.authorization;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.examination.handler.*;
import vn.clinicmanagement.application.examination.interfaces.*;
import vn.clinicmanagement.application.reports.handler.*;
import vn.clinicmanagement.application.reports.interfaces.*;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;
import vn.clinicmanagement.domain.common.enums.*;
import static org.junit.jupiter.api.Assertions.*;

class AdminToanCoSoChucNangTest {
    private final List<List<Object>> calls = new ArrayList<>();

    @Test void everyGrantedAdminActionAllowsAnotherDepartmentWithinTheCurrentFacility() {
        var admin = PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var authorization = PhanQuyenTestFixture.dichVu();
        int checked = 0;
        for (var module : MaPhanHeQuyen.values()) for (var action : HanhDongQuyen.values()) {
            if (!action.apDungCho(module.ma())) continue;
            assertEquals(PhamViDuLieu.CO_SO, authorization.getPhamViDuLieu(admin, module.ma(), action).orElseThrow());
            assertTrue(authorization.evaluate(new PhanQuyenYeuCau(admin, module.ma(), action, 1, 4)).duocPhep());
            assertFalse(authorization.evaluate(new PhanQuyenYeuCau(admin, module.ma(), action, 2, 4)).duocPhep());
            checked++;
        }
        assertTrue(checked >= 52);
    }

    @Test void adminHistoryAndRecordActionsUseAllDepartmentsAndRejectAnotherFacility() {
        PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var history = PhanQuyenTestFixture.gan(new HangDoiKhamBenhHandler(source(IKhamBenhHangDoiRepository.class)));
        history.getLichSuLuotKhamBenhNhan(21);
        assertEquals(List.of("getLichSuTrongPhamVi", 21, 1, 0), calls.get(0));
        var actions = PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(source(IKhamBenhThaoTacHangDoiRepository.class)));
        actions.getGhiChuLuotKham(31);
        actions.getLichSuTaiKham(21, 1);
        assertTrue(calls.contains(List.of("isLuotKhamTrongPhamVi", 31, 1, 0)));
        assertTrue(calls.contains(List.of("isBenhNhanTrongPhamVi", 21, 1, 0)));
        assertTrue(calls.contains(List.of("getLichSuTaiKhamTrongPhamVi", 21, 1, 0)));
        assertThrows(SecurityException.class, () -> actions.getLichSuTaiKham(21, 2));
    }

    @Test void ordinaryUserRetainsDepartmentBoundariesForHistory() {
        PhanQuyenTestFixture.nguCanh(8, 2, "DOCTOR", 1, 4, UUID.randomUUID());
        var history = PhanQuyenTestFixture.gan(new HangDoiKhamBenhHandler(source(IKhamBenhHangDoiRepository.class)));
        history.getLichSuLuotKhamBenhNhan(21);
        assertEquals(List.of("getLichSuTrongPhamVi", 21, 1, 4), calls.get(0));
    }

    @Test void adminPreviewAndPrintedMedicalRecordUseFacilityScope() throws Exception {
        PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var preview = PhanQuyenTestFixture.gan(new BaoCaoXemTruocHandler(source(IBaoCaoXemTruocRepository.class)));
        var report = new BaoCaoMau("TEST", "Khám bệnh", "Khám bệnh", "Phiếu khám", "", "", "");
        var day = LocalDate.of(2026, 12, 20);
        preview.getDuLieuXemTruoc(report, day, day);
        assertEquals(0, calls.get(0).get(5));
        var print = PhanQuyenTestFixture.gan(new PhieuInLamSangHandler(source(IPhieuInLamSangRepository.class)));
        print.getBenhAn(31);
        assertTrue(calls.contains(List.of("getBenhAnTrongPhamVi", 31, 1, 0)));
    }

    @Test void adminExtendedStatisticsDoNotInheritLoginDepartment() {
        PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var statistics = PhanQuyenTestFixture.gan(new ThongKeMoRongHandler(source(IThongKeBaoCaoMoRongRepository.class)));
        var day = LocalDate.of(2026, 12, 20);
        statistics.getThongKeChanDoanIcd10(day, day, 1, 1);
        statistics.getThongKeNangSuatBacSi(day, day, 1, 4);
        assertNull(calls.get(0).get(4)); assertNull(calls.get(1).get(4));
        assertThrows(SecurityException.class, () -> statistics.getThongKeNangSuatBacSi(day, day, 2, 4));
    }

    @SuppressWarnings("unchecked") private <T> T source(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, method, args) -> {
            var call = new ArrayList<Object>(); call.add(method.getName());
            if (args != null) call.addAll(Arrays.asList(args));
            calls.add(call);
            if (method.getReturnType() == boolean.class) return true;
            if (method.getReturnType() == List.class) return List.of();
            if (method.getReturnType() == Optional.class) return Optional.empty();
            if (method.getReturnType() == String.class) return "";
            return null;
        });
    }
}
