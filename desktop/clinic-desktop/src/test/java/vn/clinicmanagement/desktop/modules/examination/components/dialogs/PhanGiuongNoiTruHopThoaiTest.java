package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhanGiuongNoiTruHopThoaiTest {
    @Test
    void parsesWardBedAndNote() {
        String[] parts = PhanGiuongNoiTruHopThoai.parseBedAssignment("Buồng: Buồng 101 | Giường: G01 (Theo dõi sau mổ)");
        assertArrayEquals(new String[]{"Buồng 101", "G01", "Theo dõi sau mổ"}, parts);
    }

    @Test
    void parsesWardAndBedWithoutNote() {
        String[] parts = PhanGiuongNoiTruHopThoai.parseBedAssignment("Buồng: Phòng Cấp Cứu | Giường: CC02");
        assertArrayEquals(new String[]{"Phòng Cấp Cứu", "CC02", ""}, parts);
    }

    @Test
    void handlesBlankAndFallbackStrings() {
        assertArrayEquals(new String[]{"", "", ""}, PhanGiuongNoiTruHopThoai.parseBedAssignment(null));
        assertArrayEquals(new String[]{"", "", ""}, PhanGiuongNoiTruHopThoai.parseBedAssignment("   "));
        assertArrayEquals(new String[]{"", "", "Ghi chú tự do"}, PhanGiuongNoiTruHopThoai.parseBedAssignment("Ghi chú tự do"));
    }
}
