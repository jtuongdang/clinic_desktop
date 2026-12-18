package vn.clinicmanagement.application.examination.queue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cổng đọc/ghi các thao tác ngữ cảnh trên hàng đợi Khám Bệnh & Quản lý giường nội trú. */
public interface KhamBenhQueueActionsPort {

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

    void callPatientToRoom(int visitId, int facilityId, int actorId);

    default CarryOverResult moveVisitToToday(int visitId, int facilityId, int actorId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ chuyển lượt khám sang hôm nay.");
    }

    void bookFollowUpAppointment(int visitId, int patientId, int doctorId, int facilityId, LocalDateTime date, String reason);

    GuardianInfo layThongTinNguoiGiamHo(int patientId);

    void capNhatThongTinNguoiGiamHo(int patientId, GuardianInfo info, int actorId);

    String layGhiChuLuotKham(int visitId);

    void capNhatGhiChuLuotKham(int visitId, String note, int actorId);

    List<ReexamHistoryRow> layLichSuTaiKham(int patientId, int facilityId);

    PatientCardData layThongTinTheBenhNhan(int visitId, int facilityId);

    void changeVisitSubject(int visitId, String subjectType, int actorId);

    EmrSyncSummary syncEmrSummary(int visitId, int facilityId, int actorId);

    List<InpatientAdmissionRow> layDanhSachLuotNhapVien(int facilityId);

    void assignInpatientBed(int visitId, String wardName, String bedCode, String note, int actorId);

    default void assignInpatientBed(int visitId, int facilityId, String wardName, String bedCode, String note, int actorId) {
        assignInpatientBed(visitId, wardName, bedCode, note, actorId);
    }

    default void releaseInpatientBed(int visitId, int facilityId, int actorId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ trả giường.");
    }
}
