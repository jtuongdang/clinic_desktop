package vn.clinicmanagement.desktop.modules.doctor.model;

import java.time.LocalDate;

/**
 * Đối tượng DTO biểu diễn thông tin bệnh nhân đang trong hàng đợi khám và điều trị
 */
public class BenhNhanKhamDuLieu {
    private String tenThanhVien;
    private String maThanhVien;
    private String gioiTinhThanhVien;
    private String namSinhThanhVien;
    private String tuoiThanhVien;
    private String diaChiThanhVien;
    private String maBhytThanhVien;
    private String tyLeBhytThanhVien;
    private String ngayHetHanThanhVien2;
    private String ngayNhapVien;
    private String bacSiThanhVien;
    private String khoaThanhVien;
    private String chanDoanThanhVien;
    private String maIcdThanhVien;
    private final int maLuotKhamThanhVien;
    private final LocalDate ngayLuotKhamThanhVien;

    public BenhNhanKhamDuLieu(String name, String code, String gender, String birthYear, String age,
                          String address, String bhytCode, String bhytRate, String expireDate,
                          String admissionDate, String doctor, String department, String diagnosis, String icdCode) {
        this(name, code, gender, birthYear, age, address, bhytCode, bhytRate, expireDate, admissionDate,
                doctor, department, diagnosis, icdCode, 0, null);
    }

    public BenhNhanKhamDuLieu(String name, String code, String gender, String birthYear, String age,
                           String address, String bhytCode, String bhytRate, String expireDate,
                           String admissionDate, String doctor, String department, String diagnosis, String icdCode,
                           int visitId, LocalDate visitDate) {
        this.maLuotKhamThanhVien = visitId;
        this.ngayLuotKhamThanhVien = visitDate;
        this.tenThanhVien = name;
        this.maThanhVien = code;
        this.gioiTinhThanhVien = gender;
        this.namSinhThanhVien = birthYear;
        this.tuoiThanhVien = age;
        this.diaChiThanhVien = address;
        this.maBhytThanhVien = bhytCode;
        this.tyLeBhytThanhVien = bhytRate;
        this.ngayHetHanThanhVien2 = expireDate;
        this.ngayNhapVien = admissionDate;
        this.bacSiThanhVien = doctor;
        this.khoaThanhVien = department;
        this.chanDoanThanhVien = diagnosis;
        this.maIcdThanhVien = icdCode;
    }

    // Lấy tên
    public String getName() { return tenThanhVien; }
    // Lấy mã
    public String getCode() { return maThanhVien; }
    // Lấy giới tính
    public String getGender() { return gioiTinhThanhVien; }
    // Lấy ngày sinh năm
    public String getBirthYear() { return namSinhThanhVien; }
    // Lấy tuổi
    public String getAge() { return tuoiThanhVien; }
    // Lấy địa chỉ
    public String getAddress() { return diaChiThanhVien; }
    // Lấy bảo hiểm y tế mã
    public String getBhytCode() { return maBhytThanhVien; }
    // Lấy bảo hiểm y tế tỷ lệ
    public String getBhytRate() { return tyLeBhytThanhVien; }
    // Lấy expire ngày
    public String getExpireDate() { return ngayHetHanThanhVien2; }
    // Lấy nhập viện ngày
    public String getAdmissionDate() { return ngayNhapVien; }
    // Lấy bác sĩ
    public String getDoctor() { return bacSiThanhVien; }
    // Lấy khoa phòng
    public String getDepartment() { return khoaThanhVien; }
    // Lấy chẩn đoán
    public String getDiagnosis() { return chanDoanThanhVien; }
    // Lấy mã bệnh ICD mã
    public String getIcdCode() { return maIcdThanhVien; }

    // Lấy lượt khám mã định danh
    public int getVisitId() { return maLuotKhamThanhVien; }
    // Lấy lượt khám ngày
    public LocalDate getVisitDate() { return ngayLuotKhamThanhVien; }

    // Lấy short mã
    public String getShortCode() {
        if (maThanhVien != null && maThanhVien.contains(" - ")) {
            return maThanhVien.split(" - ")[0];
        }
        return maThanhVien;
    }
}
