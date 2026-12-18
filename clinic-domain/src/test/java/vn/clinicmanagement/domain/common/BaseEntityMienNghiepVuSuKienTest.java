package vn.clinicmanagement.domain.common;

import vn.clinicmanagement.domain.common.events.IMienNghiepVuSuKien;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BaseEntityMienNghiepVuSuKienTest {

    @Test
    void registersDomainEvent() {
        TestEntity thucThe = new TestEntity();
        IMienNghiepVuSuKien suKien = syntheticEvent();

        thucThe.registerDomainEvent(suKien);

        assertEquals(List.of(suKien), thucThe.getDomainEvents());
    }

    @Test
    void rejectsNullEventWithoutChangingRegisteredEvents() {
        TestEntity thucThe = new TestEntity();
        IMienNghiepVuSuKien suKien = syntheticEvent();
        thucThe.registerDomainEvent(suKien);

        assertThrows(NullPointerException.class, () -> thucThe.registerDomainEvent(null));

        assertEquals(List.of(suKien), thucThe.getDomainEvents());
    }

    @Test
    void getDomainEventsReturnsImmutableSnapshot() {
        TestEntity thucThe = new TestEntity();
        IMienNghiepVuSuKien dauTienSuKien = syntheticEvent();
        IMienNghiepVuSuKien thuHaiSuKien = syntheticEvent();
        thucThe.registerDomainEvent(dauTienSuKien);

        List<IMienNghiepVuSuKien> anhChup = thucThe.getDomainEvents();
        thucThe.registerDomainEvent(thuHaiSuKien);

        assertEquals(List.of(dauTienSuKien), anhChup);
        assertEquals(List.of(dauTienSuKien, thuHaiSuKien), thucThe.getDomainEvents());
        assertThrows(UnsupportedOperationException.class, () -> anhChup.add(syntheticEvent()));
    }

    @Test
    void pullDomainEventsReturnsSnapshotAndClearsEntityEvents() {
        TestEntity thucThe = new TestEntity();
        IMienNghiepVuSuKien suKien = syntheticEvent();
        thucThe.registerDomainEvent(suKien);

        List<IMienNghiepVuSuKien> cacSuKienDaLay = thucThe.pullDomainEvents();

        assertEquals(List.of(suKien), cacSuKienDaLay);
        assertEquals(List.of(), thucThe.getDomainEvents());
        assertThrows(UnsupportedOperationException.class, () -> cacSuKienDaLay.add(syntheticEvent()));
    }

    @Test
    void repeatedPullReturnsEmptyImmutableSnapshot() {
        TestEntity thucThe = new TestEntity();
        thucThe.registerDomainEvent(syntheticEvent());

        thucThe.pullDomainEvents();
        List<IMienNghiepVuSuKien> cacSuKienLayLanHai = thucThe.pullDomainEvents();

        assertEquals(List.of(), cacSuKienLayLanHai);
        assertThrows(UnsupportedOperationException.class, () -> cacSuKienLayLanHai.add(syntheticEvent()));
    }

    private static IMienNghiepVuSuKien syntheticEvent() {
        return new TestDomainEvent(UUID.randomUUID(), LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    private static final class TestEntity extends BaseEntity<Integer> {
    }

    private record TestDomainEvent(UUID eventId, LocalDateTime occurredOn) implements IMienNghiepVuSuKien {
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
