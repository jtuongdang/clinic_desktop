package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.interfaces.ICauHinhThamSoLuongRepository;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.desktop.modules.hr.NhanSuCompositionRoot;
import vn.clinicmanagement.domain.repositories.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class HeThongThamSoLuongViewTest {
    private final AtomicInteger cacTacVuNenThanhVien = new AtomicInteger();
    private final AtomicReference<CauHinhThamSoLuongDieuKhien.LoadState> trangThaiThanhVien = new AtomicReference<>();
    private final AtomicInteger cacLanGhi = new AtomicInteger();
    private JTable bangThanhVien;
    private CauHinhThamSoLuongDieuKhien khungHienThiThanhVien;

    private static <T> T proxy(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (p, method, args) -> { throw new AssertionError("Unexpected call: " + method.getName()); }));
    }

    private NhanSuCompositionRoot.Services services(Supplier<List<CauHinhThamSoLuongDTO>> loader) {
        var khoLuuTru = new ICauHinhThamSoLuongRepository() {
            public List<CauHinhThamSoLuongDTO> getDanhSachThamSoLuong() { return loader.get(); }
            public KetQua<Integer> saveThamSoLuong(CauHinhThamSoLuongDTO p, int actor) { cacLanGhi.incrementAndGet(); return KetQua.success(p.id()); }
            public KetQua<Integer> deleteThamSoLuong(int id, int actor) { throw new AssertionError("Unexpected delete"); }
        };
        var auth = PhanQuyenDesktopFixture.dichVu();
        var giaoDich = new ITransactionBoundary() {
            public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> action) { return action.get(); }
        };
        var boXuLy = new CauHinhThamSoLuongHandler(khoLuuTru, auth, proxy(IKiemToanWriteRepository.class), giaoDich);
        return new NhanSuCompositionRoot.Services(null, null, null, proxy(INhanSuRepository.class), null, boXuLy);
    }

    private static CauHinhThamSoLuongDTO policy(int id) {
        return new CauHinhThamSoLuongDTO(id, null, "Tất cả vai trò " + id, null, "Tất cả khoa",
                new BigDecimal("30000"), new BigDecimal("26"), new BigDecimal("208"), new BigDecimal("1.50"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.0875"), true);
    }

    private void open(Supplier<NhanSuCompositionRoot.Services> factory) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            bangThanhVien = new JTable();
            khungHienThiThanhVien = new CauHinhThamSoLuongDieuKhien(new JPanel(), bangThanhVien, bangThanhVien.getTableHeader(), cacTacVuNenThanhVien,
                    (model, sorter) -> {}, trangThaiThanhVien::set, factory);
            khungHienThiThanhVien.loadHeThongCauHinhThamSoLuong();
        });
    }

    private void awaitWorkers() throws Exception {
        long hanChot = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (cacTacVuNenThanhVien.get() != 0 && System.nanoTime() < hanChot) Thread.sleep(10);
        SwingUtilities.invokeAndWait(() -> {});
        assertEquals(0, cacTacVuNenThanhVien.get(), "Load did not finish");
    }

    @Test void loadsDatabaseRowsAndConvertsInsuranceFractionToPercent() throws Exception {
        open(() -> {
            assertFalse(SwingUtilities.isEventDispatchThread(), "Service initialization must not freeze Swing");
            return services(() -> List.of(policy(1)));
        });
        awaitWorkers();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.READY, trangThaiThanhVien.get().status());
            assertEquals(1, bangThanhVien.getRowCount());
            assertEquals("26", bangThanhVien.getValueAt(0, 3));
            assertEquals("8.75", bangThanhVien.getValueAt(0, 8));
            assertEquals(0, bangThanhVien.getSelectedRow());
            assertTrue(bangThanhVien.isEnabled());
            assertTrue(bangThanhVien.isCellEditable(0, 2));
        });
    }

    @Test void reportsConnectionFailureAndRetryReallyQueriesAgain() throws Exception {
        var thatBai = new AtomicBoolean(true);
        open(() -> services(() -> {
            if (thatBai.get()) throw new IllegalStateException("Read failed", new SQLException("Connection unavailable", "08001"));
            return List.of(policy(1));
        }));
        awaitWorkers();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.ERROR, trangThaiThanhVien.get().status());
            assertTrue(trangThaiThanhVien.get().message().contains("Không kết nối được CSDL"));
            assertFalse(bangThanhVien.isEnabled());
            khungHienThiThanhVien.saveHeThongThamSoLuongDaChon();
            assertEquals(0, cacLanGhi.get());
            thatBai.set(false);
            var thuLai = (JButton)khungHienThiThanhVien.getStatusPanel().getComponent(1);
            assertTrue(thuLai.isVisible());
            thuLai.doClick();
        });
        awaitWorkers();
        assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.READY, trangThaiThanhVien.get().status());
    }

    @Test void distinguishesEmptyDatabaseFromLoadError() throws Exception {
        open(() -> services(List::of));
        awaitWorkers();
        assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.EMPTY, trangThaiThanhVien.get().status());
        assertTrue(trangThaiThanhVien.get().message().contains("chưa có cấu hình"));
        SwingUtilities.invokeAndWait(() -> assertTrue(bangThanhVien.isEnabled()));
    }

    @Test void reportsInitializationAndMalformedDataFailures() throws Exception {
        open(() -> { throw new IllegalStateException("Service unavailable"); });
        awaitWorkers();
        assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.ERROR, trangThaiThanhVien.get().status());
        var khongHopLe = new CauHinhThamSoLuongDTO(2, null, "Bad row", null, "Khoa", null,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true);
        open(() -> services(() -> List.of(policy(1), khongHopLe)));
        awaitWorkers();
        assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.ERROR, trangThaiThanhVien.get().status());
        SwingUtilities.invokeAndWait(() -> assertEquals(0, bangThanhVien.getRowCount(), "Never display partial configuration"));
    }

    @Test void newerRefreshWinsOverDelayedOldLoadAndLoadingCannotSave() throws Exception {
        var started = new CountDownLatch(1);
        var giaiPhong = new CountDownLatch(1);
        var cacLanGoi = new AtomicInteger();
        open(() -> services(() -> {
            if (cacLanGoi.incrementAndGet() == 1) {
                started.countDown();
                try { if (!giaiPhong.await(4, TimeUnit.SECONDS)) throw new AssertionError("Timed out"); }
                catch (InterruptedException ex) { throw new RuntimeException(ex); }
                return List.of(policy(1));
            }
            return List.of(policy(2));
        }));
        try {
            assertTrue(started.await(2, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.LOADING, trangThaiThanhVien.get().status());
                assertFalse(bangThanhVien.isEnabled());
                khungHienThiThanhVien.saveHeThongThamSoLuongDaChon();
                assertEquals(0, cacLanGhi.get());
                khungHienThiThanhVien.loadHeThongCauHinhThamSoLuong();
            });
            long hanChot = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (trangThaiThanhVien.get().status() == CauHinhThamSoLuongDieuKhien.LoadStatus.LOADING && System.nanoTime() < hanChot) Thread.sleep(10);
            assertEquals(CauHinhThamSoLuongDieuKhien.LoadStatus.READY, trangThaiThanhVien.get().status());
        } finally { giaiPhong.countDown(); }
        awaitWorkers();
        SwingUtilities.invokeAndWait(() -> assertEquals("Tất cả vai trò 2", bangThanhVien.getValueAt(0, 0)));
    }

    @Test void leavingScreenIgnoresLateResponseAndKeepsOtherTableEnabled() throws Exception {
        var started = new CountDownLatch(1);
        var giaiPhong = new CountDownLatch(1);
        open(() -> services(() -> {
            started.countDown();
            try { giaiPhong.await(4, TimeUnit.SECONDS); } catch (InterruptedException ex) { throw new RuntimeException(ex); }
            return List.of(policy(1));
        }));
        try {
            assertTrue(started.await(2, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                khungHienThiThanhVien.deactivate();
                bangThanhVien.setRowSorter(null);
                bangThanhVien.setModel(new DefaultTableModel(new Object[][]{{"Other screen"}}, new Object[]{"Name"}));
                bangThanhVien.setEnabled(true);
            });
        } finally { giaiPhong.countDown(); }
        awaitWorkers();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("Other screen", bangThanhVien.getValueAt(0, 0));
            assertTrue(bangThanhVien.isEnabled());
            assertFalse(khungHienThiThanhVien.getStatusPanel().isVisible());
        });
    }
}
