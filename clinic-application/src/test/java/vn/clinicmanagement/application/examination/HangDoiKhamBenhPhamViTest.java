package vn.clinicmanagement.application.examination;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import static org.junit.jupiter.api.Assertions.*;

class HangDoiKhamBenhPhamViTest {
    private final List<String> calls = new ArrayList<>();
    private final IKhamBenhHangDoiRepository repository = (IKhamBenhHangDoiRepository)
            Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{IKhamBenhHangDoiRepository.class},
                    (proxy, method, args) -> {
                        calls.add(method.getName() + ":" + args[0] + ":" + args[1]);
                        return List.of();
                    });

    @Test
    void adminCanLoadAllDepartmentsOrOneDepartmentInCurrentFacility() {
        PhanQuyenTestFixture.nguCanh(17, 1, "ADMIN", 3, 8, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new HangDoiKhamBenhHandler(repository));
        var today = LocalDate.now();
        handler.getHangDoiKhamBenhTheoTieuChi(3, 17, "ADMIN", 0, 0, today, today);
        handler.getHangDoiKhamBenhTheoTieuChi(3, 17, "ADMIN", 12, 0, today, today);
        assertEquals(List.of("getHangDoiTheoCoSo:3:0", "getHangDoiTheoCoSo:3:12"), calls);
        assertThrows(SecurityException.class, () ->
                handler.getHangDoiKhamBenhTheoTieuChi(4, 17, "ADMIN", 0, 0, today, today));
        assertThrows(SecurityException.class, () ->
                handler.getHangDoiKhamBenhTheoTieuChi(3, 18, "ADMIN", 0, 0, today, today));
    }

    @Test
    void departmentScopedUserCannotSelectAnotherDepartment() {
        PhanQuyenTestFixture.nguCanh(17, 4, "DOCTOR", 3, 8, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new HangDoiKhamBenhHandler(repository));
        var today = LocalDate.now();
        handler.getHangDoiKhamBenhTheoTieuChi(3, 17, "DOCTOR", 0, 0, today, today);
        assertEquals(List.of("getHangDoiTrongPhamVi:3:17"), calls);
        assertThrows(SecurityException.class, () ->
                handler.getHangDoiKhamBenhTheoTieuChi(3, 17, "DOCTOR", 12, 0, today, today));
    }
}
