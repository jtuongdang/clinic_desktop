package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.DichVuYeuCauDuLieu;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChanDoanHinhAnhTheManHinhTest {

    @Test
    void recognizesBothImagingCodesWithoutMixingLabSpecialtyAndCancelledOrders() {
        var records = List.of(
                order(1, "CDHA", "CHO_THUC_HIEN"),
                order(2, "CHAN_DOAN_HINH_ANH", "DA_TRA_KET_QUA"),
                order(3, "CDHA", "DA_HUY"),
                order(4, "XET_NGHIEM", "CHO_THUC_HIEN"),
                order(5, "CHUYEN_KHOA", "CHO_THUC_HIEN"));

        assertEquals(List.of(1, 2), CdhaYeuCauTheDesktop.filterImagingOrders(records).stream()
                .map(DichVuYeuCauDuLieu::orderId).toList());
        assertEquals(List.of(5), CdhaYeuCauTheDesktop.filterSpecialtyOrders(records).stream()
                .map(DichVuYeuCauDuLieu::orderId).toList());
    }

    private static DichVuYeuCauDuLieu order(int id, String type, String status) {
        return new DichVuYeuCauDuLieu(id, 42, id, "QA-" + id, "Dịch vụ QA", type, 1,
                BigDecimal.ONE, BigDecimal.valueOf(124500), status,
                null, null, null, null, null, null, null, null, List.of());
    }
}
