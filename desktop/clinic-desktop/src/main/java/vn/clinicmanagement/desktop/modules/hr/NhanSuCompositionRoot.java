package vn.clinicmanagement.desktop.modules.hr;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.hr.authorization.KhoDuLieuNhanSuPhanQuyen;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.hr.interfaces.IGhiNhatKyNhanSu;
import vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.security.PBKDF2BamMatKhauNhanVien;
import vn.clinicmanagement.application.hr.assign.AssignNhanVienVaiTroHandler;
import vn.clinicmanagement.application.hr.create.CreateNhanVienHandler;
import vn.clinicmanagement.application.hr.update.UpdateNhanVienTrangThaiHandler;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.CauHinhThamSoLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.QuanLyKyLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Composition root cho phân hệ Nhân sự, Chấm công và Tiền lương. */
public final class NhanSuCompositionRoot {

    public record Services(
            CreateNhanVienHandler createEmployee,
            AssignNhanVienVaiTroHandler assignRoles,
            UpdateNhanVienTrangThaiHandler updateStatus,
            INhanSuRepository readPort,
            GhiKyLuongHandler payroll,
            CauHinhThamSoLuongHandler payrollPolicy
    ) {
        public Services(CreateNhanVienHandler createEmployee, AssignNhanVienVaiTroHandler assignRoles,
                        UpdateNhanVienTrangThaiHandler updateStatus, INhanSuRepository readPort,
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

    // Tạo produc với nguồn tra cứu phiên hoạt động
    static Services createProduction(ITraCuuPhienHoatDong sessions) {
        JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(giaoDich);
        NhanVienRepository empRepo = new NhanVienRepository(nguonKetNoi);
        NhanSuRepository truyVanKhoLuuTru = new NhanSuRepository(nguonKetNoi);
        var xacThucDichVu = new PhanQuyenDichVu(sessions, empRepo, new HeThongRepository(nguonKetNoi));
        KhoDuLieuNhanSuPhanQuyen auth = new KhoDuLieuNhanSuPhanQuyen(empRepo, xacThucDichVu,
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh::current);
        IGhiNhatKyNhanSu kiemToan = (action, actorId, targetEmployeeId) -> {
            KiemToanHanhDongMa ma = switch (action) {
                case USER_CREATED -> KiemToanHanhDongMa.USER_CREATED;
                case USER_DEACTIVATED -> KiemToanHanhDongMa.USER_DEACTIVATED;
                case ROLE_ASSIGNMENT_CHANGED -> KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED;
                default -> KiemToanHanhDongMa.USER_UPDATED;
            };
            NhatKyKiemToanDesktop.logAction(ma, KiemToanTaiNguyenLoai.EMPLOYEE, targetEmployeeId > 0 ? targetEmployeeId : null);
        };
        PBKDF2BamMatKhauNhanVien boBam = new PBKDF2BamMatKhauNhanVien();

        var kiemToanKhoLuuTru = new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);

        return new Services(
                new CreateNhanVienHandler(empRepo, boBam, auth, kiemToan, giaoDich),
                new AssignNhanVienVaiTroHandler(empRepo, truyVanKhoLuuTru, auth, kiemToan, giaoDich),
                new UpdateNhanVienTrangThaiHandler(empRepo, auth, kiemToan, giaoDich),
                truyVanKhoLuuTru,
                new GhiKyLuongHandler(new QuanLyKyLuongRepository(nguonKetNoi), xacThucDichVu, kiemToanKhoLuuTru, giaoDich),
                new CauHinhThamSoLuongHandler(new CauHinhThamSoLuongRepository(nguonKetNoi), xacThucDichVu, kiemToanKhoLuuTru, giaoDich)
        );
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        INhanVienRepository khoTrongBoNho = new InMemoryEmployeeRepo();
        INhanSuRepository congDocTrongBoNho = new INhanSuRepository() {
            @Override public List<EmployeeRow> getDanhSachNhanVien(int facilityId) { return List.of(); }
            @Override public List<RoleOption> getDanhSachVaiTro() { return List.of(); }
            @Override public List<PositionOption> getDanhSachChucVu() { return List.of(); }
            @Override public List<AttendanceRow> getBangChamCongTheoThang(int facilityId, int month, int year) { return List.of(); }
            @Override public void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {}
            @Override public List<PayrollPeriodOption> getDanhSachKyLuong() { return List.of(); }
            @Override public List<PayrollRow> getBangLuongTheoKy(int periodId) { return List.of(); }
        };
        var giaoDich = new ITransactionBoundary() {
            @Override public <T> vn.clinicmanagement.application.common.KetQua<T> inTransaction(java.util.function.Supplier<vn.clinicmanagement.application.common.KetQua<T>> op) {
                return op.get();
            }
        };
        var auth = new KhoDuLieuNhanSuPhanQuyen(khoTrongBoNho);
        IGhiNhatKyNhanSu kiemToan = (action, actorId, targetEmployeeId) -> {
            KiemToanHanhDongMa ma = switch (action) {
                case USER_CREATED -> KiemToanHanhDongMa.USER_CREATED;
                case USER_DEACTIVATED -> KiemToanHanhDongMa.USER_DEACTIVATED;
                case ROLE_ASSIGNMENT_CHANGED -> KiemToanHanhDongMa.ROLE_ASSIGNMENT_CHANGED;
                default -> KiemToanHanhDongMa.USER_UPDATED;
            };
            NhatKyKiemToanDesktop.logAction(ma, KiemToanTaiNguyenLoai.EMPLOYEE, targetEmployeeId > 0 ? targetEmployeeId : null);
        };
        PBKDF2BamMatKhauNhanVien boBam = new PBKDF2BamMatKhauNhanVien();
        return new Services(
                new CreateNhanVienHandler(khoTrongBoNho, boBam, auth, kiemToan, giaoDich),
                new AssignNhanVienVaiTroHandler(khoTrongBoNho, (id, r) -> {}, auth, kiemToan, giaoDich),
                new UpdateNhanVienTrangThaiHandler(khoTrongBoNho, auth, kiemToan, giaoDich),
                congDocTrongBoNho,
                null
        );
    }

    private static final class InMemoryEmployeeRepo implements INhanVienRepository {
        @Override public Optional<NhanVien> findTheoId(int id) { return Optional.empty(); }
        @Override public List<NhanVien> getTatCa() { return List.of(); }
        @Override public PhanTrangKetQua<NhanVien> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<NhanVien> spec) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }
        @Override public List<NhanVien> findTheoTieuChi(ITieuChiLoc<NhanVien> spec) { return List.of(); }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<NhanVien> spec) { return false; }
        @Override public int demTheoTieuChi(ITieuChiLoc<NhanVien> spec) { return 0; }
        @Override public void them(NhanVien entity) {}
        @Override public void capNhat(NhanVien entity) {}
        @Override public void xoa(NhanVien entity) {}
        @Override public Optional<NhanVien> findTheoTenDangNhap(String username) { return Optional.empty(); }
        @Override public List<NhanVien> getDanhSachBacSiDangHoatDong(int maCoSo) { return List.of(); }
        @Override public List<String> getTenVaiTro(int employeeId) { return List.of("ADMIN"); }
        @Override public List<vn.clinicmanagement.domain.identity.VaiTro> getVaiTroDaPhanCong(int employeeId) { return List.of(); }
        @Override public List<vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi> getPhamViLamViecDaPhanCong(int employeeId) { return List.of(); }
        @Override public void recordDangNhapThanhCong(int employeeId, java.time.LocalDateTime loginAt) {}
    }
}
