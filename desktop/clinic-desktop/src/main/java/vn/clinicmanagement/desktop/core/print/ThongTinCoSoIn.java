package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.coso.ThongTinCoSoInRepository;

import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Cung cấp thông tin cơ sở y tế đồng nhất cho toàn bộ phiếu in và xuất PDF,
 * lấy tên cơ sở từ dbo.CoSo và các thông tin tiêu đề khác từ dbo.ThamSoHeThong.
 */
public final class ThongTinCoSoIn {

    public record FacilityInfo(
            String governingBody,
            String facilityName,
            String address,
            String phone,
            String subHeader) {
        // Xử lý in hoa cơ sở tên
        public String upperFacilityName() {
            return facilityName == null ? "" : facilityName.toUpperCase(Locale.ROOT);
        }

        // Xử lý in hoa cơ quan chủ quản phần nội dung
        public String upperGoverningBody() {
            return governingBody == null ? "" : governingBody.toUpperCase(Locale.ROOT);
        }
    }

    private static volatile int daLuuDemMaCoSo = Integer.MIN_VALUE;
    private static volatile FacilityInfo thongTinDaLuuTam;
    private static volatile FacilityInfo kiemThuGhiDe;

    private ThongTinCoSoIn() {}

    // Xóa trắng bộ nhớ đệm
    public static void clearCache() {
        daLuuDemMaCoSo = Integer.MIN_VALUE;
        thongTinDaLuuTam = null;
    }

    // Gán override cho tests
    public static void setOverrideForTests(FacilityInfo info) {
        kiemThuGhiDe = info;
    }

    // Lấy thông tin hiện tại
    public static FacilityInfo current() {
        FacilityInfo ghiDe = kiemThuGhiDe;
        if (ghiDe != null) {
            return ghiDe;
        }
        NguoiDungPhien phien = NguoiDungPhien.getInstance();
        int maCoSo = phien.getFacilityId();
        FacilityInfo cached = thongTinDaLuuTam;
        if (cached != null && daLuuDemMaCoSo == maCoSo) {
            return cached;
        }
        FacilityInfo daTai = loadFromSessionAndDatabase(phien);
        daLuuDemMaCoSo = maCoSo;
        thongTinDaLuuTam = daTai;
        return daTai;
    }

    public static FacilityInfo forFacility(int facilityId) {
        FacilityInfo ghiDe = kiemThuGhiDe;
        if (ghiDe != null) return ghiDe;
        var duLieu = UngDungHandlerFactory.getThongTinCoSoInHandler().getThongTinCoSoIn(facilityId);
        return resolveFromValues("", duLieu.name(), duLieu.address(), duLieu.phone(), duLieu.parameters());
    }

    // Xác định từ các giá trị
    static FacilityInfo resolveFromValues(
            String sessionDeptName,
            String dbFacilityName,
            String dbAddress,
            String dbPhone,
            Map<String, String> params) {
        Map<String, String> hopLeCacThamSo = params != null ? params : Map.of();

        String tenCoSo = firstNonBlank(
                dbFacilityName,
                "");
        String diaChi = firstNonBlank(dbAddress, "");
        String soDienThoai = firstNonBlank(hopLeCacThamSo.get("HOTLINE"), dbPhone, "");
        String tieuDePhu = firstNonBlank(
                hopLeCacThamSo.get("PRINT_HEADER_SUB"),
                sessionDeptName,
                "");

        String coQuanChuQuan = firstNonBlank(hopLeCacThamSo.get("SO_Y_TE"), hopLeCacThamSo.get("TEN_SO_Y_TE"), "");
        return new FacilityInfo(coQuanChuQuan, tenCoSo, diaChi, soDienThoai, tieuDePhu);
    }

    // Tải từ phiên làm việc và database
    private static FacilityInfo loadFromSessionAndDatabase(NguoiDungPhien session) {
        var duLieu = UngDungHandlerFactory.getThongTinCoSoInHandler().getThongTinCoSoIn(session.getFacilityId());
        return resolveFromValues(
                session.getDepartmentName(),
                duLieu.name(),
                duLieu.address(),
                duLieu.phone(),
                duLieu.parameters());
    }

    // Xử lý đầu tiên không trống
    private static String firstNonBlank(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }


}
