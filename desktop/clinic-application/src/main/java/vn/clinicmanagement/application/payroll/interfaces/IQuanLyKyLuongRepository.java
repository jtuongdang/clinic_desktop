package vn.clinicmanagement.application.payroll.interfaces;

import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;

import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Ghi bảng lương theo tháng trong giao dịch do lớp ứng dụng quản lý. */
public interface IQuanLyKyLuongRepository {
    KetQua<Integer> createKyLuong(YearMonth month, int actorId);
    KetQua<Integer> calculateKyLuong(YearMonth month, int actorId);
    default KetQua<KyLuongChotKiemTra> checkDieuKienChotLuong(int periodId) {
        return KetQua.failure("PAYROLL_CLOSE_UNAVAILABLE", "Chưa kết nối chức năng kiểm tra chốt kỳ lương.");
    }
    default KetQua<Integer> closeKyLuongDaXacNhan(int periodId, String confirmationToken, int actorId) {
        return KetQua.failure("PAYROLL_CLOSE_UNAVAILABLE", "Chưa kết nối chức năng xác nhận chốt kỳ lương.");
    }
    KetQua<Integer> updateTrangThaiKhoaKyLuong(int periodId, boolean closed, int actorId);
    KetQua<Integer> adjustDongLuong(int lineId, BigDecimal allowanceOverride, BigDecimal commissionOverride,
                           BigDecimal deduction, int actorId);
}
