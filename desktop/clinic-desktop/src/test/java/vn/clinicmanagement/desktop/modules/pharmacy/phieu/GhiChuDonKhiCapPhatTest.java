package vn.clinicmanagement.desktop.modules.pharmacy.phieu;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GhiChuDonKhiCapPhatTest {
    private static String loiNhac(String ghiChu) {
        return new DanhSachPhieuKhoThuocKhung.TicketRow(1,"DON_THUOC","","","","DT-1","","","","","",1,1,true,ghiChu).loiNhacGhiChu();
    }
    @Test void donKhongGhiChuThiKhongNhac() { assertEquals("",loiNhac(null));assertEquals("",loiNhac("  ")); }
    @Test void ghiChuDaiDuocNgatDongVaGiuDuNoiDung() {
        String ghiChu="Bác sĩ vẫn kê sau cảnh báo: "+"Amoxicillin cùng nhóm beta-lactam, có thể dị ứng chéo; ".repeat(6).trim();
        String nhac=loiNhac(ghiChu);
        assertTrue(nhac.lines().allMatch(d->d.length()<=90));
        assertTrue(nhac.replaceAll("\\s+"," ").endsWith(ghiChu));
    }
}
