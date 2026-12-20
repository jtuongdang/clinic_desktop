package vn.clinicmanagement.application.reception.interfaces;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface ITiepDonBangTheoDoiRepository {
    List<RoomQueueInfo> getBangTheoDoiTiepDon(int maCoSo) throws SQLException;
    List<Luot> getLuotKhamTheoKhoangThoiGian(int maCoSo,
             LocalDateTime tuThoiDiem,
             LocalDateTime denThoiDiem,
             String trangThaiLoc) throws SQLException;

    public record Luot(int id, String queue, LocalDateTime receivedAt, String code, String patientCode,
                           String patientName, String phone, String room, String status, boolean priority, String note) {}

    public record RoomQueueInfo(String roomName, String currentServing, List<String> waitingList) {}
}
