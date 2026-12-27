package vn.clinicmanagement.application.inventory.handler;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.inventory.interfaces.IQuyDoiDonViRepository;
import vn.clinicmanagement.application.inventory.interfaces.IQuyDoiDonViRepository.Conversion;
import vn.clinicmanagement.application.inventory.interfaces.IQuyDoiDonViRepository.Item;

public final class QuyDoiDonViHandler {
    private final IQuyDoiDonViRepository duLieu;

    public QuyDoiDonViHandler(IQuyDoiDonViRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh sach mat hang
    public List<Item> getDanhSachMatHang() throws SQLException {
        return duLieu.getDanhSachMatHang();
    }

    // Lay danh sach quy doi don vi
    public List<Conversion> getDanhSachQuyDoiDonVi() throws SQLException {
        return duLieu.getDanhSachQuyDoiDonVi();
    }

    // Them quy doi don vi
    public void addQuyDoiDonVi(int maMatHang, String donVi, BigDecimal tyLe, BigDecimal donGia, int maNhanVien) throws SQLException {
        duLieu.addQuyDoiDonVi(maMatHang, donVi, tyLe, donGia, maNhanVien);
    }

    // Xoa quy doi don vi
    public void deleteQuyDoiDonVi(int id) throws SQLException {
        duLieu.deleteQuyDoiDonVi(id);
    }

}
