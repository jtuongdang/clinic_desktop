package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.handler.XetNghiemHandler;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.desktop.modules.paraclinical.components.XetNghiemKetQuaBoCuc;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemDuLieuNguon;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.service.*;
import javax.swing.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(PhanQuyenGiaoDienExtension.class)
class XetNghiemTaiDuLieuTest {
    private XetNghiemManHinh screen;
    private XetNghiemKetQuaBoCuc ui;
    private final AtomicInteger detailReads = new AtomicInteger(), settingsReads = new AtomicInteger();
    private IntFunction<List<ChiTietKetQuaXetNghiem>> results = id -> List.of(detail(id));
    private Supplier<List<IXetNghiemRepository.LichSuKetQuaDong>> history = List::of;
    private static final LocalDate OLD = LocalDate.of(2026, 12, 19), NEW = OLD.plusDays(1);

    @BeforeEach void login() { PhienThuNganKiemThu.login("LAB_TECH"); }
    @AfterEach void cleanup() throws Exception { if (screen != null) edt(screen::onHide); }

    @Test void filteringTheSameOrderKeepsDraftTextAndDoesNotReloadDetails() throws Exception {
        create((from, to, mode) -> List.of(order(1), order(2)));
        edt(screen::refreshData); waitLoaded();
        assertEquals(1, detailReads.get()); assertEquals(1, settingsReads.get());
        edt(() -> {
            ui.txtCanLamSangXetNghiemKetQuaKetLuan.setText("Kết luận đang nhập");
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("Bệnh nhân 1");
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("");
            assertEquals("Kết luận đang nhập", ui.txtCanLamSangXetNghiemKetQuaKetLuan.getText());
        });
        assertEquals(1, detailReads.get()); assertEquals(1, settingsReads.get());
        edt(screen::refreshData); waitLoaded();
        assertEquals(2, detailReads.get()); assertEquals(2, settingsReads.get());
    }

    @Test void filteringDuringReloadDoesNotStartReadsForTheOldQueue() throws Exception {
        var requests = new AtomicInteger();
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        create((from, to, mode) -> {
            if (requests.incrementAndGet() > 1) { entered.countDown(); waitIgnoringInterrupt(release); }
            return List.of(order(1));
        });
        try {
            edt(screen::refreshData); waitLoaded(); assertEquals(1, detailReads.get());
            edt(screen::refreshData); assertTrue(entered.await(2, TimeUnit.SECONDS));
            edt(() -> ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("Bệnh nhân 1"));
            assertEquals(1, detailReads.get());
            release.countDown(); waitLoaded(); assertEquals(2, detailReads.get());
        } finally { release.countDown(); }
    }

    @Test void newDateReplacesTheRunningRequestAndRejectsItsLateRows() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1); var finished = new CountDownLatch(1);
        create((from, to, mode) -> {
            if (from.equals(OLD)) { entered.countDown(); try { waitIgnoringInterrupt(release); return List.of(order(1)); } finally { finished.countDown(); } }
            return List.of(order(2));
        });
        try {
            edt(() -> screen.datXetNghiemKhoangNgay(OLD, OLD)); assertTrue(entered.await(2, TimeUnit.SECONDS));
            edt(() -> screen.datXetNghiemKhoangNgay(NEW, NEW)); waitLoaded();
            edt(() -> assertEquals(2, selected().idChiDinh()));
            release.countDown(); assertTrue(finished.await(2, TimeUnit.SECONDS));
            edt(() -> assertEquals(2, selected().idChiDinh()));
        } finally { release.countDown(); }
    }

    @Test void lateDetailsFromAnotherOrderCannotEnableSavingOrReplaceResults() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1); var finished = new CountDownLatch(1);
        results = id -> {
            if (id == 1) { entered.countDown(); try { waitIgnoringInterrupt(release); } finally { finished.countDown(); } }
            return List.of(detail(id));
        };
        create((from, to, mode) -> List.of(order(1), order(2)));
        try {
            edt(screen::refreshData); assertTrue(entered.await(2, TimeUnit.SECONDS));
            edt(() -> ui.tblCanLamSangXetNghiemKetQuaHangDoi.setRowSelectionInterval(1, 1)); waitLoaded();
            edt(() -> { assertEquals(2, selected().idChiDinh()); assertEquals("KQ-2", loadedValue(2)); });
            release.countDown(); assertTrue(finished.await(2, TimeUnit.SECONDS));
            edt(() -> { assertEquals("KQ-2", loadedValue(2)); assertTrue(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled()); });
        } finally { release.countDown(); }
    }

    @Test void historyLoadsOutsideTheUiThreadAndIsCancelledWhenSelectionChanges() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1); var finished = new CountDownLatch(1);
        var ranOnEdt = new AtomicBoolean(true);
        history = () -> {
            ranOnEdt.set(SwingUtilities.isEventDispatchThread()); entered.countDown();
            try { waitIgnoringInterrupt(release); return List.of(); } finally { finished.countDown(); }
        };
        create((from, to, mode) -> List.of(order(1), order(2)));
        try {
            edt(screen::refreshData); waitLoaded();
            edt(() -> ui.btnCanLamSangXetNghiemKetQuaLichSu.doClick());
            assertTrue(entered.await(2, TimeUnit.SECONDS)); assertFalse(ranOnEdt.get());
            edt(() -> ui.tblCanLamSangXetNghiemKetQuaHangDoi.setRowSelectionInterval(1, 1)); waitLoaded();
            release.countDown(); assertTrue(finished.await(2, TimeUnit.SECONDS));
            edt(() -> { assertNull(read("boTaiLichSu")); assertEquals(2, selected().idChiDinh()); });
        } finally { release.countDown(); }
    }

    @Test void failedDetailsKeepSaveAndApprovalDisabled() throws Exception {
        results = id -> { throw new IllegalStateException("Synthetic read failure"); };
        create((from, to, mode) -> List.of(order(1)));
        edt(screen::refreshData); waitUntil(() -> read("boTai") == null && read("chiTietBoTai") == null);
        edt(() -> {
            assertFalse((boolean) read("cacChiTietDaTai"));
            assertFalse(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled());
            assertFalse(ui.btnCanLamSangXetNghiemKetQuaDuyetKetQua.isEnabled());
            assertTrue(ui.lblCanLamSangXetNghiemKetQuaPhanHoi.getText().contains("Không tải được chi tiết"));
        });
    }

    @Test void hidingTheScreenRejectsAQueueResponseThatFinishesLater() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1); var finished = new CountDownLatch(1);
        create((from, to, mode) -> { entered.countDown(); try { waitIgnoringInterrupt(release); return List.of(order(1)); } finally { finished.countDown(); } });
        try {
            edt(screen::refreshData); assertTrue(entered.await(2, TimeUnit.SECONDS)); edt(screen::onHide);
            release.countDown(); assertTrue(finished.await(2, TimeUnit.SECONDS));
            edt(() -> { assertEquals(0, ui.moHinhHangDoiThanhVien.getRowCount()); assertNull(read("boTai")); });
        } finally { release.countDown(); }
    }

    private void create(ReadQueue queue) throws Exception {
        var serviceRepo = (IChiDinhDichVuRepository) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{IChiDinhDichVuRepository.class}, (p, m, a) -> switch (m.getName()) {
            case "getKetQuaTheoChiDinh" -> { detailReads.incrementAndGet(); yield results.apply((int) a[0]); }
            case "getCauHinhThucHienDichVu" -> { settingsReads.incrementAndGet(); yield ThietLapThucHienDichVu.MAC_DINH; }
            default -> throw new AssertionError("Unexpected service operation " + m.getName());
        });
        var queueRepo = (IXetNghiemRepository) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{IXetNghiemRepository.class}, (p, m, a) -> switch (m.getName()) {
            case "getMauDaThuChoXetNghiem" -> queue.read((LocalDate) a[1], (LocalDate) a[2], (int) a[3]);
            case "getLichSuXetNghiemBenhNhan" -> history.get();
            default -> throw new AssertionError("Unexpected queue operation " + m.getName());
        });
        edt(() -> {
            var defaults = CanLamSangCompositionRoot.createDefault();
            var services = new CanLamSangCompositionRoot.Services(defaults.recordResult(), defaults.getServices(), defaults.orderService(), defaults.cancelOrder(), serviceRepo);
            screen = new XetNghiemManHinh(services, XetNghiemDuLieuNguon.repository(), new XetNghiemHandler(queueRepo));
            ui = (XetNghiemKetQuaBoCuc) read("giaoDien");
        });
    }
    private void waitLoaded() throws Exception { waitUntil(() -> read("boTai") == null && read("chiTietBoTai") == null && (boolean) read("cacChiTietDaTai")); }
    private void waitUntil(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4); var done = new AtomicBoolean();
        while (!done.get() && System.nanoTime() < deadline) { edt(() -> done.set(condition.getAsBoolean())); if (!done.get()) Thread.sleep(20); }
        assertTrue(done.get(), "Background load did not finish");
    }
    @SuppressWarnings("unchecked") private String loadedValue(int id) {
        var values = (java.util.Map<Integer, List<ChiTietKetQuaXetNghiem>>) read("cacChiTietDaTaiKetQua"); return values.get(id).get(0).getGiaTri();
    }
    private PhieuXetNghiem selected() { return (PhieuXetNghiem) read("daChonThanhVien"); }
    private Object read(String field) {
        try { var f = XetNghiemManHinh.class.getDeclaredField(field); f.setAccessible(true); return f.get(screen); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void edt(Runnable action) throws Exception { SwingUtilities.invokeAndWait(action); }
    private static void waitIgnoringInterrupt(CountDownLatch release) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (release.getCount() > 0 && System.nanoTime() < deadline) { try { if (release.await(50, TimeUnit.MILLISECONDS)) return; } catch (InterruptedException ignored) { } }
        if (release.getCount() > 0) throw new AssertionError("Test reader timed out");
    }
    private static ChiTietKetQuaXetNghiem detail(int id) {
        var row = new ChiTietKetQuaXetNghiem(); row.setId(id); row.setMaChiDinhDichVu(id);
        row.setTenChiSo("Chỉ số giả lập"); row.setGiaTri("KQ-" + id); row.setDonViDo(""); row.setKhoangThamChieu(""); row.setDanhGia(""); return row;
    }
    private static PhieuXetNghiem order(int id) {
        return new PhieuXetNghiem(id, 1, "XN" + id, "H" + id, id, "BN" + id, "Bệnh nhân " + id,
                LocalDate.of(2000, 1, 1), "M", "", "THU_PHI", "", 0, null, "NGOAI_TRU", "Khoa giả lập", "Phòng giả lập", "", "Xét nghiệm giả lập",
                BigDecimal.ONE, "Máu", "", "DANG_THUC_HIEN", NEW.atTime(8, 0), null, null, "", "", "", "");
    }
    @FunctionalInterface private interface ReadQueue { List<PhieuXetNghiem> read(LocalDate from, LocalDate to, int mode); }
}
