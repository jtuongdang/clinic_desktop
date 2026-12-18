package vn.clinicmanagement.application.authorization.ports;

import java.util.Optional;
import java.util.UUID;

/** Đọc hiệu lực phiên hiện tại cùng các trường tác nhân/phạm vi được gắn với phiên. */
public interface HoatDongPhienConnection {
    Optional<ActiveSession> timPhienDangHoatDong(UUID sessionId);

    record ActiveSession(
            UUID idPhien,
            int idNhanVien,
            int idVaiTro,
            String maVaiTro,
            int idCoSo,
            int idKhoa,
            boolean dangHoatDong,
            boolean daMoKhoa,
            boolean chuaHetHan) {
        @Override
        public String toString() {
            return "ActiveSession[redacted]";
        }
    }
}
