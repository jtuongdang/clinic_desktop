package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.infrastructure.persistence.facility.ThongTinCoSoInRepository;

import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Cung cấp thông tin cơ sở y tế đồng nhất cho toàn bộ phiếu in và xuất DOCX,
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

    private static volatile int cachedFacilityId = Integer.MIN_VALUE;
    private static volatile FacilityInfo cachedInfo;
    private static volatile FacilityInfo testOverride;

    private ThongTinCoSoIn() {}

    // Xóa trắng bộ nhớ đệm
    public static void clearCache() {
        cachedFacilityId = Integer.MIN_VALUE;
        cachedInfo = null;
    }

    // Gán override cho tests
    public static void setOverrideForTests(FacilityInfo info) {
        testOverride = info;
    }

    // Lấy thông tin hiện tại
    public static FacilityInfo current() {
        FacilityInfo override = testOverride;
        if (override != null) {
            return override;
        }
        NguoiDungPhien session = NguoiDungPhien.getInstance();
        int facilityId = session.getFacilityId();
        FacilityInfo cached = cachedInfo;
        if (cached != null && cachedFacilityId == facilityId) {
            return cached;
        }
        FacilityInfo loaded = loadFromSessionAndDatabase(session);
        cachedFacilityId = facilityId;
        cachedInfo = loaded;
        return loaded;
    }

    public static FacilityInfo forFacility(int facilityId) {
        FacilityInfo override = testOverride;
        if (override != null) return override;
        var data = ThongTinCoSoInRepository.load(facilityId);
        return resolveFromValues("", data.name(), data.address(), data.phone(), data.parameters());
    }

    // Xác định từ các giá trị
    static FacilityInfo resolveFromValues(
            String sessionDeptName,
            String dbFacilityName,
            String dbAddress,
            String dbPhone,
            Map<String, String> params) {
        Map<String, String> safeParams = params != null ? params : Map.of();

        String facilityName = firstNonBlank(
                dbFacilityName,
                "");
        String address = firstNonBlank(dbAddress, "");
        String phone = firstNonBlank(safeParams.get("HOTLINE"), dbPhone, "");
        String subHeader = firstNonBlank(
                safeParams.get("PRINT_HEADER_SUB"),
                sessionDeptName,
                "");

        String governingBody = firstNonBlank(safeParams.get("SO_Y_TE"), safeParams.get("TEN_SO_Y_TE"), "");
        return new FacilityInfo(governingBody, facilityName, address, phone, subHeader);
    }

    // Tải từ phiên làm việc và database
    private static FacilityInfo loadFromSessionAndDatabase(NguoiDungPhien session) {
        var data = ThongTinCoSoInRepository.load(session.getFacilityId());
        return resolveFromValues(
                session.getDepartmentName(),
                data.name(),
                data.address(),
                data.phone(),
                data.parameters());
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
