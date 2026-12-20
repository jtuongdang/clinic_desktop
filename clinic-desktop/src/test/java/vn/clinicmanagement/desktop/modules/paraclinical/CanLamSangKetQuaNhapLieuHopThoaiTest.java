package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemChiSoMau;
import vn.clinicmanagement.desktop.modules.paraclinical.dialogs.KetQuaCanLamSangHopThoai;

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
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class CanLamSangKetQuaNhapLieuHopThoaiTest {

    @BeforeEach
    void setUp() {
    }

    @AfterEach
    void tearDown() {
    }

    @Test
    void newResultRowsHaveNoSampleMeasurementsOrEvaluations() {
        List<Object[]> cacDong = XetNghiemChiSoMau.blankEntryRowsFor("Tổng phân tích tế bào máu", "", "");
        assertTrue(cacDong.size() >= 3);
        for (Object[] dong : cacDong) {
            assertTrue(!dong[0].toString().isBlank());
            assertEquals("", dong[1]);
            assertEquals("", dong[4]);
        }
    }

    @Test
    @DisplayName("Dialog initializes cleanly and populates default indicators and fields")
    void dialogInitializesCleanly() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();
        seedOrder(cacDichVu, 105);
        KetQuaCanLamSangHopThoai hopThoai = new KetQuaCanLamSangHopThoai(
                105, "NGUYỄN VĂN AN", "Tổng phân tích tế bào máu", cacDichVu
        );

        awaitInitialLoad(hopThoai);
        assertNotNull(hopThoai, "Dialog instance must not be null");
        assertEquals(105, hopThoai.getOrderId());
        assertEquals("NGUYỄN VĂN AN", hopThoai.getPatientName());
        assertNotNull(hopThoai.getBtnSave(), "Save button must exist");
        assertNotNull(hopThoai.getBtnCancel(), "Cancel button must exist");
        assertNotNull(hopThoai.getTxtSummary(), "Summary field must exist");
        assertNotNull(hopThoai.getTxtDescription(), "Description field must exist");
        assertNotNull(hopThoai.getTxtConclusion(), "Conclusion field must exist");
        assertNotNull(((javax.swing.table.DefaultTableModel) hopThoai.getTable().getModel()), "Table model must exist");

        DefaultTableModel moHinh = ((javax.swing.table.DefaultTableModel) hopThoai.getTable().getModel());
        assertEquals(5, moHinh.getColumnCount(), "Table must have 5 columns");
        assertEquals("Tên Chỉ Số", moHinh.getColumnName(0));
        assertEquals("Kết Quả", moHinh.getColumnName(1));
        assertEquals("Khoảng Tham Chiếu", moHinh.getColumnName(2));
        assertEquals("Đơn Vị", moHinh.getColumnName(3));
        assertEquals("Đánh Giá", moHinh.getColumnName(4));

        assertTrue(moHinh.getRowCount() >= 3, "Table must have default indicators");

        hopThoai.dispose();
    }

    @Test
    @DisplayName("Add and delete indicator rows operate cleanly")
    void rowModificationWorks() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();
        seedOrder(cacDichVu, 106);
        KetQuaCanLamSangHopThoai hopThoai = new KetQuaCanLamSangHopThoai(
                106, "TRẦN VĂN BÌNH", "Sinh hóa máu", cacDichVu
        );

        awaitInitialLoad(hopThoai);
        DefaultTableModel moHinh = ((javax.swing.table.DefaultTableModel) hopThoai.getTable().getModel());
        int soLuongBanDau = moHinh.getRowCount();

        assertNotNull(hopThoai.getBtnAddRow());
        hopThoai.getBtnAddRow().doClick();
        assertEquals(soLuongBanDau + 1, moHinh.getRowCount());

        assertNotNull(hopThoai.getBtnDeleteRow());
        hopThoai.getBtnDeleteRow().doClick();
        assertEquals(soLuongBanDau, moHinh.getRowCount());

        hopThoai.dispose();
    }

    @Test
    @DisplayName("Saving result updates service order in repository and invokes callback")
    void saveResultExecutesSuccessfully() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        // Tạo sẵn một yêu cầu trong repository.
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(205);
        chiDinh.setMaLuotKham(1);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        cacDichVu.serviceRepository().saveChiDinh(chiDinh);

        CountDownLatch chotDongBo = new CountDownLatch(1);
        AtomicBoolean daGoiHamPhanHoi = new AtomicBoolean(false);

        KetQuaCanLamSangHopThoai hopThoai = new KetQuaCanLamSangHopThoai(
                null, 205, "TRẦN THỊ MAI", "Tổng phân tích tế bào máu", cacDichVu, () -> {
                    daGoiHamPhanHoi.set(true);
                    chotDongBo.countDown();
                }
        );

        awaitInitialLoad(hopThoai);
        hopThoai.getTxtSummary().setText("Chỉ số đường huyết bình thường.");
        hopThoai.getTxtConclusion().setText("Kết quả trong giới hạn an toàn.");

        for (int r=0;r<((javax.swing.table.DefaultTableModel) hopThoai.getTable().getModel()).getRowCount();r++) ((javax.swing.table.DefaultTableModel) hopThoai.getTable().getModel()).setValueAt("test",r,1);
        assertDoesNotThrow(hopThoai::saveCanLamSangKetQua);

        boolean daXong = chotDongBo.await(3, TimeUnit.SECONDS);
        assertTrue(daXong, "Save callback should trigger within timeout");
        assertTrue(daGoiHamPhanHoi.get(), "Callback must be invoked upon successful save");

        Optional<ChiDinhDichVu> updatedOpt = cacDichVu.serviceRepository().findTheoId(205);
        assertTrue(updatedOpt.isPresent());
        ChiDinhDichVu updated = updatedOpt.get();
        assertEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, updated.getTrangThai());
        assertEquals("Chỉ số đường huyết bình thường.", updated.getKetQua());
        assertEquals("Kết quả trong giới hạn an toàn.", updated.getKetLuan());

        List<ChiTietKetQuaXetNghiem> cacKetQua = cacDichVu.serviceRepository().getKetQuaTheoChiDinh(205);
        assertTrue(cacKetQua.size() >= 3);

        hopThoai.dispose();
    }

    @Test
    @DisplayName("btnSave click triggers saveResult workflow successfully")
    void btnSaveClickTriggersWorkflow() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a native desktop");

        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("LAB_TECH");
        CanLamSangCompositionRoot.Services cacDichVu = CanLamSangCompositionRoot.createDefault();

        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(301);
        chiDinh.setMaLuotKham(2);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.CHO_KET_QUA);
        cacDichVu.serviceRepository().saveChiDinh(chiDinh);

        CountDownLatch chotDongBo = new CountDownLatch(1);
        AtomicBoolean daGoiHamPhanHoi = new AtomicBoolean(false);

        KetQuaCanLamSangHopThoai hopThoai = new KetQuaCanLamSangHopThoai(
                null, 301, "LÊ VĂN LONG", "Công thức máu toàn phần", cacDichVu, () -> {
                    daGoiHamPhanHoi.set(true);
                    chotDongBo.countDown();
                }
        );

        awaitInitialLoad(hopThoai);
        hopThoai.getTxtSummary().setText("Kết quả tổng hợp QA đã nhập.");
        hopThoai.getBtnSave().doClick();

        boolean daXong = chotDongBo.await(3, TimeUnit.SECONDS);
        assertTrue(daXong, "Save must complete within timeout");
        assertTrue(daGoiHamPhanHoi.get());

        hopThoai.dispose();
    }
    private static void seedOrder(CanLamSangCompositionRoot.Services services, int id) {
        var chiDinh = new ChiDinhDichVu();
        chiDinh.setId(id);
        chiDinh.setMaLuotKham(1);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.CHO_KET_QUA);
        services.serviceRepository().saveChiDinh(chiDinh);
    }

    private static void awaitInitialLoad(KetQuaCanLamSangHopThoai dialog) throws Exception {
        AtomicBoolean sanSang = new AtomicBoolean();
        long den = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!sanSang.get() && System.nanoTime() < den) {
            SwingUtilities.invokeAndWait(() -> sanSang.set(dialog.getBtnSave().isEnabled()));
            if (!sanSang.get()) Thread.sleep(20);
        }
        assertTrue(sanSang.get(), "Initial read must finish before editing the result");
    }

}
