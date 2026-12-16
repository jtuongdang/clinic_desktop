package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;

import javax.swing.*;

import static org.junit.jupiter.api.Assertions.*;

class HuyTiepDonKetNoiTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void wiresCancelVisitForDoctorAndReceptionistInTheirScope() throws Exception {
        var visitRepo = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham visit = new LuotKham();
        visit.setMaCoSo(1);
        visit.setMaKhoa(1);
        visit.setId(2025);
        visit.setMaBenhNhan(1);
        visit.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        visitRepo.update(visit);

        TransactionBoundary directTx = new TransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation) {
                return operation.get();
            }
        };
        KiemToanWriteConnection noopAudit = new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
        };
        var services = KhamBenhCompositionRoot.create(
                visitRepo,
                new KhamBenhCompositionRoot.InMemoryRoomRepository(),
                new KhamBenhCompositionRoot.InMemoryPatientRepository(),
                new KhamBenhCompositionRoot.InMemoryPrescriptionRepository(),
                new KhamBenhCompositionRoot.InMemoryServiceOrderRepository(),
                new KhamBenhCompositionRoot.InMemoryInventoryRepository(),
                new LamSangThuocAnToanDichVu(),
                directTx,
                noopAudit);
        assertNotNull(services.cancelVisit());

        KhamBenhDesktop[] screen = new KhamBenhDesktop[1];
        SwingUtilities.invokeAndWait(() -> screen[0] = new KhamBenhDesktop(services));

        PhienThuNganKiemThu.login("DOCTOR");
        String doctorErr = screen[0].executeCancelReception(2025, "Bệnh nhân xin về");
        assertNull(doctorErr);
        assertEquals(TrangThaiLuotKham.DA_HUY, visitRepo.getById(2025).orElseThrow().getTrangThai());
        // A fresh waiting visit is required to exercise the second authorized role.
        visit.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        visitRepo.update(visit);

        PhienThuNganKiemThu.login("RECEPTIONIST");
        String receptionistErr = screen[0].executeCancelReception(2025, "Bệnh nhân xin về");
        assertNull(receptionistErr);
        assertEquals(TrangThaiLuotKham.DA_HUY, visitRepo.getById(2025).orElseThrow().getTrangThai());
    }
}
