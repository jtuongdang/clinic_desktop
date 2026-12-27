package vn.clinicmanagement.application.catalog.interfaces;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cổng kết nối dữ liệu cho phân hệ Quản Lý Danh Mục Dùng Chung.
 */
public interface IDanhMucRepository {

    /** Đọc danh sách dòng hiển thị theo nhóm danh mục và từ khóa tìm kiếm. */
    List<Object[]> getDongDanhMucTuCoSoDuLieu(int categoryIndex, String keyword);

    /** Thêm mới bản ghi ICD-10. */
    void addMaChanDoanIcd(String code, String name, String description);

    /** Thêm mới dịch vụ kỹ thuật và giá viện phí. */
    void addDichVuKyThuat(String code, String name, String serviceType, BigDecimal price, BigDecimal insurancePrice);

    /** Thêm mới thuốc hoặc vật tư y tế. */
    void addThuocHoacVatTuYTe(String code, String name, String itemType, String activeIngredient,
                    String concentration, String unit, BigDecimal retailPrice);

    /** Thêm mới phòng khám chuyên khoa. */
    void addPhongKhamChuyenKhoa(String name, int departmentId, String location);

    /** Cập nhật trạng thái hoạt động hoặc khóa cho bản ghi theo mã. */
    void updateTrangThaiBanGhiDanhMucTuCoSoDuLieu(int categoryIndex, String code, boolean active);
}
