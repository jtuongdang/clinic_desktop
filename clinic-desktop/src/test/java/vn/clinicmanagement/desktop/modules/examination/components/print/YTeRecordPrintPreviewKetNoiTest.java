package vn.clinicmanagement.desktop.modules.examination.components.print;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;


import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnKhamBenhXemTruocKhung;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("MedicalRecordPrintPreview Wiring Tests (DOC-01)")
class YTeRecordPrintPreviewKetNoiTest {

    @Test
    @DisplayName("Binds real medical record data cleanly")
    void bindsRealMedicalRecordCleanly() {
        MedicalRecordData banGhi = new MedicalRecordData(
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

        BenhAnKhamBenhXemTruocKhung bangDieuKhien = new BenhAnKhamBenhXemTruocKhung(banGhi);
        assertNotNull(bangDieuKhien.getBoundData());
        assertEquals("Trần Thị Mai", bangDieuKhien.getBoundData().tenBenhNhan());
        assertEquals("BN-2026-8888", bangDieuKhien.getBoundData().maBenhNhan());
        assertEquals("Viêm họng cấp", bangDieuKhien.getBoundData().chanDoan());
    }

    @Test
    @DisplayName("Empty state renders cleanly without throwing exception")
    void emptyStateRendersSafely() {
        BenhAnKhamBenhXemTruocKhung bangDieuKhien = new BenhAnKhamBenhXemTruocKhung();
        assertNull(bangDieuKhien.getBoundData());
        assertDoesNotThrow(() -> bangDieuKhien.bindData(null));
    }
}
