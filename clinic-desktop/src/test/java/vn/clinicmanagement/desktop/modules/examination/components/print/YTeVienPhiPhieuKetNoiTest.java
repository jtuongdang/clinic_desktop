package vn.clinicmanagement.desktop.modules.examination.components.print;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;


import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("MedicalBillingSlip Wiring Tests (DOC-02)")
class YTeVienPhiPhieuKetNoiTest {

    @Test
    @DisplayName("Binds real dynamic billing slip data cleanly")
    void bindsRealBillingSlipCleanly() {
        BillingSlipData duLieu = new BillingSlipData(
                "Lê Thị Hoa",
                "BN-2026-0002",
                "1998",
                "28",
                "Nữ",
                "VP-9988",
                "GD4790088776655",
                "Còn 180 ngày",
                "Quận Bình Thạnh, TP. HCM",
                "80%",
                BigDecimal.valueOf(1_500_000),
                BigDecimal.valueOf(1_200_000),
                BigDecimal.valueOf(300_000)
        );

        BangKeChiPhiKhamChuaBenhXemTruocKhung bangDieuKhien = new BangKeChiPhiKhamChuaBenhXemTruocKhung(duLieu);
        assertNotNull(bangDieuKhien.getBoundData());
        assertEquals("Lê Thị Hoa", bangDieuKhien.getBoundData().tenBenhNhan());
        assertEquals("BN-2026-0002", bangDieuKhien.getBoundData().maBenhNhan());
        assertEquals("VP-9988", bangDieuKhien.getBoundData().maPhi());
    }

    @Test
    @DisplayName("Empty state renders cleanly without exception")
    void emptyStateRendersSafely() {
        BangKeChiPhiKhamChuaBenhXemTruocKhung bangDieuKhien = new BangKeChiPhiKhamChuaBenhXemTruocKhung();
        assertNull(bangDieuKhien.getBoundData());
        assertDoesNotThrow(() -> bangDieuKhien.bindData(null));
    }
}
