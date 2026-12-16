package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("TreatmentResolution & MedicalRecord Wiring Tests (Task 1.4 & 1.5 - HD-INTEG-01)")
class DieuTriXuTriKetNoiTest {

    @Test
    @DisplayName("TreatmentResolutionTabPanel initializes cleanly with default constructor and services overload")
    void treatmentResolutionTabPanelInitializesCleanly() {
        DieuTriXuTriTheDesktop defaultPanel = new DieuTriXuTriTheDesktop();
        assertNotNull(defaultPanel, "TreatmentResolutionTabPanel default instance must not be null");
        assertNotNull(defaultPanel.getServices(), "Services must be initialized via fallback");

        KhamBenhCompositionRoot.Services customServices = KhamBenhCompositionRoot.createDefault();
        DieuTriXuTriTheDesktop panel = new DieuTriXuTriTheDesktop(customServices);
        assertNotNull(panel, "TreatmentResolutionTabPanel custom services instance must not be null");
        assertSame(customServices, panel.getServices(), "Services must match injected instance");

        assertDoesNotThrow(() -> panel.setVisitContext(105, 12));
        assertEquals(105, panel.getCurrentVisitId(), "Visit ID must be updated");
        assertEquals(12, panel.getCurrentDoctorId(), "Doctor ID must be updated");
    }

    @Test
    @DisplayName("ExaminationPanel properly wires services into TreatmentResolution tab")
    void examinationPanelWiresServicesIntoTabs() {
        KhamBenhCompositionRoot.Services services = KhamBenhCompositionRoot.createDefault();
        KhamBenhDesktop examPanel = new KhamBenhDesktop(services);
        assertNotNull(examPanel, "ExaminationPanel must not be null");

        DieuTriXuTriTheDesktop trPanel = examPanel.getTreatmentResolutionTabPanel();
        assertNotNull(trPanel, "TreatmentResolutionTabPanel in ExaminationPanel must not be null");
        assertSame(services, trPanel.getServices(), "TreatmentResolutionTabPanel must receive examination services");

        assertDoesNotThrow(() -> examPanel.selectPatientByIndex(0));
        assertNotNull(trPanel.getTxtChanDoanXacDinh());
    }

    @Test
    void invalidReexamDateDoesNotRollBackToEndOfMonth() {
        assertNull(DieuTriXuTriTheDesktop.parseReexamDate("31/02/2026"));
        assertNull(DieuTriXuTriTheDesktop.parseReexamDate("29/02/2026"));
        assertEquals(java.time.LocalDate.of(2028, 2, 29),
                DieuTriXuTriTheDesktop.parseReexamDate("29/02/2028"));
        assertEquals(java.time.LocalDate.of(2028, 2, 29),
                DieuTriXuTriTheDesktop.parseReexamDate("2028-02-29"));
    }

    @Test
    void validatesDispositionTimestampAndRestoresResultWhenLeavingDeathOption() throws Exception {
        org.junit.jupiter.api.Assertions.assertThrows(java.time.format.DateTimeParseException.class,
                () -> DieuTriXuTriTheDesktop.parseDispositionTime("08:00 31/02/2026"));
        assertEquals(java.time.LocalDateTime.of(2028, 2, 29, 8, 0),
                DieuTriXuTriTheDesktop.parseDispositionTime("08:00 29/02/2028"));
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            var panel = new DieuTriXuTriTheDesktop(KhamBenhCompositionRoot.createDefault());
            var choices = panel.getCboHinhThucXuTri();
            for (int i = 0; i < choices.getItemCount(); i++) {
                org.junit.jupiter.api.Assertions.assertFalse(choices.getItemAt(i).toLowerCase(java.util.Locale.ROOT)
                        .contains("cấp giấy"));
            }
            panel.getCboKetQuaDieuTri().setSelectedItem("Đỡ, giảm");
            choices.setSelectedItem("Tử vong");
            assertEquals("Tử vong", panel.getCboKetQuaDieuTri().getSelectedItem());
            choices.setSelectedItem("Cấp toa cho về");
            assertEquals("Đỡ, giảm", panel.getCboKetQuaDieuTri().getSelectedItem());
        });
    }

    @Test
    @DisplayName("TreatmentResolutionTabPanel syncs Sau N ngay <-> Ngay hen tai kham cleanly")
    void reexamDaysAndDateSyncBidirectionally() {
        KhamBenhCompositionRoot.Services services = KhamBenhCompositionRoot.createDefault();
        DieuTriXuTriTheDesktop panel = new DieuTriXuTriTheDesktop(services);

        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        java.time.LocalDate in5Days = java.time.LocalDate.now().plusDays(5);
        panel.getTxtSoNgayTaiKham().setText("5");
        assertEquals(in5Days.format(fmt), panel.getTxtNgayHenTaiKham().getText());
        assertEquals(in5Days, panel.resolveReexamDateForSave());

        java.time.LocalDate in14Days = java.time.LocalDate.now().plusDays(14);
        panel.getTxtNgayHenTaiKham().setText(in14Days.format(fmt));
        assertEquals("14", panel.getTxtSoNgayTaiKham().getText());
        assertEquals(in14Days, panel.resolveReexamDateForSave());

        panel.setReexamDate(null);
        assertEquals("", panel.getTxtNgayHenTaiKham().getText());
        assertEquals("0", panel.getTxtSoNgayTaiKham().getText());
        org.junit.jupiter.api.Assertions.assertNull(panel.resolveReexamDateForSave());
    }

    @Test
    @DisplayName("TreatmentResolutionTabPanel clears sample A00.9 default and syncs patient diagnosis from DB")
    void syncsPatientDiagnosisIntoTreatmentResolutionTab() {
        KhamBenhCompositionRoot.Services services = KhamBenhCompositionRoot.createDefault();
        DieuTriXuTriTheDesktop panel = new DieuTriXuTriTheDesktop(services);

        assertEquals("", panel.getTxtMaIcdChinh().getText());
        assertEquals("", panel.getTxtTenIcdChinh().getText());

        panel.setPatientInfo("BN260002", "TRẦN MINH KHÔI", "4", "Nam", "TP Bắc Ninh", "ADMIN #1", "J02 - Viêm họng cấp");
        assertEquals("J02", panel.getTxtMaIcdChinh().getText());
        assertEquals("Viêm họng cấp", panel.getTxtTenIcdChinh().getText());
        assertEquals("Viêm họng cấp (J02)", panel.getTxtChanDoanXacDinh().getText());

        vn.clinicmanagement.domain.examination.LuotKham visit = new vn.clinicmanagement.domain.examination.LuotKham();
        visit.setQuaTrinhBenhLy("Sốt cao, ho khan");
        visit.setKhamBoPhan("Amidan sưng đỏ");
        visit.setKetQuaDieuTri(vn.clinicmanagement.domain.common.enums.KetQuaDieuTri.DO_GIAM);
        visit.setHuongXuTri(vn.clinicmanagement.domain.common.enums.HuongXuTri.NHAP_VIEN_NOI_TRU);
        visit.setHuongDieuTri("Nhập viện - Khoa Nhi");
        vn.clinicmanagement.domain.examination.ChanDoan sec = new vn.clinicmanagement.domain.examination.ChanDoan();
        sec.setLaChinh(false);
        sec.setLoaiChanDoan("KEM_THEO");
        sec.setChanDoanText("Rối loạn tiêu hóa");
        visit.setChanDoans(java.util.List.of(sec));

        panel.applyVisitDetail(visit);
        assertEquals("Sốt cao, ho khan", panel.getTxtTrieuChung().getText());
        assertEquals("Amidan sưng đỏ", panel.getTxtKhamLamSang().getText());
        assertEquals("Nhập viện", panel.getCboHinhThucXuTri().getSelectedItem());

        panel.getCboHinhThucXuTri().setSelectedItem("Tử vong");
        org.junit.jupiter.api.Assertions.assertFalse(panel.getTxtNgayHenTaiKham().isEnabled());
        org.junit.jupiter.api.Assertions.assertNull(panel.resolveReexamDateForSave());
    }
}
