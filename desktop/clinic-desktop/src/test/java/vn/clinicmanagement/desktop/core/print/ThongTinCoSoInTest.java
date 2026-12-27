package vn.clinicmanagement.desktop.core.print;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThongTinCoSoInTest {

    @Test
    void resolvePrefersDatabaseFacilityNameOverSystemParameterAndSession() {
        ThongTinCoSoIn.FacilityInfo info = ThongTinCoSoIn.resolveFromValues(
                "Khoa Nội",
                "Bệnh viện Đa khoa ABC",
                "123 Đường XYZ, TP. Bắc Ninh",
                "0222111222",
                Map.of(
                        "CLINIC_NAME", "Phòng Khám Đa Khoa Cần Thơ",
                        "PRINT_HEADER_SUB", "Khoa Khám Bệnh Tổng Hợp"
                ));

        assertEquals("BỆNH VIỆN ĐA KHOA ABC", info.upperFacilityName());
        assertEquals("123 Đường XYZ, TP. Bắc Ninh", info.address());
        assertEquals("0222111222", info.phone());
        assertEquals("Khoa Khám Bệnh Tổng Hợp", info.subHeader());
        assertEquals("", info.upperGoverningBody());
    }

    @Test
    void resolveDoesNotUseLegacySystemParameterWhenDatabaseFacilityNameIsMissing() {
        ThongTinCoSoIn.FacilityInfo info = ThongTinCoSoIn.resolveFromValues(
                "Khoa Nội",
                "",
                "123 Đường XYZ, TP. Bắc Ninh",
                "0222111222",
                Map.of("CLINIC_NAME", "Tên tham số cũ", "PRINT_HEADER_SUB", "Khoa Khám Bệnh Tổng Hợp"));

        assertEquals("", info.upperFacilityName());
        assertEquals("", info.upperGoverningBody());
    }

    @Test
    void resolveUsesExplicitGoverningBodyParamWhenConfigured() {
        ThongTinCoSoIn.FacilityInfo info = ThongTinCoSoIn.resolveFromValues(
                "",
                "",
                "Hà Nội",
                "",
                Map.of("SO_Y_TE", "Sở Y Tế Hà Nội"));

        assertEquals("SỞ Y TẾ HÀ NỘI", info.upperGoverningBody());
        assertEquals("", info.upperFacilityName());
    }
}
