package vn.clinicmanagement.desktop.modules.examination.components.print;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionItem;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;


import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocXemTruocKhung;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PrescriptionPrintPreview Wiring Tests (DOC-01)")
class DonThuocPrintPreviewKetNoiTest {

    @Test
    @DisplayName("Binds real dynamic prescription data cleanly")
    void bindsRealDataCleanly() {
        PrescriptionData mau = new PrescriptionData(
                "Nguyễn Văn An",
                "BN-2026-9999",
                "1985",
                "Nam",
                "DN4791234567890",
                "Viêm phế quản cấp",
                List.of(new PrescriptionItem(
                        "Paracetamol 500mg", "20", "Viên", "Uống 1 viên khi sốt > 38.5C"
                )),
                "BS. CK1 Lê Văn Bình"
        );

        DonThuocXemTruocKhung bangDieuKhien = new DonThuocXemTruocKhung(mau);
        assertNotNull(bangDieuKhien.getBoundData());
        assertEquals("Nguyễn Văn An", bangDieuKhien.getBoundData().tenBenhNhan());
        assertEquals("BN-2026-9999", bangDieuKhien.getBoundData().maBenhNhan());
        assertEquals(1, bangDieuKhien.getBoundData().thuoc().size());
        assertEquals("Paracetamol 500mg", bangDieuKhien.getBoundData().thuoc().get(0).ten());
    }

    @Test
    @DisplayName("Empty state renders cleanly without NPE")
    void emptyStateRendersSafely() {
        DonThuocXemTruocKhung bangDieuKhien = new DonThuocXemTruocKhung();
        assertNull(bangDieuKhien.getBoundData());
        assertDoesNotThrow(() -> bangDieuKhien.bindData(null));
    }
}
