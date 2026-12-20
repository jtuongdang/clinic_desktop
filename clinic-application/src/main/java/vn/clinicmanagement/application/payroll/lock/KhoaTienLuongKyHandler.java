package vn.clinicmanagement.application.payroll.lock;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.payroll.interfaces.IGhiKiemToanKhoaKyLuong;
import vn.clinicmanagement.application.payroll.audit.TienLuongKyDaKhoaKiemToan;
import vn.clinicmanagement.domain.payroll.repository.ITienLuongRepository;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class KhoaTienLuongKyHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<KhoaTienLuongKyCommand, KhoaTienLuongKyBienNhan> {

    private static final String KIEM_TOAN_HANH_DONG = "PAYROLL_PERIOD_LOCKED";

    private final ITienLuongRepository bangLuongKhoLuuTru;
    private final IGhiKiemToanKhoaKyLuong congGhiKiemToanThanhVien;

    public KhoaTienLuongKyHandler(
            ITienLuongRepository payrollRepository,
            IGhiKiemToanKhoaKyLuong auditWritePort) {
        this.bangLuongKhoLuuTru = Objects.requireNonNull(payrollRepository, "payrollRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<KhoaTienLuongKyBienNhan> handle(KhoaTienLuongKyCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh chốt kỳ lương không được để trống.");
        }
        PhanQuyenNguCanh phanQuyen = command.nguCanhPhanQuyen();
        if (!duocPhep(phanQuyen, "NHAN_SU", HanhDongQuyen.CHOT_KY_LUONG)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền chốt kỳ lương.");
        }
        KiemToanTacNhanNguCanh nguoiThucHien = command.nguCanhTacNhanKiemToan();
        if (nguoiThucHien == null || nguoiThucHien.idNhanVien() != phanQuyen.idNhanVien()
                || !nguoiThucHien.maVaiTro().equals(phanQuyen.maVaiTro())) {
            return KetQua.failure("AUDIT_ACTOR_REQUIRED", "Thiếu ngữ cảnh kiểm toán phù hợp với người thao tác.");
        }
        if (command.idKyLuong() <= 0) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        }

        KyLuong ky = bangLuongKhoLuuTru.getKyLuongTheoMa(command.idKyLuong()).orElse(null);
        if (ky == null) {
            return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
        }
        if (!ky.isDaChot()) {
            ky.setDaChot(true);
            KyLuong daLuu = bangLuongKhoLuuTru.saveKyLuong(ky);
            if (daLuu == null) {
                return KetQua.failure("PAYROLL_PERIOD_LOCK_FAILED", "Không thể chốt kỳ lương.");
            }
        }

        congGhiKiemToanThanhVien.recordNhatKyKhoaKyLuongDocLap(new TienLuongKyDaKhoaKiemToan(
                command.idKyLuong(),
                nguoiThucHien.idNhanVien(),
                nguoiThucHien.idVaiTro(),
                nguoiThucHien.maVaiTro().toUpperCase(Locale.ROOT),
                Instant.now(),
                KIEM_TOAN_HANH_DONG));
        return KetQua.success(new KhoaTienLuongKyBienNhan(command.idKyLuong(), true));
    }

}
