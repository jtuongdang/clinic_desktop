package vn.clinicmanagement.desktop.modules.paraclinical.support;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AnhAiCdhaTest {
    @Test void chiNhanRaAnhDoAiTao() {
        for (String ai:List.of("uploads/cdha/order_7_ai_EX-1.png","order_7_ai_composite.png","C:\\cdha\\order_7_ai_x.png","uploads/cdha/ai/order_7_EX_det.png")) assertTrue(AnhKetQuaCdhaHopThoai.laAnhAi(ai),ai);
        // Phim người dùng đặt tên có "_ai_" vẫn là phim gốc.
        for (String goc:List.of("uploads/cdha/order_7_1767200000000_bn_ai_truoc.png","uploads/cdha/order_7_1767200000000_phim.png","")) assertFalse(AnhKetQuaCdhaHopThoai.laAnhAi(goc),goc);
        assertFalse(AnhKetQuaCdhaHopThoai.laAnhAi(null));
    }
    @Test void anhAiMoiThayAnhAiCuVaGiuPhimGoc() {
        assertEquals(List.of("a/order_7_1_p.png","a/order_7_2_q.png","a/order_7_ai_moi.png"),
                AnhKetQuaCdhaHopThoai.thayAnhAi(List.of("a/order_7_1_p.png","a/order_7_ai_cu.png","a/order_7_2_q.png"),"a/order_7_ai_moi.png"));
    }
}
