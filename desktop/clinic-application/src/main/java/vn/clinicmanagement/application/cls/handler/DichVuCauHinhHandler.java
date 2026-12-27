package vn.clinicmanagement.application.cls.handler;

import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;
import vn.clinicmanagement.application.cls.interfaces.IDichVuCauHinhRepository;
import vn.clinicmanagement.application.common.KetQua;

public final class DichVuCauHinhHandler {
    private final IDichVuCauHinhRepository duLieu;

    public DichVuCauHinhHandler(IDichVuCauHinhRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay cau hinh cac dich vu
    public List<DichVuCauHinh> getCauHinhCacDichVu(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getCauHinhCacDichVu(nguCanhPhanQuyen);
    }

    // Lay cau hinh dich vu
    public DichVuCauHinh getCauHinhDichVu(int id, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getCauHinhDichVu(id, nguCanhPhanQuyen);
    }

    // Lay danh sach vat tu
    public List<VatTuHaoPhi> getDanhSachVatTu(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachVatTu(nguCanhPhanQuyen);
    }

    // Luu cau hinh dich vu
    public KetQua<DichVuCauHinh> saveCauHinhDichVu(DichVuCauHinh cauHinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.saveCauHinhDichVu(cauHinh, nguCanhPhanQuyen);
    }

}
