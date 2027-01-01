package vn.clinicmanagement.application.billing.shift;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IChotCaThuNganRepository {
    /** Tiền một ngày chưa chốt của một thu ngân. Tiền mặt phải nộp = thu tiền mặt trừ hoàn tiền mặt. */
    record NgayChuaChot(LocalDate ngay, int soPhieuThu, int soPhieuHoan, BigDecimal tienMatThu, BigDecimal khongTienMatThu,
                        BigDecimal tienMatHoan, BigDecimal khongTienMatHoan) {
        public BigDecimal tienMatPhaiNop() { return tienMatThu.subtract(tienMatHoan); }
    }
    record BienBan(int id, LocalDate ngay, int maNhanVien, String thuNgan, int soPhieuThu, int soPhieuHoan, BigDecimal tienMatThu,
                   BigDecimal khongTienMatThu, BigDecimal tienMatHoan, BigDecimal khongTienMatHoan, BigDecimal tienMatThucDem,
                   BigDecimal chenhLech, String ghiChu, LocalDateTime chotLuc) {}

    List<NgayChuaChot> getNgayChuaChot(int coSo, int nhanVien);
    List<BienBan> getBienBan(int coSo, Integer nhanVien, LocalDate tu, LocalDate den);
    /** Gắn mọi phiếu chưa chốt của ngày vào biên bản mới. Ném IllegalStateException nếu số phiếu khác số người dùng đã xem. */
    BienBan chot(int coSo, int nhanVien, LocalDate ngay, int soPhieuDaXem, BigDecimal tienMatThucDem, String ghiChu);
}
