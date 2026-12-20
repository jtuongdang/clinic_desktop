package vn.clinicmanagement.application.audit.get;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanReadRepository;

import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.util.List;
import java.util.Objects;

/**
 * Xử lý truy vấn tra cứu nhật ký kiểm toán (AUD-01).
 * Giới hạn thẩm quyền nghiêm ngặt: Chỉ ADMIN hoặc AUDITOR.
 * Tự động thực thi Secret Masking trên toàn bộ nhật ký trả về.
 */
public final class GetKiemToanNhatKyHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetKiemToanNhatKyQuery, List<KiemToanNhatKyDTO>> {
    // Cong doc nhat ky kiem toan.
    private final IKiemToanReadRepository congDocKiemToan;

    // Tao handler va kiem tra cong doc duoc truyen vao.
    public GetKiemToanNhatKyHandler(IKiemToanReadRepository auditReadPort) {
        this.congDocKiemToan = Objects.requireNonNull(auditReadPort, "auditReadPort");
    }

    // Kiem tra quyen, doc nhat ky va che du lieu nhay cam.
    @Override
    public KetQua<List<KiemToanNhatKyDTO>> handle(GetKiemToanNhatKyQuery query) {
        if (query == null) {
            return KetQua.failure("AUDIT_QUERY_INVALID", "Truy vấn tra cứu nhật ký kiểm toán không được để trống.");
        }

        // 1. Kiểm tra thẩm quyền (Chỉ ADMIN hoặc AUDITOR)
        var context = query.nguCanhPhanQuyen();
        var scope = phamViDuLieu(context, "KIEM_TOAN", HanhDongQuyen.AUDIT_READ);
        if (scope.isEmpty()) {
            return KetQua.failure("AUTHZ_DENIED",
                    "Tài khoản không có quyền đọc nhật ký kiểm toán.");
        }

        // 2. Tra cứu dữ liệu từ cổng AuditReadPort
        try {
            if (scope.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO) {
                return KetQua.success(cheNhatKy(congDocKiemToan.findTrongCoSo(context, query.getActor(),
                        query.getResourceType(), query.getActionCode(), query.getFromTime(), query.getToTime(),
                        query.getPage(), query.getPageSize())));
            }
            List<KiemToanNhatKyDTO> thoCacNhatKy = congDocKiemToan.findTrongPhamVi(context,
                    query.getActor(),
                    query.getResourceType(),
                    query.getActionCode(),
                    query.getFromTime(),
                    query.getToTime(),
                    query.getPage(),
                    query.getPageSize()
            );

            return KetQua.success(cheNhatKy(thoCacNhatKy));
        } catch (Exception ex) {
            return KetQua.failure("AUDIT_QUERY_FAILED",
                    "Không thể đọc dữ liệu nhật ký kiểm toán.");
        }
    }

    private static List<KiemToanNhatKyDTO> cheNhatKy(List<KiemToanNhatKyDTO> rows) {
        return rows == null ? List.of() : rows.stream().filter(Objects::nonNull)
                .map(KiemToanNhatKyDTO::withMaskedSecrets).toList();
    }
}
