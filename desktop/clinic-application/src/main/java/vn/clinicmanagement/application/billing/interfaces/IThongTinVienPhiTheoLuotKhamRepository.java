package vn.clinicmanagement.application.billing.interfaces;

import java.time.*;
import java.util.*;

public interface IThongTinVienPhiTheoLuotKhamRepository {
    Optional<ThongTin> getHoaDonTheoLuotKham(int visitId, int facilityId);
    /** Rong nghia la kho luu tru chua ho tro tai theo nhom. Toi da 100 luot moi lan. */
    default Optional<List<HoaDonDaTai>> taiNhieuHoaDon(List<Integer> maLuotKham, int maCoSo,
                                                     Integer maKhoa, Integer maBacSi) {
        return Optional.empty();
    }

    record HoaDonDaTai(vn.clinicmanagement.application.billing.dto.HoaDonDTO hoaDon, ThongTin thongTin) {}

    record ThongTin(String maBenhNhan, String tenBenhNhan, LocalDate ngaySinh, String gioiTinh,
        String diaChi, String soDienThoai, String khoa, String phong, String doiTuong,
        String trangThaiLuotKham, LocalDateTime thoiDiemNhapVien, LocalDateTime thoiDiemXuatVien,
        Map<Integer,String> nguoiLayMau, String dieuTri, String loaiDangKy,
        String soTheBHYT, LocalDate ngayHetHanBHYT, String chanDoan, String tenCoSo) {
    public ThongTin(String patientCode,String patientName,LocalDate birthDate,String gender,String address,String phone,
            String department,String room,String subject,String visitStatus,LocalDateTime admittedAt,LocalDateTime dischargedAt,Map<Integer,String> collectors){
        this(patientCode,patientName,birthDate,gender,address,phone,department,room,subject,visitStatus,admittedAt,dischargedAt,collectors,"NGOAI_TRU","Khám bệnh","",null,"","");
    }
    public ThongTin(String patientCode, String patientName, LocalDate birthDate, String gender,
            String address, String phone, String department, String room, String subject,
            String visitStatus, LocalDateTime admittedAt, LocalDateTime dischargedAt,
            Map<Integer,String> collectors, String treatment, String registrationType) {
        this(patientCode,patientName,birthDate,gender,address,phone,department,room,subject,visitStatus,admittedAt,dischargedAt,collectors,treatment,registrationType,"",null,"","");
    }
    }
}
