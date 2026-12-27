package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.application.common.interfaces.ICommand;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanLamSangCompositionRootTest {

    @Test
    @DisplayName("CreateDefault must assemble all 4 paraclinical handlers and serviceRepository cleanly")
    void testCreateDefaultAssemblesAllHandlersAndRepository() {
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        assertNotNull(cacDichVu, "Services bundle must not be null");
        assertNotNull(cacDichVu.recordResult(), "RecordServiceResultHandler must be present");
        assertNotNull(cacDichVu.getServices(), "GetServicesByVisitHandler must be present");
        assertNotNull(cacDichVu.orderService(), "OrderServiceHandler must be present");
        assertNotNull(cacDichVu.cancelOrder(), "CancelServiceOrderHandler must be present");
        assertNotNull(cacDichVu.serviceRepository(), "IChiDinhDichVuRepository must be present");

        CanLamSangCompositionRoot goc = new CanLamSangCompositionRoot(cacDichVu);
        assertNotNull(goc.getServices());
        assertNotNull(goc.getRecordResult());
        assertNotNull(goc.getGetServices());
        assertNotNull(goc.getOrderService());
        assertNotNull(goc.getCancelOrder());
        assertNotNull(goc.getServiceRepository());
    }

    @Test
    @DisplayName("RecordServiceResultHandler rejects null command with VALIDATION_ERROR")
    void testRecordResultValidationFailureOnNullCommand() {
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        var ketQua = cacDichVu.recordResult().handle(null);
        assertFalse(ketQua.isSuccess(), "Null record result command must fail");
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("RecordServiceResultHandler rejects command with invalid order id with INVALID_ORDER")
    void testRecordResultInvalidOrderOnNonPositiveId() {
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        RecordDichVuKetQuaCommand lenh = new RecordDichVuKetQuaCommand(-1, null, null, null, null, null, null);
        var ketQua = cacDichVu.recordResult().handle(lenh);
        assertFalse(ketQua.isSuccess(), "ICommand with orderId <= 0 must fail");
        assertEquals("INVALID_ORDER", ketQua.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("CancelServiceOrderHandler rejects null command with VALIDATION_ERROR")
    void testCancelOrderValidationFailure() {
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        var ketQua = cacDichVu.cancelOrder().handle(null);
        assertFalse(ketQua.isSuccess(), "Null cancel command must fail");
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("GetServicesByVisitHandler rejects null query with VALIDATION_ERROR")
    void testGetServicesValidationFailure() {
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        var ketQua = cacDichVu.getServices().handle(null);
        assertFalse(ketQua.isSuccess(), "Null getServices query must fail");
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("OrderServiceHandler rejects null command with VALIDATION_ERROR")
    void testOrderServiceValidationFailure() {
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        var ketQua = cacDichVu.orderService().handle(null);
        assertFalse(ketQua.isSuccess(), "Null orderService command must fail");
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(null));
    }

    @Test
    @DisplayName("InMemoryChiDinhDichVuRepository behaves properly in-memory")
    void testInMemoryRepositoryOperations() {
        CanLamSangCompositionRoot.InMemoryChiDinhDichVuRepository khoLuuTru =
                new CanLamSangCompositionRoot.InMemoryChiDinhDichVuRepository();

        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setMaLuotKham(101);
        chiDinh.setMaDichVu(201);

        khoLuuTru.saveChiDinh(chiDinh);
        assertNotNull(chiDinh.getId());
        assertTrue(chiDinh.getId() > 0);

        var retrieved = khoLuuTru.findTheoId(chiDinh.getId());
        assertTrue(retrieved.isPresent());
        assertEquals(101, retrieved.get().getMaLuotKham());

        var theoLuotKham = khoLuuTru.getChiDinhTheoLuotKham(101);
        assertEquals(1, theoLuotKham.size());

        assertEquals(1, khoLuuTru.getTatCa().size());
        assertEquals(1, khoLuuTru.demTheoTieuChi(null));
        assertTrue(khoLuuTru.tonTaiTheoTieuChi(null));

        khoLuuTru.xoa(chiDinh);
        assertTrue(khoLuuTru.findTheoId(chiDinh.getId()).isEmpty());
    }
}
