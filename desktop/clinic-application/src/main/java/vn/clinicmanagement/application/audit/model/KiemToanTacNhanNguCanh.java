package vn.clinicmanagement.application.audit.model;

import java.util.UUID;
import java.util.regex.Pattern;

/** Du lieu tac nhan va pham vi da duoc kiem tra cho thao tac kiem toan */
public record KiemToanTacNhanNguCanh(
        // Ma nhan vien thuc hien.
        int idNhanVien,
        // Ma vai tro dang dung.
        int idVaiTro,
        // Ma vai tro da chuan hoa.
        String maVaiTro,
        // Ma co so lam viec.
        int idCoSo,
        // Ma khoa lam viec.
        int idKhoa,
        // Ma may tram dang su dung.
        String idMayTram,
        // Ma lien ket su kien.
        UUID maTuongQuan) {
    // Mau kiem tra ma vai tro hop le.
    private static final Pattern MA_VAI_TRO = Pattern.compile("[A-Z][A-Z0-9_]{0,49}");
    // Mau kiem tra ma may tram hop le.
    private static final Pattern MA_MAY_TRAM = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,99}");

    // Kiem tra va chuan hoa du lieu tac nhan.
    public KiemToanTacNhanNguCanh {
        if (idNhanVien <= 0) throw new IllegalArgumentException("employeeId must be positive.");
        if (idVaiTro <= 0) throw new IllegalArgumentException("roleId must be positive.");
        if (maVaiTro == null || !MA_VAI_TRO.matcher(maVaiTro).matches()) {
            throw new IllegalArgumentException("roleCode must be a normalized role code.");
        }
        if (idCoSo <= 0) throw new IllegalArgumentException("facilityId must be positive.");
        if (idKhoa <= 0) throw new IllegalArgumentException("departmentId must be positive.");
        if (idMayTram != null && idMayTram.isBlank()) idMayTram = null;
        if (idMayTram != null && !MA_MAY_TRAM.matcher(idMayTram).matches()) {
            throw new IllegalArgumentException("workstationId must be a bounded identifier.");
        }
        if (maTuongQuan == null) throw new IllegalArgumentException("correlationId is required.");
    }
}
