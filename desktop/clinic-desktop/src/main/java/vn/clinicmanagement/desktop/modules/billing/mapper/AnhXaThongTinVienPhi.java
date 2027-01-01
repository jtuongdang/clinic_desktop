package vn.clinicmanagement.desktop.modules.billing.mapper;

import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

/**
 * Tiện ích ánh xạ danh mục nhóm dịch vụ, đơn vị tính và trạng thái hóa đơn cho màn hình Thu Ngân.
 */
public final class AnhXaThongTinVienPhi {
    private AnhXaThongTinVienPhi() {}

    // Xác định khoa phòng
    public static String resolveDepartment(String itemType) {
        if (itemType == null) return "Dịch vụ";
        return switch (itemType.toUpperCase()) {
            case "DON_THUOC", "THUOC", "DUOC_PHAM" -> "Thuốc";
            case "DICH_VU_CLS", "CAN_LAM_SANG", "XET_NGHIEM" -> "Cận lâm sàng";
            default -> "Khám bệnh";
        };
    }

    // Xác định uom
    public static String resolveUom(String itemType) {
        if (itemType == null) return "Lượt";
        return switch (itemType.toUpperCase()) {
            case "DON_THUOC", "THUOC", "DUOC_PHAM" -> "Viên";
            case "DICH_VU_CLS", "CAN_LAM_SANG", "XET_NGHIEM" -> "Lần";
            default -> "Lượt";
        };
    }

    /** Dòng thuốc, vật tư ghi đơn vị trong ngoặc ở cuối mô tả, ví dụ «Gạc vô khuẩn 10x10cm (8 lớp) (Gói)». */
    public static String resolveUom(String itemType, String moTa) {
        String macDinh = resolveUom(itemType);
        if (!"Viên".equals(macDinh) || moTa == null) return macDinh;
        String s = moTa.trim();
        int mo = s.lastIndexOf('(');
        if (mo <= 0 || !s.endsWith(")")) return macDinh;
        String donVi = s.substring(mo + 1, s.length() - 1).trim();
        return donVi.isEmpty() ? macDinh : donVi;
    }

    // Định dạng trạng thái
    public static String formatStatus(TrangThaiHoaDon status) {
        if (status == null) return "Chưa thanh toán";
        return switch (status) {
            case DA_THANH_TOAN -> "Đã thanh toán";
            case THANH_TOAN_MOT_PHAN -> "Thanh toán một phần";
            case DA_HUY -> "Đã hủy";
            default -> "Chưa thanh toán";
        };
    }
}
