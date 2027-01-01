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

    /** Cùng đơn này, sau khi bác sĩ đã đọc cảnh báo và quyết định vẫn kê. */
    public PrescribeThuocCommand daXacNhanCanhBao() {
        return new PrescribeThuocCommand(idLuotKham, idBacSi, idCoSo, idKho, ghiChu, loiDanDonThuoc, true, cacMatHang,
                nguCanhPhanQuyen, nguCanhTacNhanKiemToan);
    }

    /** Lưu lại trên đơn cảnh báo mà bác sĩ đã chấp nhận, để dược sĩ và người kiểm tra sau này thấy được. */
    PrescribeThuocCommand withGhiChuCanhBao(String canhBao) {
        String moi = (ghiChu == null || ghiChu.isBlank() ? "" : ghiChu.trim() + " | ") + "Bác sĩ vẫn kê sau cảnh báo: " + canhBao.replace('\n', ';');
        return new PrescribeThuocCommand(idLuotKham, idBacSi, idCoSo, idKho, moi.length() > 500 ? moi.substring(0, 500) : moi,
                loiDanDonThuoc, ghiDeCanhBaoDiUng, cacMatHang, nguCanhPhanQuyen, nguCanhTacNhanKiemToan);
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
