package vn.clinicmanagement.desktop.modules.doctor.model;

import java.time.LocalDate;

/**
 * Đối tượng DTO biểu diễn thông tin bệnh nhân đang trong hàng đợi khám và điều trị
 */
public class BenhNhanKhamDuLieu {
    private String name;
    private String code;
    private String gender;
    private String birthYear;
    private String age;
    private String address;
    private String bhytCode;
    private String bhytRate;
    private String expireDate;
    private String admissionDate;
    private String doctor;
    private String department;
    private String diagnosis;
    private String icdCode;
    private final int visitId;
    private final LocalDate visitDate;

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
        this.visitId = visitId;
        this.visitDate = visitDate;
        this.name = name;
        this.code = code;
        this.gender = gender;
        this.birthYear = birthYear;
        this.age = age;
        this.address = address;
        this.bhytCode = bhytCode;
        this.bhytRate = bhytRate;
        this.expireDate = expireDate;
        this.admissionDate = admissionDate;
        this.doctor = doctor;
        this.department = department;
        this.diagnosis = diagnosis;
        this.icdCode = icdCode;
    }

    // Lấy tên
    public String getName() { return name; }
    // Lấy mã
    public String getCode() { return code; }
    // Lấy giới tính
    public String getGender() { return gender; }
    // Lấy ngày sinh năm
    public String getBirthYear() { return birthYear; }
    // Lấy tuổi
    public String getAge() { return age; }
    // Lấy địa chỉ
    public String getAddress() { return address; }
    // Lấy bảo hiểm y tế mã
    public String getBhytCode() { return bhytCode; }
    // Lấy bảo hiểm y tế tỷ lệ
    public String getBhytRate() { return bhytRate; }
    // Lấy expire ngày
    public String getExpireDate() { return expireDate; }
    // Lấy nhập viện ngày
    public String getAdmissionDate() { return admissionDate; }
    // Lấy bác sĩ
    public String getDoctor() { return doctor; }
    // Lấy khoa phòng
    public String getDepartment() { return department; }
    // Lấy chẩn đoán
    public String getDiagnosis() { return diagnosis; }
    // Lấy mã bệnh ICD mã
    public String getIcdCode() { return icdCode; }

    // Lấy lượt khám mã định danh
    public int getVisitId() { return visitId; }
    // Lấy lượt khám ngày
    public LocalDate getVisitDate() { return visitDate; }

    // Lấy short mã
    public String getShortCode() {
        if (code != null && code.contains(" - ")) {
            return code.split(" - ")[0];
        }
        return code;
    }
}
