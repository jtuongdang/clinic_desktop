package vn.clinicmanagement.application.cls.interfaces;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

/** Phạm vi tạo/hủy chỉ định tại khoa khám và ghi nhận thực hiện tại khoa phụ trách dịch vụ. */
public interface IKiemTraPhamViGhiCanLamSang {
    default boolean coQuyenXem(PhanQuyenNguCanh context) { return false; }
    default boolean hasQuyenXem(PhanQuyenNguCanh context, int orderId) { return false; }

    /**
     * Pham vi da kiem tra quyen cho mot lan tai danh sach.
     * Kho doc phai loc co so va cac ban ghi chua xoa. Khi co ma bac si, chi lay luot
     * duoc phan cong; con lai loc khoa cua phong thuc hien hop le, hoac khoa cua
     * luot kham neu chi dinh chua co phong. Khong luu lai pham vi qua cac lan tai.
     * Mac dinh van kiem tra tung chi dinh cho cac bo kiem tra quyen khac.
     */
    default java.util.Optional<PhamViXemDanhSach> getPhamViXemDanhSach(PhanQuyenNguCanh context) {
        return java.util.Optional.empty();
    }

    record PhamViXemDanhSach(int maCoSo, int maKhoa, Integer maBacSi, boolean toanCoSo) {
        public PhamViXemDanhSach(int maCoSo, int maKhoa, Integer maBacSi) {
            this(maCoSo, maKhoa, maBacSi, false);
        }
        public PhamViXemDanhSach {
            if (maCoSo <= 0 || maKhoa <= 0 || maBacSi != null && maBacSi <= 0 || toanCoSo && maBacSi != null)
                throw new IllegalArgumentException("Phạm vi xem CLS không hợp lệ.");
        }
        public boolean khopVoi(PhanQuyenNguCanh context) {
            if (context == null || !context.isValid() || maCoSo != context.idCoSo() || maKhoa != context.idKhoa()) return false;
            if (toanCoSo) return "ADMIN".equals(context.maVaiTro());
            Integer bacSi = "DOCTOR".equals(context.maVaiTro()) ? context.idNhanVien() : null;
            return java.util.Objects.equals(maBacSi, bacSi);
        }
    }

    boolean hasQuyenChiDinhDichVu(PhanQuyenNguCanh context, int visitId, Integer performingRoomId);

    boolean hasQuyenHuyChiDinhDichVu(PhanQuyenNguCanh context, int orderId);

    default boolean hasQuyenThucHien(PhanQuyenNguCanh context, int orderId,
                                      vn.clinicmanagement.domain.common.enums.HanhDongQuyen action) { return false; }

    boolean hasQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh context, int orderId);
}
