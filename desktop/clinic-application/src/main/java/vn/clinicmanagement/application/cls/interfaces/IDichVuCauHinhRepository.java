package vn.clinicmanagement.application.cls.interfaces;

import java.util.List;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;
import vn.clinicmanagement.application.common.KetQua;

public interface IDichVuCauHinhRepository {
    List<DichVuCauHinh> getCauHinhCacDichVu(PhanQuyenNguCanh nguCanhPhanQuyen);
    DichVuCauHinh getCauHinhDichVu(int id, PhanQuyenNguCanh nguCanhPhanQuyen);
    List<VatTuHaoPhi> getDanhSachVatTu(PhanQuyenNguCanh nguCanhPhanQuyen);
    KetQua<DichVuCauHinh> saveCauHinhDichVu(DichVuCauHinh cauHinh, PhanQuyenNguCanh nguCanhPhanQuyen);
}
