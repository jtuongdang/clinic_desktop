package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemChiSoMau;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.CanLamSangKetQuaNhapLieuHopThoai;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;

import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("ParaclinicalResultEntryDialog Tests (HD-INTEG-03)")
class CanLamSangKetQuaNhapLieuHopThoaiTest {

    @BeforeEach
    void setUp() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @AfterEach
    void tearDown() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void newResultRowsHaveNoSampleMeasurementsOrEvaluations() {
        List<Object[]> rows = XetNghiemChiSoMau.blankEntryRowsFor("Tổng phân tích tế bào máu", "", "");
        assertTrue(rows.size() >= 3);
        for (Object[] row : rows) {
            assertTrue(!row[0].toString().isBlank());
            assertEquals("", row[1]);
            assertEquals("", row[4]);
        }
    }

    @Test
    @DisplayName("Dialog initializes cleanly and populates default indicators and fields")
    void dialogInitializesCleanly() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services services = CanLamSangCompositionRoot.createDefault();
        seedOrder(services, 105);
        CanLamSangKetQuaNhapLieuHopThoai dialog = new CanLamSangKetQuaNhapLieuHopThoai(
                105, "NGUYỄN VĂN AN", "Tổng phân tích tế bào máu", services
        );

        awaitInitialLoad(dialog);
        assertNotNull(dialog, "Dialog instance must not be null");
        assertEquals(105, dialog.getOrderId());
        assertEquals("NGUYỄN VĂN AN", dialog.getPatientName());
        assertNotNull(dialog.getBtnSave(), "Save button must exist");
        assertNotNull(dialog.getBtnCancel(), "Cancel button must exist");
        assertNotNull(dialog.getTxtSummary(), "Summary field must exist");
        assertNotNull(dialog.getTxtDescription(), "Description field must exist");
        assertNotNull(dialog.getTxtConclusion(), "Conclusion field must exist");
        assertNotNull(((javax.swing.table.DefaultTableModel) dialog.getTable().getModel()), "Table model must exist");

        DefaultTableModel model = ((javax.swing.table.DefaultTableModel) dialog.getTable().getModel());
        assertEquals(5, model.getColumnCount(), "Table must have 5 columns");
        assertEquals("Tên Chỉ Số", model.getColumnName(0));
        assertEquals("Kết Quả", model.getColumnName(1));
        assertEquals("Khoảng Tham Chiếu", model.getColumnName(2));
        assertEquals("Đơn Vị", model.getColumnName(3));
        assertEquals("Đánh Giá", model.getColumnName(4));

        assertTrue(model.getRowCount() >= 3, "Table must have default indicators");

        dialog.dispose();
    }

    @Test
    @DisplayName("Add and delete indicator rows operate cleanly")
    void rowModificationWorks() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services services = CanLamSangCompositionRoot.createDefault();
        seedOrder(services, 106);
        CanLamSangKetQuaNhapLieuHopThoai dialog = new CanLamSangKetQuaNhapLieuHopThoai(
                106, "TRẦN VĂN BÌNH", "Sinh hóa máu", services
        );

        awaitInitialLoad(dialog);
        DefaultTableModel model = ((javax.swing.table.DefaultTableModel) dialog.getTable().getModel());
        int initialCount = model.getRowCount();

        assertNotNull(dialog.getBtnAddRow());
        dialog.getBtnAddRow().doClick();
        assertEquals(initialCount + 1, model.getRowCount());

        assertNotNull(dialog.getBtnDeleteRow());
        dialog.getBtnDeleteRow().doClick();
        assertEquals(initialCount, model.getRowCount());

        dialog.dispose();
    }

    @Test
    @DisplayName("Saving result updates service order in repository and invokes callback")
    void saveResultExecutesSuccessfully() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services services = CanLamSangCompositionRoot.createDefault();

        // Tạo sẵn một yêu cầu trong repository.
        ChiDinhDichVu order = new ChiDinhDichVu();
        order.setId(205);
        order.setMaLuotKham(1);
        order.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        services.serviceRepository().save(order);

        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean callbackInvoked = new AtomicBoolean(false);

        CanLamSangKetQuaNhapLieuHopThoai dialog = new CanLamSangKetQuaNhapLieuHopThoai(
                null, 205, "TRẦN THỊ MAI", "Tổng phân tích tế bào máu", services, () -> {
                    callbackInvoked.set(true);
                    latch.countDown();
                }
        );

        awaitInitialLoad(dialog);
        dialog.getTxtSummary().setText("Chỉ số đường huyết bình thường.");
        dialog.getTxtConclusion().setText("Kết quả trong giới hạn an toàn.");

        for (int r=0;r<((javax.swing.table.DefaultTableModel) dialog.getTable().getModel()).getRowCount();r++) ((javax.swing.table.DefaultTableModel) dialog.getTable().getModel()).setValueAt("test",r,1);
        assertDoesNotThrow(dialog::saveResult);

        boolean finished = latch.await(3, TimeUnit.SECONDS);
        assertTrue(finished, "Save callback should trigger within timeout");
        assertTrue(callbackInvoked.get(), "Callback must be invoked upon successful save");

        Optional<ChiDinhDichVu> updatedOpt = services.serviceRepository().getById(205);
        assertTrue(updatedOpt.isPresent());
        ChiDinhDichVu updated = updatedOpt.get();
        assertEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, updated.getTrangThai());
        assertEquals("Chỉ số đường huyết bình thường.", updated.getKetQua());
        assertEquals("Kết quả trong giới hạn an toàn.", updated.getKetLuan());

        List<ChiTietKetQuaXetNghiem> results = services.serviceRepository().getKetQuaByChiDinh(205);
        assertTrue(results.size() >= 3);

        dialog.dispose();
    }

    @Test
    @DisplayName("btnSave click triggers saveResult workflow successfully")
    void btnSaveClickTriggersWorkflow() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services services = CanLamSangCompositionRoot.createDefault();

        ChiDinhDichVu order = new ChiDinhDichVu();
        order.setId(301);
        order.setMaLuotKham(2);
        order.setTrangThai(TrangThaiChiDinhDichVu.CHO_KET_QUA);
        services.serviceRepository().save(order);

        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean callbackInvoked = new AtomicBoolean(false);

        CanLamSangKetQuaNhapLieuHopThoai dialog = new CanLamSangKetQuaNhapLieuHopThoai(
                null, 301, "LÊ VĂN LONG", "Công thức máu toàn phần", services, () -> {
                    callbackInvoked.set(true);
                    latch.countDown();
                }
        );

        awaitInitialLoad(dialog);
        dialog.getTxtSummary().setText("Kết quả tổng hợp QA đã nhập.");
        dialog.getBtnSave().doClick();

        boolean finished = latch.await(3, TimeUnit.SECONDS);
        assertTrue(finished, "Save must complete within timeout");
        assertTrue(callbackInvoked.get());

        dialog.dispose();
    }
    private static void seedOrder(CanLamSangCompositionRoot.Services services, int id) {
        var order = new ChiDinhDichVu();
        order.setId(id);
        order.setMaLuotKham(1);
        order.setTrangThai(TrangThaiChiDinhDichVu.CHO_KET_QUA);
        services.serviceRepository().save(order);
    }

    private static void awaitInitialLoad(CanLamSangKetQuaNhapLieuHopThoai dialog) throws Exception {
        AtomicBoolean ready = new AtomicBoolean();
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!ready.get() && System.nanoTime() < until) {
            SwingUtilities.invokeAndWait(() -> ready.set(dialog.getBtnSave().isEnabled()));
            if (!ready.get()) Thread.sleep(20);
        }
        assertTrue(ready.get(), "Initial read must finish before editing the result");
    }

}
