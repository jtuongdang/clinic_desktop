package vn.clinicmanagement.application.inventory.approve;

import vn.clinicmanagement.application.inventory.dto.KiemKeDieuChinhDongDTO;

import java.util.List;

public record ApproveKiemKeBienNhan(
        int idKiemKe,
        int tongSoLoDaDieuChinh,
        List<KiemKeDieuChinhDongDTO> dieuChinh) {

    public ApproveKiemKeBienNhan {
        dieuChinh = dieuChinh == null ? List.of() : List.copyOf(dieuChinh);
    }
}
