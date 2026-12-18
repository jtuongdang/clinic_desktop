package vn.clinicmanagement.domain.common.events;

public class ThapTonKhoCanhBaoSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maMatHangThanhVien;
    private final String tenMatHangThanhVien;
    private final java.math.BigDecimal hienTaiTonKho;
    private final java.math.BigDecimal nguongThanhVien;

    public ThapTonKhoCanhBaoSuKien(int itemId, String itemName, java.math.BigDecimal currentStock, java.math.BigDecimal threshold) {
        super();
        this.maMatHangThanhVien = itemId;
        this.tenMatHangThanhVien = itemName;
        this.hienTaiTonKho = currentStock;
        this.nguongThanhVien = threshold;
    }

    public int getItemId() { return maMatHangThanhVien; }
    public String getItemName() { return tenMatHangThanhVien; }
    public java.math.BigDecimal getCurrentStock() { return hienTaiTonKho; }
    public java.math.BigDecimal getThreshold() { return nguongThanhVien; }
}
