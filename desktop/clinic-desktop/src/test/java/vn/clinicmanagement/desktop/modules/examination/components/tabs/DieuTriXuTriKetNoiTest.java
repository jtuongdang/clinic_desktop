package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("TreatmentResolution & MedicalRecord Wiring Tests (Task 1.4 & 1.5 - HD-INTEG-01)")
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class DieuTriXuTriKetNoiTest {

    @Test
    @DisplayName("TreatmentResolutionTabPanel initializes cleanly with default constructor and services overload")
    void treatmentResolutionTabPanelInitializesCleanly() {
        KhamBenhXuTriThe bangDieuKhienMacDinh = new KhamBenhXuTriThe();
        assertNotNull(bangDieuKhienMacDinh, "TreatmentResolutionTabPanel default instance must not be null");
        assertNotNull(bangDieuKhienMacDinh.getServices(), "Services must be initialized via fallback");

        KhamBenhCompositionRoot.Services cacDichVuTuyChinh = KhamBenhCompositionRoot.createDefault();
        KhamBenhXuTriThe bangDieuKhien = new KhamBenhXuTriThe(cacDichVuTuyChinh);
        assertNotNull(bangDieuKhien, "TreatmentResolutionTabPanel custom services instance must not be null");
        assertSame(cacDichVuTuyChinh, bangDieuKhien.getServices(), "Services must match injected instance");

        assertDoesNotThrow(() -> bangDieuKhien.setVisitContext(105, 12));
        assertEquals(105, bangDieuKhien.getCurrentVisitId(), "Visit ID must be updated");
        assertEquals(12, bangDieuKhien.getCurrentDoctorId(), "Doctor ID must be updated");
    }

    @Test
    @DisplayName("ExaminationPanel properly wires services into TreatmentResolution tab")
    void examinationPanelWiresServicesIntoTabs() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        KhamBenhManHinh bangDieuKhienKham = new KhamBenhManHinh(cacDichVu);
        assertNotNull(bangDieuKhienKham, "ExaminationPanel must not be null");

        KhamBenhXuTriThe theXuTriDieuTri = bangDieuKhienKham.getTreatmentResolutionTabPanel();
        assertNotNull(theXuTriDieuTri, "TreatmentResolutionTabPanel in ExaminationPanel must not be null");
        assertSame(cacDichVu, theXuTriDieuTri.getServices(), "TreatmentResolutionTabPanel must receive examination services");

        assertDoesNotThrow(() -> bangDieuKhienKham.selectKhamBenhBenhNhanTheoViTri(0));
        assertNotNull(theXuTriDieuTri.getTxtChanDoanXacDinh());
    }

    @Test
    void invalidReexamDateDoesNotRollBackToEndOfMonth() {
        assertNull(KhamBenhXuTriThe.parseReexamDate("31/02/2026"));
        assertNull(KhamBenhXuTriThe.parseReexamDate("29/02/2026"));
        assertEquals(java.time.LocalDate.of(2028, 2, 29),
                KhamBenhXuTriThe.parseReexamDate("29/02/2028"));
        assertEquals(java.time.LocalDate.of(2028, 2, 29),
                KhamBenhXuTriThe.parseReexamDate("2028-02-29"));
    }

    @Test
    void validatesDispositionTimestampAndRestoresResultWhenLeavingDeathOption() throws Exception {
        org.junit.jupiter.api.Assertions.assertThrows(java.time.format.DateTimeParseException.class,
                () -> KhamBenhXuTriThe.parseDispositionTime("08:00 31/02/2026"));
        assertEquals(java.time.LocalDateTime.of(2028, 2, 29, 8, 0),
                KhamBenhXuTriThe.parseDispositionTime("08:00 29/02/2028"));
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien = new KhamBenhXuTriThe(KhamBenhCompositionRoot.createDefault());
            var cacLuaChon = bangDieuKhien.getCboHinhThucXuTri();
            for (int i = 0; i < cacLuaChon.getItemCount(); i++) {
                org.junit.jupiter.api.Assertions.assertFalse(cacLuaChon.getItemAt(i).toLowerCase(java.util.Locale.ROOT)
                        .contains("cấp giấy"));
            }
            bangDieuKhien.getCboKetQuaDieuTri().setSelectedItem("Đỡ, giảm");
            cacLuaChon.setSelectedItem("Tử vong");
            assertEquals("Tử vong", bangDieuKhien.getCboKetQuaDieuTri().getSelectedItem());
            cacLuaChon.setSelectedItem("Cấp toa cho về");
            assertEquals("Đỡ, giảm", bangDieuKhien.getCboKetQuaDieuTri().getSelectedItem());
        });
    }

    @Test
    @DisplayName("TreatmentResolutionTabPanel syncs Sau N ngay <-> Ngay hen tai kham cleanly")
    void reexamDaysAndDateSyncBidirectionally() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        KhamBenhXuTriThe bangDieuKhien = new KhamBenhXuTriThe(cacDichVu);

        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        java.time.LocalDate soNgayIn5 = java.time.LocalDate.now().plusDays(5);
        bangDieuKhien.getTxtSoNgayTaiKham().setText("5");
        assertEquals(soNgayIn5.format(fmt), bangDieuKhien.getTxtNgayHenTaiKham().getText());
        assertEquals(soNgayIn5, bangDieuKhien.resolveReexamDateForSave());

        java.time.LocalDate soNgayIn14 = java.time.LocalDate.now().plusDays(14);
        bangDieuKhien.getTxtNgayHenTaiKham().setText(soNgayIn14.format(fmt));
        assertEquals("14", bangDieuKhien.getTxtSoNgayTaiKham().getText());
        assertEquals(soNgayIn14, bangDieuKhien.resolveReexamDateForSave());

        bangDieuKhien.setReexamDate(null);
        assertEquals("", bangDieuKhien.getTxtNgayHenTaiKham().getText());
        assertEquals("0", bangDieuKhien.getTxtSoNgayTaiKham().getText());
        org.junit.jupiter.api.Assertions.assertNull(bangDieuKhien.resolveReexamDateForSave());
    }

    @Test
    @DisplayName("TreatmentResolutionTabPanel clears sample A00.9 default and syncs patient diagnosis from DB")
    void syncsPatientDiagnosisIntoTreatmentResolutionTab() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        KhamBenhXuTriThe bangDieuKhien = new KhamBenhXuTriThe(cacDichVu);

        assertEquals("", bangDieuKhien.getTxtMaIcdChinh().getText());
        assertEquals("", bangDieuKhien.getTxtTenIcdChinh().getText());

        bangDieuKhien.setPatientInfo("BN260002", "TRẦN MINH KHÔI", "4", "Nam", "TP Bắc Ninh", "ADMIN #1", "J02 - Viêm họng cấp");
        assertEquals("J02", bangDieuKhien.getTxtMaIcdChinh().getText());
        assertEquals("Viêm họng cấp", bangDieuKhien.getTxtTenIcdChinh().getText());
        assertEquals("Viêm họng cấp (J02)", bangDieuKhien.getTxtChanDoanXacDinh().getText());

        vn.clinicmanagement.domain.examination.LuotKham luotKham = new vn.clinicmanagement.domain.examination.LuotKham();
        luotKham.setQuaTrinhBenhLy("Sốt cao, ho khan");
        luotKham.setKhamBoPhan("Amidan sưng đỏ");
        luotKham.setKetQuaDieuTri(vn.clinicmanagement.domain.common.enums.KetQuaDieuTri.DO_GIAM);
        luotKham.setHuongXuTri(vn.clinicmanagement.domain.common.enums.HuongXuTri.NHAP_VIEN_NOI_TRU);
        luotKham.setHuongDieuTri("Nhập viện - Khoa Nhi");
        vn.clinicmanagement.domain.examination.ChanDoan sec = new vn.clinicmanagement.domain.examination.ChanDoan();
        sec.setLaChinh(false);
        sec.setLoaiChanDoan("KEM_THEO");
        sec.setChanDoanText("Rối loạn tiêu hóa");
        luotKham.setChanDoans(java.util.List.of(sec));

        bangDieuKhien.applyVisitDetail(luotKham);
        assertEquals("Sốt cao, ho khan", bangDieuKhien.getTxtTrieuChung().getText());
        assertEquals("Amidan sưng đỏ", bangDieuKhien.getTxtKhamLamSang().getText());
        assertEquals("Nhập viện", bangDieuKhien.getCboHinhThucXuTri().getSelectedItem());

        bangDieuKhien.getCboHinhThucXuTri().setSelectedItem("Tử vong");
        org.junit.jupiter.api.Assertions.assertFalse(bangDieuKhien.getTxtNgayHenTaiKham().isEnabled());
        org.junit.jupiter.api.Assertions.assertNull(bangDieuKhien.resolveReexamDateForSave());
    }
}
