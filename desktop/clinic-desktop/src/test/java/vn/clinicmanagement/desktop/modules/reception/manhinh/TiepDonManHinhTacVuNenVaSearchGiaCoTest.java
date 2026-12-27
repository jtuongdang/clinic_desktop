package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.desktop.modules.reception.TiepDonKiemThuDuLieu;

import vn.clinicmanagement.desktop.modules.reception.thongbao.TiepDonManHinhThongBaoChinhSach;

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
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanCoSoRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Kiểm thử không cần giao diện để xác minh việc chặn thao tác theo vòng đời phiên của `ReceptionPanel`,
 * mã tương quan riêng cho từng thao tác được kiểm toán, xử lý lỗi tìm kiếm không trả kết quả một phần
 * và bỏ qua tác vụ nền cũ dựa trên `viewSessionEpoch`.
 */
class TiepDonManHinhTacVuNenVaSearchGiaCoTest {

    private static final int KIEM_THU_MA_CO_SO = 1;
    private static final int KIEM_THU_MA_KHOA = 1;
    private static final int KIEM_THU_MA_NGUOI_DUNG = 101;
    private static final int KIEM_THU_MA_PHONG = 71;
    private static final RoleChoice VAI_TRO = new RoleChoice(10, "RECEPTIONIST", "Tiếp đón mẫu");
    private static final WorkScopeChoice PHAM_VI = new WorkScopeChoice(KIEM_THU_MA_CO_SO, "Cơ sở mẫu", KIEM_THU_MA_KHOA, "Khoa mẫu");

    private final AtomicReference<Instant> kiemThuDongHoThoiDiem = new AtomicReference<>(Instant.parse("2026-11-07T08:00:00Z"));
    private final Clock kiemThuDongHo = new Clock() {
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return kiemThuDongHoThoiDiem.get(); }
    };

    private final NguoiDungPhien phienThanhVien = NguoiDungPhien.getInstance();
    private final UUID maPhienThanhVien = UUID.randomUUID();

    private final AtomicInteger soLuongLuotKhamLanGoi = new AtomicInteger(0);
    private final AtomicInteger soLuongBenhNhanTimKiemLanGoi = new AtomicInteger(0);
    private final AtomicInteger soLuongBenhNhanThemLanGoi = new AtomicInteger(0);
    private final RecordingAuditWritePort congKiemToanThanhVien = new RecordingAuditWritePort();

    private volatile Supplier<List<PhongKham>> cacPhongNhaCungCap;
    private volatile Function<String, List<BenhNhan>> timKiemCachXuLy = s -> Collections.emptyList();

    private ITiepDonHangDoiRepository congHangDoiThanhVien;
    private IPhongKhamRepository cacPhongKhoLuuTru;
    private IBenhNhanRepository benhNhanKhoLuuTruThanhVien;
    private IBenhNhanCoSoRepository benhNhanCoSoKhoLuuTruThanhVien;
    private IBaoHiemRepository baoHiemKhoLuuTruThanhVien;
    private ITransactionBoundary giaoDichRanhGioiThanhVien;
    private PhanQuyenDichVu phanQuyenDichVu;
    private PhienVongDoiDichVu vongDoiThanhVien;

    private GetTiepDonHangDoiHandler boXuLyHangDoiThanhVien;
    private GetHoatDongTiepDonPhongHandler boXuLyCacPhongThanhVien;
    private RegisterBenhNhanHandler boXuLyDangKyBenhNhan;
    private SearchBenhNhanHandler boXuLyTimKiemCacBenhNhan;

    private DangKyKhamBenhManHinh bangDieuKhienThanhVien;
    private PhongKham macDinhPhongThanhVien;

    @BeforeAll
    static void configureHeadlessMode() {
        System.setProperty("java.awt.headless", "true");
    }

    @BeforeEach
    void setUp() throws Exception {
        phienThanhVien.clearSession();
        kiemThuDongHoThoiDiem.set(Instant.parse("2026-11-07T08:00:00Z"));
        soLuongLuotKhamLanGoi.set(0);
        soLuongBenhNhanTimKiemLanGoi.set(0);
        soLuongBenhNhanThemLanGoi.set(0);
        congKiemToanThanhVien.clear();
        timKiemCachXuLy = s -> Collections.emptyList();

        macDinhPhongThanhVien = createRoom(KIEM_THU_MA_PHONG, "Phòng 101 - Khám Tổng Quát");
        cacPhongNhaCungCap = () -> List.of(macDinhPhongThanhVien);

        congHangDoiThanhVien = new ITiepDonHangDoiRepository() {
            @Override
            public LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                          String registrationType, String reason, DoiTuongKham payerType,
                                          boolean priority, int createdBy) {
                soLuongLuotKhamLanGoi.incrementAndGet();
                LuotKham luotKham = new LuotKham();
                luotKham.setId(901);
                luotKham.setSoThuTuDisplay("STT-01");
                return luotKham;
            }

            @Override
            public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate date, int facilityId, int departmentId) {
                return Collections.emptyList();
            }

            @Override
            public List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(LocalDate date, int facilityId, int departmentId) {
                return Collections.emptyList();
            }
        };

        cacPhongKhoLuuTru = new IPhongKhamRepository() {
            @Override
            public Optional<PhongKham> findTheoId(int id) {
                return cacPhongNhaCungCap.get().stream().filter(r -> r.getId() != null && r.getId() == id).findFirst();
            }

            @Override
            public List<PhongKham> getPhongDangHoatDong() {
                return new ArrayList<>(cacPhongNhaCungCap.get());
            }

            @Override
            public List<PhongKham> getPhongDangHoatDongTrongPhamVi(int facilityId, int departmentId) {
                return new ArrayList<>(cacPhongNhaCungCap.get());
            }
        };

        benhNhanKhoLuuTruThanhVien = mockInterface(IBenhNhanRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "findBenhNhanTrongPhamVi", "findBenhNhanTrongCoSo", "findBenhNhanTheoPhanCong" -> {
                soLuongBenhNhanTimKiemLanGoi.incrementAndGet();
                yield timKiemCachXuLy.apply((String) args[0]);
            }
            case "findTheoIdTrongPhamVi" -> Optional.of(createSyntheticPatient((Integer) args[0], "Nguyen Van Test", "0901234567", "001090000001"));
            case "findTheoCCCD", "findTheoCCCDTrongPhamVi", "findTheoSoDienThoai" -> Optional.empty();
            case "findKiem" -> Collections.emptyList();
            case "them" -> {
                soLuongBenhNhanThemLanGoi.incrementAndGet();
                BenhNhan p = (BenhNhan) args[0];
                if (p.getId() == null) p.setId(42);
                yield null;
            }
            case "capNhat" -> null;
            default -> defaultValue(method);
        });

        benhNhanCoSoKhoLuuTruThanhVien = mockInterface(IBenhNhanCoSoRepository.class, (proxy, method, args) ->
                method.getName().equals("ensureLienKetConHieuLuc") ? true : defaultValue(method));

        baoHiemKhoLuuTruThanhVien = mockInterface(IBaoHiemRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "findBaoHiemMoiNhatTheoBenhNhan" -> Optional.empty();
            case "them", "capNhat" -> null;
            default -> defaultValue(method);
        });

        giaoDichRanhGioiThanhVien = new ITransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
                return operation.get();
            }
        };

        vongDoiThanhVien = new PhienVongDoiDichVu(
                phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                kiemThuDongHo,
                congKiemToanThanhVien,
                Runnable::run);

        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(
                KIEM_THU_MA_NGUOI_DUNG, "reception.test", "Nhân viên mẫu",
                VAI_TRO, PHAM_VI, maPhienThanhVien, kiemThuDongHo.instant()));

        phanQuyenDichVu = createSyntheticAuthorization(vongDoiThanhVien);

        // Khởi tạo handler cụ thể, không dùng proxy.
        boXuLyHangDoiThanhVien = new GetTiepDonHangDoiHandler(congHangDoiThanhVien, phanQuyenDichVu, congKiemToanThanhVien);
        boXuLyCacPhongThanhVien = new GetHoatDongTiepDonPhongHandler(cacPhongKhoLuuTru, phanQuyenDichVu, congKiemToanThanhVien);
        boXuLyDangKyBenhNhan = new RegisterBenhNhanHandler(
                benhNhanKhoLuuTruThanhVien, benhNhanCoSoKhoLuuTruThanhVien, baoHiemKhoLuuTruThanhVien, cacPhongKhoLuuTru, congHangDoiThanhVien,
                giaoDichRanhGioiThanhVien, congKiemToanThanhVien, phanQuyenDichVu, TiepDonKiemThuDuLieu.serviceRepository());
        boXuLyTimKiemCacBenhNhan = new SearchBenhNhanHandler(benhNhanKhoLuuTruThanhVien, baoHiemKhoLuuTruThanhVien, phanQuyenDichVu, congKiemToanThanhVien);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, boXuLyDangKyBenhNhan, boXuLyTimKiemCacBenhNhan, vongDoiThanhVien);
            TiepDonKiemThuDuLieu.loadService(bangDieuKhienThanhVien);
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(macDinhPhongThanhVien));
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            if (bangDieuKhienThanhVien != null) {
                SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::destroy);
            }
        } finally {
            phienThanhVien.clearSession();
        }
    }

    // =========================================================================
    // 1. Chặn phiên không hoạt động: `SessionLifecycleService` đang khóa hoặc đã đăng xuất.
    // =========================================================================

    @Test
    void lockedSessionBlocksSaveRegistrationWithSessionExpiredMessageAndDoesNotInvokeHandler() throws Exception {
        selectValidPatientAndRoom();
        congKiemToanThanhVien.clear();

        // Advance clock past 15-minute idle timeout to lock session
        kiemThuDongHoThoiDiem.set(Instant.parse("2026-11-07T08:20:00Z"));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.clearLastMessagesForTest();
            bangDieuKhienThanhVien.saveTiepDonDangKyKhamHoSo();
        });
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals("Phiên làm việc không hợp lệ hoặc đã hết hạn.", bangDieuKhienThanhVien.getLastErrorMessage(),
                "Locked session must block saveRegistration with expired session message");
        assertEquals(0, soLuongLuotKhamLanGoi.get(),
                "RegisterPatientHandler must not be invoked when session is locked");
        assertEquals(0, soLuongBenhNhanThemLanGoi.get(),
                "Patient repository must not be invoked when session is locked");
    }

    @Test
    void lockedSessionBlocksSearchPatientsWithSessionExpiredMessageAndDoesNotInvokeHandler() throws Exception {
        congKiemToanThanhVien.clear();

        // Advance clock past 15-minute idle timeout to lock session
        kiemThuDongHoThoiDiem.set(Instant.parse("2026-11-07T08:20:00Z"));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.clearLastMessagesForTest();
            bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", "001090000001");
        });
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals("Phiên làm việc không hợp lệ hoặc đã hết hạn.", bangDieuKhienThanhVien.getLastErrorMessage(),
                "Locked session must block searchPatients with expired session message");
        assertEquals(0, soLuongBenhNhanTimKiemLanGoi.get(),
                "SearchPatientsHandler must not be invoked when session is locked");
    }

    @Test
    void loggedOutSessionBlocksSaveRegistrationWithSessionExpiredMessageAndDoesNotInvokeHandler() throws Exception {
        selectValidPatientAndRoom();
        congKiemToanThanhVien.clear();

        vongDoiThanhVien.logout();
        assertEquals(PhienVongDoiDichVu.State.LOGGED_OUT, vongDoiThanhVien.evaluate());

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.clearLastMessagesForTest();
            bangDieuKhienThanhVien.saveTiepDonDangKyKhamHoSo();
        });
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals("Phiên làm việc không hợp lệ hoặc đã hết hạn.", bangDieuKhienThanhVien.getLastErrorMessage(),
                "Logged out session must block saveRegistration with expired session message");
        assertEquals(0, soLuongLuotKhamLanGoi.get(),
                "RegisterPatientHandler must not be invoked when session is logged out");
        assertEquals(0, soLuongBenhNhanThemLanGoi.get(),
                "Patient repository must not be invoked when session is logged out");
    }

    @Test
    void loggedOutSessionBlocksSearchPatientsWithSessionExpiredMessageAndDoesNotInvokeHandler() throws Exception {
        congKiemToanThanhVien.clear();

        vongDoiThanhVien.logout();
        assertEquals(PhienVongDoiDichVu.State.LOGGED_OUT, vongDoiThanhVien.evaluate());

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.clearLastMessagesForTest();
            bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", "001090000001");
        });
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals("Phiên làm việc không hợp lệ hoặc đã hết hạn.", bangDieuKhienThanhVien.getLastErrorMessage(),
                "Logged out session must block searchPatients with expired session message");
        assertEquals(0, soLuongBenhNhanTimKiemLanGoi.get(),
                "SearchPatientsHandler must not be invoked when session is logged out");
    }

    // =========================================================================
    // 2. Mã UUID tương quan riêng biệt: `refreshData()` và `timTiepDonDangKyKhamBenhNhan()`.
    // =========================================================================

    @Test
    void refreshDataPassesDistinctCorrelationUuidsToQueueAndRoomsAudits() throws Exception {
        congKiemToanThanhVien.clear();

        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::refreshData);
        waitForWorkers(bangDieuKhienThanhVien);

        HeThongKiemToanNhapLieu hangDoiBanGhi = congKiemToanThanhVien.getEntries().stream()
                .filter(e -> e.maHanhDong() == KiemToanHanhDongMa.PATIENT_VIEW)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected PATIENT_VIEW audit entry from queueHandler"));

        HeThongKiemToanNhapLieu cacPhongBanGhi = congKiemToanThanhVien.getEntries().stream()
                .filter(e -> e.maHanhDong() == KiemToanHanhDongMa.CATALOG_VIEW)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected CATALOG_VIEW audit entry from roomsHandler"));

        assertNotNull(hangDoiBanGhi.maTuongQuan(), "Queue audit entry must have correlationId");
        assertNotNull(cacPhongBanGhi.maTuongQuan(), "Rooms audit entry must have correlationId");
        assertNotEquals(hangDoiBanGhi.maTuongQuan(), cacPhongBanGhi.maTuongQuan(),
                "refreshData() must pass distinct correlation UUIDs to queue and rooms handlers");
    }

    @Test
    void searchPatientsWithPhoneAndCccdPassesDistinctCorrelationUuidsToEachQuery() throws Exception {
        congKiemToanThanhVien.clear();

        SwingUtilities.invokeAndWait(() -> bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", "001090000001"));
        waitForWorkers(bangDieuKhienThanhVien);

        List<HeThongKiemToanNhapLieu> timKiemCacBanGhi = congKiemToanThanhVien.getEntries().stream()
                .filter(e -> e.maHanhDong() == KiemToanHanhDongMa.PATIENT_SEARCH)
                .toList();

        assertEquals(2, timKiemCacBanGhi.size(),
                "searchPatients with phone and CCCD must execute 2 audited searches");

        UUID soDienThoaiLienKet = timKiemCacBanGhi.get(0).maTuongQuan();
        UUID cccdLienKet = timKiemCacBanGhi.get(1).maTuongQuan();

        assertNotNull(soDienThoaiLienKet, "Phone search must have correlationId");
        assertNotNull(cccdLienKet, "CCCD search must have correlationId");
        assertNotEquals(soDienThoaiLienKet, cccdLienKet,
                "timTiepDonDangKyKhamBenhNhan() must pass distinct correlation UUIDs to phone and CCCD queries");
    }

    // =========================================================================
    // 3. Hiển thị lỗi tìm kiếm: lỗi từ `ReceptionPanelMessagePolicy`.
    // =========================================================================

    @Test
    void searchPatientsSurfacesMessagePolicyErrorOnSingleQueryFailure() throws Exception {
        timKiemCachXuLy = keyword -> {
            throw new RuntimeException("Simulated synthetic database connection error");
        };

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.clearLastMessagesForTest();
            bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", "");
        });
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_BENH_NHAN_TIM_KIEM_THAT_BAI, bangDieuKhienThanhVien.getLastErrorMessage(),
                "searchPatients must surface ReceptionPanelMessagePolicy.MSG_PATIENT_SEARCH_FAILED on failure");
        assertNull(bangDieuKhienThanhVien.getLastInfoMessage(),
                "Failure should not display 'Không tìm thấy hồ sơ phù hợp'");
    }

    @Test
    void searchPatientsSurfacesMessagePolicyErrorWithoutPartialResultsWhenSecondQueryFails() throws Exception {
        BenhNhan ketQuaKhop = createSyntheticPatient(51, "Nguyen Van Test", "0901234567", "001090000001");
        timKiemCachXuLy = keyword -> {
            if ("0901234567".equals(keyword)) {
                return List.of(ketQuaKhop);
            }
            throw new RuntimeException("Simulated second query DB error on CCCD");
        };

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.clearLastMessagesForTest();
            bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", "001090000001");
        });
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_BENH_NHAN_TIM_KIEM_THAT_BAI, bangDieuKhienThanhVien.getLastErrorMessage(),
                "Error must be surfaced when the secondary CCCD query fails");
        assertNull(bangDieuKhienThanhVien.getLastInfoMessage(),
                "Failure should not display 'Không tìm thấy hồ sơ phù hợp'");

        SwingUtilities.invokeAndWait(() -> {
            assertNull(TiepDonKiemThuDuLieu.value(bangDieuKhienThanhVien.getFormPanel(), "maBenhNhanThanhVien2"), "Partial results from phone search must not be selected when CCCD query fails");
            assertEquals("", TiepDonKiemThuDuLieu.text(bangDieuKhienThanhVien.getFormPanel(), "txtTiepDonDangKyKhamBenhHoTen"), "Form patient name must remain unpopulated when overall search fails");
        });
    }

    // =========================================================================
    // 4. Stale Worker Guard: viewSessionEpoch suppression on clearForm / onHide
    // =========================================================================

    @Test
    void clearFormIncrementsEpochAndSuppressesInFlightSearchCompletion() throws Exception {
        CountDownLatch timKiemDaBatDau = new CountDownLatch(1);
        CountDownLatch timKiemGiaiPhong = new CountDownLatch(1);
        BenhNhan ketQuaKhop = createSyntheticPatient(99, "Stale Search Patient", "0901234567", "001090000099");

        timKiemCachXuLy = keyword -> {
            timKiemDaBatDau.countDown();
            try {
                assertTrue(timKiemGiaiPhong.await(5, TimeUnit.SECONDS), "Release latch timed out");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return List.of(ketQuaKhop);
        };

        SwingUtilities.invokeAndWait(() -> bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", ""));
        assertTrue(timKiemDaBatDau.await(5, TimeUnit.SECONDS), "Search query should have started in worker");

        // Người dùng xóa biểu mẫu khi tìm kiếm đang chạy.
        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::deleteTiepDonDangKyKhamBieuMau);

        // Allow background worker to complete
        timKiemGiaiPhong.countDown();
        waitForWorkers(bangDieuKhienThanhVien);

        SwingUtilities.invokeAndWait(() -> {
            assertNull(TiepDonKiemThuDuLieu.value(bangDieuKhienThanhVien.getFormPanel(), "maBenhNhanThanhVien2"), "Stale search worker must not select patient after clearForm");
            assertEquals("", TiepDonKiemThuDuLieu.text(bangDieuKhienThanhVien.getFormPanel(), "txtTiepDonDangKyKhamBenhHoTen"), "Patient name must remain empty on cleared form");
        });
    }

    @Test
    void onHideIncrementsEpochAndSuppressesInFlightSearchCompletion() throws Exception {
        CountDownLatch timKiemDaBatDau = new CountDownLatch(1);
        CountDownLatch timKiemGiaiPhong = new CountDownLatch(1);
        BenhNhan ketQuaKhop = createSyntheticPatient(99, "Stale Search Patient", "0901234567", "001090000099");

        timKiemCachXuLy = keyword -> {
            timKiemDaBatDau.countDown();
            try {
                assertTrue(timKiemGiaiPhong.await(5, TimeUnit.SECONDS), "Release latch timed out");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return List.of(ketQuaKhop);
        };

        SwingUtilities.invokeAndWait(() -> bangDieuKhienThanhVien.findTiepDonDangKyKhamBenhNhan("0901234567", ""));
        assertTrue(timKiemDaBatDau.await(5, TimeUnit.SECONDS), "Search query should have started in worker");

        // Ẩn thẻ khi thao tác tìm kiếm đang chạy.
        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::onHide);

        // Allow background worker to complete
        timKiemGiaiPhong.countDown();
        waitForWorkers(bangDieuKhienThanhVien);

        SwingUtilities.invokeAndWait(() -> {
            assertNull(TiepDonKiemThuDuLieu.value(bangDieuKhienThanhVien.getFormPanel(), "maBenhNhanThanhVien2"), "Stale search worker must not select patient after onHide");
            assertEquals("", TiepDonKiemThuDuLieu.text(bangDieuKhienThanhVien.getFormPanel(), "txtTiepDonDangKyKhamBenhHoTen"), "Patient name must remain empty when search completes after onHide");
        });
    }

    @Test
    void clearFormIncrementsEpochAndSuppressesInFlightRefreshCompletion() throws Exception {
        CountDownLatch lamMoiDaBatDau = new CountDownLatch(1);
        CountDownLatch lamMoiGiaiPhong = new CountDownLatch(1);
        PhongKham daCuPhong = createRoom(999, "Phòng 999 - Stale Overwrite");

        cacPhongNhaCungCap = () -> {
            lamMoiDaBatDau.countDown();
            try {
                assertTrue(lamMoiGiaiPhong.await(5, TimeUnit.SECONDS), "Release latch timed out");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return List.of(daCuPhong);
        };

        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::refreshData);
        assertTrue(lamMoiDaBatDau.await(5, TimeUnit.SECONDS), "Refresh query should have started in worker");

        // Xóa biểu mẫu khi thao tác làm mới đang chạy.
        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::deleteTiepDonDangKyKhamBieuMau);

        lamMoiGiaiPhong.countDown();
        waitForWorkers(bangDieuKhienThanhVien);

        SwingUtilities.invokeAndWait(() -> {
            TiepDonKiemThuDuLieu.fillRequired(bangDieuKhienThanhVien.getFormPanel());
            RegisterBenhNhanCommand cmd = bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(createAuthzContext(), createAuditContext());
            assertNotEquals(999, cmd.idPhong(),
                    "Stale refresh worker must not update room selection after clearForm");
            assertEquals(KIEM_THU_MA_PHONG, cmd.idPhong(),
                    "Form should retain its active room binding rather than stale worker room");
        });
    }

    @Test
    void onHideIncrementsEpochAndSuppressesInFlightRefreshCompletion() throws Exception {
        CountDownLatch lamMoiDaBatDau = new CountDownLatch(1);
        CountDownLatch lamMoiGiaiPhong = new CountDownLatch(1);
        PhongKham daCuPhong = createRoom(999, "Phòng 999 - Stale Overwrite");

        cacPhongNhaCungCap = () -> {
            lamMoiDaBatDau.countDown();
            try {
                assertTrue(lamMoiGiaiPhong.await(5, TimeUnit.SECONDS), "Release latch timed out");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return List.of(daCuPhong);
        };

        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::refreshData);
        assertTrue(lamMoiDaBatDau.await(5, TimeUnit.SECONDS), "Refresh query should have started in worker");

        // Ẩn thẻ khi thao tác làm mới đang chạy.
        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::onHide);

        lamMoiGiaiPhong.countDown();
        waitForWorkers(bangDieuKhienThanhVien);

        SwingUtilities.invokeAndWait(() -> {
            TiepDonKiemThuDuLieu.fillRequired(bangDieuKhienThanhVien.getFormPanel());
            RegisterBenhNhanCommand cmd = bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(createAuthzContext(), createAuditContext());
            assertNotEquals(999, cmd.idPhong(),
                    "Stale refresh worker must not update room selection after onHide");
            assertEquals(KIEM_THU_MA_PHONG, cmd.idPhong(),
                    "Form should retain its active room binding rather than stale worker room");
        });
    }

    // =========================================================================
    // Hàm hỗ trợ và các cài đặt giả lập trong bộ nhớ.
    // =========================================================================

    private void selectValidPatientAndRoom() {
        BenhNhan benhNhan = createSyntheticPatient(51, "Nguyen Van Test", "0901234567", "001090000001");
        bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
    }

    private static PhongKham createRoom(int id, String name) {
        PhongKham r = new PhongKham();
        r.setId(id);
        r.setTenPhong(name);
        r.setMaKhoa(KIEM_THU_MA_KHOA);
        r.setHoatDong(true);

        CoSo c = new CoSo();
        c.setId(KIEM_THU_MA_CO_SO);
        c.setTenCoSo("Cơ sở mẫu");
        c.setHoatDong(true);

        Khoa k = new Khoa();
        k.setId(KIEM_THU_MA_KHOA);
        k.setMaCoSo(KIEM_THU_MA_CO_SO);
        k.setTenKhoa("Khoa mẫu");
        k.setHoatDong(true);
        k.setCoSo(c);

        r.setKhoa(k);
        return r;
    }

    private static BenhNhan createSyntheticPatient(int id, String fullName, String phone, String cccd) {
        BenhNhan p = new BenhNhan();
        p.setId(id);
        int cuoiKhoangTrang = fullName.lastIndexOf(' ');
        p.setHo(cuoiKhoangTrang < 0 ? "" : fullName.substring(0, cuoiKhoangTrang));
        p.setTen(cuoiKhoangTrang < 0 ? fullName : fullName.substring(cuoiKhoangTrang + 1));
        p.setNgaySinh(LocalDate.of(1990, 5, 15));
        p.setGioiTinh(GioiTinh.M);
        p.setDienThoai(phone);
        p.setSoCCCD(cccd);
        p.setMaBenhNhanFormat("BN" + id);
        return p;
    }

    private static MaTranPhanQuyen createGrant(int roleId, String module, HanhDongQuyen action) {
        MaTranPhanQuyen g = new MaTranPhanQuyen();
        g.setId(1);
        g.setMaVaiTro(roleId);
        g.setPhanHe(module);
        g.setHanhDong(action);
        g.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        g.setDuocPhep(true);
        return g;
    }

    private static PhanQuyenDichVu createSyntheticAuthorization(PhienVongDoiDichVu lifecycle) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(KIEM_THU_MA_NGUOI_DUNG);
        nhanVien.setHoatDong(true);

        VaiTro vaiTro = new VaiTro();
        vaiTro.setId(VAI_TRO.id());
        vaiTro.setTenVaiTro(VAI_TRO.ma());

        NhanVienWorkPhamVi phamVi = new NhanVienWorkPhamVi(
                PHAM_VI.idCoSo(), PHAM_VI.tenCoSo(), PHAM_VI.idKhoa(), PHAM_VI.tenKhoa());

        INhanVienRepository nhanVienKhoLuuTru = mockInterface(INhanVienRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "findTheoId" -> Optional.of(nhanVien);
            case "getVaiTroDaPhanCong" -> List.of(vaiTro);
            case "getPhamViLamViecDaPhanCong" -> List.of(phamVi);
            default -> defaultValue(method);
        });

        List<MaTranPhanQuyen> cacQuyenCap = List.of(
                createGrant(VAI_TRO.id(), "PATIENT", HanhDongQuyen.TAO),
                createGrant(VAI_TRO.id(), "PATIENT", HanhDongQuyen.SUA),
                createGrant(VAI_TRO.id(), "PATIENT", HanhDongQuyen.XEM),
                createGrant(VAI_TRO.id(), "PATIENT", HanhDongQuyen.XEM_HANH_CHINH),
                createGrant(VAI_TRO.id(), "RECEPTION", HanhDongQuyen.TAO),
                createGrant(VAI_TRO.id(), "RECEPTION", HanhDongQuyen.XEM),
                createGrant(VAI_TRO.id(), "CATALOG", HanhDongQuyen.XEM)
        );

        IHeThongRepository heThongKhoLuuTru = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return cacQuyenCap; }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
        };

        return new PhanQuyenDichVu(lifecycle, nhanVienKhoLuuTru, heThongKhoLuuTru);
    }

    private PhanQuyenNguCanh createAuthzContext() {
        return new PhanQuyenNguCanh(KIEM_THU_MA_NGUOI_DUNG, VAI_TRO.id(), VAI_TRO.ma(),
                PHAM_VI.idCoSo(), PHAM_VI.idKhoa(), maPhienThanhVien);
    }

    private KiemToanTacNhanNguCanh createAuditContext() {
        return new KiemToanTacNhanNguCanh(KIEM_THU_MA_NGUOI_DUNG, VAI_TRO.id(), VAI_TRO.ma(),
                PHAM_VI.idCoSo(), PHAM_VI.idKhoa(), "RECEPTION-01", UUID.randomUUID());
    }

    private static void waitForWorkers(DangKyKhamBenhManHinh panel) throws Exception {
        for (int i = 0; i < 50; i++) {
            for (SwingWorker<?, ?> tacVuNen : panel.getInFlightWorkers()) {
                try {
                    tacVuNen.get(100, TimeUnit.MILLISECONDS);
                } catch (TimeoutException | CancellationException | ExecutionException ignored) {
                }
            }
            if (panel.getInFlightWorkersCount() == 0) {
                break;
            }
            Thread.sleep(20);
        }
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeAndWait(() -> {});
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T mockInterface(Class<T> iface, java.lang.reflect.InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface}, handler);
    }

    private static Object defaultValue(java.lang.reflect.Method method) {
        Class<?> kieuTraVe = method.getReturnType();
        if (kieuTraVe.equals(Optional.class)) return Optional.empty();
        if (kieuTraVe.equals(List.class)) return Collections.emptyList();
        if (kieuTraVe.equals(boolean.class) || kieuTraVe.equals(Boolean.class)) return true;
        if (kieuTraVe.equals(int.class) || kieuTraVe.equals(Integer.class)) return 0;
        return null;
    }

    private static final class RecordingAuditWritePort implements IKiemToanWriteRepository {
        private final List<HeThongKiemToanNhapLieu> cacBanGhiThanhVien = new CopyOnWriteArrayList<>();

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            cacBanGhiThanhVien.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            cacBanGhiThanhVien.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}

        public List<HeThongKiemToanNhapLieu> getEntries() {
            return List.copyOf(cacBanGhiThanhVien);
        }

        public void clear() {
            cacBanGhiThanhVien.clear();
        }
    }
}
