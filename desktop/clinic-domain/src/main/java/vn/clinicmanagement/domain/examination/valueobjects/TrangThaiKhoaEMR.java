package vn.clinicmanagement.domain.examination.valueobjects;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Value Object bất biến biểu diễn trạng thái khóa và chữ ký xác nhận hồ sơ bệnh án điện tử (EMR). */
public record TrangThaiKhoaEMR(
        boolean locked,
        LocalDateTime lockedAt,
        Integer lockedBy,
        String signature
) implements Serializable {
    public static final TrangThaiKhoaEMR DA_MO_KHOA = new TrangThaiKhoaEMR(false, null, null, null);

    public static TrangThaiKhoaEMR lock(int doctorId, String signature, LocalDateTime at) {
        if (doctorId <= 0) throw new IllegalArgumentException("Mã bác sĩ khóa bệnh án không hợp lệ.");
        if (signature == null || signature.isBlank()) throw new IllegalArgumentException("Chữ ký điện tử không được để trống.");
        return new TrangThaiKhoaEMR(true, at != null ? at : LocalDateTime.now(), doctorId, signature.trim());
    }
}
