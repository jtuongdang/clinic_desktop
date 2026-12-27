package vn.clinicmanagement.application.cls.handler;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import vn.clinicmanagement.application.cls.interfaces.IDichVuThuTuRepository;

public final class DichVuThuTuHandler {
    private final IDichVuThuTuRepository duLieu;

    public DichVuThuTuHandler(IDichVuThuTuRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay thu tu dich vu
    public Map<Integer,Integer> getThuTuDichVu() throws IOException {
        return duLieu.getThuTuDichVu();
    }

    // Luu thu tu dich vu
    public void saveThuTuDichVu(List<Integer> danhSachMaDichVu) throws IOException {
        duLieu.saveThuTuDichVu(danhSachMaDichVu);
    }

}
