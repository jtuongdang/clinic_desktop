package vn.clinicmanagement.application.payroll.ports;

import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;

import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Ghi bảng lương theo tháng trong giao dịch do lớp ứng dụng quản lý. */
public interface GhiKyLuongRepository {
    KetQua<Integer> taoKyLuong(YearMonth month, int actorId);
    KetQua<Integer> tinhKyLuong(YearMonth month, int actorId);
    default KetQua<KyLuongChotKiemTra> inspectClosing(int periodId) {
        return KetQua.failure("PAYROLL_CLOSE_UNAVAILABLE", "Chưa kết nối chức năng kiểm tra chốt kỳ lương.");
    }
    default KetQua<Integer> chotKyLuongDaXacNhan(int periodId, String confirmationToken, int actorId) {
        return KetQua.failure("PAYROLL_CLOSE_UNAVAILABLE", "Chưa kết nối chức năng xác nhận chốt kỳ lương.");
    }
    KetQua<Integer> capNhatTrangThaiKhoaKyLuong(int periodId, boolean closed, int actorId);
    KetQua<Integer> dieuChinhDongLuong(int lineId, BigDecimal allowanceOverride, BigDecimal commissionOverride,
                           BigDecimal deduction, int actorId);
}
