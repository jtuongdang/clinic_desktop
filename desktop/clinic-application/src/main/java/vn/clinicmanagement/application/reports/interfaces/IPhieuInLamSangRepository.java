package vn.clinicmanagement.application.reports.interfaces;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;

public interface IPhieuInLamSangRepository {
    MedicalRecordData getBenhAn(int maLuotKham);
    default MedicalRecordData getBenhAnTrongPhamVi(int visit, int facility, int department) {
        throw new UnsupportedOperationException("Chưa hỗ trợ in bệnh án theo phạm vi.");
    }
    default MedicalRecordData getBenhAnTheoBacSi(int visit, int facility, int department, int doctor) {
        throw new UnsupportedOperationException("Chưa hỗ trợ in bệnh án theo phân công.");
    }
    MedicalRecordData getDuLieuInBenhAn(Phieu phieu, TruyVan phamVi);
    PrescriptionData getDuLieuInDonThuoc(Phieu phieu, TruyVan phamVi);
    ClinicalOrderData getDuLieuPhieuChiDinh(Phieu phieu, TruyVan phamVi);
    LichHenIn getLichHenInPhieu(Phieu phieu, TruyVan phamVi);

    public record LichHenIn(String code, String name, String age, String gender, String address,
                                String appointmentTime, String instructions, String date, String doctor) {}
}
