package vn.clinicmanagement.desktop.core.print;

import vn.clinicmanagement.infrastructure.persistence.facility.ThongTinCoSoInRepository;

import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Cung cấp thông tin cơ sở y tế đồng nhất cho toàn bộ phiếu in và xuất DOCX,
 * ưu tiên đọc từ phiên làm việc (NguoiDungPhien), bảng dbo.CoSo và dbo.ThamSoHeThong.
 */
public final class ThongTinCoSoIn {

    public record FacilityInfo(
            String governingBody,
            String facilityName,
            String address,
            String phone,
            String subHeader) {
        public String upperFacilityName() {
            return facilityName == null ? "" : facilityName.toUpperCase(Locale.ROOT);
        }

        public String upperGoverningBody() {
            return governingBody == null ? "" : governingBody.toUpperCase(Locale.ROOT);
        }
    }

    private static volatile int cachedFacilityId = Integer.MIN_VALUE;
    private static volatile FacilityInfo cachedInfo;
    private static volatile FacilityInfo testOverride;

    private ThongTinCoSoIn() {}

    public static void clearCache() {
        cachedFacilityId = Integer.MIN_VALUE;
        cachedInfo = null;
    }

    public static void setOverrideForTests(FacilityInfo info) {
        testOverride = info;
    }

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

    static FacilityInfo resolveFromValues(
            String sessionFacilityName,
            String sessionDeptName,
            String dbFacilityName,
            String dbAddress,
            String dbPhone,
            Map<String, String> params) {
        Map<String, String> safeParams = params != null ? params : Map.of();

        String facilityName = firstNonBlank(
                safeParams.get("CLINIC_NAME"),
                dbFacilityName,
                sessionFacilityName,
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

    private static FacilityInfo loadFromSessionAndDatabase(NguoiDungPhien session) {
        var data = ThongTinCoSoInRepository.load(session.getFacilityId());
        return resolveFromValues(
                session.getFacilityName(),
                session.getDepartmentName(),
                data.name(),
                data.address(),
                data.phone(),
                data.parameters());
    }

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
