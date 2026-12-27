package vn.clinicmanagement.application.examination.queue;

import java.time.Duration;
import vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach;

/** Cấu hình theo tiến trình, đọc lại cho mỗi thao tác để không giữ kết quả xếp hàng đã cũ. */
public final class HangDoiUuTienCauHinh {
    private HangDoiUuTienCauHinh() {}
    public static HangDoiUuTienChinhSach hienTai() {
        return new HangDoiUuTienChinhSach(
                Duration.ofMinutes(phut("clinic.queue.maxWaitMinutes", 60, 1)),
                Duration.ofMinutes(phut("clinic.queue.appointmentLateGraceMinutes", 15, 0)));
    }
    private static int phut(String key, int macDinh, int min) {
        try {
            int value = Integer.parseInt(System.getProperty(key, String.valueOf(macDinh)));
            return value >= min && value <= 1440 ? value : macDinh;
        } catch (NumberFormatException ex) { return macDinh; }
    }
}
