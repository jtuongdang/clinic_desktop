package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChanDoanHinhAnhTheManHinhTest {

    @Test
    void recognizesBothImagingCodesWithoutMixingLabSpecialtyAndCancelledOrders() {
        var cacBanGhi = List.of(
                order(1, "CDHA", "CHO_THUC_HIEN"),
                order(2, "CHAN_DOAN_HINH_ANH", "DA_TRA_KET_QUA"),
                order(3, "CDHA", "DA_HUY"),
                order(4, "XET_NGHIEM", "CHO_THUC_HIEN"),
                order(5, "CHUYEN_KHOA", "CHO_THUC_HIEN"));

        assertEquals(List.of(1, 2), KhamBenhChanDoanHinhAnhThe.locKhamBenhChanDoanHinhAnhTheoTuKhoa(cacBanGhi).stream()
                .map(DichVuYeuCauDTO::idChiDinh).toList());
        assertEquals(List.of(5), KhamBenhChanDoanHinhAnhThe.locKhamBenhChanDoanHinhAnhTheoChuyenKhoa(cacBanGhi).stream()
                .map(DichVuYeuCauDTO::idChiDinh).toList());
    }

    private static DichVuYeuCauDTO order(int id, String type, String status) {
        return new DichVuYeuCauDTO(id, 42, id, "QA-" + id, "Dịch vụ QA", type, 1,
                BigDecimal.ONE, BigDecimal.valueOf(124500), status,
                null, null, null, null, null, null, null, null, List.of());
    }
}
