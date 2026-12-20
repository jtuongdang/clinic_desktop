package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("ParaclinicalOrderPanel Wiring Tests (HD-INTEG-03)")
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class ChanDoanHinhAnhKetNoiTest {

    @Test
    @DisplayName("ParaclinicalOrderPanel initializes cleanly with default and custom services")
    void orderPanelInitializesCleanly() {
        ChanDoanHinhAnhVaThamDoManHinh bangDieuKhienMacDinh = new ChanDoanHinhAnhVaThamDoManHinh();
        assertNotNull(bangDieuKhienMacDinh, "Default order panel must not be null");
        assertNotNull(bangDieuKhienMacDinh.getServices(), "Services must be initialized via fallback");

        CanLamSangCompositionRoot.Services cacDichVuTuyChinh = CanLamSangCompositionRoot.createDefault();
        ChanDoanHinhAnhVaThamDoManHinh bangDieuKhien = new ChanDoanHinhAnhVaThamDoManHinh(cacDichVuTuyChinh);
        assertSame(cacDichVuTuyChinh, bangDieuKhien.getServices(), "Services must match injected instance");

        assertNotNull(bangDieuKhien.getTable(), "Table must be initialized");
        assertNotNull(bangDieuKhien.getTableModel(), "TableModel must be initialized");
        assertNotNull(bangDieuKhien.getTxtSearch(), "Search field must be initialized");
        assertNotNull(bangDieuKhien.getCboStatusFilter(), "Status filter must be initialized");
        assertNotNull(bangDieuKhien.getBtnEnterResult(), "Enter result button must be initialized");
        assertNotNull(bangDieuKhien.getBtnRefresh(), "Refresh button must be initialized");
    }

    @Test
    @DisplayName("Status filter and search filter properly update displayed rows")
    void orderPanelFiltersProperly() {
        CanLamSangCompositionRoot.Services cacDichVuTuyChinh = CanLamSangCompositionRoot.createDefault();

        // Tạo sẵn 2 yêu cầu trong repository.
        ChiDinhDichVu o1 = new ChiDinhDichVu();
        o1.setId(301);
        o1.setMaLuotKham(1);
        o1.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        cacDichVuTuyChinh.serviceRepository().saveChiDinh(o1);

        ChiDinhDichVu o2 = new ChiDinhDichVu();
        o2.setId(302);
        o2.setMaLuotKham(1);
        o2.setTrangThai(TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        cacDichVuTuyChinh.serviceRepository().saveChiDinh(o2);

        ChanDoanHinhAnhVaThamDoManHinh bangDieuKhien = new ChanDoanHinhAnhVaThamDoManHinh(cacDichVuTuyChinh);
        assertDoesNotThrow(bangDieuKhien::refreshData);

        // Kiểm tra lựa chọn bộ lọc.
        assertDoesNotThrow(() -> bangDieuKhien.getCboStatusFilter().setSelectedItem("Đã có kết quả"));
        assertDoesNotThrow(() -> bangDieuKhien.getCboStatusFilter().setSelectedItem("Tất cả phiếu"));

        // Kiểm tra mở hộp thoại kết quả khi chưa chọn dòng nào (phải thông báo an toàn, không phát sinh ngoại lệ).
        assertDoesNotThrow(bangDieuKhien::openCDHANhapKetQuaChiDinhDaChon);
    }

    @Test
    void selectingReleasedAndCancelledOrdersLocksEditingAndKeepsDetailInSync() throws Exception {
        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        var cacDichVu = CanLamSangCompositionRoot.createDefault();
        for (int id = 701; id <= 703; id++) {
            var chiDinh = new ChiDinhDichVu();
            chiDinh.setId(id); chiDinh.setMaLuotKham(id); chiDinh.setMaDichVu(id);
            chiDinh.setTrangThai(id == 701 ? TrangThaiChiDinhDichVu.DA_CHI_DINH
                    : id == 702 ? TrangThaiChiDinhDichVu.DA_CO_KET_QUA : TrangThaiChiDinhDichVu.DA_HUY);
            cacDichVu.serviceRepository().saveChiDinh(chiDinh);
        }
        var bangDieuKhien = new ChanDoanHinhAnhVaThamDoManHinh[1];
        javax.swing.SwingUtilities.invokeAndWait(() -> bangDieuKhien[0] = new ChanDoanHinhAnhVaThamDoManHinh(cacDichVu));
        long hanChot = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        var daTai = new java.util.concurrent.atomic.AtomicBoolean();
        while (!daTai.get() && System.nanoTime() < hanChot) {
            javax.swing.SwingUtilities.invokeAndWait(() -> daTai.set(bangDieuKhien[0].getTableModel().getRowCount() == 3));
            if (!daTai.get()) Thread.sleep(25);
        }
        org.junit.jupiter.api.Assertions.assertTrue(daTai.get(), "Background queue should finish loading");
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            for (int dong = 0; dong < bangDieuKhien[0].getTable().getRowCount(); dong++) {
                bangDieuKhien[0].getTable().setRowSelectionInterval(dong, dong);
                String ma = bangDieuKhien[0].getTableModel().getValueAt(dong, 0).toString();
                var boChinhSua = find(bangDieuKhien[0], javax.swing.JTextArea.class);
                assertNotNull(boChinhSua);
                org.junit.jupiter.api.Assertions.assertEquals(ma.endsWith("701"), boChinhSua.isEditable());
                org.junit.jupiter.api.Assertions.assertEquals(!ma.endsWith("703"), bangDieuKhien[0].getBtnEnterResult().isEnabled());
                if (ma.endsWith("702")) assertEquals("Xem Kết Quả", bangDieuKhien[0].getBtnEnterResult().getText());
            }
        });
    }

    private static <T> T find(java.awt.Container host, Class<T> type) {
        for (var con : host.getComponents()) {
            if (type.isInstance(con)) return type.cast(con);
            if (con instanceof java.awt.Container nested) {
                T timThay = find(nested, type); if (timThay != null) return timThay;
            }
        }
        return null;
    }
}
