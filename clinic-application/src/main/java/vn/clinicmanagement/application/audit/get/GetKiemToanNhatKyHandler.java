package vn.clinicmanagement.application.audit.get;

import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;

import java.util.List;
import java.util.Objects;

/**
 * Xử lý truy vấn tra cứu nhật ký kiểm toán (AUD-01).
 * Giới hạn thẩm quyền nghiêm ngặt: Chỉ ADMIN hoặc AUDITOR.
 * Tự động thực thi Secret Masking trên toàn bộ nhật ký trả về.
 */
public final class GetKiemToanNhatKyHandler implements QueryHandler<GetKiemToanNhatKyQuery, List<KiemToanNhatKyDTO>> {
    // Cong doc nhat ky kiem toan.
    private final KiemToanReadConnection congDocKiemToan;

    // Tao handler va kiem tra cong doc duoc truyen vao.
    public GetKiemToanNhatKyHandler(KiemToanReadConnection auditReadPort) {
        this.congDocKiemToan = Objects.requireNonNull(auditReadPort, "auditReadPort");
    }

    // Kiem tra quyen, doc nhat ky va che du lieu nhay cam.
    @Override
    public KetQua<List<KiemToanNhatKyDTO>> handle(GetKiemToanNhatKyQuery query) {
        if (query == null) {
            return KetQua.failure("AUDIT_QUERY_INVALID", "Truy vấn tra cứu nhật ký kiểm toán không được để trống.");
        }

        // 1. Kiểm tra thẩm quyền (Chỉ ADMIN hoặc AUDITOR)
        String vaiTro = query.getCurrentUserRole();
        if (vaiTro == null || vaiTro.isBlank() ||
                (!vaiTro.trim().equalsIgnoreCase("ADMIN") && !vaiTro.trim().equalsIgnoreCase("AUDITOR"))) {
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN) hoặc Kiểm toán viên (AUDITOR) mới có quyền tra cứu nhật ký kiểm toán.");
        }

        // 2. Tra cứu dữ liệu từ cổng AuditReadPort
        try {
            List<KiemToanNhatKyDTO> thoCacNhatKy = congDocKiemToan.timNhatKyKiemToan(
                    query.getActor(),
                    query.getResourceType(),
                    query.getActionCode(),
                    query.getFromTime(),
                    query.getToTime(),
                    query.getPage(),
                    query.getPageSize()
            );

            if (thoCacNhatKy == null) {
                return KetQua.success(List.of());
            }

            // 3. Secret Masking: Che giấu tuyệt đối mật khẩu, chuỗi bí mật, token
            List<KiemToanNhatKyDTO> daCheCacNhatKy = thoCacNhatKy.stream()
                    .filter(Objects::nonNull)
                    .map(KiemToanNhatKyDTO::withMaskedSecrets)
                    .toList();

            return KetQua.success(daCheCacNhatKy);
        } catch (Exception ex) {
            return KetQua.failure("AUDIT_QUERY_FAILED",
                    "Không thể đọc dữ liệu nhật ký kiểm toán: " + ex.getMessage());
        }
    }
}
