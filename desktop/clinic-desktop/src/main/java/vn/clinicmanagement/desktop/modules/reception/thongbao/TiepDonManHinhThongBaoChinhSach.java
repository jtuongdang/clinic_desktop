package vn.clinicmanagement.desktop.modules.reception.thongbao;

import vn.clinicmanagement.application.common.KetQua;

import java.util.Locale;
import java.util.Objects;

/**
 * Chuyển mã lỗi nghiệp vụ của ứng dụng thành thông báo tiếng Việt đã làm sạch để hiển thị tại khu vực tiếp đón.
 */
public final class TiepDonManHinhThongBaoChinhSach {

    public static final String THONG_BAO_PHONG_KHONG_KHA_DUNG =
            "Phòng khám không hoạt động hoặc chưa gắn với cơ sở/khoa.";
    public static final String THONG_BAO_DICH_VU_KHONG_KHA_DUNG =
            "Dịch vụ khám không tồn tại, không đúng loại khám hoặc đã ngừng hoạt động.";
    public static final String THONG_BAO_PHAN_QUYEN_TU_CHOI =
            "Không được phép thực hiện thao tác trong phiên làm việc hiện tại.";
    public static final String THONG_BAO_BENH_NHAN_DANG_KY_THAT_BAI =
            "Đăng ký tiếp đón không thành công. Vui lòng kiểm tra lại thông tin và thử lại.";
    public static final String THONG_BAO_BENH_NHAN_TIM_KIEM_THAT_BAI =
            "Không thể tìm hồ sơ lúc này. Hãy kiểm tra kết nối cơ sở dữ liệu.";
    public static final String THONG_BAO_TIEP_DON_HANG_DOI_THAT_BAI =
            "Không thể tải hàng đợi tiếp đón.";
    public static final String THONG_BAO_PHONG_DANH_MUC_THAT_BAI =
            "Không thể tải danh sách phòng khám.";
    public static final String THONG_BAO_TIM_KIEM_TU_KHOA_BAT_BUOC =
            "Nhập mã bệnh nhân, CCCD, số điện thoại hoặc họ tên để tìm.";
    public static final String THONG_BAO_GIAO_DICH_THAT_BAI =
            "Giao dịch không thành công. Dữ liệu đã được hoàn tác an toàn.";
    public static final String THONG_BAO_PHAM_VI_KHONG_KHOP =
            "Thao tác ngoài phạm vi cơ sở hoặc khoa phòng được phân công.";
    public static final String THONG_BAO_MAC_DINH_LOI =
            "Đã xảy ra lỗi không xác định. Vui lòng thử lại sau.";

    private TiepDonManHinhThongBaoChinhSach() {}

    /**
     * Che số CCCD khi hiển thị: giữ 4 ký tự đầu và 2 ký tự cuối, thay các chữ số ở giữa bằng dấu sao (ví dụ: `0010******01`).
     */
    public static String maskCccd(String cccd) {
        if (cccd == null || cccd.isBlank()) {
            return "******";
        }
        String trimmed = cccd.trim();
        if (trimmed.length() <= 6) {
            return "******";
        }
        int tienToLen = 4;
        int hauToLen = 2;
        int cheLen = trimmed.length() - tienToLen - hauToLen;
        return trimmed.substring(0, tienToLen) + "*".repeat(cheLen) + trimmed.substring(trimmed.length() - hauToLen);
    }

    /**
     * Tạo thông báo tiếng Việt về CCCD trùng lặp với mã định danh đã được che.
     */
    public static String toDuplicateCccdMessage(String cccd) {
        String daChe = maskCccd(cccd);
        return "Số CCCD " + daChe + " đã tồn tại trong hệ thống. Bạn có muốn tìm kiếm hồ sơ bệnh nhân hiện có không?";
    }

    // Chuyển sang người dùng thông báo
    public static String toUserMessage(String errorCode) {
        return toUserMessage(errorCode, null);
    }

    // Chuyển sang người dùng thông báo
    public static String toUserMessage(String errorCode, String detailOrIdentifier) {
        if (errorCode == null || errorCode.isBlank()) {
            return THONG_BAO_MAC_DINH_LOI;
        }
        return switch (errorCode.trim()) {
            case "PATIENT_DUPLICATE_CCCD", "PATIENT_IDENTITY_CONFLICT" ->
                    toDuplicateCccdMessage(detailOrIdentifier);
            case "ROOM_UNAVAILABLE" ->
                    THONG_BAO_PHONG_KHONG_KHA_DUNG;
            case "SERVICE_UNAVAILABLE" ->
                    THONG_BAO_DICH_VU_KHONG_KHA_DUNG;
            case "AUTHORIZATION_DENIED", "AUTH_FORBIDDEN", "AUTH_ACCESS_DENIED" ->
                    THONG_BAO_PHAN_QUYEN_TU_CHOI;
            case "PATIENT_REGISTRATION_FAILED" ->
                    THONG_BAO_BENH_NHAN_DANG_KY_THAT_BAI;
            case "PATIENT_SEARCH_FAILED" ->
                    THONG_BAO_BENH_NHAN_TIM_KIEM_THAT_BAI;
            case "RECEPTION_QUEUE_FAILED" ->
                    THONG_BAO_TIEP_DON_HANG_DOI_THAT_BAI;
            case "ROOM_CATALOG_FAILED" ->
                    THONG_BAO_PHONG_DANH_MUC_THAT_BAI;
            case "SEARCH_KEYWORD_REQUIRED" ->
                    THONG_BAO_TIM_KIEM_TU_KHOA_BAT_BUOC;
            case "TRANSACTION_FAILED", "TRANSACTION_ROLLBACK_ONLY" ->
                    THONG_BAO_GIAO_DICH_THAT_BAI;
            case "SCOPE_MISMATCH", "TARGET_MISMATCH", "AUTH_SCOPE_MISMATCH", "OUT_OF_SCOPE" ->
                    THONG_BAO_PHAM_VI_KHONG_KHOP;
            case "PATIENT_VALIDATION" -> {
                if (detailOrIdentifier != null && !detailOrIdentifier.isBlank()) {
                    yield sanitizeValidationMessage(detailOrIdentifier);
                }
                yield "Thông tin đăng ký không hợp lệ. Vui lòng kiểm tra lại.";
            }
            default -> {
                if (detailOrIdentifier != null && !detailOrIdentifier.isBlank() && isSafeMessage(detailOrIdentifier)) {
                    yield detailOrIdentifier;
                }
                yield THONG_BAO_MAC_DINH_LOI;
            }
        };
    }

    // Chuyển sang người dùng thông báo
    public static String toUserMessage(KetQua<?> result) {
        if (result == null || result.isSuccess()) {
            return "";
        }
        return result.getError()
                .map(err -> toUserMessage(err.ma(), err.thongDiep()))
                .orElse(THONG_BAO_MAC_DINH_LOI);
    }

    // Làm sạch validation thông báo
    private static String sanitizeValidationMessage(String raw) {
        if (!isSafeMessage(raw)) {
            return "Thông tin đăng ký không hợp lệ. Vui lòng kiểm tra lại.";
        }
        return raw;
    }

    // Kiểm tra xem có phải safe thông báo
    static boolean isSafeMessage(String text) {
        if (text == null) return false;
        String duoi = text.toLowerCase(Locale.ROOT);
        return !duoi.contains("exception")
                && !duoi.contains("sql")
                && !duoi.contains("select")
                && !duoi.contains("insert")
                && !duoi.contains("update")
                && !duoi.contains("delete")
                && !duoi.contains("table")
                && !duoi.contains("column")
                && !duoi.contains("nhatky")
                && !duoi.contains("password")
                && !duoi.contains("matkhau")
                && !duoi.contains("token")
                && !duoi.contains("secret")
                && !duoi.contains("cccd")
                && !duoi.contains("jdbc:")
                && !duoi.contains("connection")
                && !duoi.contains("stacktrace");
    }
}
