package vn.clinicmanagement.application.inventory.dispense;

import vn.clinicmanagement.application.inventory.dto.DaCapPhatMatHangPhanBoDTO;

import java.math.BigDecimal;
import java.util.List;

public record DispenseDonThuocBienNhan(
        int idDonThuoc,
        int idPhieuXuat,
        String soPhieuXuat,
        BigDecimal tongTien,
        List<DaCapPhatMatHangPhanBoDTO> cacPhanBo) {
}
