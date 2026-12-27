package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;

import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiBienNhan;
import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiCommand;
import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;

import static org.junit.jupiter.api.Assertions.*;

class UpdateNhanVienTrangThaiHandlerTest extends NhanSuHandlerTestHoTro {
    private UpdateNhanVienTrangThaiHandler handler() {
        return new UpdateNhanVienTrangThaiHandler(cacNhanVienThanhVien, phanQuyenThanhVien, kiemToanNhatKy, quanLyGiaoDichThanhVien);
    }

    @Test
    void deactivatesEmployeeWithDeactivationAudit() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", true));

        KetQua<UpdateNhanVienTrangThaiBienNhan> ketQua = handler().handle(
                new UpdateNhanVienTrangThaiCommand(7, 1, false));

        assertTrue(ketQua.isSuccess());
        assertFalse(cacNhanVienThanhVien.findTheoId(1).orElseThrow().isHoatDong());
        assertEquals(NhanSuKiemToanHanhDong.USER_DEACTIVATED, cacKiemToan.get(0).hanhDong());
    }

    @Test
    void activatesEmployeeWithUpdateAudit() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", false));

        KetQua<UpdateNhanVienTrangThaiBienNhan> ketQua = handler().handle(
                new UpdateNhanVienTrangThaiCommand(7, 1, true));

        assertTrue(ketQua.isSuccess());
        assertTrue(cacNhanVienThanhVien.findTheoId(1).orElseThrow().isHoatDong());
        assertEquals(NhanSuKiemToanHanhDong.USER_UPDATED, cacKiemToan.get(0).hanhDong());
    }

    @Test
    void rejectsUnauthorisedStatusChange() {
        cacNhanVienThanhVien.them(employee(1, "NV-1", "user", true));
        daCapQuyenThanhVien = false;

        assertEquals("HR_FORBIDDEN", handler().handle(new UpdateNhanVienTrangThaiCommand(7, 1, false))
                .getError().orElseThrow().ma());
        assertTrue(cacNhanVienThanhVien.findTheoId(1).orElseThrow().isHoatDong());
        assertTrue(cacKiemToan.isEmpty());
    }
}
