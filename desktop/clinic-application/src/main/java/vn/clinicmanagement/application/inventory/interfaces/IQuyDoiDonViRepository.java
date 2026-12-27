package vn.clinicmanagement.application.inventory.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public interface IQuyDoiDonViRepository {
    List<Item> getDanhSachMatHang() throws SQLException;
    List<Conversion> getDanhSachQuyDoiDonVi() throws SQLException;
    void addQuyDoiDonVi(int maMatHang, String donVi, BigDecimal tyLe, BigDecimal donGia, int maNhanVien) throws SQLException;
    void deleteQuyDoiDonVi(int id) throws SQLException;

    public record Conversion(int id, String code, String name, String baseUnit, String unit, BigDecimal ratio, BigDecimal price) {}

    public record Item(int id, String code, String name, String baseUnit) {}
}
