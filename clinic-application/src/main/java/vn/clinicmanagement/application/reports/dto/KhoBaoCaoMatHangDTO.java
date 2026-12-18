package vn.clinicmanagement.application.reports.dto;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * DTO chi tiết từng dòng mặt hàng / lô tồn kho dược phẩm (RPT-01).
 * Hỗ trợ hiển thị trên bảng phân tích và ánh xạ 7 cột chuẩn của ClinicReportPanel.
 */
public class KhoBaoCaoMatHangDTO {

    private final int stt;
    private final int maMatHangThanhVien;
    private final String maPhanTuThanhVien;
    private final String tenMatHangThanhVien;
    private final String donViThanhVien;
    private final int maKhoThanhVien;
    private final String tenKhoThanhVien;
    private final String soLoThanhVien;
    private final LocalDate ngayHetHanThanhVien;
    private final BigDecimal moDauTonKho;
    private final BigDecimal nhapKho;
    private final BigDecimal xuatKhoThanhVien;
    private final BigDecimal chotTonKho;
    private final BigDecimal donGiaThanhVien;
    private final BigDecimal giaBanLeThanhVien;
    private final BigDecimal giaTriTong;
    private final Long soNgayToHanDungThanhVien;
    private final boolean daHetHanThanhVien;
    private final boolean laGanHanDungThanhVien;
    private final boolean laThapTonKhoThanhVien;
    private final String trangThaiThanhVien2;
    private final String ghiChuThanhVien;

    public KhoBaoCaoMatHangDTO(int stt, int itemId, String itemCode, String itemName,
                                  String unit, int warehouseId, String warehouseName,
                                  String batchNumber, LocalDate expiryDate,
                                  BigDecimal openingStock, BigDecimal inflowStock, BigDecimal outflowStock,
                                  BigDecimal closingStock, BigDecimal unitPrice, BigDecimal retailPrice,
                                  BigDecimal totalValue, Long daysToExpiry,
                                  boolean isExpired, boolean isNearExpiry, boolean isLowStock,
                                  String status, String note) {
        this.stt = stt;
        this.maMatHangThanhVien = itemId;
        this.maPhanTuThanhVien = itemCode != null ? itemCode : "";
        this.tenMatHangThanhVien = itemName != null ? itemName : "";
        this.donViThanhVien = unit != null ? unit : "Hộp";
        this.maKhoThanhVien = warehouseId;
        this.tenKhoThanhVien = warehouseName != null ? warehouseName : "";
        this.soLoThanhVien = batchNumber != null ? batchNumber : "";
        this.ngayHetHanThanhVien = expiryDate;
        this.moDauTonKho = openingStock != null ? openingStock : BigDecimal.ZERO;
        this.nhapKho = inflowStock != null ? inflowStock : BigDecimal.ZERO;
        this.xuatKhoThanhVien = outflowStock != null ? outflowStock : BigDecimal.ZERO;
        this.chotTonKho = closingStock != null ? closingStock : BigDecimal.ZERO;
        this.donGiaThanhVien = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        this.giaBanLeThanhVien = retailPrice != null ? retailPrice : BigDecimal.ZERO;
        this.giaTriTong = totalValue != null ? totalValue : BigDecimal.ZERO;
        this.soNgayToHanDungThanhVien = daysToExpiry;
        this.daHetHanThanhVien = isExpired;
        this.laGanHanDungThanhVien = isNearExpiry;
        this.laThapTonKhoThanhVien = isLowStock;
        this.trangThaiThanhVien2 = status != null ? status : "BÌNH THƯỜNG";
        this.ghiChuThanhVien = note != null ? note : "";
    }

    public int getStt() { return stt; }
    public int stt() { return stt; }

    public int getItemId() { return maMatHangThanhVien; }
    public int itemId() { return maMatHangThanhVien; }

    public String getItemCode() { return maPhanTuThanhVien; }
    public String itemCode() { return maPhanTuThanhVien; }

    public String getItemName() { return tenMatHangThanhVien; }
    public String itemName() { return tenMatHangThanhVien; }

    public String getUnit() { return donViThanhVien; }
    public String unit() { return donViThanhVien; }

    public int getWarehouseId() { return maKhoThanhVien; }
    public int warehouseId() { return maKhoThanhVien; }

    public String getWarehouseName() { return tenKhoThanhVien; }
    public String warehouseName() { return tenKhoThanhVien; }

    public String getBatchNumber() { return soLoThanhVien; }
    public String batchNumber() { return soLoThanhVien; }
    public String getSoLo() { return soLoThanhVien; }
    public String soLo() { return soLoThanhVien; }

    public LocalDate getExpiryDate() { return ngayHetHanThanhVien; }
    public LocalDate expiryDate() { return ngayHetHanThanhVien; }
    public LocalDate getHanSuDung() { return ngayHetHanThanhVien; }
    public LocalDate hanSuDung() { return ngayHetHanThanhVien; }

    public BigDecimal getOpeningStock() { return moDauTonKho; }
    public BigDecimal openingStock() { return moDauTonKho; }

    public BigDecimal getInflowStock() { return nhapKho; }
    public BigDecimal inflowStock() { return nhapKho; }

    public BigDecimal getOutflowStock() { return xuatKhoThanhVien; }
    public BigDecimal outflowStock() { return xuatKhoThanhVien; }

    public BigDecimal getClosingStock() { return chotTonKho; }
    public BigDecimal closingStock() { return chotTonKho; }
    public BigDecimal getQuantity() { return chotTonKho; }
    public BigDecimal quantity() { return chotTonKho; }
    public BigDecimal getSoLuongTon() { return chotTonKho; }
    public BigDecimal soLuongTon() { return chotTonKho; }

    public BigDecimal getUnitPrice() { return donGiaThanhVien; }
    public BigDecimal unitPrice() { return donGiaThanhVien; }
    public BigDecimal getGiaNhap() { return donGiaThanhVien; }
    public BigDecimal giaNhap() { return donGiaThanhVien; }

    public BigDecimal getRetailPrice() { return giaBanLeThanhVien; }
    public BigDecimal retailPrice() { return giaBanLeThanhVien; }
    public BigDecimal getGiaBan() { return giaBanLeThanhVien; }
    public BigDecimal giaBan() { return giaBanLeThanhVien; }

    public BigDecimal getTotalValue() { return giaTriTong; }
    public BigDecimal totalValue() { return giaTriTong; }
    public BigDecimal getThanhTien() { return giaTriTong; }
    public BigDecimal thanhTien() { return giaTriTong; }

    public Long getDaysToExpiry() { return soNgayToHanDungThanhVien; }
    public Long daysToExpiry() { return soNgayToHanDungThanhVien; }

    public boolean isExpired() { return daHetHanThanhVien; }
    public boolean isNearExpiry() { return laGanHanDungThanhVien; }
    public boolean isLowStock() { return laThapTonKhoThanhVien; }

    public String getStatus() { return trangThaiThanhVien2; }
    public String status() { return trangThaiThanhVien2; }

    public String getNote() { return ghiChuThanhVien; }
    public String note() { return ghiChuThanhVien; }

    /**
     * Chuyển đổi thành hàng 7 cột tương thích với ClinicReportPanel:
     * {"STT", "Chỉ Tiêu / Hạng Mục", "Đơn Vị Tính", "Kỳ Trước", "Kỳ Này", "Tăng/Giảm (%)", "Ghi Chú"}
     */
    public Object[] toTableRow(int rowIndex) {
        NumberFormat fmt = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        String dichMoTa = tenMatHangThanhVien;
        if (soLoThanhVien != null && !soLoThanhVien.isBlank()) {
            dichMoTa += " (Lô: " + soLoThanhVien + ")";
        }

        String ghiChuCanhBao = trangThaiThanhVien2;
        if (ngayHetHanThanhVien != null) {
            ghiChuCanhBao += " | HSD: " + ngayHetHanThanhVien.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        if (ghiChuThanhVien != null && !ghiChuThanhVien.isBlank()) {
            ghiChuCanhBao += " - " + ghiChuThanhVien;
        }

        return new Object[] {
                String.valueOf(rowIndex),
                dichMoTa,
                donViThanhVien,
                moDauTonKho.compareTo(BigDecimal.ZERO) > 0 ? fmt.format(moDauTonKho) : "-",
                fmt.format(chotTonKho),
                "-",
                ghiChuCanhBao
        };
    }
}
