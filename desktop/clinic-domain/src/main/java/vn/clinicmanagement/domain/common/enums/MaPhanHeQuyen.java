package vn.clinicmanagement.domain.common.enums;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

/** Ma phan he duoc dung thong nhat trong ma tran phan quyen. */
public enum MaPhanHeQuyen {
    TRANG_CHU,
    DANH_MUC,
    HE_THONG,
    BENH_NHAN,
    TIEP_DON,
    LICH_HEN,
    BENH_AN_DIEN_TU,
    CAN_LAM_SANG,
    DON_THUOC,
    KHO,
    VIEN_PHI,
    NHAN_SU,
    BAO_CAO,
    TIEN_SU_BENH,
    KIEM_TOAN;

    private static final Set<String> CAC_MA = Arrays.stream(values())
            .map(MaPhanHeQuyen::ma)
            .collect(Collectors.toUnmodifiableSet());

    public static boolean isMaChuan(String ma) {
        return ma != null && CAC_MA.contains(ma);
    }

    public String ma() {
        return name();
    }

    /** Chuan hoa cac ma cu de cac quyen da luu va cac luong chua cap nhat van duoc nhan dien. */
    public static String chuanHoa(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String ma = raw.trim().toUpperCase(Locale.ROOT);
        return switch (ma) {
            case "HOME" -> TRANG_CHU.ma();
            case "CATALOG" -> DANH_MUC.ma();
            case "SYSTEM" -> HE_THONG.ma();
            case "PATIENT" -> BENH_NHAN.ma();
            case "RECEPTION" -> TIEP_DON.ma();
            case "APPOINTMENT" -> LICH_HEN.ma();
            case "EMR", "KHAM_BENH", "EXAMINATION" -> BENH_AN_DIEN_TU.ma();
            case "CLS", "XET_NGHIEM", "CDHA", "PARACLINICAL" -> CAN_LAM_SANG.ma();
            case "PRESCRIPTION" -> DON_THUOC.ma();
            case "INVENTORY", "PHARMACY", "NHA_THUOC" -> KHO.ma();
            case "BILLING", "THU_NGAN" -> VIEN_PHI.ma();
            case "REPORT" -> BAO_CAO.ma();
            case "AUDIT" -> KIEM_TOAN.ma();
            default -> ma;
        };
    }
}
