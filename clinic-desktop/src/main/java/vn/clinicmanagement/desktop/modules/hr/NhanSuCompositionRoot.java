package vn.clinicmanagement.desktop.modules.hr;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.hr.KhoDuLieuNhanSuPhanQuyen;
import vn.clinicmanagement.application.payroll.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.GhiKyLuongHandler;
import vn.clinicmanagement.application.hr.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.desktop.core.session.KiemToanHoTro;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.application.hr.NhanSuReadPort;
import vn.clinicmanagement.application.hr.PBKDF2NhanVienMatKhauBoBam;
import vn.clinicmanagement.application.hr.assign.AssignNhanVienVaiTroHandler;
import vn.clinicmanagement.application.hr.create.CreateNhanVienHandler;
import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiHandler;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.CauHinhThamSoLuongJdbcRepository;
import vn.clinicmanagement.infrastructure.persistence.identity.GhiKyLuongJdbcRepository;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanSuQueryRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Composition root cho phân hệ Nhân sự, Chấm công và Tiền lương. */
public final class NhanSuCompositionRoot {

    public record Services(
            CreateNhanVienHandler createEmployee,
            AssignNhanVienVaiTroHandler assignRoles,
            UpdateNhanVienTrangThaiHandler updateStatus,
            NhanSuReadPort readPort,
            GhiKyLuongHandler payroll,
            CauHinhThamSoLuongHandler payrollPolicy
    ) {
        public Services(CreateNhanVienHandler createEmployee, AssignNhanVienVaiTroHandler assignRoles,
                        UpdateNhanVienTrangThaiHandler updateStatus, NhanSuReadPort readPort,
                        GhiKyLuongHandler payroll) {
            this(createEmployee, assignRoles, updateStatus, readPort, payroll, null);
        }
    }

    private NhanSuCompositionRoot() {}

    // Tạo production
    public static Services createProduction() {
        return createProduction(id -> {
            var session = NguoiDungPhien.getInstance();
            synchronized (session) {
                var expiresAt = session.getAbsoluteExpiresAt();
                return expiresAt != null && Instant.now().isBefore(expiresAt)
                        ? KhamBenhPhienNguCanh.findActiveSession(id) : Optional.empty();
            }
        });
    }

    // Tạo production
    static Services createProduction(HoatDongPhienConnection sessions) {
        JdbcGiaoDichQuanLy tx = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(tx);
        NhanVienRepository empRepo = new NhanVienRepository(connections);
        NhanSuQueryRepository queryRepo = new NhanSuQueryRepository(connections);
        KhoDuLieuNhanSuPhanQuyen auth = new KhoDuLieuNhanSuPhanQuyen(empRepo);
        NhanSuKiemToanNhatKy audit = (action, actorId, targetEmployeeId) -> {
            KiemToanHanhDongMa code = switch (action) {
                case USER_CREATED -> KiemToanHanhDongMa.USER_CREATED;
                case USER_DEACTIVATED -> KiemToanHanhDongMa.USER_DEACTIVATED;
                case ROLE_ASSIGNMENT_CHANGED -> KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED;
                default -> KiemToanHanhDongMa.USER_UPDATED;
            };
            KiemToanHoTro.logAction(code, KiemToanTaiNguyenLoai.EMPLOYEE, targetEmployeeId > 0 ? targetEmployeeId : null);
        };
        PBKDF2NhanVienMatKhauBoBam hasher = new PBKDF2NhanVienMatKhauBoBam();

        var authService = new PhanQuyenDichVu(sessions, empRepo, new HeThongRepository(connections));
        var auditRepo = new JdbcKiemToanRepository(connections, SqlConnection::getConnection);

        return new Services(
                new CreateNhanVienHandler(empRepo, hasher, auth, audit, tx),
                new AssignNhanVienVaiTroHandler(empRepo, queryRepo, auth, audit, tx),
                new UpdateNhanVienTrangThaiHandler(empRepo, auth, audit, tx),
                queryRepo,
                new GhiKyLuongHandler(new GhiKyLuongJdbcRepository(connections), authService, auditRepo, tx),
                new CauHinhThamSoLuongHandler(new CauHinhThamSoLuongJdbcRepository(connections), authService, auditRepo, tx)
        );
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        INhanVienRepository inMemRepo = new InMemoryEmployeeRepo();
        NhanSuReadPort inMemRead = new NhanSuReadPort() {
            @Override public List<EmployeeRow> listEmployees(int facilityId) { return List.of(); }
            @Override public List<RoleOption> listRoles() { return List.of(); }
            @Override public List<PositionOption> listPositions() { return List.of(); }
            @Override public List<AttendanceRow> listAttendance(int facilityId, int month, int year) { return List.of(); }
            @Override public void recordCheckInOrOut(int employeeId, int facilityId, boolean checkOut, int actorId) {}
            @Override public List<PayrollPeriodOption> listPayrollPeriods() { return List.of(); }
            @Override public List<PayrollRow> listPayroll(int periodId) { return List.of(); }
        };
        var tx = new vn.clinicmanagement.application.common.TransactionBoundary() {
            @Override public <T> vn.clinicmanagement.application.common.KetQua<T> inTransaction(java.util.function.Supplier<vn.clinicmanagement.application.common.KetQua<T>> op) {
                return op.get();
            }
        };
        var auth = new KhoDuLieuNhanSuPhanQuyen(inMemRepo);
        NhanSuKiemToanNhatKy audit = (action, actorId, targetEmployeeId) -> {
            KiemToanHanhDongMa code = switch (action) {
                case USER_CREATED -> KiemToanHanhDongMa.USER_CREATED;
                case USER_DEACTIVATED -> KiemToanHanhDongMa.USER_DEACTIVATED;
                case ROLE_ASSIGNMENT_CHANGED -> KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED;
                default -> KiemToanHanhDongMa.USER_UPDATED;
            };
            KiemToanHoTro.logAction(code, KiemToanTaiNguyenLoai.EMPLOYEE, targetEmployeeId > 0 ? targetEmployeeId : null);
        };
        PBKDF2NhanVienMatKhauBoBam hasher = new PBKDF2NhanVienMatKhauBoBam();
        return new Services(
                new CreateNhanVienHandler(inMemRepo, hasher, auth, audit, tx),
                new AssignNhanVienVaiTroHandler(inMemRepo, (id, r) -> {}, auth, audit, tx),
                new UpdateNhanVienTrangThaiHandler(inMemRepo, auth, audit, tx),
                inMemRead,
                null
        );
    }

    private static final class InMemoryEmployeeRepo implements INhanVienRepository {
        @Override public Optional<NhanVien> getById(int id) { return Optional.empty(); }
        @Override public List<NhanVien> getAll() { return List.of(); }
        @Override public PhanTrangKetQua<NhanVien> getPaged(int pageIndex, int pageSize, ITieuChuan<NhanVien> spec) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }
        @Override public List<NhanVien> find(ITieuChuan<NhanVien> spec) { return List.of(); }
        @Override public boolean exists(ITieuChuan<NhanVien> spec) { return false; }
        @Override public int count(ITieuChuan<NhanVien> spec) { return 0; }
        @Override public void add(NhanVien entity) {}
        @Override public void update(NhanVien entity) {}
        @Override public void delete(NhanVien entity) {}
        @Override public Optional<NhanVien> getByUsername(String username) { return Optional.empty(); }
        @Override public List<NhanVien> getActiveDoctors(int maCoSo) { return List.of(); }
        @Override public List<String> getRoleNames(int employeeId) { return List.of("ADMIN"); }
        @Override public List<vn.clinicmanagement.domain.identity.VaiTro> getAssignedRoles(int employeeId) { return List.of(); }
        @Override public List<vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi> getAssignedWorkScopes(int employeeId) { return List.of(); }
        @Override public void recordSuccessfulLogin(int employeeId, java.time.LocalDateTime loginAt) {}
    }
}
