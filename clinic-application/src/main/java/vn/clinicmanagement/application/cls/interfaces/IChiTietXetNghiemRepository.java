package vn.clinicmanagement.application.cls.interfaces;

import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;
import java.util.List;
import java.util.Map;

/** Doc ket qua va cau hinh theo nhom, ap dung pham vi ngay trong truy van. */
public interface IChiTietXetNghiemRepository {
    Map<Integer, ChiTiet> getChiTietXetNghiem(List<Integer> cacMaChiDinh,
            IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach phamVi);

    record ChiTiet(List<ChiTietKetQuaXetNghiem> cacChiSo, ThietLapThucHienDichVu cauHinh) {
        public ChiTiet {
            cacChiSo = List.copyOf(cacChiSo);
            java.util.Objects.requireNonNull(cauHinh);
        }
    }
}
