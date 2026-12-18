package vn.clinicmanagement.application.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * DTO tổng hợp báo cáo xuất nhập tồn kho & cảnh báo hạn dùng (RPT-01).
 * Cung cấp số lượng tồn, giá trị tồn (nhập/bán), cảnh báo hết hạn và cảnh báo tồn thấp.
 */
public class KhoBaoCaoDTO {

    private final LocalDate tinhDenNgayThanhVien;
    private final Integer maKhoThanhVien;
    private final int cacPhanTuTong;
    private final BigDecimal tongTonKhoSoLuongThanhVien;
    private final BigDecimal giaTriTongTonKhoThanhVien;
    private final BigDecimal giaTriTongBanLeThanhVien;
    private final int soLuongHetHanPhanTu;
    private final int soLuongGanHanDungPhanTu;
    private final int soLuongThapMatHang;
    private final List<KhoBaoCaoMatHangDTO> cacPhanTuThanhVien;
    private final List<KhoBaoCaoMatHangDTO> hanDungCacCanhBaoThanhVien;
    private final List<KhoBaoCaoMatHangDTO> thapTonKhoCacCanhBaoThanhVien;

    public KhoBaoCaoDTO(LocalDate asOfDate, Integer warehouseId,
                              int totalItems,
                              BigDecimal totalStockQuantity,
                              BigDecimal totalStockValue,
                              BigDecimal totalRetailValue,
                              int expiredItemCount,
                              int nearExpiryItemCount,
                              int lowStockItemCount,
                              List<KhoBaoCaoMatHangDTO> items,
                              List<KhoBaoCaoMatHangDTO> expiryAlerts,
                              List<KhoBaoCaoMatHangDTO> lowStockAlerts) {
        this.tinhDenNgayThanhVien = asOfDate;
        this.maKhoThanhVien = warehouseId;
        this.cacPhanTuTong = totalItems;
        this.tongTonKhoSoLuongThanhVien = totalStockQuantity != null ? totalStockQuantity : BigDecimal.ZERO;
        this.giaTriTongTonKhoThanhVien = totalStockValue != null ? totalStockValue : BigDecimal.ZERO;
        this.giaTriTongBanLeThanhVien = totalRetailValue != null ? totalRetailValue : BigDecimal.ZERO;
        this.soLuongHetHanPhanTu = expiredItemCount;
        this.soLuongGanHanDungPhanTu = nearExpiryItemCount;
        this.soLuongThapMatHang = lowStockItemCount;
        this.cacPhanTuThanhVien = items != null ? List.copyOf(items) : List.of();
        this.hanDungCacCanhBaoThanhVien = expiryAlerts != null ? List.copyOf(expiryAlerts) : List.of();
        this.thapTonKhoCacCanhBaoThanhVien = lowStockAlerts != null ? List.copyOf(lowStockAlerts) : List.of();
    }

    public LocalDate getAsOfDate() { return tinhDenNgayThanhVien; }
    public LocalDate asOfDate() { return tinhDenNgayThanhVien; }

    public Integer getWarehouseId() { return maKhoThanhVien; }
    public Integer warehouseId() { return maKhoThanhVien; }

    public int getTotalItems() { return cacPhanTuTong; }
    public int totalItems() { return cacPhanTuTong; }

    public BigDecimal getTotalStockQuantity() { return tongTonKhoSoLuongThanhVien; }
    public BigDecimal totalStockQuantity() { return tongTonKhoSoLuongThanhVien; }
    public BigDecimal getTotalQuantity() { return tongTonKhoSoLuongThanhVien; }
    public BigDecimal totalQuantity() { return tongTonKhoSoLuongThanhVien; }

    public BigDecimal getTotalStockValue() { return giaTriTongTonKhoThanhVien; }
    public BigDecimal totalStockValue() { return giaTriTongTonKhoThanhVien; }
    public BigDecimal getTotalValue() { return giaTriTongTonKhoThanhVien; }
    public BigDecimal totalValue() { return giaTriTongTonKhoThanhVien; }

    public BigDecimal getTotalRetailValue() { return giaTriTongBanLeThanhVien; }
    public BigDecimal totalRetailValue() { return giaTriTongBanLeThanhVien; }

    public int getExpiredItemCount() { return soLuongHetHanPhanTu; }
    public int expiredItemCount() { return soLuongHetHanPhanTu; }

    public int getNearExpiryItemCount() { return soLuongGanHanDungPhanTu; }
    public int nearExpiryItemCount() { return soLuongGanHanDungPhanTu; }

    public int getLowStockItemCount() { return soLuongThapMatHang; }
    public int lowStockItemCount() { return soLuongThapMatHang; }

    public List<KhoBaoCaoMatHangDTO> getItems() { return cacPhanTuThanhVien; }
    public List<KhoBaoCaoMatHangDTO> items() { return cacPhanTuThanhVien; }

    public List<KhoBaoCaoMatHangDTO> getExpiryAlerts() { return hanDungCacCanhBaoThanhVien; }
    public List<KhoBaoCaoMatHangDTO> expiryAlerts() { return hanDungCacCanhBaoThanhVien; }

    public List<KhoBaoCaoMatHangDTO> getLowStockAlerts() { return thapTonKhoCacCanhBaoThanhVien; }
    public List<KhoBaoCaoMatHangDTO> lowStockAlerts() { return thapTonKhoCacCanhBaoThanhVien; }
}
