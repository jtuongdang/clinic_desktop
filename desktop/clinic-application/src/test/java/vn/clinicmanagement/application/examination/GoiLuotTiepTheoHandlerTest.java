package vn.clinicmanagement.application.examination;

import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.examination.handler.ThaoTacHangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository.*;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;
import static org.junit.jupiter.api.Assertions.*;

class GoiLuotTiepTheoHandlerTest {
    private final AtomicInteger writes=new AtomicInteger();
    private final IKhamBenhThaoTacHangDoiRepository port=(IKhamBenhThaoTacHangDoiRepository)
            Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{IKhamBenhThaoTacHangDoiRepository.class},
                (p,m,args)->switch(m.getName()) {
                    case "getBacSiGoiKham" -> List.of(new BacSiHangDoi(2,"BS A"),new BacSiHangDoi(3,"BS B"));
                    case "goiLuotTiepTheo" -> { writes.incrementAndGet();yield Optional.of(new LuotDuocGoi(9,"09","BN","Lịch hẹn đúng giờ")); }
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    @Test void doctorCanCallOwnQueue() {
        PhanQuyenTestFixture.nguCanh(2,4,"DOCTOR",1,10,UUID.randomUUID());
        var handler=PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(port));
        assertTrue(handler.callLuotTiepTheo(100,2).isPresent());assertEquals(1,writes.get());
    }
    @Test void doctorCannotCallForAnotherDoctorOrWithoutRoom() {
        PhanQuyenTestFixture.nguCanh(2,4,"DOCTOR",1,10,UUID.randomUUID());
        var handler=PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(port));
        assertThrows(SecurityException.class,()->handler.callLuotTiepTheo(100,3));
        assertThrows(IllegalArgumentException.class,()->handler.callLuotTiepTheo(0,2));assertEquals(0,writes.get());
    }
    @Test void receptionistCannotCallExamQueue() {
        PhanQuyenTestFixture.nguCanh(5,3,"RECEPTIONIST",1,10,UUID.randomUUID());
        var handler=PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(port));
        assertThrows(SecurityException.class,()->handler.callLuotTiepTheo(100,2));assertEquals(0,writes.get());
    }
}
