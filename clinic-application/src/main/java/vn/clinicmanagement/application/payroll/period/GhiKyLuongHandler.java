package vn.clinicmanagement.application.payroll.period;

import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;
import vn.clinicmanagement.application.payroll.interfaces.IQuanLyKyLuongRepository;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import java.util.function.Supplier;

/** Đường ghi của màn hình Nhân sự. Kỳ lương hiện dùng chung cho toàn hệ thống. */
public final class GhiKyLuongHandler {
    private static final BigDecimal SO_TIEN_TOI_DA = new BigDecimal("9999999999999999.99");

    private final IQuanLyKyLuongRepository khoLuuTruThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;

    public GhiKyLuongHandler(IQuanLyKyLuongRepository repository, PhanQuyenDichVu authorization,
                            IKiemToanWriteRepository audit, ITransactionBoundary transactions) {
        this.khoLuuTruThanhVien = repository;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
        this.quanLyGiaoDichThanhVien = transactions;
    }

    public KetQua<Integer> calculate(int month, int year, PhanQuyenNguCanh actor) {
        if (month < 1 || month > 12 || year < 1 || year > 9998) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Tháng hoặc năm của kỳ lương không hợp lệ.");
        }
        return execute(actor, KiemToanHanhDongMa.PAYROLL_CALCULATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                () -> khoLuuTruThanhVien.calculateKyLuong(YearMonth.of(year, month), actor.idNhanVien()));
    }

    public KetQua<Integer> create(int month, int year, PhanQuyenNguCanh actor) {
        if (month < 1 || month > 12 || year < 1 || year > 9998) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Tháng hoặc năm của kỳ lương không hợp lệ.");
        }
        return execute(actor, KiemToanHanhDongMa.PAYROLL_CALCULATED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                () -> khoLuuTruThanhVien.createKyLuong(YearMonth.of(year, month), actor.idNhanVien()));
    }

    public KetQua<KyLuongChotKiemTra> inspectClosing(int periodId, PhanQuyenNguCanh actor) {
        if (periodId <= 0) return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        if (!canClose(actor)) return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền kiểm tra chốt kỳ lương.");
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!canClose(actor)) return KetQua.failure("AUTHORIZATION_DENIED", "Phiên quản trị không còn hợp lệ.");
            return khoLuuTruThanhVien.checkDieuKienChotLuong(periodId);
        });
    }

    public KetQua<Integer> closeConfirmed(int periodId, String confirmationToken, PhanQuyenNguCanh actor) {
        if (periodId <= 0) return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        return execute(actor, KiemToanHanhDongMa.PAYROLL_PERIOD_LOCKED, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                () -> khoLuuTruThanhVien.closeKyLuongDaXacNhan(periodId, confirmationToken, actor.idNhanVien()));
    }

    public KetQua<Integer> setClosed(int periodId, boolean closed, PhanQuyenNguCanh actor) {
        if (periodId <= 0) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        }
        var hanhDong = closed ? KiemToanHanhDongMa.PAYROLL_PERIOD_LOCKED : KiemToanHanhDongMa.PAYROLL_PERIOD_REOPENED;
        return execute(actor, hanhDong, KiemToanTaiNguyenLoai.PAYROLL_PERIOD,
                () -> khoLuuTruThanhVien.updateTrangThaiKhoaKyLuong(periodId, closed, actor.idNhanVien()));
    }

    /** Phụ cấp và thù lao để trống sẽ lấy giá trị tự động theo dữ liệu nguồn. */
    public KetQua<Integer> adjust(int lineId, BigDecimal allowance, BigDecimal commission,
                                  BigDecimal deduction, PhanQuyenNguCanh actor) {
        if (lineId <= 0 || !validOptionalAmount(allowance) || !validOptionalAmount(commission)
                || deduction == null || !validOptionalAmount(deduction)) {
            return KetQua.failure("INVALID_PAYROLL_AMOUNT", "Số tiền phải không âm và có tối đa hai chữ số thập phân.");
        }
        return execute(actor, KiemToanHanhDongMa.PAYROLL_LINE_ADJUSTED, KiemToanTaiNguyenLoai.PAYROLL_LINE,
                () -> khoLuuTruThanhVien.adjustDongLuong(lineId, allowance, commission, deduction, actor.idNhanVien()));
    }

    public boolean canAccess(PhanQuyenNguCanh actor) {
        return vn.clinicmanagement.application.authorization.KiemTraQuyen.isAuthorized(phanQuyenThanhVien, actor,
                "NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_LUONG);
    }

    public boolean canManage(PhanQuyenNguCanh actor) {
        return vn.clinicmanagement.application.authorization.KiemTraQuyen.isAuthorized(phanQuyenThanhVien, actor,
                "NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.QUAN_LY_LUONG);
    }

    public boolean canClose(PhanQuyenNguCanh actor) {
        return vn.clinicmanagement.application.authorization.KiemTraQuyen.isAuthorized(phanQuyenThanhVien, actor,
                "NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.CHOT_KY_LUONG);
    }

    private boolean coQuyenGhi(PhanQuyenNguCanh actor, KiemToanHanhDongMa action) {
        return action == KiemToanHanhDongMa.PAYROLL_PERIOD_LOCKED
                || action == KiemToanHanhDongMa.PAYROLL_PERIOD_REOPENED ? canClose(actor) : canManage(actor);
    }

    private KetQua<Integer> execute(PhanQuyenNguCanh actor, KiemToanHanhDongMa action,
                                    KiemToanTaiNguyenLoai resource, Supplier<KetQua<Integer>> operation) {
        if (!coQuyenGhi(actor, action)) {
            return denied();
        }
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!coQuyenGhi(actor, action)) {
                return denied();
            }
            UUID lienKet = UUID.randomUUID();
            try {
                var ketQua = operation.get();
                if (ketQua.isSuccess()) {
                    kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                            actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(),
                            action, resource, ketQua.valueOrThrow(), KiemToanKetQua.SUCCESS, null,
                            Instant.now(), "DESKTOP", lienKet));
                }
                return ketQua;
            } catch (RuntimeException ex) {
                UngDungThatBaiChanDoanLoi.logUnexpectedFailure(action.name(), "TRANSACTION_FAILED", lienKet.toString(), ex);
                throw ex;
            }
        });
    }

    private static KetQua<Integer> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Chỉ quản trị viên có phiên và phân công hợp lệ được ghi kỳ lương.");
    }

    private static boolean validOptionalAmount(BigDecimal value) {
        return value == null || value.signum() >= 0 && value.stripTrailingZeros().scale() <= 2
                && value.compareTo(SO_TIEN_TOI_DA) <= 0;
    }
}
