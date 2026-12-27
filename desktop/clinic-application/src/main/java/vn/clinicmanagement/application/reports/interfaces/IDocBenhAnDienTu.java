package vn.clinicmanagement.application.reports.interfaces;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO;

@FunctionalInterface
public interface IDocBenhAnDienTu {
    RecordData read(int visit, int facility, int department);

    public record RecordData(PhieuInLamSangDTO.MedicalRecordData chungTu, String trangThaiLuotKham,
                             boolean daKhoa, boolean ngoaiTru, String tenCoSo, Integer maBacSi) {
        public RecordData(PhieuInLamSangDTO.MedicalRecordData chungTu, String trangThaiLuotKham,
                          boolean daKhoa, boolean ngoaiTru, String tenCoSo) {
            this(chungTu, trangThaiLuotKham, daKhoa, ngoaiTru, tenCoSo, null);
        }
    }
}
