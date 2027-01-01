package vn.clinicmanagement.domain.prescription;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.TienSuBenh;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LamSangThuocAnToanDichVuTest {

    private final LamSangThuocAnToanDichVu dichVuThanhVien = new LamSangThuocAnToanDichVu();

    @Test
    void warnsForCaseInsensitiveAllergySubstanceMatch() {
        BenhNhan benhNhan = patientWithHistory(LoaiTienSu.DI_UNG, "Penicillin allergy");
        MatHang matHang = item("DRUG-SYN-01", "Synthetic antibiotic", "PENICILLIN");

        List<LamSangThuocAnToanDichVu.SafetyWarning> cacCanhBao =
                dichVuThanhVien.evaluatePrescriptionSafety(benhNhan, List.of(matHang));

        assertEquals(1, cacCanhBao.size());
        LamSangThuocAnToanDichVu.SafetyWarning canhBao = cacCanhBao.get(0);
        assertEquals("DRUG-SYN-01", canhBao.itemCode());
        assertEquals("Synthetic antibiotic", canhBao.itemName());
        assertEquals("Bệnh nhân có tiền sử DỊ ỨNG với hoạt chất: PENICILLIN", canhBao.warningMessage());
        assertTrue(canhBao.isCritical());
    }

    @Test
    void warnsWhenAllergyDescriptionIsContainedInTheActiveSubstance() {
        BenhNhan benhNhan = patientWithHistory(LoaiTienSu.DI_UNG, "amox");
        MatHang matHang = item("DRUG-SYN-02", "Synthetic medicine", "Amoxicillin trihydrate");

        List<LamSangThuocAnToanDichVu.SafetyWarning> cacCanhBao =
                dichVuThanhVien.evaluatePrescriptionSafety(benhNhan, List.of(matHang));

        assertEquals(1, cacCanhBao.size());
        assertTrue(cacCanhBao.get(0).isCritical());
    }

    @Test
    void sulfateSaltsAreNotSulfonamides() {
        BenhNhan benhNhan = patientWithHistory(LoaiTienSu.DI_UNG, "Sulfamid");
        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(benhNhan, List.of(
                item("A", "Ventolin", "Salbutamol sulfate"), item("B", "Sắt", "Sắt (II) sulfat"))).isEmpty());
        assertEquals(1, dichVuThanhVien.evaluatePrescriptionSafety(benhNhan, List.of(
                item("C", "Bactrim", "Sulfamethoxazole + Trimethoprim"))).size());
        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(patientWithHistory(LoaiTienSu.DI_UNG, "Vitamin B1"),
                List.of(item("D", "Vitamin C 500mg", "Vitamin C"))).isEmpty());
    }

    @Test
    void ignoresNonAllergyHistoryAndUnmatchedOrBlankActiveSubstances() {
        BenhNhan benhNhan = new BenhNhan();
        TienSuBenh manTinhDieuKien = history(LoaiTienSu.BENH_NEN, "penicillin");
        TienSuBenh diUngKhongLienQuan = history(LoaiTienSu.DI_UNG, "latex");
        benhNhan.setTienSuBenhs(List.of(manTinhDieuKien, diUngKhongLienQuan));

        List<MatHang> cacPhanTu = List.of(
                item("DRUG-SYN-03", "Synthetic medicine", "penicillin"),
                item("DRUG-SYN-04", "Synthetic medicine", "unmatched-substance"),
                item("DRUG-SYN-05", "Synthetic medicine", " "),
                item("DRUG-SYN-06", "Synthetic medicine", null));

        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(benhNhan, cacPhanTu).isEmpty());
    }

    @Test
    void returnsNoWarningsWhenPatientItemsOrHistoryAreAbsent() {
        BenhNhan benhNhanKhongCoLichSu = new BenhNhan();
        BenhNhan benhNhanVoiRongLichSu = new BenhNhan();
        benhNhanVoiRongLichSu.setTienSuBenhs(null);
        MatHang matHang = item("DRUG-SYN-07", "Synthetic medicine", "active");

        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(null, List.of(matHang)).isEmpty());
        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(benhNhanKhongCoLichSu, List.of(matHang)).isEmpty());
        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(benhNhanVoiRongLichSu, List.of(matHang)).isEmpty());
        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(benhNhanVoiRongLichSu, null).isEmpty());
        assertTrue(dichVuThanhVien.evaluatePrescriptionSafety(benhNhanKhongCoLichSu, List.of()).isEmpty());
    }

    private static BenhNhan patientWithHistory(LoaiTienSu type, String description) {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setTienSuBenhs(List.of(history(type, description)));
        return benhNhan;
    }

    private static TienSuBenh history(LoaiTienSu type, String description) {
        TienSuBenh lichSu = new TienSuBenh();
        lichSu.setLoaiTienSu(type);
        lichSu.setMoTa(description);
        return lichSu;
    }

    private static MatHang item(String code, String name, String active) {
        MatHang matHang = new MatHang();
        matHang.setMaItem(code);
        matHang.setTenItem(name);
        matHang.setHoatChat(active);
        return matHang;
    }
}
