package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.get.GetNhanVienHandler;
import vn.clinicmanagement.application.hr.get.GetNhanVienQuery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GetNhanVienHandlerTest extends NhanSuHandlerTestHoTro {
    @Test
    void returnsOnlyEmployeesMatchingRequestedStatus() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "active", true));
        cacNhanVienThanhVien.them(employee(2, "NV-2", "inactive", false));
        cacNhanVienThanhVien.them(employee(3, "NV-3", "deleted", true));
        cacNhanVienThanhVien.findTheoId(3).orElseThrow().setDeleted(true);

        var ketQua = new GetNhanVienHandler(cacNhanVienThanhVien).handle(new GetNhanVienQuery(false));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, ketQua.valueOrThrow().size());
        assertEquals("NV-2", ketQua.valueOrThrow().get(0).maNhanVien());
    }

    @Test
    void nullStatusReturnsAllNonDeletedEmployees() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "active", true));
        cacNhanVienThanhVien.them(employee(2, "NV-2", "inactive", false));

        var ketQua = new GetNhanVienHandler(cacNhanVienThanhVien).handle(new GetNhanVienQuery(null));

        assertEquals(2, ketQua.valueOrThrow().size());
    }
}
