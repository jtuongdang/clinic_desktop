package vn.clinicmanagement.domain.repositories;
import vn.clinicmanagement.domain.appointment.LichHen;
import java.time.LocalDateTime;
import java.util.List;

public interface ILichHenRepository extends IRepository<LichHen> {
    List<LichHen> getLichHenSapToi(int patientId);
    int countLichHenTrongKhungGio(int doctorId, LocalDateTime start, LocalDateTime end);
}
