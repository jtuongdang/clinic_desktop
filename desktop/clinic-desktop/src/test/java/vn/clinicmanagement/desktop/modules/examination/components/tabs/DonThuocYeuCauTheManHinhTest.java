package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.prescription.DonThuocDTO;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDTO;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocXemTruocKhung;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PrescriptionTabPanel Behavior Tests")
class DonThuocYeuCauTheManHinhTest {

    @Test
    @DisplayName("Applies loaded prescriptions, updates tab item count callback, and builds real print data")
    void appliesLoadedPrescriptionsAndBuildsPrintData() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        KhamBenhThuocThe bangDieuKhien = new KhamBenhThuocThe(cacDichVu);

        AtomicInteger soLuongTuHamGoiLai = new AtomicInteger(-1);
        bangDieuKhien.setOnPrescriptionCountChanged(soLuongTuHamGoiLai::set);
        bangDieuKhien.setPatientContext(new KhamBenhManHinh.AdminPatientItem(
                "01", "TRẦN MINH KHÔI", "BN260002", "Viện phí", "4", true,
                "Nam", "2022", "4 tuổi", "4 tuổi", "01/01/2022",
                "Phường Võ Cường, TP Bắc Ninh", "TP Bắc Ninh", "0912345002", "BA-15",
                "18/11/2026", "Khoa Khám Bệnh", "BS. Lê Văn An", "Viêm họng cấp", "VP-2020"));

        bangDieuKhien.applyLoadedPrescriptions(List.of());
        assertEquals(0, soLuongTuHamGoiLai.get());

        DonThuocMatHangDTO phanTuDto = new DonThuocMatHangDTO(
                10, 42, "THUOC004", "Gastropulgite 2.5g", "Gói",
                new BigDecimal("10"), BigDecimal.ZERO, new BigDecimal("3500"), new BigDecimal("35000"),
                "Uống", "Sáng 1 Trưa 1", "Ngày 2 lần", 5,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO,
                "Uống trước bữa ăn");
        DonThuocDTO rxDto = new DonThuocDTO(
                88, 15, 2, "BS. Lê Văn An", 1, 1,
                TrangThaiDonThuoc.DA_DUYET, LocalDateTime.of(2026, 11, 18, 14, 40),
                "Theo dõi thêm", "Tái khám nếu sốt", new BigDecimal("35000"), List.of(phanTuDto));

        bangDieuKhien.applyLoadedPrescriptions(List.of(rxDto));

        assertEquals(1, soLuongTuHamGoiLai.get());
        PrescriptionData inDuLieu = bangDieuKhien.buildPrescriptionPrintData();
        assertEquals("TRẦN MINH KHÔI", inDuLieu.tenBenhNhan());
        assertEquals("BN260002", inDuLieu.maBenhNhan());
        assertEquals("BS. Lê Văn An", inDuLieu.tenBacSi());
        assertEquals("Viêm họng cấp", inDuLieu.chanDoan());
        assertEquals(1, inDuLieu.thuoc().size());
        assertEquals("Gastropulgite 2.5g", inDuLieu.thuoc().get(0).ten());
        assertEquals("10", inDuLieu.thuoc().get(0).soLuong());
        assertEquals("Gói", inDuLieu.thuoc().get(0).donVi());
    }
}
