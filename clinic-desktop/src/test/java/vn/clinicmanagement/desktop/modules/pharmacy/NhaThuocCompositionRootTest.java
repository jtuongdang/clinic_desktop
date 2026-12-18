package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.inventory.get.GetTonKhoKhaDungQuery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class NhaThuocCompositionRootTest {

    @Test
    @DisplayName("CreateDefault must assemble all 4 pharmacy handlers and 2 repositories cleanly")
    void testCreateDefaultAssemblesAllHandlersAndRepositories() {
        NhaThuocCompositionRoot.Services cacDichVu = NhaThuocCompositionRoot.createDefault();

        assertNotNull(cacDichVu, "Services bundle must not be null");
        assertNotNull(cacDichVu.dispensePrescription(), "DispensePrescriptionHandler must be present");
        assertNotNull(cacDichVu.receiveStock(), "ReceiveWarehouseStockHandler must be present");
        assertNotNull(cacDichVu.checkStock(), "GetStockAvailabilityHandler must be present");
        assertNotNull(cacDichVu.approveStocktake(), "ApproveStocktakeHandler must be present");
        assertNotNull(cacDichVu.khoRepository(), "IKhoRepository must be present");
        assertNotNull(cacDichVu.prescriptionRepository(), "IDonThuocRepository must be present");
    }

    @Test
    @DisplayName("DispensePrescriptionHandler rejects invalid command with VALIDATION_ERROR")
    void testDispensePrescriptionValidationFailure() {
        NhaThuocCompositionRoot.Services cacDichVu = NhaThuocCompositionRoot.createDefault();

        var ketQua = cacDichVu.dispensePrescription().handle(new DispenseDonThuocCommand(-1, -1, -1, null));
        assertFalse(ketQua.isSuccess(), "Invalid dispense command must fail");
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("GetStockAvailabilityHandler rejects invalid query with VALIDATION_ERROR")
    void testCheckStockValidationFailure() {
        NhaThuocCompositionRoot.Services cacDichVu = NhaThuocCompositionRoot.createDefault();

        var ketQua = cacDichVu.checkStock().handle(new GetTonKhoKhaDungQuery(-1, -1, null));
        assertFalse(ketQua.isSuccess(), "Invalid stock check query must fail");
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(null));
    }
}
