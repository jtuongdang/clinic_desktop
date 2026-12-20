package vn.clinicmanagement.application.cls.handler;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository.Dong;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

public final class DanhSachChanDoanHinhAnhHandler extends BoXuLyCoPhanQuyen {
    private final IDanhSachChanDoanHinhAnhRepository duLieu;

    public DanhSachChanDoanHinhAnhHandler(IDanhSachChanDoanHinhAnhRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu);
    }

    public List<Dong> docDanhSach(PhanQuyenNguCanh auth, LocalDate tuNgay, LocalDate denNgay,
                                  boolean ngayTraKetQua, String maBenhNhan) throws SQLException {
        if (auth == null || !auth.isValid()
                || phamViDuLieu(auth, "CAN_LAM_SANG", HanhDongQuyen.XEM).isEmpty())
            throw new SecurityException("Không có quyền xem chỉ định tại cơ sở này.");
        if (maBenhNhan == null && (tuNgay == null || denNgay == null || tuNgay.isAfter(denNgay)))
            throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
        if (maBenhNhan != null && maBenhNhan.isBlank()) return List.of();
        var phamVi = phamViXemDanhSachCanLamSang(auth).orElse(null);
        if (phamVi != null && !phamVi.khopVoi(auth))
            throw new SecurityException("Phạm vi xem không hợp lệ.");
        var dong = duLieu.docDanhSach(auth.idCoSo(), phamVi, tuNgay, denNgay, ngayTraKetQua, maBenhNhan);
        // Kho phan quyen tuy bien van kiem tra tung chi dinh.
        return phamVi != null ? List.copyOf(dong) : dong.stream()
                .filter(d -> chiDinhTrongPhamVi(auth, d.chiDinh().id())).toList();
    }
}
