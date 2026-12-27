package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.coso.PhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BaoHiemRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanCoSoRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;

import java.util.Objects;
import java.util.Optional;

/**
 * Lắp ráp các nghiệp vụ tiếp đón cùng adapter JDBC dùng chung, ranh giới giao dịch, bộ ghi kiểm toán và dịch vụ phân quyền.
 */
public final class TiepDonCompositionRoot {

    private final JdbcGiaoDichQuanLy giaoDichBoQuanLy;
    private final JdbcConnectionProvider ketNoiNhaCungCapThanhVien2;
    private final KiemToanWriteRepository kiemToanKhoLuuTruThanhVien;
    private final PhanQuyenDichVu phanQuyenDichVuThanhVien;

    private final RegisterBenhNhanHandler boXuLyDangKyBenhNhan;
    private final SearchBenhNhanHandler boXuLyTimKiemCacBenhNhan;
    private final GetTiepDonHangDoiHandler layTiepDonHangDoiBoXuLy;
    private final GetHoatDongTiepDonPhongHandler layHoatDongTiepDonCacPhongBoXuLy;
    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    private final ITiepDonHangDoiRepository hangDoiKhoLuuTruThanhVien;
    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final VienPhiCompositionRoot.Services vienPhiCacDichVu;

    /** Lắp ráp truy vấn phiếu với cùng quyền và bộ ghi kiểm toán của tiếp đón. */
    public vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler getPrintSlipHandler() {
        return new vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler(
                new vn.clinicmanagement.infrastructure.persistence.tiepdon.PhieuDangKyKhamRepository(ketNoiNhaCungCapThanhVien2),
                phanQuyenDichVuThanhVien, kiemToanKhoLuuTruThanhVien);
    }

    public TiepDonCompositionRoot(
            JdbcGiaoDichQuanLy transactionManager,
            JdbcConnectionProvider connectionProvider,
            KiemToanWriteRepository auditRepository,
            PhanQuyenDichVu authorizationService) {
        this(transactionManager, connectionProvider, auditRepository, authorizationService, null);
    }

    public TiepDonCompositionRoot(
            JdbcGiaoDichQuanLy transactionManager,
            JdbcConnectionProvider connectionProvider,
            KiemToanWriteRepository auditRepository,
            PhanQuyenDichVu authorizationService,
            IChiDinhDichVuRepository serviceRepository) {
        this.giaoDichBoQuanLy = Objects.requireNonNull(transactionManager, "transactionManager");
        this.ketNoiNhaCungCapThanhVien2 = Objects.requireNonNull(connectionProvider, "connectionProvider");
        this.kiemToanKhoLuuTruThanhVien = Objects.requireNonNull(auditRepository, "auditRepository");
        this.phanQuyenDichVuThanhVien = Objects.requireNonNull(authorizationService, "authorizationService");
        this.dichVuKhoLuuTruThanhVien = serviceRepository != null
                ? serviceRepository
                : new ChiDinhDichVuRepository(connectionProvider);

        BenhNhanRepository benhNhanKhoLuuTru = new BenhNhanRepository(connectionProvider);
        BenhNhanCoSoRepository benhNhanCoSoKhoLuuTru = new BenhNhanCoSoRepository(connectionProvider);
        BaoHiemRepository baoHiemKhoLuuTru = new BaoHiemRepository(connectionProvider);
        PhongKhamRepository phongKhoLuuTru = new PhongKhamRepository(connectionProvider);
        TiepDonHangDoiRepository hangDoiKhoLuuTru = new TiepDonHangDoiRepository(connectionProvider);
        this.hangDoiKhoLuuTruThanhVien = hangDoiKhoLuuTru;
        this.hoaDonKhoLuuTruThanhVien2 = new HoaDonRepository(connectionProvider);
        this.vienPhiCacDichVu = VienPhiCompositionRoot.create(hoaDonKhoLuuTruThanhVien2,
                new LuotKhamRepository(connectionProvider), auditRepository, transactionManager)
                .withScreenRead(new vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository(connectionProvider));

        this.boXuLyDangKyBenhNhan = new RegisterBenhNhanHandler(
                benhNhanKhoLuuTru, benhNhanCoSoKhoLuuTru, baoHiemKhoLuuTru, phongKhoLuuTru, hangDoiKhoLuuTru,
                transactionManager, auditRepository, authorizationService, this.dichVuKhoLuuTruThanhVien, hoaDonKhoLuuTruThanhVien2);
        this.boXuLyTimKiemCacBenhNhan = new SearchBenhNhanHandler(
                benhNhanKhoLuuTru, baoHiemKhoLuuTru, authorizationService, auditRepository);
        this.layTiepDonHangDoiBoXuLy = new GetTiepDonHangDoiHandler(
                hangDoiKhoLuuTru, authorizationService, auditRepository);
        this.layHoatDongTiepDonCacPhongBoXuLy = new GetHoatDongTiepDonPhongHandler(
                phongKhoLuuTru, authorizationService, auditRepository);
    }

    public TiepDonCompositionRoot(PhanQuyenDichVu authorizationService) {
        this(createBundleWithAuthz(authorizationService));
    }

    public TiepDonCompositionRoot(ITraCuuPhienHoatDong sessionPort) {
        this(createBundleWithSession(sessionPort));
    }

    public TiepDonCompositionRoot() {
        this((ITraCuuPhienHoatDong) null);
    }

    private TiepDonCompositionRoot(Bundle bundle) {
        this(bundle.tx, bundle.conn, bundle.audit, bundle.authz);
    }

    private record Bundle(JdbcGiaoDichQuanLy tx, JdbcConnectionProvider conn,
                          KiemToanWriteRepository audit, PhanQuyenDichVu authz) {}

    // Tạo bundle với authz
    private static Bundle createBundleWithAuthz(PhanQuyenDichVu authorizationService) {
        JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider ketNoi = new JdbcConnectionProvider(giaoDich);
        KiemToanWriteRepository kiemToan = new KiemToanWriteRepository(ketNoi, SqlConnection::getConnection);
        return new Bundle(giaoDich, ketNoi, kiemToan,
                authorizationService != null ? authorizationService : createDefaultAuthz(null, ketNoi));
    }

    // Tạo bundle với phiên làm việc
    private static Bundle createBundleWithSession(ITraCuuPhienHoatDong sessionPort) {
        JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider ketNoi = new JdbcConnectionProvider(giaoDich);
        KiemToanWriteRepository kiemToan = new KiemToanWriteRepository(ketNoi, SqlConnection::getConnection);
        PhanQuyenDichVu authz = createDefaultAuthz(sessionPort, ketNoi);
        return new Bundle(giaoDich, ketNoi, kiemToan, authz);
    }

    // Tạo mặc định authz
    private static PhanQuyenDichVu createDefaultAuthz(
            ITraCuuPhienHoatDong sessionPort,
            JdbcConnectionProvider conn) {
        NhanVienRepository cacNhanVien = new NhanVienRepository(conn);
        HeThongRepository heThong = new HeThongRepository(conn);
        ITraCuuPhienHoatDong cong = sessionPort != null ? sessionPort : (sessionId -> Optional.empty());
        return new PhanQuyenDichVu(cong, cacNhanVien, heThong);
    }

    // Tạo mới thành phần
    public static TiepDonCompositionRoot create(
            JdbcGiaoDichQuanLy transactionManager,
            JdbcConnectionProvider connectionProvider,
            KiemToanWriteRepository auditRepository,
            PhanQuyenDichVu authorizationService) {
        return new TiepDonCompositionRoot(transactionManager, connectionProvider, auditRepository, authorizationService);
    }

    // Tạo mới thành phần
    public static TiepDonCompositionRoot create(PhanQuyenDichVu authorizationService) {
        return new TiepDonCompositionRoot(authorizationService);
    }

    // Lấy đăng ký khám bệnh nhân bộ xử lý
    public RegisterBenhNhanHandler getRegisterPatientHandler() {
        return boXuLyDangKyBenhNhan;
    }

    // Đăng ký bệnh nhân bộ xử lý
    public RegisterBenhNhanHandler registerPatientHandler() {
        return boXuLyDangKyBenhNhan;
    }

    // Lấy tìm kiếm danh sách bệnh nhân bộ xử lý
    public SearchBenhNhanHandler getSearchPatientsHandler() {
        return boXuLyTimKiemCacBenhNhan;
    }

    // Tìm kiếm danh sách bệnh nhân bộ xử lý
    public SearchBenhNhanHandler searchPatientsHandler() {
        return boXuLyTimKiemCacBenhNhan;
    }

    // Lấy get đón tiếp hàng chờ khám bộ xử lý
    public GetTiepDonHangDoiHandler getGetReceptionQueueHandler() {
        return layTiepDonHangDoiBoXuLy;
    }

    // Lấy đón tiếp hàng chờ khám bộ xử lý
    public GetTiepDonHangDoiHandler getReceptionQueueHandler() {
        return layTiepDonHangDoiBoXuLy;
    }

    // Lấy get đang hoạt động đón tiếp các phòng khám bộ xử lý
    public GetHoatDongTiepDonPhongHandler getGetActiveReceptionRoomsHandler() {
        return layHoatDongTiepDonCacPhongBoXuLy;
    }

    // Lấy đang hoạt động đón tiếp các phòng khám bộ xử lý
    public GetHoatDongTiepDonPhongHandler getActiveReceptionRoomsHandler() {
        return layHoatDongTiepDonCacPhongBoXuLy;
    }

    // Lấy dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository getServiceRepository() {
        return dichVuKhoLuuTruThanhVien;
    }

    // Xử lý dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository serviceRepository() {
        return dichVuKhoLuuTruThanhVien;
    }

    // Lấy hàng chờ khám kho dữ liệu
    public ITiepDonHangDoiRepository getQueueRepository() {
        return hangDoiKhoLuuTruThanhVien;
    }

    /** Dịch vụ viện phí dùng chung kho SQL và ranh giới giao dịch với đăng ký tiếp đón. */
    public VienPhiCompositionRoot.Services getBillingServices() {
        return vienPhiCacDichVu;
    }

    /** Kho lượt khám trong ngày dùng để đưa hóa đơn mới vào danh sách thu ngân. */
    public ITiepDonHangDoiRepository getBillingQueueRepository() {
        return hangDoiKhoLuuTruThanhVien;
    }

    // Lấy transaction bộ quản lý
    public JdbcGiaoDichQuanLy getTransactionManager() {
        return giaoDichBoQuanLy;
    }

    // Xử lý transaction bộ quản lý
    public JdbcGiaoDichQuanLy transactionManager() {
        return giaoDichBoQuanLy;
    }

    // Lấy cổng kết nối bộ cung cấp
    public JdbcConnectionProvider getConnectionProvider() {
        return ketNoiNhaCungCapThanhVien2;
    }

    // Xử lý cổng kết nối bộ cung cấp
    public JdbcConnectionProvider connectionProvider() {
        return ketNoiNhaCungCapThanhVien2;
    }

    // Lấy kiểm toán kho dữ liệu
    public KiemToanWriteRepository getAuditRepository() {
        return kiemToanKhoLuuTruThanhVien;
    }

    // Xử lý kiểm toán kho dữ liệu
    public KiemToanWriteRepository auditRepository() {
        return kiemToanKhoLuuTruThanhVien;
    }

    // Lấy authorization dịch vụ
    public PhanQuyenDichVu getAuthorizationService() {
        return phanQuyenDichVuThanhVien;
    }

    // Xử lý authorization dịch vụ
    public PhanQuyenDichVu authorizationService() {
        return phanQuyenDichVuThanhVien;
    }
}
