package vn.clinicmanagement.application.examination.interfaces;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cổng đọc/ghi các thao tác ngữ cảnh trên hàng đợi Khám Bệnh & Quản lý giường nội trú. */
public interface IKhamBenhThaoTacHangDoiRepository {

    default boolean isLuotKhamCuaBacSi(int visitId, int facilityId, int employeeId) { return false; }
    default boolean isBenhNhanCuaBacSi(int patientId, int facilityId, int employeeId) { return false; }

    default boolean isLuotKhamTrongPhamVi(int visitId, int facilityId, int departmentId) { return false; }
    default boolean isBenhNhanTrongPhamVi(int patientId, int facilityId, int departmentId) { return false; }
    default boolean isBenhNhanCuaLuotKham(int patientId, int visitId, int facilityId, int departmentId) { return false; }
    default List<ReexamHistoryRow> getLichSuTaiKhamTrongPhamVi(int patientId, int facilityId, int departmentId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ đọc lịch sử theo khoa.");
    }

    record GuardianInfo(String tenNguoiLienHe, String soDienThoaiLienHe) {}

    record ReexamHistoryRow(
            int idLuotKham,
            String maLuotKham,
            LocalDateTime thoiDiemKham,
            String tenPhong,
            String chanDoan,
            String trangThai
    ) {}

    record PatientCardData(
            int idLuotKham,
            String maLuotKham,
            String maBenhNhan,
            String tenBenhNhan,
            LocalDate ngaySinh,
            String gioiTinh,
            String soDienThoai,
            String diaChi,
            String tenKhoa,
            String tenPhong,
            String loaiDoiTuong,
            String soTheBHYT,
            LocalDateTime thoiDiemNhapVien
    ) {}

    record EmrSyncSummary(
            int idLuotKham,
            int soChiSoSinhHieu,
            int soChanDoan,
            int soChiDinhDichVu,
            int soDonThuoc,
            LocalDateTime thoiDiemDongBo
    ) {}

    record InpatientAdmissionRow(
            int idLuotKham,
            String maLuotKham,
            String maBenhNhan,
            String tenBenhNhan,
            String gioiTinh,
            String tenKhoa,
            String huongDieuTri,
            String phanCongGiuong,
            LocalDateTime thoiDiemNhapVien
    ) {}

    record CarryOverResult(
            int idLuotKham,
            LocalDate ngayKhamMoi,
            int soThuTuMoi,
            String hienThiHangDoiMoi,
            boolean daThucHienHomNay
    ) {}

    record BacSiHangDoi(int id, String ten) {
        @Override public String toString() { return ten; }
    }
    record LuotDuocGoi(int idLuotKham, String soThuTu, String tenBenhNhan, String lyDoUuTien) {}

    default List<BacSiHangDoi> getBacSiGoiKham(int facility, int department, int room) {
        throw new UnsupportedOperationException("Chưa hỗ trợ gọi lượt tiếp theo.");
    }
    default java.util.Optional<LuotDuocGoi> goiLuotTiepTheo(
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh auth,
            int room, int doctor, boolean assignedOnly, int department) {
        throw new UnsupportedOperationException("Chưa hỗ trợ gọi lượt tiếp theo.");
    }
    void goiBenhNhanVaoPhong(int visitId, int facilityId, int actorId);
    default void goiBenhNhanVaoPhong(int visitId,
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh auth) {
        goiBenhNhanVaoPhong(visitId, auth.idCoSo(), auth.idNhanVien());
    }

    default CarryOverResult chuyenLuotKhamVeHomNay(int visitId, int facilityId, int actorId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ chuyển lượt khám sang hôm nay.");
    }

    void datLichTaiKham(int visitId, int patientId, int doctorId, int facilityId, LocalDateTime date, String reason);

    GuardianInfo getThongTinNguoiGiamHo(int patientId);

    void updateThongTinNguoiGiamHo(int patientId, GuardianInfo info, int actorId);

    String getGhiChuLuotKham(int visitId);

    void updateGhiChuLuotKham(int visitId, String note, int actorId);
    /** Gán bác sĩ cho lượt chờ khám chưa có ai phụ trách; trả về false nếu đã có người nhận. */
    default boolean nhanLuotChuaPhanCong(int visitId, int facilityId, int departmentId, int doctorId) { return false; }

    List<ReexamHistoryRow> getLichSuTaiKham(int patientId, int facilityId);

    PatientCardData getThongTinTheBenhNhan(int visitId, int facilityId);

    void doiDoiTuongLuotKham(int visitId, String subjectType, int actorId);

    EmrSyncSummary syncTomTatBenhAn(int visitId, int facilityId, int actorId);

    List<InpatientAdmissionRow> getDanhSachLuotNhapVien(int facilityId);

    void setGiuongNoiTru(int visitId, String wardName, String bedCode, String note, int actorId);

    default void setGiuongNoiTru(int visitId, int facilityId, String wardName, String bedCode, String note, int actorId) {
        setGiuongNoiTru(visitId, wardName, bedCode, note, actorId);
    }

    default void releaseGiuongNoiTru(int visitId, int facilityId, int actorId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ trả giường.");
    }
}
