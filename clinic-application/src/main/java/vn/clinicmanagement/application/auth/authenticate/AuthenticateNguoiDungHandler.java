package vn.clinicmanagement.application.auth.authenticate;

import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.interfaces.IXacMinhMatKhau;
import vn.clinicmanagement.application.auth.interfaces.INhanVienGioiHanDangNhapRepository;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class AuthenticateNguoiDungHandler implements ICommandHandler<AuthenticateNguoiDungCommand, DaXacThucNguoiDung> {
    private static final String KHONG_HOP_LE_THONG_TIN_XAC_THUC = "Tên đăng nhập hoặc mật khẩu không đúng.";
    private static final String THONG_BAO_KHONG_KHA_DUNG =
            "Không thể xác thực lúc này. Hãy kiểm tra kết nối cơ sở dữ liệu.";
    private static final String THONG_BAO_NO_VAI_TRO = "Tài khoản chưa được gán vai trò hoạt động.";
    private static final String THONG_BAO_NO_PHAM_VI = "Tài khoản chưa được gán cơ sở và khoa làm việc hợp lệ.";
    private static final int NGUONG_THAT_BAI = 5;
    private static final int SO_GIAY_CUA_SO = 15 * 60;
    private static final int SO_GIAY_BAN_DAU_DO_TRE = 30;
    private static final int SO_GIAY_TOI_DA_DO_TRE = 15 * 60;

    private final INhanVienRepository cacNhanVienThanhVien;
    private final INhanVienGioiHanDangNhapRepository gioiHanTanSuatKho;
    private final IXacMinhMatKhau matKhauBoBam;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final Clock dongHoThanhVien;

    public AuthenticateNguoiDungHandler(
            INhanVienRepository employees,
            INhanVienGioiHanDangNhapRepository throttleStore,
            IXacMinhMatKhau passwordHasher,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort,
            Clock clock) {
        this.cacNhanVienThanhVien = Objects.requireNonNull(employees, "employees");
        this.gioiHanTanSuatKho = Objects.requireNonNull(throttleStore, "throttleStore");
        this.matKhauBoBam = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.dongHoThanhVien = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public KetQua<DaXacThucNguoiDung> handle(AuthenticateNguoiDungCommand command) {
        if (command == null || command.username().isBlank()) {
            if (command != null) command.close();
            return auditAnonymousFailure();
        }

        char[] matKhau = command.passwordCopy();
        LoginAttempt dangNhapLanThu;
        try {
            KetQua<LoginAttempt> ketQuaGiaoDich = quanLyGiaoDichThanhVien.inTransaction(
                    () -> KetQua.success(attempt(command.username(), matKhau)));
            if (ketQuaGiaoDich == null || ketQuaGiaoDich.isFailure()) {
                return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
            }
            dangNhapLanThu = ketQuaGiaoDich.valueOrThrow();
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHENTICATE_USER", "AUTH_UNAVAILABLE", UUID.randomUUID().toString(), ex);
            return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
        } finally {
            Arrays.fill(matKhau, '\0');
            command.close();
        }
        if (dangNhapLanThu.maLoi() != null) {
            return KetQua.failure(dangNhapLanThu.maLoi(), dangNhapLanThu.thongDiepLoi());
        }
        try {
            return authenticateAssignments(dangNhapLanThu.nhanVien());
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHENTICATE_USER", "AUTH_UNAVAILABLE", UUID.randomUUID().toString(), ex);
            return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
        }
    }

    private LoginAttempt attempt(String username, char[] password) {
        NhanVien ungVien = cacNhanVienThanhVien.findTheoTenDangNhap(username).orElse(null);
        if (ungVien == null || ungVien.getId() == null || ungVien.getId() <= 0) {
            appendTransactionalAudit(null, KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                    KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_INVALID);
            return LoginAttempt.failure("AUTH_INVALID", KHONG_HOP_LE_THONG_TIN_XAC_THUC);
        }

        int maNhanVien = ungVien.getId();
        Optional<INhanVienGioiHanDangNhapRepository.Snapshot> anhChupTuyChon = gioiHanTanSuatKho.lockTaiKhoanDeCapNhat(maNhanVien);
        NhanVien nhanVien = cacNhanVienThanhVien.findTheoId(maNhanVien).orElse(null);
        if (nhanVien == null || !nhanVien.isHoatDong() || nhanVien.isDeleted() || anhChupTuyChon.isEmpty()) {
            appendTransactionalAudit(maNhanVien, KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                    KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_INVALID);
            return LoginAttempt.failure("AUTH_INVALID", KHONG_HOP_LE_THONG_TIN_XAC_THUC);
        }

        INhanVienGioiHanDangNhapRepository.Snapshot anhChup = anhChupTuyChon.orElseThrow();
        LocalDateTime csdlHienTai = anhChup.thoiDiemHienTaiCoSoDuLieu();
        if (csdlHienTai == null) throw new IllegalStateException("Throttle store returned no database time.");

        boolean trinhTuHetHan = anhChup.thoiDiemThatBaiGanNhat() == null
                || !anhChup.thoiDiemThatBaiGanNhat().isAfter(csdlHienTai.minusHours(24));
        if (!trinhTuHetHan
                && anhChup.soGiayTre() > 0
                && (anhChup.thoiDiemDuocPhepTiepTheo() == null
                || csdlHienTai.isBefore(anhChup.thoiDiemDuocPhepTiepTheo()))) {
            appendTransactionalAudit(maNhanVien, KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                    KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_THROTTLED);
            return LoginAttempt.failure("AUTH_INVALID", KHONG_HOP_LE_THONG_TIN_XAC_THUC);
        }

        if (!matKhauBoBam.xacMinhMatKhau(password, nhanVien.getPasswordHash())) {
            recordWrongPassword(maNhanVien, anhChup, csdlHienTai, trinhTuHetHan);
            appendTransactionalAudit(maNhanVien, KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                    KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_INVALID);
            return LoginAttempt.failure("AUTH_INVALID", KHONG_HOP_LE_THONG_TIN_XAC_THUC);
        }

        gioiHanTanSuatKho.resetTrangThaiDangNhap(maNhanVien);
        return LoginAttempt.verified(nhanVien);
    }

    private KetQua<DaXacThucNguoiDung> authenticateAssignments(NhanVien employee) {
        int maNhanVien = employee.getId();
        List<DaXacThucNguoiDung.RoleChoice> cacVaiTro = cacNhanVienThanhVien.getVaiTroDaPhanCong(maNhanVien).stream()
                .filter(role -> role != null && role.getId() != null && role.getId() > 0
                        && role.getTenVaiTro() != null && !role.getTenVaiTro().isBlank())
                .map(AuthenticateNguoiDungHandler::toRoleChoice)
                .toList();
        if (cacVaiTro.isEmpty()) {
            appendIndependentAudit(maNhanVien, KiemToanHanhDongMa.AUTH_LOGIN_DENIED_NO_ROLE,
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_NO_ROLE);
            return KetQua.failure("AUTH_NO_ROLE", THONG_BAO_NO_VAI_TRO);
        }

        List<DaXacThucNguoiDung.WorkScopeChoice> cacPhamVi = cacNhanVienThanhVien.getPhamViLamViecDaPhanCong(maNhanVien).stream()
                .filter(scope -> scope != null && scope.maCoSo() > 0 && scope.maKhoa() > 0
                        && scope.tenCoSo() != null && !scope.tenCoSo().isBlank()
                        && scope.tenKhoa() != null && !scope.tenKhoa().isBlank())
                .map(AuthenticateNguoiDungHandler::toWorkScopeChoice)
                .toList();
        if (cacPhamVi.isEmpty()) {
            appendIndependentAudit(maNhanVien, KiemToanHanhDongMa.AUTH_LOGIN_DENIED_NO_SCOPE,
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_NO_SCOPE);
            return KetQua.failure("AUTH_NO_SCOPE", THONG_BAO_NO_PHAM_VI);
        }

        return KetQua.success(new DaXacThucNguoiDung(employee.getId(), employee.getUsername(),
                employee.getHoTen(), cacVaiTro, cacPhamVi));
    }

    private void recordWrongPassword(
            int employeeId,
            INhanVienGioiHanDangNhapRepository.Snapshot snapshot,
            LocalDateTime databaseNow,
            boolean sequenceExpired) {
        boolean escalating = !sequenceExpired && snapshot.soGiayTre() > 0;
        boolean cuaSoHetHan = snapshot.thoiDiemMoCuaSo() == null
                || !databaseNow.isBefore(snapshot.thoiDiemMoCuaSo().plusSeconds(SO_GIAY_CUA_SO));
        LocalDateTime batDauKhoang;
        int soLuongThatBai;
        int soGiayDoTre;

        if (sequenceExpired || (!escalating && cuaSoHetHan)) {
            batDauKhoang = databaseNow;
            soLuongThatBai = 1;
            soGiayDoTre = 0;
        } else {
            batDauKhoang = snapshot.thoiDiemMoCuaSo();
            soLuongThatBai = snapshot.soLanThatBai() + 1;
            if (escalating) {
                soGiayDoTre = Math.min(snapshot.soGiayTre() * 2, SO_GIAY_TOI_DA_DO_TRE);
            } else {
                soGiayDoTre = soLuongThatBai >= NGUONG_THAT_BAI ? SO_GIAY_BAN_DAU_DO_TRE : 0;
            }
        }
        gioiHanTanSuatKho.recordDangNhapThatBai(employeeId, batDauKhoang, soLuongThatBai, soGiayDoTre);
    }

    private KetQua<DaXacThucNguoiDung> auditAnonymousFailure() {
        try {
            appendIndependentAudit(null, KiemToanHanhDongMa.AUTH_LOGIN_FAILED,
                    KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_INVALID);
            return KetQua.failure("AUTH_INVALID", KHONG_HOP_LE_THONG_TIN_XAC_THUC);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHENTICATE_USER", "AUTH_UNAVAILABLE", UUID.randomUUID().toString(), ex);
            return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
        }
    }

    private void appendTransactionalAudit(
            Integer employeeId,
            KiemToanHanhDongMa actionCode,
            KiemToanKetQua outcome,
            KiemToanLyDoMa reasonCode) {
        Integer hopLeMaNhanVien = employeeId != null && employeeId > 0 ? employeeId : null;
        congGhiKiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                hopLeMaNhanVien,
                null,
                null,
                null,
                null,
                actionCode,
                hopLeMaNhanVien == null ? null : KiemToanTaiNguyenLoai.EMPLOYEE,
                hopLeMaNhanVien,
                outcome,
                reasonCode,
                dongHoThanhVien.instant(),
                null,
                UUID.randomUUID()));
    }

    private void appendIndependentAudit(
            Integer employeeId,
            KiemToanHanhDongMa actionCode,
            KiemToanKetQua outcome,
            KiemToanLyDoMa reasonCode) {
        Integer hopLeMaNhanVien = employeeId != null && employeeId > 0 ? employeeId : null;
        congGhiKiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                hopLeMaNhanVien,
                null,
                null,
                null,
                null,
                actionCode,
                hopLeMaNhanVien == null ? null : KiemToanTaiNguyenLoai.EMPLOYEE,
                hopLeMaNhanVien,
                outcome,
                reasonCode,
                dongHoThanhVien.instant(),
                null,
                UUID.randomUUID()));
    }

    private static DaXacThucNguoiDung.RoleChoice toRoleChoice(VaiTro role) {
        String ma = role.getTenVaiTro().trim().toUpperCase(Locale.ROOT);
        String ten = switch (ma) {
            case "ADMIN" -> "Quản trị viên (Admin)";
            case "DOCTOR" -> "Bác sĩ điều trị (Doctor Station)";
            case "RECEPTIONIST" -> "Phòng Tiếp Đón - Lễ tân tiếp nhận";
            case "CASHIER" -> "Phòng Thu Ngân - Viện phí & Hóa đơn";
            case "PHARMACIST" -> "Kho Dược Trung Tâm - Dược sĩ cấp phát";
            case "LAB_TECH" -> "Khoa Chẩn Đoán Hình Ảnh & Thăm Dò";
            default -> role.getTenVaiTro().trim();
        };
        return new DaXacThucNguoiDung.RoleChoice(role.getId(), ma, ten);
    }

    private static DaXacThucNguoiDung.WorkScopeChoice toWorkScopeChoice(NhanVienWorkPhamVi scope) {
        return new DaXacThucNguoiDung.WorkScopeChoice(scope.maCoSo(), scope.tenCoSo(), scope.maKhoa(), scope.tenKhoa());
    }

    private record LoginAttempt(NhanVien nhanVien, String maLoi, String thongDiepLoi) {
        private static LoginAttempt verified(NhanVien employee) {
            return new LoginAttempt(employee, null, null);
        }

        private static LoginAttempt failure(String code, String message) {
            return new LoginAttempt(null, code, message);
        }
    }
}
