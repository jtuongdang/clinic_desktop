package vn.clinicmanagement.application.payroll.lock;

import vn.clinicmanagement.application.payroll.audit.TienLuongKiemToanWriteConnection;
import vn.clinicmanagement.application.payroll.audit.TienLuongKyDaKhoaKiemToan;
import vn.clinicmanagement.application.payroll.ports.TienLuongRepository;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class KhoaTienLuongKyHandler
        implements CommandHandler<KhoaTienLuongKyCommand, KhoaTienLuongKyBienNhan> {

    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("ADMIN", "HR_ADMIN");
    private static final String KIEM_TOAN_HANH_DONG = "PAYROLL_PERIOD_LOCKED";

    private final TienLuongRepository bangLuongKhoLuuTru;
    private final TienLuongKiemToanWriteConnection congGhiKiemToanThanhVien;

    public KhoaTienLuongKyHandler(
            TienLuongRepository payrollRepository,
            TienLuongKiemToanWriteConnection auditWritePort) {
        this.bangLuongKhoLuuTru = Objects.requireNonNull(payrollRepository, "payrollRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<KhoaTienLuongKyBienNhan> handle(KhoaTienLuongKyCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh chốt kỳ lương không được để trống.");
        }
        PhanQuyenNguCanh phanQuyen = command.nguCanhPhanQuyen();
        if (phanQuyen == null || !phanQuyen.isValid()
                || !isRoleAllowed(phanQuyen.maVaiTro())) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ ADMIN hoặc HR_ADMIN được chốt kỳ lương.");
        }
        KiemToanTacNhanNguCanh nguoiThucHien = command.nguCanhTacNhanKiemToan();
        if (nguoiThucHien == null || nguoiThucHien.idNhanVien() != phanQuyen.idNhanVien()
                || !nguoiThucHien.maVaiTro().equals(phanQuyen.maVaiTro())) {
            return KetQua.failure("AUDIT_ACTOR_REQUIRED", "Thiếu ngữ cảnh kiểm toán phù hợp với người thao tác.");
        }
        if (command.idKyLuong() <= 0) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        }

        KyLuong ky = bangLuongKhoLuuTru.layKyLuongTheoMa(command.idKyLuong()).orElse(null);
        if (ky == null) {
            return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
        }
        if (!ky.isDaChot()) {
            ky.setDaChot(true);
            KyLuong daLuu = bangLuongKhoLuuTru.luuKyLuong(ky);
            if (daLuu == null) {
                return KetQua.failure("PAYROLL_PERIOD_LOCK_FAILED", "Không thể chốt kỳ lương.");
            }
        }

        congGhiKiemToanThanhVien.ghiNhatKyKhoaKyLuongDocLap(new TienLuongKyDaKhoaKiemToan(
                command.idKyLuong(),
                nguoiThucHien.idNhanVien(),
                nguoiThucHien.idVaiTro(),
                nguoiThucHien.maVaiTro().toUpperCase(Locale.ROOT),
                Instant.now(),
                KIEM_TOAN_HANH_DONG));
        return KetQua.success(new KhoaTienLuongKyBienNhan(command.idKyLuong(), true));
    }

    private boolean isRoleAllowed(String roleCode) {
        return roleCode != null && DUOC_PHEP_CAC_VAI_TRO.contains(roleCode.trim().toUpperCase(Locale.ROOT));
    }
}
