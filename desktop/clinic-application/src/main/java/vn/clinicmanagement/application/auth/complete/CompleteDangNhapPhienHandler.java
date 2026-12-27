package vn.clinicmanagement.application.auth.complete;

import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Hoàn tất đăng nhập sau khi người dùng chọn đúng một vai trò và một phạm vi cơ sở/khoa đã được phân công; cập nhật thời điểm đăng nhập gần nhất và ghi `AUTH_LOGIN_SUCCESS` nguyên tử trong cùng giao dịch.
 */
public final class CompleteDangNhapPhienHandler
        implements ICommandHandler<CompleteDangNhapPhienCommand, DaHoanTatDangNhapPhien> {
    private static final String THONG_BAO_LUA_CHON_BAT_BUOC =
            "Vui lòng chọn một vai trò và một cơ sở/khoa làm việc.";
    private static final String THONG_BAO_KHONG_HOP_LE_LUA_CHON =
            "Vai trò hoặc phạm vi làm việc đã chọn không thuộc danh sách được phân quyền.";
    private static final String THONG_BAO_KHONG_KHA_DUNG =
            "Không thể hoàn tất đăng nhập lúc này. Hãy kiểm tra kết nối cơ sở dữ liệu.";
    private static final Pattern MAY_TRAM_ID_MAU =
            Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,99}");

    private final INhanVienRepository cacNhanVienThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final Clock dongHoThanhVien;

    public CompleteDangNhapPhienHandler(
            INhanVienRepository employees,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort) {
        this(employees, transactions, auditWritePort, Clock.systemUTC());
    }

    public CompleteDangNhapPhienHandler(
            INhanVienRepository employees,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort,
            Clock clock) {
        this.cacNhanVienThanhVien = Objects.requireNonNull(employees, "employees");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.dongHoThanhVien = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public KetQua<DaHoanTatDangNhapPhien> handle(CompleteDangNhapPhienCommand command) {
        if (command == null
                || command.nguoiDungDaXacThuc() == null
                || command.vaiTroDuocChon() == null
                || command.phamViLamViecDuocChon() == null) {
            return KetQua.failure("AUTH_SELECTION_REQUIRED", THONG_BAO_LUA_CHON_BAT_BUOC);
        }

        DaXacThucNguoiDung nguoiDung = command.nguoiDungDaXacThuc();
        if (nguoiDung.idNguoiDung() <= 0 || nguoiDung.tenTaiKhoan() == null || nguoiDung.tenTaiKhoan().isBlank()
                || nguoiDung.hoTen() == null || nguoiDung.hoTen().isBlank()) {
            return KetQua.failure("AUTH_INVALID_SELECTION", THONG_BAO_KHONG_HOP_LE_LUA_CHON);
        }

        DaXacThucNguoiDung.RoleChoice vaiTroKhop = nguoiDung.cacVaiTro().stream()
                .filter(role -> role.equals(command.vaiTroDuocChon()))
                .findFirst()
                .orElse(null);
        if (vaiTroKhop == null) {
            return KetQua.failure("AUTH_INVALID_ROLE_SELECTION", THONG_BAO_KHONG_HOP_LE_LUA_CHON);
        }

        DaXacThucNguoiDung.WorkScopeChoice phamViKhop = nguoiDung.cacPhamViLamViec().stream()
                .filter(scope -> scope.equals(command.phamViLamViecDuocChon()))
                .findFirst()
                .orElse(null);
        if (phamViKhop == null) {
            return KetQua.failure("AUTH_INVALID_SCOPE_SELECTION", THONG_BAO_KHONG_HOP_LE_LUA_CHON);
        }

        Instant occurredAtUtc = dongHoThanhVien.instant();
        LocalDateTime dangNhapTaiUtc = LocalDateTime.ofInstant(occurredAtUtc, ZoneOffset.UTC);
        UUID maLienKet = command.maTuongQuan() != null ? command.maTuongQuan() : UUID.randomUUID();
        String maMayTram = normalizeWorkstationId(command.idMayTram());
        String daChuanHoaMaVaiTro = vaiTroKhop.ma().trim().toUpperCase(Locale.ROOT);

        try {
            KetQua<DaHoanTatDangNhapPhien> ketQuaGiaoDich = quanLyGiaoDichThanhVien.inTransaction(() -> {
                try {
                    NhanVien hienTaiNhanVien = cacNhanVienThanhVien.findTheoId(nguoiDung.idNguoiDung()).orElse(null);
                    if (hienTaiNhanVien == null || !hienTaiNhanVien.isHoatDong() || hienTaiNhanVien.isDeleted()) {
                        return KetQua.failure("AUTH_INVALID_SELECTION", THONG_BAO_KHONG_HOP_LE_LUA_CHON);
                    }
                    boolean vaiTroVanDuocGan = cacNhanVienThanhVien.getVaiTroDaPhanCong(nguoiDung.idNguoiDung()).stream()
                            .anyMatch(role -> role.getId() != null
                                    && role.getId() == vaiTroKhop.id()
                                    && role.getTenVaiTro() != null
                                    && role.getTenVaiTro().trim().equalsIgnoreCase(vaiTroKhop.ma()));
                    boolean phamViVanDuocGan = cacNhanVienThanhVien.getPhamViLamViecDaPhanCong(nguoiDung.idNguoiDung()).stream()
                            .map(CompleteDangNhapPhienHandler::toWorkScopeChoice)
                            .anyMatch(phamViKhop::equals);
                    if (!vaiTroVanDuocGan || !phamViVanDuocGan) {
                        return KetQua.failure("AUTH_INVALID_SELECTION", THONG_BAO_KHONG_HOP_LE_LUA_CHON);
                    }
                    cacNhanVienThanhVien.recordDangNhapThanhCong(nguoiDung.idNguoiDung(), dangNhapTaiUtc);
                    congGhiKiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                            nguoiDung.idNguoiDung(),
                            vaiTroKhop.id(),
                            daChuanHoaMaVaiTro,
                            phamViKhop.idCoSo(),
                            phamViKhop.idKhoa(),
                            KiemToanHanhDongMa.AUTH_LOGIN_SUCCESS,
                            KiemToanTaiNguyenLoai.EMPLOYEE,
                            nguoiDung.idNguoiDung(),
                            KiemToanKetQua.SUCCESS,
                            null,
                            occurredAtUtc,
                            maMayTram,
                            maLienKet));
                    return KetQua.success(new DaHoanTatDangNhapPhien(
                            nguoiDung.idNguoiDung(),
                            nguoiDung.tenTaiKhoan(),
                            nguoiDung.hoTen(),
                            vaiTroKhop,
                            phamViKhop,
                            maLienKet,
                            occurredAtUtc));
                } catch (RuntimeException ex) {
                    UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                            "COMPLETE_LOGIN_SESSION", "AUTH_UNAVAILABLE", maLienKet.toString(), ex);
                    return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
                }
            });
            if (ketQuaGiaoDich == null) {
                return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
            }
            return ketQuaGiaoDich;
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "COMPLETE_LOGIN_SESSION", "AUTH_UNAVAILABLE", maLienKet.toString(), ex);
            return KetQua.failure("AUTH_UNAVAILABLE", THONG_BAO_KHONG_KHA_DUNG);
        }
    }

    private static DaXacThucNguoiDung.WorkScopeChoice toWorkScopeChoice(NhanVienWorkPhamVi scope) {
        return new DaXacThucNguoiDung.WorkScopeChoice(
                scope.maCoSo(), scope.tenCoSo(), scope.maKhoa(), scope.tenKhoa());
    }

    private static String normalizeWorkstationId(String workstationId) {
        if (workstationId == null || workstationId.isBlank()) return null;
        String trimmed = workstationId.trim();
        return MAY_TRAM_ID_MAU.matcher(trimmed).matches() ? trimmed : null;
    }
}
