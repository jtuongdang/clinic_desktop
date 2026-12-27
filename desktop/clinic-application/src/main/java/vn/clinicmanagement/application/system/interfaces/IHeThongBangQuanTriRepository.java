package vn.clinicmanagement.application.system.interfaces;

import java.sql.SQLException;
import java.util.List;

public interface IHeThongBangQuanTriRepository {
    void updateTrangThaiHoatDongKho(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException;
    void updateTrangThaiHoatDongKhoa(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException;
    void updateTrangThaiHoatDongPhong(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException;
    List<Object[]> getDanhMuc(String tenDanhMuc) throws SQLException;
    List<OptionItem> getDanhSachCoSo() throws SQLException;
    List<OptionItem> getDanhSachKhoa() throws SQLException;
    List<OptionItem> getDanhSachNhanVien() throws SQLException;
    List<Object[]> getDuLieuChamCong();
    default List<OptionItem> getDanhSachNhanVienTrongCoSo(int facility) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ nhân viên theo cơ sở.");
    }
    default List<Object[]> getDuLieuChamCongTrongPhamVi(int facility, int department) {
        throw new UnsupportedOperationException("Chưa hỗ trợ chấm công theo khoa.");
    }
    int saveKho(Integer id,
             int maCoSo,
             String ten,
             String loai,
             Integer maNguoiPhuTrach,
             boolean hoatDong,
             Integer maNguoiThucHien) throws SQLException;
    int saveKhoa(Integer id, int maCoSo, String ten, String moTa, boolean hoatDong, Integer maNguoiThucHien) throws SQLException;
    int savePhong(Integer id, int maKhoa, String ten, String viTri, boolean hoatDong, Integer maNguoiThucHien) throws SQLException;
    WarehouseRecord findKho(int id) throws SQLException;
    DepartmentRecord findKhoa(int id) throws SQLException;
    RoomRecord findPhong(int id) throws SQLException;

    public record DepartmentRecord(int id, int facilityId, String name, String description, boolean active) {}

    public record OptionItem(int id, String name) {
            @Override public String toString() { return name; }
        }

    public record RoomRecord(int id, int departmentId, String name, String location, boolean active) {}

    public record WarehouseRecord(int id, int facilityId, String name, String type, Integer managerId, boolean active) {}
}
