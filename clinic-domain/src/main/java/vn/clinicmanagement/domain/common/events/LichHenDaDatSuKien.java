package vn.clinicmanagement.domain.common.events;

public class LichHenDaDatSuKien extends TruuTuongMienNghiepVuSuKien {
    private final int maLichHenThanhVien;
    private final int maBenhNhanThanhVien2;
    private final int maBacSiThanhVien;
    private final java.time.LocalDateTime gioBatDauThanhVien;

    public LichHenDaDatSuKien(int appointmentId, int patientId, int doctorId, java.time.LocalDateTime startTime) {
        super();
        this.maLichHenThanhVien = appointmentId;
        this.maBenhNhanThanhVien2 = patientId;
        this.maBacSiThanhVien = doctorId;
        this.gioBatDauThanhVien = startTime;
    }

    public int getAppointmentId() { return maLichHenThanhVien; }
    public int getPatientId() { return maBenhNhanThanhVien2; }
    public int getDoctorId() { return maBacSiThanhVien; }
    public java.time.LocalDateTime getStartTime() { return gioBatDauThanhVien; }
}
