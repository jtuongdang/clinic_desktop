package vn.clinicmanagement.domain.examination;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.List;
import vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach.*;
import static org.junit.jupiter.api.Assertions.*;

class HangDoiUuTienChinhSachTest {
    private final LocalDateTime now=LocalDate.of(2026,12,19).atTime(8,40);
    private final HangDoiUuTienChinhSach policy=new HangDoiUuTienChinhSach(Duration.ofMinutes(60),Duration.ofMinutes(15));
    private UngVien u(int id,String arrival,String appointment) {
        return new UngVien(id,id,now.toLocalDate().atTime(LocalTime.parse(arrival)),
                appointment==null ? null : now.toLocalDate().atTime(LocalTime.parse(appointment)));
    }
    private UngVien pick(UngVien... candidates) {
        UngVien best=null;
        for (var candidate:candidates) best=policy.chon(best,candidate,now);
        return best;
    }
    @Test void onTimeAppointmentGoesBeforeWalkInWithoutChangingTicket() {
        var booked=u(9,"08:25","08:30");
        assertEquals(booked,pick(u(6,"08:00",null),booked));
        assertEquals(9,booked.soThuTu());
    }
    @Test void waitingThresholdProtectsWalkInBeforeAppointment() {
        assertEquals(6,pick(u(9,"08:25","08:30"),u(6,"07:40",null)).idLuotKham());
        assertEquals(Nhom.CHO_LAU,policy.nhom(u(6,"07:40",null),now));
        assertEquals(Nhom.THU_TU_TIEP_NHAN,policy.nhom(u(6,"07:41",null),now));
    }
    @Test void physicianDelayDoesNotMakePatientLate() {
        assertEquals(Nhom.LICH_HEN_DUNG_GIO,policy.nhom(u(9,"08:25","08:30"),now.plusMinutes(20)));
    }
    @Test void futureAppointmentIsNotCalledAndEarlyArrivalDoesNotInflateWaitingTime() {
        assertNull(pick(u(9,"07:00","09:00")));
        assertEquals(Nhom.LICH_HEN_DUNG_GIO,policy.nhom(u(9,"07:00","09:00"),now.withHour(9).withMinute(0)));
    }
    @Test void graceBoundaryUsesArrivalTime() {
        assertEquals(Nhom.LICH_HEN_DUNG_GIO,policy.nhom(u(9,"08:45","08:30"),now.withMinute(45)));
        assertEquals(Nhom.THU_TU_TIEP_NHAN,policy.nhom(u(9,"08:46","08:30"),now.withMinute(46)));
    }
    @Test void appointmentsOrderedByBookedTimeThenArrivalAndWalkInsByArrival() {
        assertEquals(8,pick(u(9,"08:25","08:30"),u(8,"08:10","08:15")).idLuotKham());
        assertEquals(8,pick(u(9,"08:20",null),u(8,"08:10",null)).idLuotKham());
    }
    @Test void selectionIsIndependentOfDatabaseRowOrder() {
        var candidates=List.of(u(9,"08:25","08:30"),u(7,"07:30",null),u(6,"07:20",null));
        assertEquals(pick(candidates.toArray(UngVien[]::new)),pick(candidates.get(2),candidates.get(0),candidates.get(1)));
    }
    @Test void invalidConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class,()->new HangDoiUuTienChinhSach(Duration.ZERO,Duration.ZERO));
    }
}
