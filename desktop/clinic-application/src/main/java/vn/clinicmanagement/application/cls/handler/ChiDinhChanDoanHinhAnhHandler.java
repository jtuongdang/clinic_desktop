package vn.clinicmanagement.application.cls.handler;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord;

public final class ChiDinhChanDoanHinhAnhHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IChiDinhChanDoanHinhAnhRepository duLieu;

    public ChiDinhChanDoanHinhAnhHandler(IChiDinhChanDoanHinhAnhRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh sach chi dinh
    public List<ChiDinhChanDoanHinhAnhDongRecord> getDanhSachChiDinh(int maCoSo) throws SQLException {
        var c=nguCanhHienTai();
        if (phamViDuLieu(c,"CAN_LAM_SANG",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).isEmpty()
                || c.idCoSo()!=maCoSo) throw new SecurityException("Không có quyền xem chỉ định tại cơ sở này.");
        return duLieu.getDanhSachChiDinh(maCoSo).stream().filter(o -> chiDinhTrongPhamVi(c,o.id())).toList();
    }

}
