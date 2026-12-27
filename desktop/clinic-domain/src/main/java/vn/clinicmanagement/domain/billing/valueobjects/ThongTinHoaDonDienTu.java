package vn.clinicmanagement.domain.billing.valueobjects;

import java.io.Serializable;

/** Value Object bất biến biểu diễn thông tin phát hành hóa đơn điện tử (HĐĐT). */
public record ThongTinHoaDonDienTu(String soHoaDonDienTu, String maTraCuuHddt) implements Serializable {
    public static final ThongTinHoaDonDienTu RONG = new ThongTinHoaDonDienTu(null, null);

    public boolean isDaPhatHanh() {
        return soHoaDonDienTu != null && !soHoaDonDienTu.isBlank();
    }
}
