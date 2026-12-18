package vn.clinicmanagement.desktop.modules.hr;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.hr.authorization.KhoDuLieuNhanSuPhanQuyen;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.desktop.core.session.KiemToanHoTro;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.application.hr.ports.NhanSuReadPort;
import vn.clinicmanagement.application.hr.security.PBKDF2NhanVienMatKhauBoBam;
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
            var phien = NguoiDungPhien.getInstance();
            synchronized (phien) {
                var hanDung = phien.getAbsoluteExpiresAt();
                return hanDung != null && Instant.now().isBefore(hanDung)
                        ? KhamBenhPhienNguCanh.findActiveSession(id) : Optional.empty();
            }
        });
    }

    // Tạo production
    static Services createProduction(HoatDongPhienConnection sessions) {
        JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(giaoDich);
        NhanVienRepository empRepo = new NhanVienRepository(nguonKetNoi);
        NhanSuQueryRepository truyVanKhoLuuTru = new NhanSuQueryRepository(nguonKetNoi);
        KhoDuLieuNhanSuPhanQuyen auth = new KhoDuLieuNhanSuPhanQuyen(empRepo);
        NhanSuKiemToanNhatKy kiemToan = (action, actorId, targetEmployeeId) -> {
            KiemToanHanhDongMa ma = switch (action) {
                case USER_CREATED -> KiemToanHanhDongMa.USER_CREATED;
                case USER_DEACTIVATED -> KiemToanHanhDongMa.USER_DEACTIVATED;
                case ROLE_ASSIGNMENT_CHANGED -> KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED;
                default -> KiemToanHanhDongMa.USER_UPDATED;
            };
            KiemToanHoTro.logAction(ma, KiemToanTaiNguyenLoai.EMPLOYEE, targetEmployeeId > 0 ? targetEmployeeId : null);
        };
        PBKDF2NhanVienMatKhauBoBam boBam = new PBKDF2NhanVienMatKhauBoBam();

        var xacThucDichVu = new PhanQuyenDichVu(sessions, empRepo, new HeThongRepository(nguonKetNoi));
        var kiemToanKhoLuuTru = new JdbcKiemToanRepository(nguonKetNoi, SqlConnection::getConnection);

        return new Services(
                new CreateNhanVienHandler(empRepo, boBam, auth, kiemToan, giaoDich),
                new AssignNhanVienVaiTroHandler(empRepo, truyVanKhoLuuTru, auth, kiemToan, giaoDich),
                new UpdateNhanVienTrangThaiHandler(empRepo, auth, kiemToan, giaoDich),
                truyVanKhoLuuTru,
                new GhiKyLuongHandler(new GhiKyLuongJdbcRepository(nguonKetNoi), xacThucDichVu, kiemToanKhoLuuTru, giaoDich),
                new CauHinhThamSoLuongHandler(new CauHinhThamSoLuongJdbcRepository(nguonKetNoi), xacThucDichVu, kiemToanKhoLuuTru, giaoDich)
        );
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        INhanVienRepository khoTrongBoNho = new InMemoryEmployeeRepo();
        NhanSuReadPort congDocTrongBoNho = new NhanSuReadPort() {
            @Override public List<EmployeeRow> layDanhSachNhanVien(int facilityId) { return List.of(); }
            @Override public List<RoleOption> layDanhSachVaiTro() { return List.of(); }
            @Override public List<PositionOption> layDanhSachChucVu() { return List.of(); }
            @Override public List<AttendanceRow> layBangChamCongTheoThang(int facilityId, int month, int year) { return List.of(); }
            @Override public void ghiNhanVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {}
            @Override public List<PayrollPeriodOption> layDanhSachKyLuong() { return List.of(); }
            @Override public List<PayrollRow> layBangLuongTheoKy(int periodId) { return List.of(); }
        };
        var giaoDich = new vn.clinicmanagement.application.common.TransactionBoundary() {
            @Override public <T> vn.clinicmanagement.application.common.KetQua<T> inTransaction(java.util.function.Supplier<vn.clinicmanagement.application.common.KetQua<T>> op) {
                return op.get();
            }
        };
        var auth = new KhoDuLieuNhanSuPhanQuyen(khoTrongBoNho);
        NhanSuKiemToanNhatKy kiemToan = (action, actorId, targetEmployeeId) -> {
            KiemToanHanhDongMa ma = switch (action) {
                case USER_CREATED -> KiemToanHanhDongMa.USER_CREATED;
                case USER_DEACTIVATED -> KiemToanHanhDongMa.USER_DEACTIVATED;
                case ROLE_ASSIGNMENT_CHANGED -> KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED;
                default -> KiemToanHanhDongMa.USER_UPDATED;
            };
            KiemToanHoTro.logAction(ma, KiemToanTaiNguyenLoai.EMPLOYEE, targetEmployeeId > 0 ? targetEmployeeId : null);
        };
        PBKDF2NhanVienMatKhauBoBam boBam = new PBKDF2NhanVienMatKhauBoBam();
        return new Services(
                new CreateNhanVienHandler(khoTrongBoNho, boBam, auth, kiemToan, giaoDich),
                new AssignNhanVienVaiTroHandler(khoTrongBoNho, (id, r) -> {}, auth, kiemToan, giaoDich),
                new UpdateNhanVienTrangThaiHandler(khoTrongBoNho, auth, kiemToan, giaoDich),
                congDocTrongBoNho,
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
