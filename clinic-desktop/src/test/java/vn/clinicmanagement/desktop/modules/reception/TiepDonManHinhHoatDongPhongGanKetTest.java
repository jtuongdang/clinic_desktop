package vn.clinicmanagement.desktop.modules.reception;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.reception.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.TiepDonHangDoiConnection;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.DangKyBienNhan;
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

class TiepDonManHinhHoatDongPhongGanKetTest {

    private static final int TEST_FACILITY_ID = 1;
    private static final int TEST_DEPARTMENT_ID = 1;
    private static final int TEST_USER_ID = 1;
    private static final int TEST_ROLE_ID = 1;
    private static final String TEST_ROLE_CODE = "RECEPTIONIST";

    private final AtomicInteger capturedRoomId = new AtomicInteger(-1);
    private final AtomicInteger visitCallCount = new AtomicInteger(0);
    private final AtomicBoolean failRoomCatalog = new AtomicBoolean();
    private final List<PhongKham> availableRooms = new ArrayList<>();

    private TiepDonHangDoiConnection queuePort;
    private KiemToanWriteConnection auditPort;
    private PhanQuyenDichVu authzService;
    private IPhongKhamRepository roomsRepo;
    private IBenhNhanRepository patientRepo;
    private IBenhNhanCoSoRepository patientFacilityRepo;
    private IBaoHiemRepository insuranceRepo;
    private TransactionBoundary txBoundary;

    private GetTiepDonHangDoiHandler queueHandler;
    private GetHoatDongTiepDonPhongHandler roomsHandler;
    private RegisterBenhNhanHandler registerPatientHandler;
    private SearchBenhNhanHandler searchPatientsHandler;

    private TiepDonDesktop panel;

    @BeforeAll
    static void configureHeadlessMode() {
        System.setProperty("java.awt.headless", "true");
    }

    @BeforeEach
    void setUp() throws Exception {
        NguoiDungPhien.getInstance().clearSession();
        capturedRoomId.set(-1);
        visitCallCount.set(0);
        failRoomCatalog.set(false);
        availableRooms.clear();

        queuePort = new TiepDonHangDoiConnection() {
            @Override
            public LuotKham registerVisit(int patientId, int facilityId, int departmentId, int roomId,
                                          String registrationType, String reason, DoiTuongKham payerType,
                                          boolean priority, int createdBy) {
                visitCallCount.incrementAndGet();
                capturedRoomId.set(roomId);
                LuotKham visit = new LuotKham();
                visit.setId(901);
                visit.setSoThuTuDisplay("STT-01");
                return visit;
            }

            @Override
            public List<TiepDonHangDoiMatHang> getQueue(LocalDate date, int facilityId, int departmentId) {
                return Collections.emptyList();
            }

            @Override
            public List<PhongKhamPhongHangDoiTongHop> getRoomSummaries(LocalDate date, int facilityId, int departmentId) {
                return Collections.emptyList();
            }
        };

        auditPort = new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
        };

        HoatDongPhienConnection sessionPort = sessionId -> Optional.of(new HoatDongPhienConnection.ActiveSession(
                sessionId, TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE,
                TEST_FACILITY_ID, TEST_DEPARTMENT_ID, true, true, true));

        NhanVien employee = new NhanVien();
        employee.setId(TEST_USER_ID);
        employee.setHoatDong(true);
        VaiTro role = new VaiTro();
        role.setId(TEST_ROLE_ID);
        role.setTenVaiTro(TEST_ROLE_CODE);

        INhanVienRepository employeeRepo = mockInterface(INhanVienRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "getById" -> Optional.of(employee);
            case "getAssignedRoles" -> List.of(role);
            case "getAssignedWorkScopes" -> List.of(new NhanVienWorkPhamVi(
                    TEST_FACILITY_ID, "Facility", TEST_DEPARTMENT_ID, "Department"));
            default -> defaultValue(method);
        });

        List<MaTranPhanQuyen> grants = List.of(
                createGrant(TEST_ROLE_ID, "PATIENT", HanhDongQuyen.TAO),
                createGrant(TEST_ROLE_ID, "PATIENT", HanhDongQuyen.SUA),
                createGrant(TEST_ROLE_ID, "PATIENT", HanhDongQuyen.XEM),
                createGrant(TEST_ROLE_ID, "RECEPTION", HanhDongQuyen.TAO),
                createGrant(TEST_ROLE_ID, "RECEPTION", HanhDongQuyen.XEM),
                createGrant(TEST_ROLE_ID, "CATALOG", HanhDongQuyen.XEM)
        );

        IHeThongRepository systemRepo = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMatrixByRoleId(int roleId) { return grants; }
            @Override public Optional<String> getSystemParameterValue(String key) { return Optional.empty(); }
        };

        authzService = new PhanQuyenDichVu(sessionPort, employeeRepo, systemRepo);

        roomsRepo = new IPhongKhamRepository() {
            @Override
            public Optional<PhongKham> getById(int id) {
                return availableRooms.stream().filter(r -> r.getId() != null && r.getId() == id).findFirst();
            }

            @Override
            public List<PhongKham> getActiveRooms() {
                return new ArrayList<>(availableRooms);
            }

            @Override
            public List<PhongKham> getActiveRoomsInScope(int facilityId, int departmentId) {
                if (failRoomCatalog.get()) {
                    throw new IllegalStateException("Synthetic room catalog failure");
                }
                return new ArrayList<>(availableRooms);
            }
        };

        patientRepo = mockInterface(IBenhNhanRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "getByIdInScope" -> Optional.of(createSyntheticPatient((Integer) args[0], "Nguyen Van Test", "0901234567", "001090000001"));
            case "getByCCCD", "getByCCCDInScope", "getByPhone" -> Optional.empty();
            case "search", "searchInScope" -> Collections.emptyList();
            case "add" -> {
                BenhNhan p = (BenhNhan) args[0];
                if (p.getId() == null) p.setId(42);
                yield null;
            }
            case "update" -> null;
            default -> defaultValue(method);
        });

        patientFacilityRepo = mockInterface(IBenhNhanCoSoRepository.class, (proxy, method, args) ->
                method.getName().equals("ensureActiveLink") ? true : defaultValue(method));

        insuranceRepo = mockInterface(IBaoHiemRepository.class, (proxy, method, args) -> switch (method.getName()) {
            case "getLatestByPatientId" -> Optional.empty();
            case "add", "update" -> null;
            default -> defaultValue(method);
        });

        txBoundary = new TransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
                return operation.get();
            }
        };

        // Khởi tạo handler cụ thể, không dùng proxy.
        queueHandler = new GetTiepDonHangDoiHandler(queuePort, authzService, auditPort);
        roomsHandler = new GetHoatDongTiepDonPhongHandler(roomsRepo, authzService, auditPort);
        registerPatientHandler = new RegisterBenhNhanHandler(
                patientRepo, patientFacilityRepo, insuranceRepo, roomsRepo, queuePort,
                txBoundary, auditPort, authzService, TiepDonKiemThuDuLieu.serviceRepository());
        searchPatientsHandler = new SearchBenhNhanHandler(patientRepo, insuranceRepo, authzService, auditPort);

        SwingUtilities.invokeAndWait(() -> {
            panel = new TiepDonDesktop(queueHandler, roomsHandler, registerPatientHandler, searchPatientsHandler, null);
            TiepDonKiemThuDuLieu.loadService(panel);
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (panel != null) {
            SwingUtilities.invokeAndWait(panel::destroy);
        }
    }

    @Test
    void concreteGetReceptionQueueHandlerIsInstantiatedDirectlyWithoutProxy() {
        assertNotNull(queueHandler);
        assertEquals(GetTiepDonHangDoiHandler.class, queueHandler.getClass());
        assertFalse(Proxy.isProxyClass(queueHandler.getClass()),
                "GetReceptionQueueHandler must be instantiated directly as a concrete class, not proxied");
    }

    @Test
    void selectedRealRoomIdPropagatesToRegisterPatientCommandAndHandler() throws Exception {
        PhongKham room = createRoom(77, "Phòng 102 - Khám Nhi");
        availableRooms.add(room);

        AtomicReference<RegisterBenhNhanCommand> capturedCommand = new AtomicReference<>();
        panel.setCommandConsumerForTest(capturedCommand::set);

        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of(room));
            BenhNhan patient = createSyntheticPatient(10, "Nguyen Van Test", "0901234567", "001090000001");
            panel.getFormPanel().selectPatient(patient, null);
            panel.saveRegistration();
        });

        waitForWorkers(panel);

        assertNotNull(capturedCommand.get(), "RegisterPatientCommand should have been created");
        assertEquals(77, capturedCommand.get().roomId(),
                "Selected real room ID 77 must reach RegisterPatientCommand");
        assertEquals(77, capturedRoomId.get(),
                "Selected real room ID 77 must reach RegisterPatientHandler / ReceptionQueuePort");
        assertEquals(1, visitCallCount.get(),
                "Exactly one visit registration should have been performed");
    }

    @Test
    void duplicateRoomNamesHaveDisambiguatedLabelsAndSubmitSelectedRoomId() throws Exception {
        PhongKham uniqueRoom = createRoom(100, "Phòng Khám Nhi");
        PhongKham firstDuplicate = createRoom(101, "Phòng Khám Nội");
        PhongKham secondDuplicate = createRoom(202, "Phòng Khám Nội");
        availableRooms.addAll(List.of(uniqueRoom, firstDuplicate, secondDuplicate));

        AtomicReference<RegisterBenhNhanCommand> capturedCommand = new AtomicReference<>();
        panel.setCommandConsumerForTest(capturedCommand::set);

        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of(uniqueRoom));
            JTextField chooserField = findTextField(panel.getFormPanel(), uniqueRoom.getTenPhong());
            assertNotNull(chooserField);
            assertEquals(uniqueRoom.getTenPhong(), chooserField.getText(),
                    "Unique room names should keep their unchanged chooser label");

            panel.updateActiveRooms(List.of(firstDuplicate, secondDuplicate));
            String firstLabel = "Phòng Khám Nội (#101)";
            String secondLabel = "Phòng Khám Nội (#202)";
            chooserField = findTextField(panel.getFormPanel(), firstLabel);
            assertNotNull(chooserField, "First duplicate room should have a disambiguated label");
            chooserField.setText(secondLabel);

            BenhNhan patient = createSyntheticPatient(14, "Nguyen Van Test", "0901234567", "001094000005");
            panel.getFormPanel().selectPatient(patient, null);
            panel.saveRegistration();
        });

        waitForWorkers(panel);

        assertNotNull(capturedCommand.get(), "RegisterPatientCommand should have been created");
        assertEquals(202, capturedCommand.get().roomId(),
                "The second duplicate chooser label must resolve to room ID 202");
        assertEquals(202, capturedRoomId.get(),
                "Selected duplicate room ID 202 must reach ReceptionQueuePort");
    }

    @Test
    void successfulEmptyRoomsResultClearsSelectionAndStaleIdentity() throws Exception {
        PhongKham initialRoom = createRoom(88, "Phòng 105 - Cấp Cứu");
        availableRooms.add(initialRoom);

        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of(initialRoom));
            BenhNhan patient = createSyntheticPatient(11, "Tran Thi Test", "0912345678", "001091000002");
            panel.getFormPanel().selectPatient(patient, null);
        });

        // Kiểm tra phòng hiện được chọn và có thể tạo lệnh.
        PhanQuyenNguCanh authzContext = new PhanQuyenNguCanh(
                TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE, TEST_FACILITY_ID, TEST_DEPARTMENT_ID, UUID.randomUUID());
        KiemToanTacNhanNguCanh auditContext = new KiemToanTacNhanNguCanh(
                TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE, TEST_FACILITY_ID, TEST_DEPARTMENT_ID, "RECEPTION-01", UUID.randomUUID());

        SwingUtilities.invokeAndWait(() -> {
            RegisterBenhNhanCommand cmd = panel.getFormPanel().toRegisterCommand(authzContext, auditContext);
            assertEquals(88, cmd.roomId());
        });

        // Truyền danh sách phòng đang hoạt động rỗng.
        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of());
        });

        // Kiểm tra định danh phòng cũ đã bị xóa và `toRegisterCommand` ném `IllegalStateException`.
        SwingUtilities.invokeAndWait(() -> {
            var ex = assertThrows(vn.clinicmanagement.desktop.modules.reception.components.DangKyKhamNhapLieuNgoaiLe.class,
                    () -> panel.getFormPanel().toRegisterCommand(authzContext, auditContext));
            assertTrue(ex.getMessage().contains("phòng khám"),
                    "Stale room identity must be cleared, producing missing room IllegalStateException");
        });
    }

    @Test
    void saveWithoutSelectedActiveRoomProducesSafeValidationResultWithoutUncaughtException() throws Exception {
        // Biểu mẫu không có phòng đang hoạt động.
        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of());
            BenhNhan patient = createSyntheticPatient(12, "Le Van Test", "0987654321", "001092000003");
            panel.getFormPanel().selectPatient(patient, null);
            panel.clearLastMessagesForTest();
        });

        AtomicReference<String> errorReceived = new AtomicReference<>();
        panel.setErrorListenerForTest(errorReceived::set);

        // Lưu trên EDT.
        SwingUtilities.invokeAndWait(() -> {
            assertDoesNotThrow(() -> panel.saveRegistration(),
                    "saveRegistration without an active room must not throw uncaught EDT exception");
        });

        waitForWorkers(panel);

        assertEquals("Chưa tải được danh sách phòng khám. Vui lòng bấm Làm Mới và thử lại.", panel.getLastErrorMessage(),
                "Safe validation message should be presented when saving without an active room");
        assertEquals("Chưa tải được danh sách phòng khám. Vui lòng bấm Làm Mới và thử lại.", errorReceived.get(),
                "Error listener should receive safe validation message");
        assertEquals(0, visitCallCount.get(),
                "No visit registration must occur when room validation fails");
    }

    @Test
    void refreshDataWithEmptyRoomsQueryClearsStaleRoomIdentity() throws Exception {
        PhongKham initialRoom = createRoom(99, "Phòng 201 - Răng Hàm Mặt");
        availableRooms.add(initialRoom);

        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of(initialRoom));
            BenhNhan patient = createSyntheticPatient(13, "Pham Thi Test", "0976543210", "001093000004");
            panel.getFormPanel().selectPatient(patient, null);
        });

        // Xóa danh sách phòng khả dụng để truy vấn trả về danh sách rỗng.
        availableRooms.clear();

        SwingUtilities.invokeAndWait(panel::refreshData);
        waitForWorkers(panel);

        PhanQuyenNguCanh authzContext = new PhanQuyenNguCanh(
                TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE, TEST_FACILITY_ID, TEST_DEPARTMENT_ID, UUID.randomUUID());
        KiemToanTacNhanNguCanh auditContext = new KiemToanTacNhanNguCanh(
                TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE, TEST_FACILITY_ID, TEST_DEPARTMENT_ID, "RECEPTION-01", UUID.randomUUID());

        SwingUtilities.invokeAndWait(() -> {
            var ex = assertThrows(vn.clinicmanagement.desktop.modules.reception.components.DangKyKhamNhapLieuNgoaiLe.class,
                    () -> panel.getFormPanel().toRegisterCommand(authzContext, auditContext));
            assertTrue(ex.getMessage().contains("phòng khám"));
        });
    }

    @Test
    void failedRoomCatalogRefreshClearsStaleRoomIdentityAndShowsCatalogMessage() throws Exception {
        PhongKham initialRoom = createRoom(111, "Phòng 203 - Nội Tổng Quát");
        availableRooms.add(initialRoom);

        SwingUtilities.invokeAndWait(() -> {
            panel.updateActiveRooms(List.of(initialRoom));
            BenhNhan patient = createSyntheticPatient(15, "Le Thi Test", "0965432109", "001095000006");
            panel.getFormPanel().selectPatient(patient, null);
            panel.clearLastMessagesForTest();
        });

        AtomicReference<String> errorReceived = new AtomicReference<>();
        panel.setErrorListenerForTest(errorReceived::set);
        failRoomCatalog.set(true);

        SwingUtilities.invokeAndWait(panel::refreshData);
        waitForWorkers(panel);

        assertEquals(TiepDonManHinhThongBaoChinhSach.MSG_ROOM_CATALOG_FAILED, panel.getLastErrorMessage());
        assertEquals(TiepDonManHinhThongBaoChinhSach.MSG_ROOM_CATALOG_FAILED, errorReceived.get());

        PhanQuyenNguCanh authzContext = new PhanQuyenNguCanh(
                TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE, TEST_FACILITY_ID, TEST_DEPARTMENT_ID, UUID.randomUUID());
        KiemToanTacNhanNguCanh auditContext = new KiemToanTacNhanNguCanh(
                TEST_USER_ID, TEST_ROLE_ID, TEST_ROLE_CODE, TEST_FACILITY_ID, TEST_DEPARTMENT_ID, "RECEPTION-01", UUID.randomUUID());
        SwingUtilities.invokeAndWait(() -> {
            var ex = assertThrows(vn.clinicmanagement.desktop.modules.reception.components.DangKyKhamNhapLieuNgoaiLe.class,
                    () -> panel.getFormPanel().toRegisterCommand(authzContext, auditContext));
            assertTrue(ex.getMessage().contains("phòng khám"),
                    "Failed room catalog refresh must clear stale room identity");
        });
    }

    private static PhongKham createRoom(int id, String name) {
        PhongKham r = new PhongKham();
        r.setId(id);
        r.setTenPhong(name);
        r.setMaKhoa(TEST_DEPARTMENT_ID);
        r.setHoatDong(true);
        CoSo c = new CoSo();
        c.setId(TEST_FACILITY_ID);
        c.setTenCoSo("Cơ sở 1");
        c.setHoatDong(true);
        Khoa k = new Khoa();
        k.setId(TEST_DEPARTMENT_ID);
        k.setMaCoSo(TEST_FACILITY_ID);
        k.setTenKhoa("Khoa Khám Bệnh");
        k.setHoatDong(true);
        k.setCoSo(c);
        r.setKhoa(k);
        return r;
    }

    private static JTextField findTextField(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField textField && textField.getText().equals(text)) {
                return textField;
            }
            if (component instanceof Container child) {
                JTextField textField = findTextField(child, text);
                if (textField != null) {
                    return textField;
                }
            }
        }
        return null;
    }

    private static BenhNhan createSyntheticPatient(int id, String fullName, String phone, String cccd) {
        BenhNhan p = new BenhNhan();
        p.setId(id);
        int lastSpace = fullName.lastIndexOf(' ');
        p.setHo(lastSpace < 0 ? "" : fullName.substring(0, lastSpace));
        p.setTen(lastSpace < 0 ? fullName : fullName.substring(lastSpace + 1));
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

    private static void waitForWorkers(TiepDonDesktop panel) throws Exception {
        for (int i = 0; i < 50; i++) {
            for (SwingWorker<?, ?> worker : panel.getInFlightWorkers()) {
                try {
                    worker.get(100, TimeUnit.MILLISECONDS);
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
        Class<?> returnType = method.getReturnType();
        if (returnType.equals(Optional.class)) return Optional.empty();
        if (returnType.equals(List.class)) return Collections.emptyList();
        if (returnType.equals(boolean.class) || returnType.equals(Boolean.class)) return true;
        if (returnType.equals(int.class) || returnType.equals(Integer.class)) return 0;
        return null;
    }
}
