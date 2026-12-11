package vn.clinicmanagement.application.catalog;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cổng kết nối dữ liệu cho phân hệ Quản Lý Danh Mục Dùng Chung.
 */
public interface DanhMucCongKetNoi {

    /** Đọc danh sách dòng hiển thị theo nhóm danh mục và từ khóa tìm kiếm. */
    List<Object[]> fetchRows(int categoryIndex, String keyword);

    /** Thêm mới bản ghi ICD-10. */
    void insertIcd(String code, String name, String description);

    /** Thêm mới dịch vụ kỹ thuật và giá viện phí. */
    void insertService(String code, String name, String serviceType, BigDecimal price, BigDecimal insurancePrice);

    /** Thêm mới thuốc hoặc vật tư y tế. */
    void insertItem(String code, String name, String itemType, String activeIngredient,
                    String concentration, String unit, BigDecimal retailPrice);

    /** Thêm mới phòng khám chuyên khoa. */
    void insertRoom(String name, int departmentId, String location);

    /** Cập nhật trạng thái hoạt động hoặc khóa cho bản ghi theo mã. */
    void updateStatus(int categoryIndex, String code, boolean active);
}
