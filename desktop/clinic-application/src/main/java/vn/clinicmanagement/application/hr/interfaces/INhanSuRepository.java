package vn.clinicmanagement.application.hr.interfaces;

/**
 * Cổng đọc/ghi dữ liệu tổng hợp cho phân hệ Nhân sự, Chấm công và Tiền lương.
 * Kế thừa 4 cổng chuyên biệt để giữ nguyên 100% tương thích với toàn bộ caller và DTO lồng nhau.
 */
public interface INhanSuRepository
        extends INhanSuHoSoRepository, INhanSuLichChamCongRepository, INhanSuPhanQuyenRepository, INhanSuLuongRepository {
}
