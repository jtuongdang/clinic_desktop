package vn.clinicmanagement.domain.appointment;

import java.math.BigDecimal;

public interface ICongThanhToanLichHen {
    KetQuaTaoUrlThanhToan taoUrlThanhToanLichHen(
            int maLichHen, BigDecimal soTien, String moTa, String urlTraVe);

    KetQuaPhanHoiThanhToan xuLyPhanHoiThanhToanLichHen(String thamSoPhanHoi);

    record KetQuaTaoUrlThanhToan(
            boolean thanhCong, String urlThanhToan, String maGiaoDich, String thongBao) {}

    record KetQuaPhanHoiThanhToan(
            boolean thanhCong, int maLichHen, BigDecimal soTien,
            String maGiaoDich, String maPhanHoi, String thongBao) {}
}
