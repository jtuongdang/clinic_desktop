package vn.clinicmanagement.application.reports.print;

import java.util.List;

public final class PhieuInLamSangDTO {
    private PhieuInLamSangDTO() {}

    public record MedicalRecordData(
            String tenBenhNhan,
            String maBenhNhan,
            String namSinh,
            String gioiTinh,
            String bhyt,
            String diaChi,
            String soBenhAn,
            String lyDo,
            String tienSuBenh,
            String tienSuBanThan,
            String tienSuGiaDinh,
            String khamBenh,
            String chanDoan,
            String keHoachDieuTri,
            String tomTat) {

        public MedicalRecordData(String patientName, String patientCode, String birthYear, String gender,
                                 String bhyt, String address, String recordNumber, String reason, String illnessHistory,
                                 String personalHistory, String familyHistory, String examination,
                                 String diagnosis, String treatmentPlan) {
            this(patientName, patientCode, birthYear, gender, bhyt, address, recordNumber, reason, illnessHistory,
                    personalHistory, familyHistory, examination, diagnosis, treatmentPlan, "");
        }
    }

    public record OrderItem(String nhom, String ten, String soLuong, String donVi, String ghiChu,
            String khoa, String phanNhom, String soThuTu, String maVach, String viTri, String daThucHien) {
        public OrderItem(String group, String name, String quantity, String unit, String notes) {
            this(group,name,quantity,unit,notes,group,"","","","","");
        }
    }
    public record ClinicalOrderData(String maBenhNhan, String tenBenhNhan, String namSinhBenhNhan,
            String tuoiBenhNhan, String gioiTinhBenhNhan, String theBHYTBenhNhan, String ngayHetHanTheBenhNhan,
            String diaChiBenhNhan, String khoaBenhNhan, String chanDoanBenhNhan, String maBenhAn,
            String maPID, String maHoaDon, String soNgayConLai, String thoiDiemChiDinh, List<OrderItem> cacMatHang) {
        public ClinicalOrderData { cacMatHang = cacMatHang == null ? List.of() : List.copyOf(cacMatHang); }
    }
    public record PrescriptionItem(String ten, String soLuong, String donVi, String huongDan) {}

    public record PrescriptionData(
            String tenBenhNhan,
            String maBenhNhan,
            String namSinh,
            String gioiTinh,
            String bhyt,
            String chanDoan,
            List<PrescriptionItem> thuoc,
            String tenBacSi) {
        public PrescriptionData {
            thuoc = thuoc == null ? List.of() : List.copyOf(thuoc);
        }
    }

}
