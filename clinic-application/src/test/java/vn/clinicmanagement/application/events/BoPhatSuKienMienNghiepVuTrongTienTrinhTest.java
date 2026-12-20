package vn.clinicmanagement.application.events;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.events.ISuKienMienNghiepVu;
import vn.clinicmanagement.domain.common.events.IXuLySuKienMienNghiepVu;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoPhatSuKienMienNghiepVuTrongTienTrinhTest {
    @Test
    void publishesOnlyToHandlersRegisteredForTheExactEventClass() {
        BoPhatSuKienMienNghiepVuTrongTienTrinh boPhatHanh = new BoPhatSuKienMienNghiepVuTrongTienTrinh();
        List<String> cacLanGoi = new ArrayList<>();
        boPhatHanh.registerHandler(SyntheticEvent.class, event -> cacLanGoi.add("base"));
        boPhatHanh.registerHandler(SyntheticChildEvent.class, event -> cacLanGoi.add("child"));

        boPhatHanh.publish(new SyntheticChildEvent());
        boPhatHanh.publish(new SyntheticEvent());

        assertEquals(List.of("child", "base"), cacLanGoi);
    }

    @Test
    void publishesHandlersInRegistrationOrderOnTheCallingThread() {
        BoPhatSuKienMienNghiepVuTrongTienTrinh boPhatHanh = new BoPhatSuKienMienNghiepVuTrongTienTrinh();
        List<Integer> cacLanGoi = new ArrayList<>();
        Thread luongPhatHanh = Thread.currentThread();
        List<Thread> boXuLyCacLuong = new ArrayList<>();
        boPhatHanh.registerHandler(SyntheticEvent.class, event -> {
            cacLanGoi.add(1);
            boXuLyCacLuong.add(Thread.currentThread());
        });
        boPhatHanh.registerHandler(SyntheticEvent.class, event -> {
            cacLanGoi.add(2);
            boXuLyCacLuong.add(Thread.currentThread());
        });

        boPhatHanh.publish(new SyntheticEvent());

        assertEquals(List.of(1, 2), cacLanGoi);
        assertEquals(List.of(luongPhatHanh, luongPhatHanh), boXuLyCacLuong);
    }

    @Test
    void publishingWithoutHandlersIsANoOp() {
        new BoPhatSuKienMienNghiepVuTrongTienTrinh().publish(new SyntheticEvent());
    }

    @Test
    void rejectsNullRegistrationArgumentsAndEvents() {
        BoPhatSuKienMienNghiepVuTrongTienTrinh boPhatHanh = new BoPhatSuKienMienNghiepVuTrongTienTrinh();

        assertThrows(NullPointerException.class, () -> boPhatHanh.registerHandler(null, handler -> { }));
        assertThrows(NullPointerException.class,
                () -> boPhatHanh.registerHandler(SyntheticEvent.class, (IXuLySuKienMienNghiepVu<SyntheticEvent>) null));
        assertThrows(NullPointerException.class, () -> boPhatHanh.publish(null));
    }

    @Test
    void propagatesTheOriginalHandlerFailureAndStopsDispatch() {
        BoPhatSuKienMienNghiepVuTrongTienTrinh boPhatHanh = new BoPhatSuKienMienNghiepVuTrongTienTrinh();
        IllegalStateException thatBai = new IllegalStateException("synthetic handler failure");
        List<String> cacLanGoi = new ArrayList<>();
        boPhatHanh.registerHandler(SyntheticEvent.class, event -> {
            cacLanGoi.add("failing");
            throw thatBai;
        });
        boPhatHanh.registerHandler(SyntheticEvent.class, event -> cacLanGoi.add("later"));

        IllegalStateException propagated = assertThrows(
                IllegalStateException.class, () -> boPhatHanh.publish(new SyntheticEvent()));

        assertSame(thatBai, propagated);
        assertEquals(List.of("failing"), cacLanGoi);
    }

    @Test
    void publisherInstancesDoNotShareRegistrations() {
        BoPhatSuKienMienNghiepVuTrongTienTrinh dauTienBoPhatHanh = new BoPhatSuKienMienNghiepVuTrongTienTrinh();
        BoPhatSuKienMienNghiepVuTrongTienTrinh thuHaiBoPhatHanh = new BoPhatSuKienMienNghiepVuTrongTienTrinh();
        List<String> cacLanGoi = new ArrayList<>();
        dauTienBoPhatHanh.registerHandler(SyntheticEvent.class, event -> cacLanGoi.add("first"));

        dauTienBoPhatHanh.publish(new SyntheticEvent());
        thuHaiBoPhatHanh.publish(new SyntheticEvent());

        assertEquals(List.of("first"), cacLanGoi);
    }

    private static class SyntheticEvent implements ISuKienMienNghiepVu {
        @Override
        public UUID getEventId() {
            return UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        }

        @Override
        public LocalDateTime getOccurredOn() {
            return LocalDateTime.of(2026, 1, 1, 0, 0);
        }
    }

    private static final class SyntheticChildEvent extends SyntheticEvent {
    }
}
