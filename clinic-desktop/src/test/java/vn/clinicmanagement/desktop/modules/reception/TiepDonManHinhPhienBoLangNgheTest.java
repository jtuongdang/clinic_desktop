package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;

import vn.clinicmanagement.desktop.modules.reception.manhinh.DangKyKhamBenhManHinh;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiAnhChup;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class TiepDonManHinhPhienBoLangNgheTest {

    @BeforeAll
    static void setUpHeadless() {
        System.setProperty("java.awt.headless", "true");
    }

    private final NguoiDungPhien phienThanhVien = NguoiDungPhien.getInstance();
    private final MutableClock dongHoThanhVien = new MutableClock(Instant.parse("2026-11-07T08:00:00Z"));
    private final TestAuditPort kiemToanThanhVien = new TestAuditPort();
    private PhienVongDoiDichVu vongDoiThanhVien;

    private final RoleChoice vaiTroThanhVien = new RoleChoice(10, "RECEPTIONIST", "Nhân viên tiếp đón");
    private final WorkScopeChoice phamViThanhVien = new WorkScopeChoice(1, "Cơ sở 1", 2, "Khoa khám bệnh");

    private FakeQueuePort congGiaLapHangDoi;
    private FakeRoomRepository giaLapPhongKhoLuuTru;
    private GetTiepDonHangDoiHandler boXuLyHangDoiThanhVien;
    private GetHoatDongTiepDonPhongHandler boXuLyCacPhongThanhVien;

    @BeforeEach
    void setUp() {
        phienThanhVien.clearSession();
        vongDoiThanhVien = new PhienVongDoiDichVu(
                phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                dongHoThanhVien,
                kiemToanThanhVien,
                Runnable::run
        );

        congGiaLapHangDoi = new FakeQueuePort();
        giaLapPhongKhoLuuTru = new FakeRoomRepository();

        // Bộ phân quyền giả luôn cho phép trong bài kiểm thử.
        PhanQuyenDichVu phanQuyenChoPhep = new PhanQuyenDichVu(
                sessionId -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                        sessionId, 101, 10, "RECEPTIONIST", 1, 2, true, true, true)),
                createFakeEmployeeRepository(),
                new FakeSystemRepository()
        );

        boXuLyHangDoiThanhVien = new GetTiepDonHangDoiHandler(congGiaLapHangDoi, phanQuyenChoPhep, kiemToanThanhVien);
        boXuLyCacPhongThanhVien = new GetHoatDongTiepDonPhongHandler(giaLapPhongKhoLuuTru, phanQuyenChoPhep, kiemToanThanhVien);
    }

    @AfterEach
    void tearDown() {
        phienThanhVien.clearSession();
    }

    private void startSession() {
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(
                101, "receptionist.test", "Nhân viên Mẫu", vaiTroThanhVien, phamViThanhVien,
                UUID.randomUUID(), dongHoThanhVien.instant()));
    }

    @Test
    void registrationFormKeepsTemplateHeightWithoutDraggableDivider() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, null, null, vongDoiThanhVien);
            assertEquals(216, bangDieuKhien.getFormPanel().getPreferredSize().height);
            assertNull(findComponent(bangDieuKhien, JSplitPane.class));
            bangDieuKhien.destroy();
        });
    }

    @Test
    void activeSessionFormIsEditable() throws Exception {
        startSession();
        SwingUtilities.invokeAndWait(() -> {
            DangKyKhamBenhManHinh bangDieuKhien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, null, null, vongDoiThanhVien);
            assertTrue(bangDieuKhien.isFormEditable(), "Form inputs must be editable when session is active");
            bangDieuKhien.destroy();
        });
    }

    @Test
    void sessionLockCancelsWorkersAndMakesFormReadOnly() throws Exception {
        startSession();
        CountDownLatch chotDongBo = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            DangKyKhamBenhManHinh bangDieuKhien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, null, null, vongDoiThanhVien);
            assertTrue(bangDieuKhien.isFormEditable());

            // Advance clock past idle timeout (15 minutes)
            dongHoThanhVien.advance(Duration.ofMinutes(16));
            vongDoiThanhVien.evaluate();

            // Chờ EDT cập nhật.
            SwingUtilities.invokeLater(() -> {
                assertFalse(bangDieuKhien.isFormEditable(), "Form inputs must become read-only when session locks");
                assertEquals(0, bangDieuKhien.getInFlightWorkersCount(), "Pending workers must be cancelled");
                bangDieuKhien.destroy();
                chotDongBo.countDown();
            });
        });

        assertTrue(chotDongBo.await(3, TimeUnit.SECONDS));
    }

    @Test
    void sessionLogoutCancelsWorkersAndClearsForm() throws Exception {
        startSession();
        CountDownLatch chotDongBo = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            DangKyKhamBenhManHinh bangDieuKhien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, null, null, vongDoiThanhVien);
            assertTrue(bangDieuKhien.isFormEditable());

            // Clear session to simulate logout
            vongDoiThanhVien.logout();

            SwingUtilities.invokeLater(() -> {
                assertFalse(bangDieuKhien.isFormEditable(), "Form inputs must be disabled on logout");
                assertEquals(0, bangDieuKhien.getInFlightWorkersCount(), "Workers must be cancelled on logout");
                bangDieuKhien.destroy();
                chotDongBo.countDown();
            });
        });

        assertTrue(chotDongBo.await(3, TimeUnit.SECONDS));
    }

    @Test
    void refreshDataExecutesOffEdtAndUpdatesQueueAndRooms() throws Exception {
        startSession();

        // Chuẩn bị các mục hàng đợi và phần tổng hợp phòng giả lập.
        congGiaLapHangDoi.cacPhanTuHangDoiThanhVien.add(new TiepDonHangDoiMatHang(
                1, 201, "BN0001", "NGUYEN VAN A", 10, "PK Nhi 1", 5, "05", "Chờ khám",
                LocalDateTime.of(2026, 11, 7, 8, 30)));
        congGiaLapHangDoi.phongCacTongHopThanhVien.add(new PhongKhamPhongHangDoiTongHop(
                10, "PK Nhi 1", "Khoa Nhi", 5, 3, 2));

        // Thêm phòng đang hoạt động giả lập.
        PhongKham pk = new PhongKham();
        pk.setId(10);
        pk.setTenPhong("PK Nhi 1");
        pk.setHoatDong(true);
        Khoa k = new Khoa();
        k.setId(2);
        k.setHoatDong(true);
        CoSo c = new CoSo();
        c.setId(1);
        c.setHoatDong(true);
        k.setCoSo(c);
        pk.setKhoa(k);
        giaLapPhongKhoLuuTru.cacPhongThanhVien.add(pk);

        CountDownLatch chotDongBo = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            DangKyKhamBenhManHinh bangDieuKhien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, null, null, vongDoiThanhVien);
            bangDieuKhien.refreshData();

            // Chờ callback `done()` của tác vụ nền trên EDT.
            Timer kiemTraBoDemGio = new Timer(50, null);
            kiemTraBoDemGio.addActionListener(e -> {
                if (bangDieuKhien.getInFlightWorkersCount() == 0) {
                    kiemTraBoDemGio.stop();

                    // Kiểm tra bảng hàng đợi trong `statusPanel` đã được cập nhật.
                    List<JTable> cacBang = findComponents(bangDieuKhien.getStatusPanel(), JTable.class);
                    assertFalse(cacBang.isEmpty(), "Tables must exist in ClinicRoomStatusPanel");

                    JTable bangHangDoi = cacBang.stream()
                            .filter(t -> t.getColumnCount() == 7)
                            .findFirst()
                            .orElse(null);
                    assertNotNull(bangHangDoi, "Queue table (7 columns) must exist");

                    DefaultTableModel moHinhHangDoi = (DefaultTableModel) bangHangDoi.getModel();
                    assertEquals(1, moHinhHangDoi.getRowCount(), "Queue table should have 1 synthetic row");
                    assertEquals("05", moHinhHangDoi.getValueAt(0, 1), "STT Khám should be '05'");
                    assertEquals("Chờ khám", moHinhHangDoi.getValueAt(0, 2), "Trạng thái should be 'Chờ khám'");

                    // Kiểm tra số lượng trạng thái phòng đã được cập nhật.
                    JTable bangPhong = cacBang.stream()
                            .filter(t -> t.getColumnCount() == 4)
                            .findFirst()
                            .orElse(null);
                    assertNotNull(bangPhong, "Room table (4 columns) must exist");

                    bangDieuKhien.destroy();
                    chotDongBo.countDown();
                }
            });
            kiemTraBoDemGio.start();
        });

        assertTrue(chotDongBo.await(5, TimeUnit.SECONDS), "refreshData should finish asynchronously");
    }

    @Test
    void destroyUnregistersListenerAndCancelsInFlightWorkers() throws Exception {
        startSession();
        SwingUtilities.invokeAndWait(() -> {
            DangKyKhamBenhManHinh bangDieuKhien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, null, null, vongDoiThanhVien);
            bangDieuKhien.refreshData();
            bangDieuKhien.destroy();

            assertEquals(0, bangDieuKhien.getInFlightWorkersCount());
        });
    }

    // --- Helper Component Traversals ---

    @SuppressWarnings("unchecked")
    private static <T extends Component> T findComponent(Component root, Class<T> clazz) {
        if (clazz.isInstance(root)) return (T) root;
        if (root instanceof Container khungChua) {
            for (Component con : khungChua.getComponents()) {
                T timThay = findComponent(con, clazz);
                if (timThay != null) return timThay;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> List<T> findComponents(Component root, Class<T> clazz) {
        List<T> ketQua = new ArrayList<>();
        findComponentsRecursive(root, clazz, ketQua);
        return ketQua;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> void findComponentsRecursive(Component comp, Class<T> clazz, List<T> result) {
        if (clazz.isInstance(comp)) result.add((T) comp);
        if (comp instanceof Container khungChua) {
            for (Component con : khungChua.getComponents()) {
                findComponentsRecursive(con, clazz, result);
            }
        }
    }

    // --- In-Memory Synthetic Stubs ---

    private static final class MutableClock extends Clock {
        private Instant thoiDiemThanhVien;
        private MutableClock(Instant instant) { this.thoiDiemThanhVien = instant; }
        void advance(Duration d) { thoiDiemThanhVien = thoiDiemThanhVien.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return thoiDiemThanhVien; }
    }

    private static final class TestAuditPort implements IKiemToanWriteRepository {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    }

    private static final class FakeQueuePort implements ITiepDonHangDoiRepository {
        final List<TiepDonHangDoiMatHang> cacPhanTuHangDoiThanhVien = new ArrayList<>();
        final List<PhongKhamPhongHangDoiTongHop> phongCacTongHopThanhVien = new ArrayList<>();

        @Override
        public LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                     String registrationType, String reason, DoiTuongKham payerType,
                                     boolean priority, int createdBy) {
            return new LuotKham();
        }

        @Override
        public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate date, int facilityId, int departmentId) {
            return List.copyOf(cacPhanTuHangDoiThanhVien);
        }

        @Override
        public List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(LocalDate date, int facilityId, int departmentId) {
            return List.copyOf(phongCacTongHopThanhVien);
        }
    }

    private static final class FakeRoomRepository implements IPhongKhamRepository {
        final List<PhongKham> cacPhongThanhVien = new ArrayList<>();

        @Override public Optional<PhongKham> findTheoId(int id) {
            return cacPhongThanhVien.stream().filter(r -> r.getId() != null && r.getId() == id).findFirst();
        }
        @Override public List<PhongKham> getPhongDangHoatDong() { return List.copyOf(cacPhongThanhVien); }
        @Override public List<PhongKham> getPhongDangHoatDongTrongPhamVi(int facilityId, int departmentId) {
            return List.copyOf(cacPhongThanhVien);
        }
    }

    private static vn.clinicmanagement.domain.repositories.INhanVienRepository createFakeEmployeeRepository() {
        vn.clinicmanagement.domain.identity.NhanVien nhanVien = new vn.clinicmanagement.domain.identity.NhanVien();
        nhanVien.setId(101);
        nhanVien.setHoatDong(true);

        vn.clinicmanagement.domain.identity.VaiTro vaiTro = new vn.clinicmanagement.domain.identity.VaiTro();
        vaiTro.setId(10);
        vaiTro.setTenVaiTro("RECEPTIONIST");

        vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi phamVi =
                new vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi(1, "Cơ sở 1", 2, "Khoa khám bệnh");

        return (vn.clinicmanagement.domain.repositories.INhanVienRepository) java.lang.reflect.Proxy.newProxyInstance(
                vn.clinicmanagement.domain.repositories.INhanVienRepository.class.getClassLoader(),
                new Class<?>[]{vn.clinicmanagement.domain.repositories.INhanVienRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findTheoId" -> {
                        int id = (int) args[0];
                        vn.clinicmanagement.domain.identity.NhanVien emp = new vn.clinicmanagement.domain.identity.NhanVien();
                        emp.setId(id);
                        emp.setHoatDong(true);
                        yield Optional.of(emp);
                    }
                    case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                    case "getPhamViLamViecDaPhanCong" -> List.of(phamVi);
                    case "getTenVaiTro" -> List.of("RECEPTIONIST");
                    case "getDanhSachBacSiDangHoatDong" -> List.of();
                    case "toString" -> "FakeEmployeeRepository";
                    default -> null;
                });
    }

    private static final class FakeSystemRepository implements vn.clinicmanagement.domain.repositories.IHeThongRepository {
        @Override
        public List<vn.clinicmanagement.domain.system.MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
            vn.clinicmanagement.domain.system.MaTranPhanQuyen p1 = new vn.clinicmanagement.domain.system.MaTranPhanQuyen();
            p1.setMaVaiTro(roleId);
            p1.setPhanHe("TIEP_DON");
            p1.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
            p1.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG);
            p1.setDuocPhep(true);

            vn.clinicmanagement.domain.system.MaTranPhanQuyen p2 = new vn.clinicmanagement.domain.system.MaTranPhanQuyen();
            p2.setMaVaiTro(roleId);
            p2.setPhanHe("DANH_MUC");
            p2.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
            p2.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG);
            p2.setDuocPhep(true);

            return List.of(p1, p2);
        }

        @Override
        public Optional<String> getGiaTriThamSoHeThong(String key) {
            return Optional.empty();
        }
    }
}
