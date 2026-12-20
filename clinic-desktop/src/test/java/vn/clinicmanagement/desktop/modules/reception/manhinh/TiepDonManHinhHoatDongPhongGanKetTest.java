package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.desktop.modules.reception.TiepDonKiemThuDuLieu;

import vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe;
import vn.clinicmanagement.desktop.modules.reception.thongbao.TiepDonManHinhThongBaoChinhSach;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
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
import vn.clinicmanagement.application.reception.register.DangKyBienNhan;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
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
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class TiepDonManHinhHoatDongPhongGanKetTest {

    private static final int KIEM_THU_MA_CO_SO = 1;
    private static final int KIEM_THU_MA_KHOA = 1;
    private static final int KIEM_THU_MA_NGUOI_DUNG = 1;
    private static final int KIEM_THU_MA_VAI_TRO = 1;
    private static final String KIEM_THU_MA_VAI_TRO_THANH_VIEN = "RECEPTIONIST";

    private final AtomicInteger daGiuMaPhong = new AtomicInteger(-1);
    private final AtomicInteger soLuongLuotKhamLanGoi = new AtomicInteger(0);
    private final AtomicBoolean thatBaiPhongDanhMuc = new AtomicBoolean();
    private final List<PhongKham> khaDungCacPhong = new ArrayList<>();

    private ITiepDonHangDoiRepository congHangDoiThanhVien;
    private IKiemToanWriteRepository congKiemToanThanhVien;
    private PhanQuyenDichVu phanQuyenDichVu;
    private IPhongKhamRepository cacPhongKhoLuuTru;
    private IBenhNhanRepository benhNhanKhoLuuTruThanhVien;
    private IBenhNhanCoSoRepository benhNhanCoSoKhoLuuTruThanhVien;
    private IBaoHiemRepository baoHiemKhoLuuTruThanhVien;
    private ITransactionBoundary giaoDichRanhGioiThanhVien;

    private GetTiepDonHangDoiHandler boXuLyHangDoiThanhVien;
    private GetHoatDongTiepDonPhongHandler boXuLyCacPhongThanhVien;
    private RegisterBenhNhanHandler boXuLyDangKyBenhNhan;
    private SearchBenhNhanHandler boXuLyTimKiemCacBenhNhan;

    private DangKyKhamBenhManHinh bangDieuKhienThanhVien;

    @BeforeAll
    static void configureHeadlessMode() {
        System.setProperty("java.awt.headless", "true");
    }

    @BeforeEach
    void setUp() throws Exception {
        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("RECEPTIONIST");
        daGiuMaPhong.set(-1);
        soLuongLuotKhamLanGoi.set(0);
        thatBaiPhongDanhMuc.set(false);
        khaDungCacPhong.clear();

        congHangDoiThanhVien = new ITiepDonHangDoiRepository() {
            @Override
            public LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                          String registrationType, String reason, DoiTuongKham payerType,
                                          boolean priority, int createdBy) {
                soLuongLuotKhamLanGoi.incrementAndGet();
                daGiuMaPhong.set(roomId);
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

        congKiemToanThanhVien = new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
        };

        ITraCuuPhienHoatDong congPhien = sessionId -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                sessionId, KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN,
                KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, true, true, true));

        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(KIEM_THU_MA_NGUOI_DUNG);
        nhanVien.setHoatDong(true);
        VaiTro vaiTro = new VaiTro();
        vaiTro.setId(KIEM_THU_MA_VAI_TRO);
        vaiTro.setTenVaiTro(KIEM_THU_MA_VAI_TRO_THANH_VIEN);

        INhanVienRepository nhanVienKhoLuuTru = mockInterface(INhanVienRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "findTheoId" -> Optional.of(nhanVien);
            case "getVaiTroDaPhanCong" -> List.of(vaiTro);
            case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(
                    KIEM_THU_MA_CO_SO, "Facility", KIEM_THU_MA_KHOA, "Department"));
            default -> defaultValue(method);
        });

        List<MaTranPhanQuyen> cacQuyenCap = List.of(
                createGrant(KIEM_THU_MA_VAI_TRO, "PATIENT", HanhDongQuyen.TAO),
                createGrant(KIEM_THU_MA_VAI_TRO, "PATIENT", HanhDongQuyen.SUA),
                createGrant(KIEM_THU_MA_VAI_TRO, "PATIENT", HanhDongQuyen.XEM),
                createGrant(KIEM_THU_MA_VAI_TRO, "RECEPTION", HanhDongQuyen.TAO),
                createGrant(KIEM_THU_MA_VAI_TRO, "RECEPTION", HanhDongQuyen.XEM),
                createGrant(KIEM_THU_MA_VAI_TRO, "CATALOG", HanhDongQuyen.XEM)
        );

        IHeThongRepository heThongKhoLuuTru = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return cacQuyenCap; }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
        };

        phanQuyenDichVu = new PhanQuyenDichVu(congPhien, nhanVienKhoLuuTru, heThongKhoLuuTru);

        cacPhongKhoLuuTru = new IPhongKhamRepository() {
            @Override
            public Optional<PhongKham> findTheoId(int id) {
                return khaDungCacPhong.stream().filter(r -> r.getId() != null && r.getId() == id).findFirst();
            }

            @Override
            public List<PhongKham> getPhongDangHoatDong() {
                return new ArrayList<>(khaDungCacPhong);
            }

            @Override
            public List<PhongKham> getPhongDangHoatDongTrongPhamVi(int facilityId, int departmentId) {
                if (thatBaiPhongDanhMuc.get()) {
                    throw new IllegalStateException("Synthetic room catalog failure");
                }
                return new ArrayList<>(khaDungCacPhong);
            }
        };

        benhNhanKhoLuuTruThanhVien = mockInterface(IBenhNhanRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "findTheoIdTrongPhamVi" -> Optional.of(createSyntheticPatient((Integer) args[0], "Nguyen Van Test", "0901234567", "001090000001"));
            case "findTheoCCCD", "findTheoCCCDTrongPhamVi", "findTheoSoDienThoai" -> Optional.empty();
            case "findKiem", "findBenhNhanTrongPhamVi" -> Collections.emptyList();
            case "them" -> {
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

        // Khởi tạo handler cụ thể, không dùng proxy.
        boXuLyHangDoiThanhVien = new GetTiepDonHangDoiHandler(congHangDoiThanhVien, phanQuyenDichVu, congKiemToanThanhVien);
        boXuLyCacPhongThanhVien = new GetHoatDongTiepDonPhongHandler(cacPhongKhoLuuTru, phanQuyenDichVu, congKiemToanThanhVien);
        boXuLyDangKyBenhNhan = new RegisterBenhNhanHandler(
                benhNhanKhoLuuTruThanhVien, benhNhanCoSoKhoLuuTruThanhVien, baoHiemKhoLuuTruThanhVien, cacPhongKhoLuuTru, congHangDoiThanhVien,
                giaoDichRanhGioiThanhVien, congKiemToanThanhVien, phanQuyenDichVu, TiepDonKiemThuDuLieu.serviceRepository());
        boXuLyTimKiemCacBenhNhan = new SearchBenhNhanHandler(benhNhanKhoLuuTruThanhVien, baoHiemKhoLuuTruThanhVien, phanQuyenDichVu, congKiemToanThanhVien);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien = new DangKyKhamBenhManHinh(boXuLyHangDoiThanhVien, boXuLyCacPhongThanhVien, boXuLyDangKyBenhNhan, boXuLyTimKiemCacBenhNhan, null);
            TiepDonKiemThuDuLieu.loadService(bangDieuKhienThanhVien);
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (bangDieuKhienThanhVien != null) {
            SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::destroy);
        }
    }

    @Test
    void concreteGetReceptionQueueHandlerIsInstantiatedDirectlyWithoutProxy() {
        assertNotNull(boXuLyHangDoiThanhVien);
        assertEquals(GetTiepDonHangDoiHandler.class, boXuLyHangDoiThanhVien.getClass());
        assertFalse(Proxy.isProxyClass(boXuLyHangDoiThanhVien.getClass()),
                "GetReceptionQueueHandler must be instantiated directly as a concrete class, not proxied");
    }

    @Test
    void selectedRealRoomIdPropagatesToRegisterPatientCommandAndHandler() throws Exception {
        PhongKham phong = createRoom(77, "Phòng 102 - Khám Nhi");
        khaDungCacPhong.add(phong);

        AtomicReference<RegisterBenhNhanCommand> daGiuLenh = new AtomicReference<>();
        bangDieuKhienThanhVien.setCommandConsumerForTest(daGiuLenh::set);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(phong));
            BenhNhan benhNhan = createSyntheticPatient(10, "Nguyen Van Test", "0901234567", "001090000001");
            bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
            bangDieuKhienThanhVien.saveTiepDonDangKyKhamHoSo();
        });

        waitForWorkers(bangDieuKhienThanhVien);

        assertNotNull(daGiuLenh.get(), "RegisterPatientCommand should have been created");
        assertEquals(77, daGiuLenh.get().idPhong(),
                "Selected real room ID 77 must reach RegisterPatientCommand");
        assertEquals(77, daGiuMaPhong.get(),
                "Selected real room ID 77 must reach RegisterPatientHandler / ReceptionQueuePort");
        assertEquals(1, soLuongLuotKhamLanGoi.get(),
                "Exactly one visit registration should have been performed");
    }

    @Test
    void duplicateRoomNamesHaveDisambiguatedLabelsAndSubmitSelectedRoomId() throws Exception {
        PhongKham duyNhatPhong = createRoom(100, "Phòng Khám Nhi");
        PhongKham dauTienTrung = createRoom(101, "Phòng Khám Nội");
        PhongKham thuHaiTrung = createRoom(202, "Phòng Khám Nội");
        khaDungCacPhong.addAll(List.of(duyNhatPhong, dauTienTrung, thuHaiTrung));

        AtomicReference<RegisterBenhNhanCommand> daGiuLenh = new AtomicReference<>();
        bangDieuKhienThanhVien.setCommandConsumerForTest(daGiuLenh::set);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(duyNhatPhong));
            JTextField truongBoChon = findTextField(bangDieuKhienThanhVien.getFormPanel(), duyNhatPhong.getTenPhong());
            assertNotNull(truongBoChon);
            assertEquals(duyNhatPhong.getTenPhong(), truongBoChon.getText(),
                    "Unique room names should keep their unchanged chooser label");

            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(dauTienTrung, thuHaiTrung));
            String nhanDauTien = "Phòng Khám Nội (#101)";
            String nhanThuHai = "Phòng Khám Nội (#202)";
            truongBoChon = findTextField(bangDieuKhienThanhVien.getFormPanel(), nhanDauTien);
            assertNotNull(truongBoChon, "First duplicate room should have a disambiguated label");
            truongBoChon.setText(nhanThuHai);

            BenhNhan benhNhan = createSyntheticPatient(14, "Nguyen Van Test", "0901234567", "001094000005");
            bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
            bangDieuKhienThanhVien.saveTiepDonDangKyKhamHoSo();
        });

        waitForWorkers(bangDieuKhienThanhVien);

        assertNotNull(daGiuLenh.get(), "RegisterPatientCommand should have been created");
        assertEquals(202, daGiuLenh.get().idPhong(),
                "The second duplicate chooser label must resolve to room ID 202");
        assertEquals(202, daGiuMaPhong.get(),
                "Selected duplicate room ID 202 must reach ReceptionQueuePort");
    }

    @Test
    void successfulEmptyRoomsResultClearsSelectionAndStaleIdentity() throws Exception {
        PhongKham banDauPhong = createRoom(88, "Phòng 105 - Cấp Cứu");
        khaDungCacPhong.add(banDauPhong);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(banDauPhong));
            BenhNhan benhNhan = createSyntheticPatient(11, "Tran Thi Test", "0912345678", "001091000002");
            bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
        });

        // Kiểm tra phòng hiện được chọn và có thể tạo lệnh.
        PhanQuyenNguCanh phanQuyenNguCanh = PhanQuyenDesktopFixture.nguCanh(
                KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN, KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, UUID.randomUUID());
        KiemToanTacNhanNguCanh kiemToanNguCanh = new KiemToanTacNhanNguCanh(
                KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN, KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, "RECEPTION-01", UUID.randomUUID());

        SwingUtilities.invokeAndWait(() -> {
            RegisterBenhNhanCommand cmd = bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(phanQuyenNguCanh, kiemToanNguCanh);
            assertEquals(88, cmd.idPhong());
        });

        // Truyền danh sách phòng đang hoạt động rỗng.
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of());
        });

        // Kiểm tra định danh phòng cũ đã bị xóa và `toRegisterCommand` ném `IllegalStateException`.
        SwingUtilities.invokeAndWait(() -> {
            var ex = assertThrows(vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe.class,
                    () -> bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(phanQuyenNguCanh, kiemToanNguCanh));
            assertTrue(ex.getMessage().contains("phòng khám"),
                    "Stale room identity must be cleared, producing missing room IllegalStateException");
        });
    }

    @Test
    void saveWithoutSelectedActiveRoomProducesSafeValidationResultWithoutUncaughtException() throws Exception {
        // Biểu mẫu không có phòng đang hoạt động.
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of());
            BenhNhan benhNhan = createSyntheticPatient(12, "Le Van Test", "0987654321", "001092000003");
            bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
            bangDieuKhienThanhVien.clearLastMessagesForTest();
        });

        AtomicReference<String> loiDaNhan = new AtomicReference<>();
        bangDieuKhienThanhVien.setErrorListenerForTest(loiDaNhan::set);

        // Lưu trên EDT.
        SwingUtilities.invokeAndWait(() -> {
            assertDoesNotThrow(() -> bangDieuKhienThanhVien.saveTiepDonDangKyKhamHoSo(),
                    "saveRegistration without an active room must not throw uncaught EDT exception");
        });

        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals("Chưa tải được danh sách phòng khám. Vui lòng bấm Làm Mới và thử lại.", bangDieuKhienThanhVien.getLastErrorMessage(),
                "Safe validation message should be presented when saving without an active room");
        assertEquals("Chưa tải được danh sách phòng khám. Vui lòng bấm Làm Mới và thử lại.", loiDaNhan.get(),
                "Error listener should receive safe validation message");
        assertEquals(0, soLuongLuotKhamLanGoi.get(),
                "No visit registration must occur when room validation fails");
    }

    @Test
    void refreshDataWithEmptyRoomsQueryClearsStaleRoomIdentity() throws Exception {
        PhongKham banDauPhong = createRoom(99, "Phòng 201 - Răng Hàm Mặt");
        khaDungCacPhong.add(banDauPhong);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(banDauPhong));
            BenhNhan benhNhan = createSyntheticPatient(13, "Pham Thi Test", "0976543210", "001093000004");
            bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
        });

        // Xóa danh sách phòng khả dụng để truy vấn trả về danh sách rỗng.
        khaDungCacPhong.clear();

        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::refreshData);
        waitForWorkers(bangDieuKhienThanhVien);

        PhanQuyenNguCanh phanQuyenNguCanh = PhanQuyenDesktopFixture.nguCanh(
                KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN, KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, UUID.randomUUID());
        KiemToanTacNhanNguCanh kiemToanNguCanh = new KiemToanTacNhanNguCanh(
                KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN, KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, "RECEPTION-01", UUID.randomUUID());

        SwingUtilities.invokeAndWait(() -> {
            var ex = assertThrows(vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe.class,
                    () -> bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(phanQuyenNguCanh, kiemToanNguCanh));
            assertTrue(ex.getMessage().contains("phòng khám"));
        });
    }

    @Test
    void failedRoomCatalogRefreshClearsStaleRoomIdentityAndShowsCatalogMessage() throws Exception {
        PhongKham banDauPhong = createRoom(111, "Phòng 203 - Nội Tổng Quát");
        khaDungCacPhong.add(banDauPhong);

        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(banDauPhong));
            BenhNhan benhNhan = createSyntheticPatient(15, "Le Thi Test", "0965432109", "001095000006");
            bangDieuKhienThanhVien.getFormPanel().selectTiepDonBieuMauBenhNhan(benhNhan, null);
            bangDieuKhienThanhVien.clearLastMessagesForTest();
        });

        AtomicReference<String> loiDaNhan = new AtomicReference<>();
        bangDieuKhienThanhVien.setErrorListenerForTest(loiDaNhan::set);
        thatBaiPhongDanhMuc.set(true);

        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::refreshData);
        waitForWorkers(bangDieuKhienThanhVien);

        assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_PHONG_DANH_MUC_THAT_BAI, bangDieuKhienThanhVien.getLastErrorMessage());
        assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_PHONG_DANH_MUC_THAT_BAI, loiDaNhan.get());

        PhanQuyenNguCanh phanQuyenNguCanh = PhanQuyenDesktopFixture.nguCanh(
                KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN, KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, UUID.randomUUID());
        KiemToanTacNhanNguCanh kiemToanNguCanh = new KiemToanTacNhanNguCanh(
                KIEM_THU_MA_NGUOI_DUNG, KIEM_THU_MA_VAI_TRO, KIEM_THU_MA_VAI_TRO_THANH_VIEN, KIEM_THU_MA_CO_SO, KIEM_THU_MA_KHOA, "RECEPTION-01", UUID.randomUUID());
        SwingUtilities.invokeAndWait(() -> {
            var ex = assertThrows(vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe.class,
                    () -> bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(phanQuyenNguCanh, kiemToanNguCanh));
            assertTrue(ex.getMessage().contains("phòng khám"),
                    "Failed room catalog refresh must clear stale room identity");
        });
    }

    private static PhongKham createRoom(int id, String name) {
        PhongKham r = new PhongKham();
        r.setId(id);
        r.setTenPhong(name);
        r.setMaKhoa(KIEM_THU_MA_KHOA);
        r.setHoatDong(true);
        CoSo c = new CoSo();
        c.setId(KIEM_THU_MA_CO_SO);
        c.setTenCoSo("Cơ sở 1");
        c.setHoatDong(true);
        Khoa k = new Khoa();
        k.setId(KIEM_THU_MA_KHOA);
        k.setMaCoSo(KIEM_THU_MA_CO_SO);
        k.setTenKhoa("Khoa Khám Bệnh");
        k.setHoatDong(true);
        k.setCoSo(c);
        r.setKhoa(k);
        return r;
    }

    private static JTextField findTextField(Container container, String text) {
        for (Component thanhPhan : container.getComponents()) {
            if (thanhPhan instanceof JTextField truongVanBan && truongVanBan.getText().equals(text)) {
                return truongVanBan;
            }
            if (thanhPhan instanceof Container con) {
                JTextField truongVanBan = findTextField(con, text);
                if (truongVanBan != null) {
                    return truongVanBan;
                }
            }
        }
        return null;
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

    private static void waitForWorkers(DangKyKhamBenhManHinh panel) throws Exception {
        for (int i = 0; i < 50; i++) {
            for (SwingWorker<?, ?> tacVuNen : panel.getInFlightWorkers()) {
                try {
                    tacVuNen.get(100, TimeUnit.MILLISECONDS);
                } catch (TimeoutException ignored) {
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
}
