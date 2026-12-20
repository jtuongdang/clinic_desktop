package vn.clinicmanagement.application.inventory.handler;

import java.util.Map;
import java.util.Objects;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.application.inventory.interfaces.IVatTuHoaChatCauHinhRepository;

public final class VatTuHoaChatCauHinhHandler {
    private final IVatTuHoaChatCauHinhRepository duLieu;

    public VatTuHoaChatCauHinhHandler(IVatTuHoaChatCauHinhRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay bieu mau vat tu hoa chat
    public Map<String,String> getBieuMauVatTuHoaChat(int id, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getBieuMauVatTuHoaChat(id, nguCanhPhanQuyen);
    }

    // Luu bieu mau vat tu hoa chat theo pham vi cua nguoi thao tac
    public KetQua<CreateMatHangBienNhan> saveCauHinhVatTuHoaChat(
            Integer maMatHang, Map<String, String> cacTruong, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.saveCauHinhVatTuHoaChat(maMatHang, cacTruong, nguCanhPhanQuyen);
    }

}
