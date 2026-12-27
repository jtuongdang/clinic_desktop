package vn.clinicmanagement.application.authorization.navigation;

import vn.clinicmanagement.application.authorization.model.DaDuyetVaiTroMa;

import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Chỉ tải quyền `XEM` đang hoạt động, đã duyệt và gắn với vai trò để điều hướng trên desktop.
 */
public final class DieuHuongQuyenHandler {
    private static final Set<String> DA_DUYET_PHAN_HE_CAC_MA = Set.of(
            "TRANG_CHU", "BENH_NHAN", "TIEP_DON", "LICH_HEN", "BENH_AN_DIEN_TU", "CAN_LAM_SANG",
            "DON_THUOC", "KHO", "VIEN_PHI", "DANH_MUC", "HE_THONG", "BAO_CAO",
            "NHAN_SU", "TIEN_SU_BENH", "KIEM_TOAN");

    private final IHeThongRepository heThongKhoLuuTruThanhVien;

    public DieuHuongQuyenHandler(IHeThongRepository systemRepository) {
        this.heThongKhoLuuTruThanhVien = Objects.requireNonNull(systemRepository, "systemRepository");
    }

    public KetQua<Set<String>> handle(int roleId, String roleCode) {
        if (roleId <= 0 || !DaDuyetVaiTroMa.isAllowed(roleCode)) {
            return KetQua.failure("NAVIGATION_ROLE_INVALID", "Không thể xác định vai trò điều hướng.");
        }

        // ADMIN được mở mọi phân hệ đã duyệt trên thanh điều hướng.
        // Quyền thao tác và phạm vi dữ liệu vẫn được kiểm tra trong từng chức năng.
        if ("ADMIN".equals(DaDuyetVaiTroMa.normalize(roleCode))) {
            return KetQua.success(DA_DUYET_PHAN_HE_CAC_MA);
        }

        final List<MaTranPhanQuyen> cacQuyen;
        try {
            cacQuyen = heThongKhoLuuTruThanhVien.getMaTranQuyenTheoVaiTro(roleId);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "NAVIGATION_LOAD_PERMISSIONS", "NAVIGATION_PERMISSIONS_UNAVAILABLE",
                    UUID.randomUUID().toString(), ex);
            return KetQua.failure("NAVIGATION_PERMISSIONS_UNAVAILABLE", "Không thể tải quyền điều hướng.");
        }
        if (cacQuyen == null) {
            return KetQua.failure("NAVIGATION_PERMISSIONS_UNAVAILABLE", "Không thể tải quyền điều hướng.");
        }
        Set<String> cacPhanHeDuocCap = new java.util.LinkedHashSet<>();
        var candidates = cacQuyen.stream().filter(Objects::nonNull).filter(p -> !p.isDeleted() && p.getMaVaiTro()==roleId)
                .filter(p -> laQuyenDieuHuong(MaPhanHeQuyen.chuanHoa(p.getPhanHe()),p.getHanhDong())).toList();
        for (var permission : candidates) {
            String module=MaPhanHeQuyen.chuanHoa(permission.getPhanHe());
            long matches=candidates.stream().filter(p -> Objects.equals(module,MaPhanHeQuyen.chuanHoa(p.getPhanHe()))
                    && p.getHanhDong()==permission.getHanhDong()).count();
            if (matches==1 && permission.isDuocPhep()
                    && permission.getHanhDong().hoTroPhamVi(module,permission.getPhamViDuLieu()))
                cacPhanHeDuocCap.add(module);
        }
        if (cacPhanHeDuocCap.isEmpty()) {
            return KetQua.failure("NAVIGATION_GRANTS_MISSING", "Vai trò hiện tại không có phân hệ được phép xem.");
        }
        return KetQua.success(Set.copyOf(cacPhanHeDuocCap));
    }

    private static boolean laQuyenDieuHuong(String module,HanhDongQuyen action) {
        if (module==null || action==null || !DA_DUYET_PHAN_HE_CAC_MA.contains(module)) return false;
        if (action==HanhDongQuyen.XEM && !module.equals("KIEM_TOAN")) return true;
        return switch(module) {
            case "BENH_NHAN" -> action==HanhDongQuyen.XEM_HANH_CHINH;
            case "NHAN_SU" -> action==HanhDongQuyen.XEM_DU_LIEU_CA_NHAN;
            case "VIEN_PHI" -> Set.of(HanhDongQuyen.XEM_HANG_DOI,HanhDongQuyen.XEM_HOA_DON,HanhDongQuyen.XEM_CONG_NO).contains(action);
            case "BAO_CAO" -> Set.of(HanhDongQuyen.XEM_BAO_CAO_LUOT_KHAM,HanhDongQuyen.XEM_BAO_CAO_DOANH_THU,HanhDongQuyen.XEM_BAO_CAO_KHO).contains(action);
            case "KIEM_TOAN" -> action==HanhDongQuyen.AUDIT_READ;
            default -> false;
        };
    }
}
