package vn.clinicmanagement.domain.repositories;

import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;

import java.util.List;
import java.util.Optional;

/**
 * Cổng giao tiếp kho dữ liệu cho dịch vụ kỹ thuật và cận lâm sàng (CLS)
 */
public interface IChiDinhDichVuRepository extends IRepository<ChiDinhDichVu> {
    void saveChiDinh(ChiDinhDichVu chiDinh);
    List<ChiDinhDichVu> getChiDinhTheoLuotKham(int maLuotKham);
    List<ChiTietKetQuaXetNghiem> getKetQuaTheoChiDinh(int maChiDinh);
    void saveKetQua(ChiTietKetQuaXetNghiem ketQua);
    Optional<DanhMucDichVu> findDichVuTheoId(int maDichVu);
    List<DanhMucDichVu> findDichVu(String keyword, LoaiDichVu loaiDichVu);

    default ThietLapThucHienDichVu getCauHinhThucHienDichVu(int orderId) {
        return ThietLapThucHienDichVu.MAC_DINH;
    }
}
