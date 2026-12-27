package vn.clinicmanagement.application.inventory.interfaces;

import java.util.Map;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;

public interface IVatTuHoaChatCauHinhRepository {
    KetQua<CreateMatHangBienNhan> saveCauHinhVatTuHoaChat(
            Integer maMatHang, Map<String, String> cacTruong, PhanQuyenNguCanh nguCanhPhanQuyen);
    Map<String,String> getBieuMauVatTuHoaChat(int id, PhanQuyenNguCanh nguCanhPhanQuyen);
}
