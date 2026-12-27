package vn.clinicmanagement.desktop.modules.dashboard;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;

/**
 * Điều hướng phân hệ trên giao diện làm việc theo quyền và ma trận phân quyền.
 */
public final class BangDieuKhienDieuHuongChinhSach {
    private final Set<String> cacQuyenCapThanhVien;

    public BangDieuKhienDieuHuongChinhSach(Set<String> grants) {
        this.cacQuyenCapThanhVien = Objects.requireNonNull(grants, "grants").stream()
                .map(MaPhanHeQuyen::chuanHoa)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    // Kiểm tra có được phép mở
    public boolean canOpen(String key) {
        if (key == null) return false;
        String khoaDaChuanHoa = key.toLowerCase(java.util.Locale.ROOT);

        return switch (khoaDaChuanHoa) {
            case "home" -> cacQuyenCapThanhVien.contains("TRANG_CHU");
            case "management", "revenue-management", "clinic-management", "billing" -> cacQuyenCapThanhVien.contains("VIEN_PHI");
            case "reception", "reception-list", "reception-patients", "reception-waiting-board" ->
                    cacQuyenCapThanhVien.contains("TIEP_DON");
            case "treatment", "doctor", "examination" -> cacQuyenCapThanhVien.contains("BENH_AN_DIEN_TU");
            case "paraclinical", "services", "specimen", "lab" -> cacQuyenCapThanhVien.contains("CAN_LAM_SANG");
            case "pharmacy" -> cacQuyenCapThanhVien.contains("KHO") || cacQuyenCapThanhVien.contains("DON_THUOC");
            case "cabinet" -> cacQuyenCapThanhVien.contains("KHO");
            case "reports", "report-mgmt" -> cacQuyenCapThanhVien.contains("BAO_CAO");
            case "system", "admin" -> cacQuyenCapThanhVien.contains("HE_THONG") || cacQuyenCapThanhVien.contains("KIEM_TOAN");
            case "hr" -> cacQuyenCapThanhVien.contains("NHAN_SU");
            case "catalog" -> cacQuyenCapThanhVien.contains("DANH_MUC");
            case "user", "help", "exit" -> true;
            default -> false;
        };
    }
}
