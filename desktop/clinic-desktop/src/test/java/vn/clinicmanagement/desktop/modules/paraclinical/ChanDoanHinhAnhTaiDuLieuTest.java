package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler;
import vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong;
import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension;
import javax.swing.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(PhanQuyenGiaoDienExtension.class)
class ChanDoanHinhAnhTaiDuLieuTest {
    private ChanDoanHinhAnhVaThamDoManHinh screen;

    @AfterEach void close() throws Exception { if (screen != null) edt(screen::onHide); }

    @Test void filteringUsesLoadedRowsAndDateModeReloads() throws Exception {
        var calls = new AtomicInteger(); var modes = new CopyOnWriteArrayList<Boolean>();
        create((facility, scope, from, to, release, patient) -> {
            calls.incrementAndGet(); modes.add(release); return List.of(row(1), row(2));
        });
        loaded(); assertEquals(1, calls.get());
        edt(() -> {
            screen.getTxtSearch().setText("Bệnh nhân 2");
            assertEquals(1, screen.getTableModel().getRowCount());
            screen.getTxtSearch().setText("");
            assertEquals(2, screen.getTableModel().getRowCount());
            ((JComboBox<?>) field("cmpCanLamSangChanDoanHinhAnhLoaiNgay")).setSelectedIndex(1);
        });
        loaded(); assertEquals(List.of(false, true), modes);
    }

    @Test void filteringTheSelectedOrderKeepsUnsavedText() throws Exception {
        var calls = new AtomicInteger();
        create((facility, scope, from, to, release, patient) -> {
            calls.incrementAndGet(); return List.of(row(1), row(2));
        });
        loaded();
        edt(() -> {
            var description = (JTextArea) field("txaCanLamSangChanDoanHinhAnhTongHop");
            description.setText("Mô tả đang nhập");
            screen.getTxtSearch().setText("Bệnh nhân 1");
            screen.getTxtSearch().setText("");
            assertEquals("Mô tả đang nhập", description.getText());
        });
        assertEquals(1, calls.get());
    }

    @Test void refreshFollowsOrderAcrossPages() throws Exception {
        var calls = new AtomicInteger();
        create((facility, scope, from, to, release, patient) -> {
            if (calls.incrementAndGet() == 1) return List.of(row(1), row(2));
            var rows = new ArrayList<Dong>();
            for (int i = 3; i <= 55; i++) rows.add(row(i));
            rows.add(row(2));
            return rows;
        });
        loaded();
        edt(() -> {
            screen.getTable().setRowSelectionInterval(1, 1);
            screen.refreshData();
        });
        loaded();
        edt(() -> assertEquals("CLS-2", screen.getTable().getValueAt(screen.getTable().getSelectedRow(), 0)));
    }

    @Test void laterRequestWinsEvenWhenOldReadIgnoresCancellation() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        var ended = new CountDownLatch(1);
        create((facility, scope, from, to, resultDate, patient) -> {
            if (!resultDate) {
                entered.countDown();
                try { while (true) try { release.await(); break; } catch (InterruptedException ignored) {} }
                finally { ended.countDown(); }
                return List.of(row(1));
            }
            return List.of(row(2));
        });
        try {
            assertTrue(entered.await(3, TimeUnit.SECONDS));
            edt(() -> ((JComboBox<?>) field("cmpCanLamSangChanDoanHinhAnhLoaiNgay")).setSelectedIndex(1));
            loaded(); edt(() -> assertEquals("CLS-2", screen.getTableModel().getValueAt(0, 0)));
            release.countDown(); assertTrue(ended.await(3, TimeUnit.SECONDS));
            edt(() -> assertEquals("CLS-2", screen.getTableModel().getValueAt(0, 0)));
        } finally { release.countDown(); }
    }

    @Test void historyReadsInBackgroundAndIsDiscardedOnSelectionChange() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        var background = new AtomicBoolean(); var ended = new CountDownLatch(1);
        create((facility, scope, from, to, resultDate, patient) -> {
            if (patient != null) {
                background.set(!SwingUtilities.isEventDispatchThread()); entered.countDown();
                try { while (true) try { release.await(); break; } catch (InterruptedException ignored) {} }
                finally { ended.countDown(); }
            }
            return List.of(row(1), row(2));
        });
        try {
            loaded();
            edt(() -> ((JButton) field("btnCanLamSangChanDoanHinhAnhLichSu")).doClick());
            assertTrue(entered.await(3, TimeUnit.SECONDS)); assertTrue(background.get());
            edt(() -> screen.getTable().setRowSelectionInterval(1, 1));
            release.countDown(); assertTrue(ended.await(3, TimeUnit.SECONDS));
            edt(() -> assertNull(field("tacVuLichSu")));
        } finally { release.countDown(); }
    }

    private void create(IDanhSachChanDoanHinhAnhRepository repo) throws Exception {
        edt(() -> screen = new ChanDoanHinhAnhVaThamDoManHinh(CanLamSangCompositionRoot.createDefault(),
                PhanQuyenDesktop.gan(new DanhSachChanDoanHinhAnhHandler(repo))));
    }
    private static Dong row(int id) {
        var date = LocalDate.now().atTime(9, 0);
        return new Dong(new ChiDinhChanDoanHinhAnhDongRecord(id, "Bệnh nhân " + id, "Dịch vụ", "Bác sĩ",
                "CHO_THUC_HIEN", false, null, null),
                new ThongTinChanDoanHinhAnhRecord("BN" + id, null, null, null, null, null, null, null,
                        date, null, date, null, null, null, null, null, null));
    }
    private Object field(String name) throws Exception {
        var f = ChanDoanHinhAnhVaThamDoManHinh.class.getDeclaredField(name); f.setAccessible(true); return f.get(screen);
    }
    private void loaded() throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < end) {
            var loaded = new AtomicBoolean();
            edt(() -> loaded.set(field("tacVuTai") == null && screen.getTableModel().getRowCount() > 0));
            if (loaded.get()) return;
            Thread.sleep(20);
        }
        fail("Queue did not load");
    }
    private interface Work { void run() throws Exception; }
    private static void edt(Work work) throws Exception {
        var error = new AtomicReference<Throwable>();
        SwingUtilities.invokeAndWait(() -> { try { work.run(); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError(error.get());
    }
}
