package vn.clinicmanagement.desktop.modules.dashboard;

import java.util.Objects;
import java.util.Set;

/**
 * Điều hướng phân hệ trên giao diện làm việc theo quyền và ma trận phân quyền.
 */
public final class BangDieuKhienDieuHuongChinhSach {
    private final Set<String> cacQuyenCapThanhVien;

    public BangDieuKhienDieuHuongChinhSach(Set<String> grants) {
        this.cacQuyenCapThanhVien = Set.copyOf(Objects.requireNonNull(grants, "grants"));
    }

    // Kiểm tra có được phép mở
    public boolean canOpen(String key) {
        if (key == null) return false;
        String khoaDaChuanHoa = key.toLowerCase(java.util.Locale.ROOT);

        // Quyền quản trị hệ thống có thể mở toàn bộ các phân hệ để kiểm tra và vận hành
        boolean laHeThongQuanTri = cacQuyenCapThanhVien.contains("SYSTEM") || cacQuyenCapThanhVien.contains("ADMIN");

        return switch (khoaDaChuanHoa) {
            case "home" -> cacQuyenCapThanhVien.contains("HOME") || laHeThongQuanTri;
            case "management", "revenue-management", "clinic-management" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("BILLING");
            case "reception", "reception-list", "reception-patients", "reception-waiting-board" ->
                    laHeThongQuanTri || cacQuyenCapThanhVien.contains("RECEPTION");
            case "treatment", "doctor" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("EMR");
            case "examination" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("EMR");
            case "billing" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("BILLING");
            case "paraclinical", "services", "specimen", "lab" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("CLS");
            case "pharmacy" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("INVENTORY") || cacQuyenCapThanhVien.contains("PRESCRIPTION");
            case "cabinet" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("INVENTORY");
            case "reports", "report-mgmt" -> laHeThongQuanTri || cacQuyenCapThanhVien.contains("BILLING");
            case "system", "admin", "hr" -> laHeThongQuanTri;
            case "catalog" -> laHeThongQuanTri || (cacQuyenCapThanhVien.contains("CATALOG") && (cacQuyenCapThanhVien.contains("EMR") || cacQuyenCapThanhVien.contains("INVENTORY")));
            case "user", "help", "exit" -> true;
            default -> false;
        };
    }
}
