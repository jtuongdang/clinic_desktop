package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.security.PBKDF2BamMatKhauNhanVien;

import vn.clinicmanagement.application.hr.create.CreateNhanVienBienNhan;
import vn.clinicmanagement.application.hr.create.CreateNhanVienCommand;
import vn.clinicmanagement.application.hr.create.CreateNhanVienHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.auth.security.PBKDF2XacMinhMatKhau;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.identity.NhanVien;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class CreateNhanVienHandlerTest extends NhanSuHandlerTestHoTro {
    private CreateNhanVienHandler handler() {
        return new CreateNhanVienHandler(cacNhanVienThanhVien, password -> "synthetic-hash",
                phanQuyenThanhVien, kiemToanNhatKy, quanLyGiaoDichThanhVien);
    }

    @Test
    void createsEmployeeAndAuditsWithoutPersistingPlaintextPassword() {
        char[] banGocMatKhau = "synthetic-password".toCharArray();
        CreateNhanVienCommand lenh = new CreateNhanVienCommand(7, "NV-NEW", "Tran", "Synthetic",
                "0000000000", "synthetic@example.test", 3, "New.User", banGocMatKhau);

        KetQua<CreateNhanVienBienNhan> ketQua = handler().handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, cacNhanVienThanhVien.getTatCa().size());
        NhanVien daLuu = cacNhanVienThanhVien.getTatCa().get(0);
        assertEquals("new.user", daLuu.getUsername());
        assertEquals("synthetic-hash", daLuu.getPasswordHash());
        assertFalse(Arrays.equals(lenh.passwordCopy(), "synthetic-password".toCharArray()));
        assertEquals(NhanSuKiemToanHanhDong.USER_CREATED, cacKiemToan.get(0).hanhDong());
        assertEquals(daLuu.getId(), ketQua.valueOrThrow().idNhanVien());
    }

    @Test
    void rejectsDuplicateEmployeeCodeAndUsername() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "existing", true));
        CreateNhanVienCommand maTrung = new CreateNhanVienCommand(7, "NV-1", "Tran", "A",
                "", null, null, "different", "pass".toCharArray());
        CreateNhanVienCommand trungTenNguoiDung = new CreateNhanVienCommand(7, "NV-2", "Tran", "B",
                "", null, null, "EXISTING", "pass".toCharArray());

        assertEquals("HR_DUPLICATE_EMPLOYEE_CODE", handler().handle(maTrung)
                .getError().orElseThrow().ma());
        assertEquals("HR_DUPLICATE_USERNAME", handler().handle(trungTenNguoiDung)
                .getError().orElseThrow().ma());
        assertEquals(1, cacNhanVienThanhVien.getTatCa().size());
        assertTrue(cacKiemToan.isEmpty());
    }

    @Test
    void deniesUnauthorisedCreate() {
        daCapQuyenThanhVien = false;
        CreateNhanVienCommand lenh = new CreateNhanVienCommand(7, "NV-NEW", "Tran", "A",
                "", null, null, "new", "pass".toCharArray());

        assertEquals("HR_FORBIDDEN", handler().handle(lenh).getError().orElseThrow().ma());
        assertTrue(cacNhanVienThanhVien.getTatCa().isEmpty());
        assertTrue(cacKiemToan.isEmpty());
    }

    @Test
    void createsPasswordHashCompatibleWithAuthenticationVerifier() {
        char[] matKhau = "synthetic-password".toCharArray();
        String encoded = new PBKDF2BamMatKhauNhanVien().bamMatKhauNhanVien(matKhau);

        assertTrue(new PBKDF2XacMinhMatKhau().xacMinhMatKhau(matKhau, encoded));
    }
}
