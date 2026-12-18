package vn.clinicmanagement.application.payroll.ports;

import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.util.List;
import java.util.Optional;

/**
 * Cổng ứng dụng để lưu kỳ lương và bảng lương.
 */
public interface TienLuongRepository {
    Optional<KyLuong> layKyLuongTheoMa(int periodId);

    Optional<KyLuong> layKyLuongTheoThangNam(int month, int year);

    KyLuong luuKyLuong(KyLuong period);

    BangLuong luuBangLuong(BangLuong payroll);

    List<BangLuong> layBangLuongTheoMaKyLuong(int periodId);
}
