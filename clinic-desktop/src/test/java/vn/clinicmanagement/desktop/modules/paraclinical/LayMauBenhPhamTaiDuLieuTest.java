package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.handler.XetNghiemHandler;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension;
import vn.clinicmanagement.desktop.core.session.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(PhanQuyenGiaoDienExtension.class)
class LayMauBenhPhamTaiDuLieuTest {
    private LayMauBenhPhamManHinh screen;
    private static final LocalDate CU = LocalDate.of(2026, 12, 19), MOI = CU.plusDays(1);

    @BeforeEach void login() { PhienThuNganKiemThu.login("LAB_TECH"); }
    @AfterEach void cleanup() throws Exception {
        if (screen != null) edt(screen::onHide);
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test void latestDateRequestReplacesASlowRequestAndRejectsItsLateResult() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1); var finished = new CountDownLatch(1);
        create((from, to, mode) -> {
            if (from.equals(CU)) {
                entered.countDown();
                try { waitIgnoringInterrupt(release); return List.of(order(1)); }
                finally { finished.countDown(); }
            }
            return List.of(order(2));
        });
        try {
            edt(() -> screen.datLayMauBenhPhamKhoangNgay(CU, CU));
            assertTrue(entered.await(2, TimeUnit.SECONDS));
            edt(() -> screen.datLayMauBenhPhamKhoangNgay(MOI, MOI));
            waitForLoad();
            edt(() -> assertEquals(2, selected().idChiDinh()));
            release.countDown(); assertTrue(finished.await(2, TimeUnit.SECONDS));
            edt(() -> assertEquals(2, selected().idChiDinh()));
        } finally { release.countDown(); }
    }

    @Test void hidingTheScreenCancelsTheLoadAndDoesNotAcceptLateResults() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1); var finished = new CountDownLatch(1);
        create((from, to, mode) -> {
            entered.countDown();
            try { waitIgnoringInterrupt(release); return List.of(order(1)); }
            finally { finished.countDown(); }
        });
        try {
            edt(screen::refreshData); assertTrue(entered.await(2, TimeUnit.SECONDS));
            edt(screen::onHide); release.countDown(); assertTrue(finished.await(2, TimeUnit.SECONDS));
            edt(() -> assertEquals(0, queue().getRowCount()));
            edt(screen::onShow); waitForLoad();
            edt(() -> assertEquals(1, queue().getRowCount()));
        } finally { release.countDown(); }
    }

    @Test void failedReloadClearsOldPatientDetailsAndDisplaysTheCause() throws Exception {
        var fail = new AtomicBoolean();
        create((from, to, mode) -> {
            if (fail.get()) throw new IllegalStateException("Lỗi đọc giả lập");
            return List.of(order(1));
        });
        edt(screen::refreshData); waitForLoad();
        edt(() -> assertEquals(1, queue().getRowCount()));
        fail.set(true); edt(screen::refreshData); waitForLoad();
        edt(() -> {
            assertEquals(0, queue().getRowCount());
            assertNull(selected());
            assertFalse(((JButton) read("btnCanLamSangLayMauBenhPhamThuHoacKetQua")).isEnabled());
            assertTrue(((JLabel) read("lblCanLamSangLayMauBenhPhamDuoiTrangThai")).getText().contains("Lỗi đọc giả lập"));
        });
    }

    @Test void changingTheDateModeStartsANewRequestAndKeepsTheSelectedOrder() throws Exception {
        var modes = new CopyOnWriteArrayList<Integer>();
        create((from, to, mode) -> { modes.add(mode); return List.of(order(1), order(2)); });
        edt(screen::refreshData); waitForLoad();
        edt(() -> {
            ((JTable) read("tblCanLamSangLayMauBenhPhamHangDoi")).setRowSelectionInterval(1, 1);
            ((JComboBox<?>) read("cmpCanLamSangLayMauBenhPhamNgayLoai")).setSelectedIndex(2);
        });
        waitForLoad();
        edt(() -> { assertEquals(List.of(0, 2), modes); assertEquals(2, selected().idChiDinh()); });
    }

    private void create(ReadOrders reader) throws Exception {
        var repository = (IXetNghiemRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{IXetNghiemRepository.class}, (p, m, a) -> {
                    if (m.getName().equals("getDanhSachPhieuXetNghiem"))
                        return reader.read((LocalDate) a[1], (LocalDate) a[2], (int) a[3]);
                    throw new AssertionError("Unexpected operation: " + m.getName());
                });
        edt(() -> screen = new LayMauBenhPhamManHinh(CanLamSangCompositionRoot.createDefault(), new XetNghiemHandler(repository)));
    }
    private void waitForLoad() throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        var running = new AtomicBoolean(true);
        while (running.get() && System.nanoTime() < deadline) {
            edt(() -> running.set(read("tacVuTaiPhieu") != null));
            if (running.get()) Thread.sleep(20);
        }
        assertFalse(running.get(), "Worker did not finish");
    }
    private static void waitIgnoringInterrupt(CountDownLatch release) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (release.getCount() > 0 && System.nanoTime() < deadline) {
            try { if (release.await(50, TimeUnit.MILLISECONDS)) return; }
            catch (InterruptedException ignored) { }
        }
        if (release.getCount() > 0) throw new AssertionError("Test reader timed out");
    }
    private DefaultTableModel queue() { return (DefaultTableModel) read("moHinhHangDoiThanhVien"); }
    private PhieuXetNghiem selected() { return (PhieuXetNghiem) read("daChonChiDinh"); }
    private Object read(String field) {
        try { var f = LayMauBenhPhamManHinh.class.getDeclaredField(field); f.setAccessible(true); return f.get(screen); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void edt(Runnable task) throws Exception { SwingUtilities.invokeAndWait(task); }
    private static PhieuXetNghiem order(int id) {
        return new PhieuXetNghiem(id, 1, "XN" + id, "H" + id, id, "BN" + id, "Bệnh nhân giả lập " + id,
                LocalDate.of(2000, 1, 1), "M", "", "THU_PHI", "", 0, null, "NGOAI_TRU", "Khoa giả lập",
                "Phòng giả lập", "", "Xét nghiệm", BigDecimal.ONE, "Máu", "", "CHO_THUC_HIEN",
                MOI.atTime(8, 0), null, null, "", "", "", "");
    }
    @FunctionalInterface private interface ReadOrders { List<PhieuXetNghiem> read(LocalDate from, LocalDate to, int mode); }
}
