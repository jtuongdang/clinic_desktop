package vn.clinicmanagement.application.reports.interfaces;

import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;

import java.util.List;

/**
 * Cổng giao tiếp nguồn dữ liệu tồn kho dược phẩm (Application Port).
 */
public interface IThongKeBaoCaoKhoRepository {
    List<TonKho> getLoTonKhoBaoCao(Integer warehouseId);
    default List<TonKho> getLoTonKhoBaoCao(Integer warehouseId, Integer facilityId) {
        return getLoTonKhoBaoCao(warehouseId);
    }

    default List<TonKho> getLoTonKhoDuocGiao(Integer warehouseId, int facilityId, int departmentId, int employeeId) {
        throw new UnsupportedOperationException("Nguồn báo cáo chưa hỗ trợ phân công kho.");
    }

    MatHang getMatHangTheoMa(int itemId);
    List<MatHang> getDanhSachMatHangBaoCao();
}
