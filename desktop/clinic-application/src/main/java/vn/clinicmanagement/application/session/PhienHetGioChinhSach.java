package vn.clinicmanagement.application.session;

import vn.clinicmanagement.domain.repositories.IHeThongRepository;

import java.time.Duration;
import java.util.Optional;
import java.util.logging.Logger;

/** Các thời hạn phiên hữu hạn, đã kiểm tra và được tải từ cấu hình hệ thống. */
public record PhienHetGioChinhSach(Duration thoiGianChoKhongHoatDong, Duration thoiGianPhienToiDa) {
    private static final Logger BO_GHI_NHAT_KY = Logger.getLogger(PhienHetGioChinhSach.class.getName());
    public static final String KHOA_NHAN_ROI_THOI_GIAN_CHO = "SESSION_IDLE_TIMEOUT_MINUTES";
    public static final String KHOA_TUYET_DOI_THOI_GIAN_CHO = "SESSION_ABSOLUTE_TIMEOUT_HOURS";
    private static final long PHUT_MAC_DINH_NHAN_ROI = 15;
    private static final long SO_GIO_MAC_DINH_TUYET_DOI = 12;
    private static final long PHUT_TOI_DA_NHAN_ROI = 24 * 60;
    private static final long SO_GIO_TOI_DA_TUYET_DOI = 24 * 30;

    public PhienHetGioChinhSach {
        if (thoiGianChoKhongHoatDong == null || thoiGianChoKhongHoatDong.isZero() || thoiGianChoKhongHoatDong.isNegative()
                || thoiGianPhienToiDa == null || thoiGianPhienToiDa.isZero() || thoiGianPhienToiDa.isNegative()) {
            throw new IllegalArgumentException("Session timeouts must be finite and positive.");
        }
    }

    public static PhienHetGioChinhSach from(IHeThongRepository repository) {
        Optional<String> nhanRoi = Optional.empty();
        Optional<String> tuyetDoi = Optional.empty();
        try {
            if (repository != null) {
                nhanRoi = repository.getGiaTriThamSoHeThong(KHOA_NHAN_ROI_THOI_GIAN_CHO);
                tuyetDoi = repository.getGiaTriThamSoHeThong(KHOA_TUYET_DOI_THOI_GIAN_CHO);
            }
        } catch (RuntimeException ignored) {
            // Giá trị mặc định được phê duyệt và có giới hạn, tránh để lỗi cấu hình tạo ra phiên vô thời hạn.
            BO_GHI_NHAT_KY.warning("Unable to read session timeout settings; bounded approved defaults are in use.");
        }
        return new PhienHetGioChinhSach(
                Duration.ofMinutes(readSoNguyenTrongKhoang(KHOA_NHAN_ROI_THOI_GIAN_CHO, nhanRoi, PHUT_MAC_DINH_NHAN_ROI, PHUT_TOI_DA_NHAN_ROI)),
                Duration.ofHours(readSoNguyenTrongKhoang(KHOA_TUYET_DOI_THOI_GIAN_CHO, tuyetDoi, SO_GIO_MAC_DINH_TUYET_DOI, SO_GIO_TOI_DA_TUYET_DOI)));
    }

    private static long readSoNguyenTrongKhoang(String key, Optional<String> configured, long fallback, long maximum) {
        if (configured == null || configured.isEmpty()) {
            BO_GHI_NHAT_KY.warning("Missing session timeout setting " + key + "; bounded approved default is in use.");
            return fallback;
        }
        try {
            long giaTri = Long.parseLong(configured.get().trim());
            if (giaTri > 0 && giaTri <= maximum) return giaTri;
        } catch (RuntimeException ignored) {
            // Dùng giá trị mặc định an toàn có giới hạn, không ghi nội dung cấu hình vào nhật ký.
        }
        BO_GHI_NHAT_KY.warning("Invalid session timeout setting " + key + "; bounded approved default is in use.");
        return fallback;
    }
}
