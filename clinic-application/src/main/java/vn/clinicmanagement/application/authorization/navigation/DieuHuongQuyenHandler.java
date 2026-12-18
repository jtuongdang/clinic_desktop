package vn.clinicmanagement.application.authorization.navigation;

import vn.clinicmanagement.application.authorization.model.DaDuyetVaiTroMa;

import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Chỉ tải quyền `XEM` đang hoạt động, đã duyệt và gắn với vai trò để điều hướng trên desktop.
 */
public final class DieuHuongQuyenHandler {
    private static final Set<String> DA_DUYET_PHAN_HE_CAC_MA = Set.of(
            "HOME", "PATIENT", "RECEPTION", "APPOINTMENT", "EMR", "CLS",
            "PRESCRIPTION", "INVENTORY", "BILLING", "CATALOG", "SYSTEM");

    private final IHeThongRepository heThongKhoLuuTruThanhVien;

    public DieuHuongQuyenHandler(IHeThongRepository systemRepository) {
        this.heThongKhoLuuTruThanhVien = Objects.requireNonNull(systemRepository, "systemRepository");
    }

    public KetQua<Set<String>> handle(int roleId, String roleCode) {
        if (roleId <= 0 || !DaDuyetVaiTroMa.isAllowed(roleCode)) {
            return KetQua.failure("NAVIGATION_ROLE_INVALID", "Không thể xác định vai trò điều hướng.");
        }

        final List<MaTranPhanQuyen> cacQuyen;
        try {
            cacQuyen = heThongKhoLuuTruThanhVien.getMatrixByRoleId(roleId);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "NAVIGATION_LOAD_PERMISSIONS", "NAVIGATION_PERMISSIONS_UNAVAILABLE",
                    UUID.randomUUID().toString(), ex);
            return KetQua.failure("NAVIGATION_PERMISSIONS_UNAVAILABLE", "Không thể tải quyền điều hướng.");
        }
        if (cacQuyen == null) {
            return KetQua.failure("NAVIGATION_PERMISSIONS_UNAVAILABLE", "Không thể tải quyền điều hướng.");
        }

        List<MaTranPhanQuyen> cacDongHoatDongKhungHienThi = cacQuyen.stream()
                .filter(Objects::nonNull)
                .filter(permission -> !permission.isDeleted())
                .filter(permission -> permission.getMaVaiTro() == roleId)
                .filter(permission -> permission.getHanhDong() == HanhDongQuyen.XEM)
                .filter(permission -> {
                    String maPhanHe = normalize(permission.getPhanHe());
                    return maPhanHe != null && DA_DUYET_PHAN_HE_CAC_MA.contains(maPhanHe);
                })
                .toList();

        List<String> phanHeCacMa = cacDongHoatDongKhungHienThi.stream()
                .map(permission -> normalize(permission.getPhanHe()))
                .distinct()
                .toList();
        Set<String> cacPhanHeDuocCap = new java.util.LinkedHashSet<>();
        for (String maPhanHe : phanHeCacMa) {
            List<MaTranPhanQuyen> cacDongKhop = new ArrayList<>();
            for (MaTranPhanQuyen quyen : cacDongHoatDongKhungHienThi) {
                if (maPhanHe.equals(normalize(quyen.getPhanHe()))) cacDongKhop.add(quyen);
            }
            if (cacDongKhop.size() != 1) continue;

            MaTranPhanQuyen capQuyen = cacDongKhop.get(0);
            if (capQuyen.isDuocPhep() && capQuyen.getPhamViDuLieu() == PhamViDuLieu.KHOA_PHONG) {
                cacPhanHeDuocCap.add(maPhanHe);
            }
        }
        if (cacPhanHeDuocCap.isEmpty()) {
            return KetQua.failure("NAVIGATION_GRANTS_MISSING", "Vai trò hiện tại không có phân hệ được phép xem.");
        }
        return KetQua.success(Set.copyOf(cacPhanHeDuocCap));
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }
}
