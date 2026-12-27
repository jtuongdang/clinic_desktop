package vn.clinicmanagement.application.prescription;

import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record DonThuocDTO(
        int id,
        int idLuotKham,
        int idBacSi,
        String tenBacSi,
        int idCoSo,
        Integer idKho,
        TrangThaiDonThuoc trangThai,
        LocalDateTime ngayKe,
        String ghiChu,
        String loiDanDonThuoc,
        BigDecimal tongTien,
        List<DonThuocMatHangDTO> cacMatHang) {

    /**
     * Phân biệt phiếu vật tư y tế (`VAT_TU`) với đơn thuốc (`THUOC`) khi lưu chung bảng `DonThuoc`.
     */
    public boolean isSupplyOrder() {
        if (ghiChu != null && ghiChu.startsWith("[VAT_TU]")) {
            return true;
        }
        return cacMatHang != null && !cacMatHang.isEmpty()
                && cacMatHang.stream().allMatch(item -> item.loaiMatHang() == LoaiMatHang.VAT_TU);
    }
}
