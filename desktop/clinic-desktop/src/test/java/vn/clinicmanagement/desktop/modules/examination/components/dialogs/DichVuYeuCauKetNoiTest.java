package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhXetNghiemThe;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("ServiceOrder Wiring Tests (HD-INTEG-01)")
class DichVuYeuCauKetNoiTest {

    @Test
    @DisplayName("ServiceOrderPanel initializes cleanly with default services and context")
    void serviceOrderPanelInitializesCleanly() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        ChiDinhDichVuBieuMau bangDieuKhien = new ChiDinhDichVuBieuMau(() -> {}, cacDichVu);
        assertNotNull(bangDieuKhien, "ServiceOrderPanel must not be null");
        assertDoesNotThrow(() -> bangDieuKhien.setVisitContext(10, 2, 1));
    }

    @Test
    @DisplayName("LabOrderTabPanel initializes cleanly and accepts visit context")
    void labOrderTabPanelInitializesCleanly() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        KhamBenhXetNghiemThe bangDieuKhien = new KhamBenhXetNghiemThe(() -> {}, cacDichVu);
        assertNotNull(bangDieuKhien, "LabOrderTabPanel must not be null");
        assertDoesNotThrow(() -> bangDieuKhien.loadKhamBenhXetNghiemTheoLuotKham(10));
    }
}
