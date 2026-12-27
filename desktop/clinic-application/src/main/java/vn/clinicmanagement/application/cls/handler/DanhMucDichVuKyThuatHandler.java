package vn.clinicmanagement.application.cls.handler;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Objects;

import vn.clinicmanagement.application.cls.interfaces.IDanhMucDichVuKyThuatRepository;

public final class DanhMucDichVuKyThuatHandler {
    private final IDanhMucDichVuKyThuatRepository duLieu;

    public DanhMucDichVuKyThuatHandler(IDanhMucDichVuKyThuatRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Cap nhat gia dich vu
    public void updateGiaDichVu(int id, BigDecimal donGia, BigDecimal giaBaoHiem) throws SQLException {
        duLieu.updateGiaDichVu(id, donGia, giaBaoHiem);
    }

    // Them dich vu
    public void addDichVu(String ma, String ten, String loai, BigDecimal donGia, BigDecimal giaBaoHiem) throws SQLException {
        duLieu.addDichVu(ma, ten, loai, donGia, giaBaoHiem);
    }

}
