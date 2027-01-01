package vn.clinicmanagement.web.security;

import org.springframework.stereotype.Component;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.web.common.ApiException;
import java.util.Optional;

/** Đối chiếu phiên web với ma trận phân quyền trong database, cho các API đọc không đi qua handler nghiệp vụ. */
@Component
public class QuyenWeb {
    private final PhanQuyenDichVu phanQuyen;

    public QuyenWeb(PhanQuyenDichVu phanQuyen) { this.phanQuyen = phanQuyen; }

    public Optional<PhamViDuLieu> phamVi(String phanHe, HanhDongQuyen hanhDong) {
        return phanQuyen.getPhamViDuLieu(HisAuthFilter.currentContext(), phanHe, hanhDong);
    }

    /** @return phạm vi được cấp; báo 403 khi vai trò không có quyền này. */
    public PhamViDuLieu yeuCau(String phanHe, HanhDongQuyen hanhDong) {
        return phamVi(phanHe, hanhDong).orElseThrow(QuyenWeb::tuChoi);
    }

    /** Dữ liệu của cả cơ sở: quyền chỉ trên lượt được phân công thì không đủ. */
    public void yeuCauNgoaiPhanCong(String phanHe, HanhDongQuyen hanhDong) {
        if (yeuCau(phanHe, hanhDong) == PhamViDuLieu.PHAN_CONG) throw tuChoi();
    }

    public void yeuCauQuanTri() {
        var phien = HisAuthFilter.currentContext();
        if (phien == null || !"ADMIN".equalsIgnoreCase(phien.maVaiTro())) throw tuChoi();
    }

    private static ApiException tuChoi() {
        return new ApiException(403, "AUTHORIZATION_DENIED", "Tài khoản không có quyền xem dữ liệu này.");
    }
}
