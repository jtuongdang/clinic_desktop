package vn.clinicmanagement.application.examination.interfaces;

import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang;

import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.facility.Khoa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Cổng truy vấn hàng đợi khám bệnh hôm nay và lịch sử lượt khám cho màn hình Khám Bệnh.
 */
public interface IKhamBenhHangDoiRepository {

    /** Lấy danh sách lượt khám trong ngày theo cơ sở và bác sĩ (doctorId = 0 nếu xem tất cả). */
    List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhHomNay(int facilityId, int doctorId);

    /** Lấy hàng đợi theo phạm vi người dùng và bộ lọc khoa/phòng (ID bằng 0 nghĩa là tất cả). */
    default List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhHomNay(int facilityId, int employeeId, String roleCode,
                                                       int departmentId, int roomId) {
        return getHangDoiKhamBenhHomNay(facilityId, "DOCTOR".equalsIgnoreCase(roleCode) ? employeeId : 0);
    }

    /** Lấy hàng đợi theo khoảng ngày khám động (fromDate..toDate) cùng bộ lọc khoa/phòng. */
    default List<KhamBenhHangDoiMatHang> getHangDoiKhamBenhTheoTieuChi(int facilityId, int employeeId, String roleCode,
                                                  int departmentId, int roomId,
                                                  LocalDate fromDate, LocalDate toDate) {
        return getHangDoiKhamBenhHomNay(facilityId, employeeId, roleCode, departmentId, roomId);
    }

    default List<KhamBenhHangDoiMatHang> getHangDoiTrongPhamVi(int facility, int employee, int department,
            int room, LocalDate from, LocalDate to, boolean allInDepartment) { return List.of(); }

    /** Hàng đợi toàn cơ sở, có thể lọc theo khoa và phòng. */
    default List<KhamBenhHangDoiMatHang> getHangDoiTheoCoSo(int facility, int department,
            int room, LocalDate from, LocalDate to) { return List.of(); }
    default List<KhamBenhLichSuMatHang> getLichSuTrongPhamVi(int patient, int facility, int department) { return List.of(); }

    /** Đọc đúng lượt lịch sử của bệnh nhân, giữ phạm vi cơ sở/khoa của phiên. */
    default Optional<KhamBenhHangDoiMatHang> getLuotKhamLichSu(int patientId, int visitId,
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh context) {
        return Optional.empty();
    }

    /** Khoa điều trị đang hoạt động trong cơ sở, dùng để chỉ định điều trị. */
    default List<Khoa> getDanhSachKhoaDieuTri(int facilityId) {
        return getDanhSachPhongKhamDangHoatDong(facilityId).stream().map(PhongKham::getKhoa)
                .filter(k -> k != null && k.getId() != null && k.isHoatDong() && !k.isDeleted())
                .collect(java.util.stream.Collectors.toMap(Khoa::getId, k -> k, (a, b) -> a,
                        java.util.LinkedHashMap::new)).values().stream().toList();
    }

    /** Danh sách khoa mà nhân viên được phân công trong cơ sở. */
    default List<Khoa> getDanhSachKhoaDuocQuyen(int facilityId, int employeeId) {
        return List.of();
    }

    /** Lấy toàn bộ lịch sử lượt khám của một bệnh nhân theo thời gian mới nhất trước. */
    List<KhamBenhLichSuMatHang> getLichSuLuotKhamBenhNhan(int patientId);

    /** Tra cứu danh mục bệnh ICD-10 đang hoạt động trong CSDL theo mã hoặc tên bệnh. */
    default List<ICD> findDanhMucChanDoanIcd(String keyword) {
        return List.of();
    }

    /** Tải đầy đủ thông tin lượt khám + các dòng `ChanDoan` (chính & kèm theo) phục vụ tab Xử Trí. */
    default Optional<LuotKham> getChiTietLuotKham(int visitId) {
        return Optional.empty();
    }

    /** Lấy danh sách phòng khám đang hoạt động để hỗ trợ chuyển phòng khám từ tab Xử Trí. */
    default List<PhongKham> getDanhSachPhongKhamDangHoatDong() {
        return List.of();
    }

    /** Phòng đích có thể thuộc khoa khác, nhưng phải trong cơ sở đang làm việc. */
    default List<PhongKham> getDanhSachPhongKhamDangHoatDong(int facilityId) {
        if (facilityId <= 0) return List.of();
        return getDanhSachPhongKhamDangHoatDong().stream()
                .filter(room -> room != null && room.getId() != null && room.getId() > 0 && room.isHoatDong()
                        && room.getKhoa() != null && room.getKhoa().getCoSo() != null
                        && java.util.Objects.equals(room.getKhoa().getCoSo().getId(), facilityId))
                .toList();
    }

    /** Danh sách phòng hoạt động thuộc khoa trong cơ sở. */
    default List<PhongKham> getDanhSachPhongKhamDangHoatDong(int facilityId, int departmentId) {
        return getDanhSachPhongKhamDangHoatDong().stream()
                .filter(room -> room.getMaKhoa() == departmentId)
                .toList();
    }
}
