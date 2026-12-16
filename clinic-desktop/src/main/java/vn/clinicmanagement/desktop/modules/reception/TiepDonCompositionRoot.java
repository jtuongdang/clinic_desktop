package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler;

import vn.clinicmanagement.application.authorization.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.reception.TiepDonHangDoiConnection;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.facility.PhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.patient.BaoHiemRepository;
import vn.clinicmanagement.infrastructure.persistence.patient.BenhNhanCoSoRepository;
import vn.clinicmanagement.infrastructure.persistence.patient.BenhNhanRepository;
import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.service.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;

import java.util.Objects;
import java.util.Optional;

/**
 * Lắp ráp các nghiệp vụ tiếp đón cùng adapter JDBC dùng chung, ranh giới giao dịch, bộ ghi kiểm toán và dịch vụ phân quyền.
 */
public final class TiepDonCompositionRoot {

    private final JdbcGiaoDichQuanLy transactionManager;
    private final JdbcConnectionProvider connectionProvider;
    private final JdbcKiemToanRepository auditRepository;
    private final PhanQuyenDichVu authorizationService;

    private final RegisterBenhNhanHandler registerPatientHandler;
    private final SearchBenhNhanHandler searchPatientsHandler;
    private final GetTiepDonHangDoiHandler getReceptionQueueHandler;
    private final GetHoatDongTiepDonPhongHandler getActiveReceptionRoomsHandler;
    private final IChiDinhDichVuRepository serviceRepository;
    private final TiepDonHangDoiConnection queueRepository;
    private final IHoaDonRepository invoiceRepository;
    private final VienPhiCompositionRoot.Services billingServices;

    /** Lắp ráp truy vấn phiếu với cùng quyền và bộ ghi kiểm toán của tiếp đón. */
    public vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler getPrintSlipHandler() {
        return new vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler(
                new vn.clinicmanagement.infrastructure.persistence.reception.PhieuDangKyKhamRepository(connectionProvider),
                authorizationService, auditRepository);
    }

    public TiepDonCompositionRoot(
            JdbcGiaoDichQuanLy transactionManager,
            JdbcConnectionProvider connectionProvider,
            JdbcKiemToanRepository auditRepository,
            PhanQuyenDichVu authorizationService) {
        this(transactionManager, connectionProvider, auditRepository, authorizationService, null);
    }

    public TiepDonCompositionRoot(
            JdbcGiaoDichQuanLy transactionManager,
            JdbcConnectionProvider connectionProvider,
            JdbcKiemToanRepository auditRepository,
            PhanQuyenDichVu authorizationService,
            IChiDinhDichVuRepository serviceRepository) {
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
        this.auditRepository = Objects.requireNonNull(auditRepository, "auditRepository");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService");
        this.serviceRepository = serviceRepository != null
                ? serviceRepository
                : new ChiDinhDichVuRepository(connectionProvider);

        BenhNhanRepository patientRepo = new BenhNhanRepository(connectionProvider);
        BenhNhanCoSoRepository patientFacilityRepo = new BenhNhanCoSoRepository(connectionProvider);
        BaoHiemRepository insuranceRepo = new BaoHiemRepository(connectionProvider);
        PhongKhamRepository roomRepo = new PhongKhamRepository(connectionProvider);
        TiepDonHangDoiRepository queueRepo = new TiepDonHangDoiRepository(connectionProvider);
        this.queueRepository = queueRepo;
        this.invoiceRepository = new HoaDonRepository(connectionProvider);
        this.billingServices = VienPhiCompositionRoot.create(invoiceRepository,
                new LuotKhamRepository(connectionProvider), auditRepository, transactionManager)
                .withScreenRead(new vn.clinicmanagement.infrastructure.persistence.billing.VienPhiManHinhRepository(connectionProvider));

        this.registerPatientHandler = new RegisterBenhNhanHandler(
                patientRepo, patientFacilityRepo, insuranceRepo, roomRepo, queueRepo,
                transactionManager, auditRepository, authorizationService, this.serviceRepository, invoiceRepository);
        this.searchPatientsHandler = new SearchBenhNhanHandler(
                patientRepo, insuranceRepo, authorizationService, auditRepository);
        this.getReceptionQueueHandler = new GetTiepDonHangDoiHandler(
                queueRepo, authorizationService, auditRepository);
        this.getActiveReceptionRoomsHandler = new GetHoatDongTiepDonPhongHandler(
                roomRepo, authorizationService, auditRepository);
    }

    public TiepDonCompositionRoot(PhanQuyenDichVu authorizationService) {
        this(createBundleWithAuthz(authorizationService));
    }

    public TiepDonCompositionRoot(HoatDongPhienConnection sessionPort) {
        this(createBundleWithSession(sessionPort));
    }

    public TiepDonCompositionRoot() {
        this((HoatDongPhienConnection) null);
    }

    private TiepDonCompositionRoot(Bundle bundle) {
        this(bundle.tx, bundle.conn, bundle.audit, bundle.authz);
    }

    private record Bundle(JdbcGiaoDichQuanLy tx, JdbcConnectionProvider conn,
                          JdbcKiemToanRepository audit, PhanQuyenDichVu authz) {}

    // Tạo bundle với authz
    private static Bundle createBundleWithAuthz(PhanQuyenDichVu authorizationService) {
        JdbcGiaoDichQuanLy tx = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider conn = new JdbcConnectionProvider(tx);
        JdbcKiemToanRepository audit = new JdbcKiemToanRepository(conn, SqlConnection::getConnection);
        return new Bundle(tx, conn, audit,
                authorizationService != null ? authorizationService : createDefaultAuthz(null, conn));
    }

    // Tạo bundle với phiên làm việc
    private static Bundle createBundleWithSession(HoatDongPhienConnection sessionPort) {
        JdbcGiaoDichQuanLy tx = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider conn = new JdbcConnectionProvider(tx);
        JdbcKiemToanRepository audit = new JdbcKiemToanRepository(conn, SqlConnection::getConnection);
        PhanQuyenDichVu authz = createDefaultAuthz(sessionPort, conn);
        return new Bundle(tx, conn, audit, authz);
    }

    // Tạo mặc định authz
    private static PhanQuyenDichVu createDefaultAuthz(
            HoatDongPhienConnection sessionPort,
            JdbcConnectionProvider conn) {
        NhanVienRepository employees = new NhanVienRepository(conn);
        HeThongRepository system = new HeThongRepository(conn);
        HoatDongPhienConnection port = sessionPort != null ? sessionPort : (sessionId -> Optional.empty());
        return new PhanQuyenDichVu(port, employees, system);
    }

    // Tạo mới thành phần
    public static TiepDonCompositionRoot create(
            JdbcGiaoDichQuanLy transactionManager,
            JdbcConnectionProvider connectionProvider,
            JdbcKiemToanRepository auditRepository,
            PhanQuyenDichVu authorizationService) {
        return new TiepDonCompositionRoot(transactionManager, connectionProvider, auditRepository, authorizationService);
    }

    // Tạo mới thành phần
    public static TiepDonCompositionRoot create(PhanQuyenDichVu authorizationService) {
        return new TiepDonCompositionRoot(authorizationService);
    }

    // Lấy đăng ký khám bệnh nhân bộ xử lý
    public RegisterBenhNhanHandler getRegisterPatientHandler() {
        return registerPatientHandler;
    }

    // Đăng ký bệnh nhân bộ xử lý
    public RegisterBenhNhanHandler registerPatientHandler() {
        return registerPatientHandler;
    }

    // Lấy tìm kiếm danh sách bệnh nhân bộ xử lý
    public SearchBenhNhanHandler getSearchPatientsHandler() {
        return searchPatientsHandler;
    }

    // Tìm kiếm danh sách bệnh nhân bộ xử lý
    public SearchBenhNhanHandler searchPatientsHandler() {
        return searchPatientsHandler;
    }

    // Lấy get đón tiếp hàng chờ khám bộ xử lý
    public GetTiepDonHangDoiHandler getGetReceptionQueueHandler() {
        return getReceptionQueueHandler;
    }

    // Lấy đón tiếp hàng chờ khám bộ xử lý
    public GetTiepDonHangDoiHandler getReceptionQueueHandler() {
        return getReceptionQueueHandler;
    }

    // Lấy get đang hoạt động đón tiếp các phòng khám bộ xử lý
    public GetHoatDongTiepDonPhongHandler getGetActiveReceptionRoomsHandler() {
        return getActiveReceptionRoomsHandler;
    }

    // Lấy đang hoạt động đón tiếp các phòng khám bộ xử lý
    public GetHoatDongTiepDonPhongHandler getActiveReceptionRoomsHandler() {
        return getActiveReceptionRoomsHandler;
    }

    // Lấy dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository getServiceRepository() {
        return serviceRepository;
    }

    // Xử lý dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository serviceRepository() {
        return serviceRepository;
    }

    // Lấy hàng chờ khám kho dữ liệu
    public TiepDonHangDoiConnection getQueueRepository() {
        return queueRepository;
    }

    /** Dịch vụ viện phí dùng chung kho SQL và ranh giới giao dịch với đăng ký tiếp đón. */
    public VienPhiCompositionRoot.Services getBillingServices() {
        return billingServices;
    }

    /** Kho lượt khám trong ngày dùng để đưa hóa đơn mới vào danh sách thu ngân. */
    public TiepDonHangDoiConnection getBillingQueueRepository() {
        return queueRepository;
    }

    // Lấy transaction bộ quản lý
    public JdbcGiaoDichQuanLy getTransactionManager() {
        return transactionManager;
    }

    // Xử lý transaction bộ quản lý
    public JdbcGiaoDichQuanLy transactionManager() {
        return transactionManager;
    }

    // Lấy cổng kết nối bộ cung cấp
    public JdbcConnectionProvider getConnectionProvider() {
        return connectionProvider;
    }

    // Xử lý cổng kết nối bộ cung cấp
    public JdbcConnectionProvider connectionProvider() {
        return connectionProvider;
    }

    // Lấy kiểm toán kho dữ liệu
    public JdbcKiemToanRepository getAuditRepository() {
        return auditRepository;
    }

    // Xử lý kiểm toán kho dữ liệu
    public JdbcKiemToanRepository auditRepository() {
        return auditRepository;
    }

    // Lấy authorization dịch vụ
    public PhanQuyenDichVu getAuthorizationService() {
        return authorizationService;
    }

    // Xử lý authorization dịch vụ
    public PhanQuyenDichVu authorizationService() {
        return authorizationService;
    }
}
