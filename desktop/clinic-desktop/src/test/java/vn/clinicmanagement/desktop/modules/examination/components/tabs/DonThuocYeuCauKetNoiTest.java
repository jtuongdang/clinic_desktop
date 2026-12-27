package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("PrescriptionOrder Wiring Tests (HD-INTEG-01)")
class DonThuocYeuCauKetNoiTest {

    @Test
    @DisplayName("PrescriptionOrderPanel initializes cleanly with default services")
    void prescriptionOrderPanelInitializesCleanly() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        ChiDinhThuocBieuMau bangDieuKhien = new ChiDinhThuocBieuMau(() -> {}, cacDichVu);
        assertNotNull(bangDieuKhien, "PrescriptionOrderPanel must not be null");
        assertDoesNotThrow(() -> bangDieuKhien.setVisitContext(10, 2, 1));
    }

    @Test
    @DisplayName("PrescriptionOrderTabPanel initializes cleanly and accepts visit context")
    void prescriptionOrderTabPanelInitializesCleanly() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        KhamBenhThuocThe bangDieuKhien = new KhamBenhThuocThe(cacDichVu);
        assertNotNull(bangDieuKhien, "PrescriptionOrderTabPanel must not be null");
        assertDoesNotThrow(() -> bangDieuKhien.setVisitContext(10, 2));
    }
}
