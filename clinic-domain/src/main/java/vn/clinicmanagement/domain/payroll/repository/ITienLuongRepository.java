package vn.clinicmanagement.domain.payroll.repository;

import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.util.List;
import java.util.Optional;

/**
 * Cổng ứng dụng để lưu kỳ lương và bảng lương.
 */
public interface ITienLuongRepository {
    Optional<KyLuong> getKyLuongTheoMa(int periodId);

    Optional<KyLuong> getKyLuongTheoThangNam(int month, int year);

    KyLuong saveKyLuong(KyLuong period);

    BangLuong saveBangLuong(BangLuong payroll);

    List<BangLuong> getBangLuongTheoMaKyLuong(int periodId);
}
