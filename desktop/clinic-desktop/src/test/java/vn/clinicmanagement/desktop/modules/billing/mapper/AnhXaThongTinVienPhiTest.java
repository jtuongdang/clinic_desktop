package vn.clinicmanagement.desktop.modules.billing.mapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnhXaThongTinVienPhiTest {
    @Test void donViLayTuMoTaCuaDongThuocVatTu() {
        assertEquals("Gói", AnhXaThongTinVienPhi.resolveUom("DON_THUOC", "Gạc vô khuẩn 10x10cm (8 lớp) (Gói)"));
        assertEquals("Viên", AnhXaThongTinVienPhi.resolveUom("DON_THUOC", "Cetirizin 10mg (Viên)"));
    }

    @Test void khongCoDonViThiGiuMacDinh() {
        assertEquals("Viên", AnhXaThongTinVienPhi.resolveUom("DON_THUOC", "Cetirizin 10mg"));
        assertEquals("Viên", AnhXaThongTinVienPhi.resolveUom("DON_THUOC", null));
        assertEquals("Lần", AnhXaThongTinVienPhi.resolveUom("DICH_VU_CLS", "Chụp X-quang ngực thẳng (1 phim)"));
    }
}
