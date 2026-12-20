package vn.clinicmanagement.application.inventory.handler;

import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhMucVatTuRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhMucVatTuRepository.VatTuRow;

public final class NhaThuocVatTuDanhMucHandler {
    private final INhaThuocDanhMucVatTuRepository duLieu;

    public NhaThuocVatTuDanhMucHandler(INhaThuocDanhMucVatTuRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh muc vat tu nha thuoc
    public List<VatTuRow> getDanhMucVatTuNhaThuoc() {
        return duLieu.getDanhMucVatTuNhaThuoc();
    }

}
