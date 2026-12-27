package vn.clinicmanagement.application.hr;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.handler.PhanCongNhanVienHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;
import static org.junit.jupiter.api.Assertions.*;

class PhanCongNhanVienHandlerTest {
    private final List<Object[]> writes = new ArrayList<>();
    private INhanSuRepository repository() {
        return (INhanSuRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{INhanSuRepository.class}, (p, method, args) -> {
                    if (method.getName().equals("savePhanCong")) { writes.add(args); return null; }
                    throw new AssertionError(method.getName());
                });
    }
    @Test void requiresPermissionManagementAndReasonBeforeWriting() {
        var before = new PhanCongNhanVienHandler.PhanCong(20, List.of(2), List.of(3));
        var handler = PhanQuyenTestFixture.gan(new PhanCongNhanVienHandler(repository()));
        PhanQuyenTestFixture.nguCanh(7, 2, "DOCTOR", 1, 3, UUID.randomUUID());
        assertThrows(SecurityException.class, () -> handler.save(before, List.of(2), List.of(3), "Lý do"));
        assertTrue(writes.isEmpty());
        PhanQuyenTestFixture.nguCanh(7, 1, "ADMIN", 1, 3, UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> handler.save(before, List.of(2), List.of(3), " "));
        handler.save(before, List.of(2), List.of(3), "  Phân công  ");
        assertEquals(1, writes.size());
        assertEquals(1, writes.get(0)[1]);
        assertEquals(7, writes.get(0)[2]);
        assertEquals("Phân công", writes.get(0)[7]);
    }
}
