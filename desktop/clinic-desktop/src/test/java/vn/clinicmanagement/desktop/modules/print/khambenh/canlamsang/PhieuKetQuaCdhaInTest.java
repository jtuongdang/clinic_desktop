package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import static org.junit.jupiter.api.Assertions.*;

class PhieuKetQuaCdhaInTest {
    @AfterEach void tra() { ThongTinCoSoIn.setOverrideForTests(null); }
    private static int soTrang(String moTa) { return PhieuKetQuaCdhaIn.tao("Lê An","CDHA-1","J18","X-quang ngực",moTa,"Bình thường","Chưa trả").soTrang(); }
    @Test void ketQuaDaiTuSangTrang() {
        assertEquals(1,soTrang("Hai phế trường sáng đều."));
        assertTrue(soTrang("Dòng mô tả <5 mm & rõ.\n".repeat(120))>1);
    }
}
