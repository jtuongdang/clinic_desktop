package vn.clinicmanagement.domain.inventory.valueobjects;

import java.io.Serializable;
import java.math.BigDecimal;

/** Value Object bất biến kiểm tra ngưỡng tồn kho tối thiểu và tối đa của mặt hàng. */
public record NguongTonKho(BigDecimal tonToiThieu, BigDecimal tonToiDa) implements Serializable {
    public NguongTonKho {
        tonToiThieu = tonToiThieu != null ? tonToiThieu : BigDecimal.ZERO;
        tonToiDa = tonToiDa != null ? tonToiDa : new BigDecimal("1000000");
        if (tonToiThieu.signum() < 0) throw new IllegalArgumentException("Tồn tối thiểu không được âm.");
        if (tonToiDa.compareTo(tonToiThieu) < 0) throw new IllegalArgumentException("Tồn tối đa không thể nhỏ hơn tồn tối thiểu.");
    }

    public boolean isDuoiNguongToiThieu(BigDecimal soLuongHienTai) {
        return soLuongHienTai != null && tonToiThieu.signum() > 0 && soLuongHienTai.compareTo(tonToiThieu) <= 0;
    }

    public boolean isVuotNguongToiDa(BigDecimal soLuongHienTai) {
        return soLuongHienTai != null && soLuongHienTai.compareTo(tonToiDa) > 0;
    }
}
