package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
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
        var luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham luotKham = new LuotKham();
        luotKham.setMaCoSo(1);
        luotKham.setMaKhoa(1);
        luotKham.setId(2025);
        luotKham.setMaBenhNhan(1);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.update(luotKham);

        TransactionBoundary trucTiepGiaoDich = new TransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation) {
                return operation.get();
            }
        };
        KiemToanWriteConnection rongKiemToan = new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
        };
        var cacDichVu = KhamBenhCompositionRoot.create(
                luotKhamKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryRoomRepository(),
                new KhamBenhCompositionRoot.InMemoryPatientRepository(),
                new KhamBenhCompositionRoot.InMemoryPrescriptionRepository(),
                new KhamBenhCompositionRoot.InMemoryServiceOrderRepository(),
                new KhamBenhCompositionRoot.InMemoryInventoryRepository(),
                new LamSangThuocAnToanDichVu(),
                trucTiepGiaoDich,
                rongKiemToan);
        assertNotNull(cacDichVu.cancelVisit());

        KhamBenhManHinh[] manHinh = new KhamBenhManHinh[1];
        SwingUtilities.invokeAndWait(() -> manHinh[0] = new KhamBenhManHinh(cacDichVu));

        PhienThuNganKiemThu.login("DOCTOR");
        String bacSiLoi = manHinh[0].executeCancelReception(2025, "Bệnh nhân xin về");
        assertNull(bacSiLoi);
        assertEquals(TrangThaiLuotKham.DA_HUY, luotKhamKhoLuuTru.getById(2025).orElseThrow().getTrangThai());
        // A fresh waiting visit is required to exercise the second authorized role.
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.update(luotKham);

        PhienThuNganKiemThu.login("RECEPTIONIST");
        String tiepDonLoi = manHinh[0].executeCancelReception(2025, "Bệnh nhân xin về");
        assertNull(tiepDonLoi);
        assertEquals(TrangThaiLuotKham.DA_HUY, luotKhamKhoLuuTru.getById(2025).orElseThrow().getTrangThai());
    }
}
