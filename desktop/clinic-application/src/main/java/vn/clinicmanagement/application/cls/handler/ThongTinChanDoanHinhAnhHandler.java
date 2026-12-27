package vn.clinicmanagement.application.cls.handler;

import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;

import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;

public final class ThongTinChanDoanHinhAnhHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IThongTinChanDoanHinhAnhRepository duLieu;

    public ThongTinChanDoanHinhAnhHandler(IThongTinChanDoanHinhAnhRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay thong tin chan doan hinh anh
    public Map<Integer,ThongTinChanDoanHinhAnhRecord> getThongTinChanDoanHinhAnh(int maCoSo) throws SQLException {
        var c=nguCanhHienTai();
        if (phamViDuLieu(c,"CAN_LAM_SANG",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).isEmpty()
                || c.idCoSo()!=maCoSo) throw new SecurityException("Không có quyền xem chỉ định tại cơ sở này.");
        return duLieu.getThongTinChanDoanHinhAnh(maCoSo).entrySet().stream().filter(e -> chiDinhTrongPhamVi(c,e.getKey())).collect(java.util.stream.Collectors.toMap(java.util.Map.Entry::getKey,java.util.Map.Entry::getValue));
    }

}
