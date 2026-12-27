package vn.clinicmanagement.application.hr.interfaces;

/** Kiểm tra đối tượng thuộc cơ sở trước khi đọc hoặc thay đổi. */
public interface INhanSuPhamViRepository {
    default boolean isNhanVienTrongCoSo(int employee, int facility) { return false; }
    default boolean isLichTrongCoSo(int id, int facility, boolean attendance) { return false; }
}
