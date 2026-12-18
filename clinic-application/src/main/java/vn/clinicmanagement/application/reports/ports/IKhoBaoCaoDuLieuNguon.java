package vn.clinicmanagement.application.reports.ports;

import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;

import java.util.List;

/**
 * Cổng giao tiếp nguồn dữ liệu tồn kho dược phẩm (Application Port).
 */
public interface IKhoBaoCaoDuLieuNguon {
    List<TonKho> layLoTonKhoBaoCao(Integer warehouseId);
    default List<TonKho> layLoTonKhoBaoCao(Integer warehouseId, Integer facilityId) {
        return layLoTonKhoBaoCao(warehouseId);
    }

    MatHang layMatHangTheoMa(int itemId);
    List<MatHang> layDanhSachMatHangBaoCao();
}
