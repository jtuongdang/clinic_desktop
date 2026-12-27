package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import javax.swing.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class ChanDoanHinhAnhHanhViTest {
    private CanLamSangCompositionRoot.Services cacDichVuThanhVien;
    private ChanDoanHinhAnhVaThamDoManHinh bangDieuKhienThanhVien;
    private PhienVongDoiDichVu vongDoiThanhVien;
    @BeforeEach void setup() throws Exception {
        var kiemToan = new IKiemToanWriteRepository() {
            public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu e) {}
            public void recordDocLap(HeThongKiemToanNhapLieu e) {}
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu e) {}
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu e) {}
        };
        vongDoiThanhVien = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), Clock.systemUTC(), kiemToan, Runnable::run);
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(90, "qa-cdha", "Nhân viên QA",
                new DaXacThucNguoiDung.RoleChoice(6, "LAB_TECH", "LAB_TECH"),
                new DaXacThucNguoiDung.WorkScopeChoice(1, "QA", 1, "CĐHA QA"), UUID.randomUUID(), Instant.now()));
        cacDichVuThanhVien = CanLamSangCompositionRoot.createDefault();
        seed(801, TrangThaiChiDinhDichVu.DA_CHI_DINH);
        seed(802, TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        seed(803, TrangThaiChiDinhDichVu.DA_HUY);
        edt(() -> bangDieuKhienThanhVien = new ChanDoanHinhAnhVaThamDoManHinh(cacDichVuThanhVien));
        await(() -> bangDieuKhienThanhVien.getTableModel().getRowCount() == 3);
        select(801);
    }
    @AfterEach void cleanup() { vongDoiThanhVien.clear(); }
    private void seed(int id, TrangThaiChiDinhDichVu status) {
        var chiDinh = new ChiDinhDichVu();
        chiDinh.setId(id); chiDinh.setMaLuotKham(id); chiDinh.setMaDichVu(id); chiDinh.setTrangThai(status);
        chiDinh.setDanhSachHinhAnhUrl("qa/image-" + id + ".png");
        cacDichVuThanhVien.serviceRepository().saveChiDinh(chiDinh);
    }
    @Test void pastedSearchFiltersImmediatelyAndEmptyResultsClearActions() throws Exception {
        edt(() -> bangDieuKhienThanhVien.getTxtSearch().setText("cls-802"));
        edt(() -> {
            assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());
            assertEquals("CLS-802", bangDieuKhienThanhVien.getTableModel().getValueAt(0, 0));
        });
        edt(() -> bangDieuKhienThanhVien.getTxtSearch().setText("khong-co-phieu"));
        edt(() -> { assertEquals(0, bangDieuKhienThanhVien.getTableModel().getRowCount()); assertFalse(bangDieuKhienThanhVien.getBtnEnterResult().isEnabled()); });
    }
    @Test void savingDraftPersistsAndReloadsWithoutReleasingOrDroppingAttachments() throws Exception {
        edt(() -> {
            field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).setText("Gan kích thước bình thường");
            field("txtCanLamSangChanDoanHinhAnhKetLuan", JTextField.class).setText("Chưa phát hiện bất thường");
            field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).doClick();
        });
        await(() -> !field("dangBanThanhVien", Boolean.class) && field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).isEnabled()
                && "Gan kích thước bình thường".equals(field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).getText()));
        var daLuu = cacDichVuThanhVien.serviceRepository().findTheoId(801).orElseThrow();
        assertEquals("Gan kích thước bình thường", daLuu.getKetQua());
        assertEquals("Chưa phát hiện bất thường", daLuu.getKetLuan());
        assertNotEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, daLuu.getTrangThai());
        assertNull(daLuu.getThoiGianTraKetQua());
        assertEquals("qa/image-801.png", daLuu.getDanhSachHinhAnhUrl());
        select(802); select(801);
        edt(() -> assertEquals(daLuu.getKetQua(), field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).getText()));
    }
    @Test void refreshKeepsSelectionAndUnsavedDescription() throws Exception {
        edt(() -> field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).setText("Nội dung đang nhập"));
        var reloaded = new java.util.concurrent.CountDownLatch(1);
        edt(() -> {
            bangDieuKhienThanhVien.getTableModel().addTableModelListener(e -> reloaded.countDown());
            bangDieuKhienThanhVien.refreshData();
        });
        assertTrue(reloaded.await(4, java.util.concurrent.TimeUnit.SECONDS), "Queue should reload");
        edt(() -> assertEquals("Nội dung đang nhập", field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).getText()));
    }
    @Test void releasedAndCancelledOrdersDisableSaveAndPrintOnlyReleased() throws Exception {
        select(802);
        edt(() -> { assertFalse(field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).isEnabled()); assertTrue(field("btnCanLamSangChanDoanHinhAnhKetQuaIn", JButton.class).isEnabled()); });
        select(803);
        edt(() -> { assertFalse(field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).isEnabled()); assertFalse(field("btnCanLamSangChanDoanHinhAnhKetQuaIn", JButton.class).isEnabled()); assertFalse(bangDieuKhienThanhVien.getBtnEnterResult().isEnabled()); });
    }

    @Test void unsavedDescriptionsStayWithTheirOwnOrdersWhenSwitching() throws Exception {
        edt(() -> field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).setText("Nháp phiếu 801"));
        select(802);
        edt(() -> assertNotEquals("Nháp phiếu 801", field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).getText()));
        select(801);
        edt(() -> assertEquals("Nháp phiếu 801", field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).getText()));
    }
    @Test void rejectsConcurrentCancellationWithoutLosingTypedResult() throws Exception {
        cacDichVuThanhVien.serviceRepository().findTheoId(801).orElseThrow().setTrangThai(TrangThaiChiDinhDichVu.DA_HUY);
        edt(() -> { field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).setText("Nội dung cần giữ khi lỗi"); field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).doClick(); });
        await(() -> !field("dangBanThanhVien", Boolean.class) && field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).isEnabled());
        edt(() -> assertEquals("Nội dung cần giữ khi lỗi", field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).getText()));
        assertNull(cacDichVuThanhVien.serviceRepository().findTheoId(801).orElseThrow().getKetQua());
        assertEquals(TrangThaiChiDinhDichVu.DA_HUY, cacDichVuThanhVien.serviceRepository().findTheoId(801).orElseThrow().getTrangThai());
    }
    @Test void blankDraftIsRejectedAndOrderStaysPending() throws Exception {
        edt(() -> field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).doClick());
        await(() -> !field("dangBanThanhVien", Boolean.class) && field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).isEnabled());
        assertNull(cacDichVuThanhVien.serviceRepository().findTheoId(801).orElseThrow().getThoiGianTraKetQua());
        assertEquals(TrangThaiChiDinhDichVu.DA_CHI_DINH, cacDichVuThanhVien.serviceRepository().findTheoId(801).orElseThrow().getTrangThai());
    }
    @Test void releasedImagingResultIsReadableOnlyOnItsOwnVisitAndCannotBeReleasedTwice() throws Exception {
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        var lenh = new RecordDichVuKetQuaCommand(
                801, "Mô tả siêu âm QA", "Kết luận QA", "qa/image-801.png", List.of(), auth, null);
        assertTrue(cacDichVuThanhVien.recordResult().handle(lenh).isSuccess());
        var truyVan = new GetDichVuTheoLuotKhamQuery(801, auth, null);
        var cacBanGhi = cacDichVuThanhVien.getServices().handle(truyVan).valueOrThrow();
        assertEquals(1, cacBanGhi.size());
        assertEquals(801, cacBanGhi.get(0).idChiDinh());
        assertEquals("Mô tả siêu âm QA", cacBanGhi.get(0).tomTatKetQua());
        assertEquals("ORDER_ALREADY_COMPLETED", cacDichVuThanhVien.recordResult().handle(lenh).getErrorCode().orElseThrow());
        edt(bangDieuKhienThanhVien::refreshData);
        await(() -> "Xem Kết Quả".equals(bangDieuKhienThanhVien.getBtnEnterResult().getText()));
        edt(() -> { assertFalse(field("txaCanLamSangChanDoanHinhAnhTongHop", JTextArea.class).isEditable()); assertFalse(field("btnCanLamSangChanDoanHinhAnhLuuBanNhap", JButton.class).isEnabled()); });
    }
    @Test void dateFiltersIncludeBoundariesAndExcludeUnreleasedOrders() throws Exception {
        edt(() -> {
            var homNay = LocalDate.now();
            var anhXa = new HashMap<>(field("thongTinChanDoanHinhAnh", Map.class));
            anhXa.put(801, info(homNay.atTime(23, 59), null));
            anhXa.put(802, info(homNay.minusDays(40).atStartOfDay(), homNay.atStartOfDay()));
            anhXa.put(803, info(homNay.minusDays(29).atStartOfDay(), null));
            setField("thongTinChanDoanHinhAnh", anhXa);
            bangDieuKhienThanhVien.getCboStatusFilter().setSelectedIndex(1);
            bangDieuKhienThanhVien.getCboStatusFilter().setSelectedIndex(0);
            assertEquals(2, bangDieuKhienThanhVien.getTableModel().getRowCount());
            field("cmpCanLamSangChanDoanHinhAnhLoaiNgay", JComboBox.class).setSelectedIndex(1);
            assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());
            assertEquals("CLS-802", bangDieuKhienThanhVien.getTableModel().getValueAt(0, 0));
        });
    }
    private static ThongTinChanDoanHinhAnhRecord info(LocalDateTime ordered, LocalDateTime released) {
        return new ThongTinChanDoanHinhAnhRecord(
                "BN-QA", "F", LocalDate.of(1990,1,1), "Địa chỉ QA", "VP", "Chẩn đoán QA", "CDHA-QA", "BC-QA",
                ordered, null, released, "Khoa QA", "Phòng QA", "KTV QA", java.math.BigDecimal.ONE, "", "");
    }
    private void setField(String name, Object value) {
        try { var f = ChanDoanHinhAnhVaThamDoManHinh.class.getDeclaredField(name); f.setAccessible(true); f.set(bangDieuKhienThanhVien, value); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private void select(int id) throws Exception {
        edt(() -> {
            for (int i = 0; i < bangDieuKhienThanhVien.getTableModel().getRowCount(); i++)
                if (("CLS-" + id).equals(bangDieuKhienThanhVien.getTableModel().getValueAt(i, 0))) { bangDieuKhienThanhVien.getTable().setRowSelectionInterval(i, i); return; }
            fail("Missing test order " + id);
        });
    }
    private <T> T field(String name, Class<T> type) {
        try { var f = ChanDoanHinhAnhVaThamDoManHinh.class.getDeclaredField(name); f.setAccessible(true); return type.cast(f.get(bangDieuKhienThanhVien)); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void edt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }
    private static void await(BooleanSupplier condition) throws Exception {
        long hanChot = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(4);
        while (System.nanoTime() < hanChot) {
            var passed = new AtomicReference<Boolean>(); edt(() -> passed.set(condition.getAsBoolean()));
            if (passed.get()) return; Thread.sleep(25);
        }
        fail("Timed out waiting for CĐHA background operation");
    }
}
