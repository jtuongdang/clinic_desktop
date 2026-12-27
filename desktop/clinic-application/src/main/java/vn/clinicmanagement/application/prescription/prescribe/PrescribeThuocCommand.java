package vn.clinicmanagement.application.prescription.prescribe;

import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.List;
import java.util.UUID;

public record PrescribeThuocCommand(
        int idLuotKham,
        int idBacSi,
        int idCoSo,
        Integer idKho,
        String ghiChu,
        String loiDanDonThuoc,
        boolean ghiDeCanhBaoDiUng,
        List<DonThuocMatHangDauVao> cacMatHang,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan) implements ICommand<PrescribeThuocBienNhan> {

    public PrescribeThuocCommand(
            int visitId,
            int doctorId,
            int facilityId,
            Integer warehouseId,
            String ghiChu,
            String loiDanDonThuoc,
            boolean overrideAllergyWarning,
            List<DonThuocMatHangDauVao> items,
            PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, facilityId, warehouseId, ghiChu, loiDanDonThuoc, overrideAllergyWarning, items,
                authorizationContext, createTacNhanKiemToan(authorizationContext));
    }

    private static KiemToanTacNhanNguCanh createTacNhanKiemToan(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        null,
                        UUID.randomUUID())
                : null;
    }
}
