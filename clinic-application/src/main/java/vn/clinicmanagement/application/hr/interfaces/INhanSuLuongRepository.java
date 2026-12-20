package vn.clinicmanagement.application.hr.interfaces;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Cổng đọc kỳ lương và bảng lương trong phân hệ Nhân sự. */
public interface INhanSuLuongRepository {

    record PayrollPeriodOption(int id, String ten, int thang, int nam, boolean daChot) {
        @Override
        public String toString() {
            return ten + (daChot ? " (Đã chốt)" : "");
        }
    }

    record PayrollPeriodSummary(
            int id,
            String ten,
            int thang,
            int nam,
            LocalDate ngayBatDau,
            LocalDate ngayKetThuc,
            boolean daChot,
            int soNhanVien,
            BigDecimal tongLuongThucLanh
    ) {}

    record PayrollRow(
            int id,
            String maNhanVien,
            String hoTen,
            String tenChucVu,
            BigDecimal luongCoBan,
            BigDecimal heSo,
            BigDecimal phuCap,
            BigDecimal hoaHongKham,
            BigDecimal khoanTru,
            BigDecimal luongThucLanh,
            boolean phuCapThuCong,
            boolean hoaHongThuCong
    ) {
        /** Earned base snapshot, separate from the contractual monthly salary. */
        public BigDecimal luongTheoCong() {
            return luongThucLanh.subtract(phuCap).subtract(hoaHongKham).add(khoanTru);
        }
    }

    List<PayrollPeriodOption> getDanhSachKyLuong();

    List<PayrollRow> getBangLuongTheoKy(int periodId);

    default List<PayrollPeriodSummary> getTongHopCacKyLuong() {
        return getDanhSachKyLuong().stream()
                .map(p -> new PayrollPeriodSummary(
                        p.id(), p.ten(), p.thang(), p.nam(),
                        LocalDate.of(p.nam(), p.thang(), 1),
                        LocalDate.of(p.nam(), p.thang(), 1).withDayOfMonth(LocalDate.of(p.nam(), p.thang(), 1).lengthOfMonth()),
                        p.daChot(), 0, BigDecimal.ZERO))
                .toList();
    }
}
