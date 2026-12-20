package vn.clinicmanagement.domain.common;

import vn.clinicmanagement.domain.common.events.ISuKienMienNghiepVu;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BaseEntitySuKienMienNghiepVuTest {

    @Test
    void registersDomainEvent() {
        TestEntity thucThe = new TestEntity();
        ISuKienMienNghiepVu suKien = syntheticEvent();

        thucThe.registerDomainEvent(suKien);

        assertEquals(List.of(suKien), thucThe.getDomainEvents());
    }

    @Test
    void rejectsNullEventWithoutChangingRegisteredEvents() {
        TestEntity thucThe = new TestEntity();
        ISuKienMienNghiepVu suKien = syntheticEvent();
        thucThe.registerDomainEvent(suKien);

        assertThrows(NullPointerException.class, () -> thucThe.registerDomainEvent(null));

        assertEquals(List.of(suKien), thucThe.getDomainEvents());
    }

    @Test
    void getDomainEventsReturnsImmutableSnapshot() {
        TestEntity thucThe = new TestEntity();
        ISuKienMienNghiepVu dauTienSuKien = syntheticEvent();
        ISuKienMienNghiepVu thuHaiSuKien = syntheticEvent();
        thucThe.registerDomainEvent(dauTienSuKien);

        List<ISuKienMienNghiepVu> anhChup = thucThe.getDomainEvents();
        thucThe.registerDomainEvent(thuHaiSuKien);

        assertEquals(List.of(dauTienSuKien), anhChup);
        assertEquals(List.of(dauTienSuKien, thuHaiSuKien), thucThe.getDomainEvents());
        assertThrows(UnsupportedOperationException.class, () -> anhChup.add(syntheticEvent()));
    }

    @Test
    void pullDomainEventsReturnsSnapshotAndClearsEntityEvents() {
        TestEntity thucThe = new TestEntity();
        ISuKienMienNghiepVu suKien = syntheticEvent();
        thucThe.registerDomainEvent(suKien);

        List<ISuKienMienNghiepVu> cacSuKienDaLay = thucThe.pullDomainEvents();

        assertEquals(List.of(suKien), cacSuKienDaLay);
        assertEquals(List.of(), thucThe.getDomainEvents());
        assertThrows(UnsupportedOperationException.class, () -> cacSuKienDaLay.add(syntheticEvent()));
    }

    @Test
    void repeatedPullReturnsEmptyImmutableSnapshot() {
        TestEntity thucThe = new TestEntity();
        thucThe.registerDomainEvent(syntheticEvent());

        thucThe.pullDomainEvents();
        List<ISuKienMienNghiepVu> cacSuKienLayLanHai = thucThe.pullDomainEvents();

        assertEquals(List.of(), cacSuKienLayLanHai);
        assertThrows(UnsupportedOperationException.class, () -> cacSuKienLayLanHai.add(syntheticEvent()));
    }

    private static ISuKienMienNghiepVu syntheticEvent() {
        return new TestDomainEvent(UUID.randomUUID(), LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    private static final class TestEntity extends BaseEntity<Integer> {
    }

    private record TestDomainEvent(UUID eventId, LocalDateTime occurredOn) implements ISuKienMienNghiepVu {
        @Override
        public UUID getEventId() {
            return eventId;
        }

        @Override
        public LocalDateTime getOccurredOn() {
            return occurredOn;
        }
    }
}
