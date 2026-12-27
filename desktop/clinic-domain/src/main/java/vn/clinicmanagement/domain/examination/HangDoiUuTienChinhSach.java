package vn.clinicmanagement.domain.examination;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Objects;

/** Quy tắc xếp lượt đã tiếp nhận. Giờ đến quyết định đúng hạn, giờ hiện tại quyết định đến giờ. */
public final class HangDoiUuTienChinhSach {
    public record UngVien(int idLuotKham, int soThuTu, LocalDateTime gioDen, LocalDateTime gioHen) {
        public UngVien { Objects.requireNonNull(gioDen, "Thiếu giờ tiếp nhận."); }
    }
    public enum Nhom {
        CHO_LAU("Đã chờ lâu"), LICH_HEN_DUNG_GIO("Lịch hẹn đúng giờ"),
        THU_TU_TIEP_NHAN("Theo giờ tiếp nhận"), CHUA_DEN_GIO("Chưa đến giờ hẹn");
        private final String moTa;
        Nhom(String moTa) { this.moTa = moTa; }
        public String moTa() { return moTa; }
    }
    private final Duration choToiDa;
    private final Duration denMuonChoPhep;

    public HangDoiUuTienChinhSach(Duration choToiDa, Duration denMuonChoPhep) {
        if (choToiDa == null || choToiDa.isNegative() || choToiDa.isZero()
                || denMuonChoPhep == null || denMuonChoPhep.isNegative())
            throw new IllegalArgumentException("Cấu hình thời gian hàng chờ không hợp lệ.");
        this.choToiDa = choToiDa;
        this.denMuonChoPhep = denMuonChoPhep;
    }
    public LocalDateTime batDauCho(UngVien u) {
        return u.gioHen() != null && u.gioHen().isAfter(u.gioDen()) ? u.gioHen() : u.gioDen();
    }
    public Nhom nhom(UngVien u, LocalDateTime now) {
        if (u.gioHen() != null && now.isBefore(u.gioHen())) return Nhom.CHUA_DEN_GIO;
        if (!now.isBefore(batDauCho(u).plus(choToiDa))) return Nhom.CHO_LAU;
        if (u.gioHen() != null && !u.gioDen().isAfter(u.gioHen().plus(denMuonChoPhep)))
            return Nhom.LICH_HEN_DUNG_GIO;
        return Nhom.THU_TU_TIEP_NHAN;
    }
    public Comparator<UngVien> thuTu(LocalDateTime now) {
        return Comparator.comparingInt((UngVien u) -> nhom(u, now).ordinal())
                .thenComparing(u -> nhom(u, now) == Nhom.LICH_HEN_DUNG_GIO ? u.gioHen() : batDauCho(u))
                .thenComparing(UngVien::gioDen)
                .thenComparingInt(UngVien::soThuTu).thenComparingInt(UngVien::idLuotKham);
    }
    /** Chọn trong một lần duyệt, dùng bộ nhớ cố định kể cả khi hàng chờ dài. */
    public UngVien chon(UngVien hienTai, UngVien moi, LocalDateTime now) {
        if (nhom(moi, now) == Nhom.CHUA_DEN_GIO) return hienTai;
        return hienTai == null || thuTu(now).compare(moi, hienTai) < 0 ? moi : hienTai;
    }
}
