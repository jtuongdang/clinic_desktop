package vn.clinicmanagement.application.common;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/** Ghi chẩn đoán có giới hạn, không làm lộ nội dung ngoại lệ hoặc dữ liệu nghiệp vụ. */
public final class UngDungThatBaiChanDoanLoi {
    static final int TOI_DA_NGAN_XEP_CAC_KHUNG = 8;
    private static final int TOI_DA_NGOAI_LE_CAC_LOAI = 5;
    private static final Pattern MA = Pattern.compile("[A-Z][A-Z0-9_]{0,63}");
    private static final Pattern VAN_BAN_UUID =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern TEN_LOP =
            Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*");
    private static final Pattern TEN_PHUONG_THUC = Pattern.compile("<init>|<clinit>|[A-Za-z_$][A-Za-z0-9_$]*");
    private static final String CHUA_RO_THAO_TAC = "UNKNOWN_OPERATION";
    private static final String KET_QUA_CHUA_RO = "UNKNOWN_RESULT";
    private static final Logger BO_GHI_NHAT_KY = Logger.getLogger(UngDungThatBaiChanDoanLoi.class.getName());

    private UngDungThatBaiChanDoanLoi() {}

    public static void logUnexpectedFailure(String operationCode, String resultCode,
                                            String correlationId, Throwable failure) {
        logUnexpectedFailure(operationCode, resultCode, correlationId, failure,
                record -> BO_GHI_NHAT_KY.warning(record));
    }

    static void logUnexpectedFailure(String operationCode, String resultCode,
                                     String correlationId, Throwable failure, Consumer<String> logger) {
        try {
            logger.accept(format(operationCode, resultCode, correlationId, failure));
        } catch (RuntimeException ignored) {
            // Thông tin chẩn đoán không được làm thay đổi kết quả ứng dụng.
        }
    }

    static String format(String operationCode, String resultCode, String correlationId, Throwable failure) {
        StringBuilder banGhi = new StringBuilder()
                .append("operation=").append(sanitizeCode(operationCode, CHUA_RO_THAO_TAC))
                .append(" result=").append(sanitizeCode(resultCode, KET_QUA_CHUA_RO));
        String hopLeMaLienKet = sanitizeCorrelationId(correlationId);
        if (hopLeMaLienKet != null) banGhi.append(" correlationId=").append(hopLeMaLienKet);

        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        StringBuilder ngoaiLeCacLoai = new StringBuilder("[");
        StringBuilder cacKhung = new StringBuilder("[");
        int soLuongNgoaiLe = 0;
        int soLuongKhung = 0;
        Throwable hienTai = failure;
        while (hienTai != null && visited.add(hienTai) && soLuongNgoaiLe < TOI_DA_NGOAI_LE_CAC_LOAI) {
            if (soLuongNgoaiLe > 0) ngoaiLeCacLoai.append(',');
            ngoaiLeCacLoai.append(sanitizeClassName(hienTai.getClass().getName()));
            soLuongNgoaiLe++;

            if (soLuongKhung < TOI_DA_NGAN_XEP_CAC_KHUNG) {
                StackTraceElement[] nganXep = hienTai.getStackTrace();
                if (nganXep != null) {
                    for (StackTraceElement khung : nganXep) {
                        if (soLuongKhung >= TOI_DA_NGAN_XEP_CAC_KHUNG) break;
                        String hopLeKhung = formatFrame(khung);
                        if (hopLeKhung == null) continue;
                        if (soLuongKhung > 0) cacKhung.append(',');
                        cacKhung.append(hopLeKhung);
                        soLuongKhung++;
                    }
                }
            }
            hienTai = hienTai.getCause();
        }
        banGhi.append(" exceptions=").append(ngoaiLeCacLoai.append(']'))
                .append(" frames=").append(cacKhung.append(']'));
        return banGhi.toString();
    }

    private static String sanitizeCode(String value, String fallback) {
        return value != null && MA.matcher(value).matches() ? value : fallback;
    }

    private static String sanitizeCorrelationId(String value) {
        if (value == null || !VAN_BAN_UUID.matcher(value).matches()) return null;
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String sanitizeClassName(String value) {
        return value != null && value.length() <= 160 && TEN_LOP.matcher(value).matches()
                ? value : "unknown";
    }

    private static String formatFrame(StackTraceElement frame) {
        if (frame == null) return null;
        String tenLop = frame.getClassName();
        String tenPhuongThuc = frame.getMethodName();
        if (tenLop == null || tenLop.length() > 160 || !TEN_LOP.matcher(tenLop).matches()
                || tenPhuongThuc == null || tenPhuongThuc.length() > 160
                || !TEN_PHUONG_THUC.matcher(tenPhuongThuc).matches()) {
            return null;
        }
        return tenLop + "#" + tenPhuongThuc + ":" + frame.getLineNumber();
    }
}
