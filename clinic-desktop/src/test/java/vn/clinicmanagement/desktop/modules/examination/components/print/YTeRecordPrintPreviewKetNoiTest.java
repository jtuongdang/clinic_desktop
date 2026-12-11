package vn.clinicmanagement.desktop.modules.examination.components.print;

import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.MedicalRecordData;


import vn.clinicmanagement.desktop.modules.print.examination.YTeRecordPrintPreviewManHinh;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("MedicalRecordPrintPreview Wiring Tests (DOC-01)")
class YTeRecordPrintPreviewKetNoiTest {

    @Test
    @DisplayName("Binds real medical record data cleanly")
    void bindsRealMedicalRecordCleanly() {
        MedicalRecordData record = new MedicalRecordData(
                "Trần Thị Mai",
                "BN-2026-8888",
                "1990",
                "Nữ",
                "GD4799876543210",
                "Quận 1, TP. Hồ Chí Minh",
                "BA-2026-00123",
                "Đau họng, sốt nhẹ",
                "Bệnh 2 ngày nay",
                "Không dị ứng thuốc",
                "Bình thường",
                "Họng đỏ, niêm mạc xung huyết",
                "Viêm họng cấp",
                "Kháng sinh, kháng viêm, súc họng"
        );

        YTeRecordPrintPreviewManHinh panel = new YTeRecordPrintPreviewManHinh(record);
        assertNotNull(panel.getBoundData());
        assertEquals("Trần Thị Mai", panel.getBoundData().patientName());
        assertEquals("BN-2026-8888", panel.getBoundData().patientCode());
        assertEquals("Viêm họng cấp", panel.getBoundData().diagnosis());
    }

    @Test
    @DisplayName("Empty state renders cleanly without throwing exception")
    void emptyStateRendersSafely() {
        YTeRecordPrintPreviewManHinh panel = new YTeRecordPrintPreviewManHinh();
        assertNull(panel.getBoundData());
        assertDoesNotThrow(() -> panel.bindData(null));
    }
}
