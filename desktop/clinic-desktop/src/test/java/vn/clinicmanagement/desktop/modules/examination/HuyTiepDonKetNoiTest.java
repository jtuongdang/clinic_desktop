package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;

import javax.swing.*;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class HuyTiepDonKetNoiTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void deniesDoctorAndAllowsReceptionistToCancelWaitingVisit() throws Exception {
        var luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham luotKham = new LuotKham();
        luotKham.setMaCoSo(1);
        luotKham.setMaKhoa(1);
        luotKham.setId(2025);
        luotKham.setMaBenhNhan(1);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.capNhat(luotKham);
        var visits = (vn.clinicmanagement.domain.repositories.ILuotKhamRepository) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{vn.clinicmanagement.domain.repositories.ILuotKhamRepository.class}, (p,m,a) -> {
                    if (m.getName().equals("huyLuotChuaPhatSinh")) {
                        var visit = luotKhamKhoLuuTru.findTheoId((int)a[0]).orElse(null);
                        if (visit == null || visit.getMaCoSo() != (int)a[1] || visit.getTrangThai() != TrangThaiLuotKham.CHO_KHAM) return false;
                        visit.setTrangThai(TrangThaiLuotKham.DA_HUY);
                        luotKhamKhoLuuTru.capNhat(visit);
                        return true;
                    }
                    try { return m.invoke(luotKhamKhoLuuTru,a); }
                    catch (java.lang.reflect.InvocationTargetException ex) { throw ex.getCause(); }
                });

        ITransactionBoundary trucTiepGiaoDich = new ITransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation) {
                return operation.get();
            }
        };
        IKiemToanWriteRepository rongKiemToan = new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
        };
        var cacDichVu = KhamBenhCompositionRoot.create(
                visits,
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
        assertNotNull(bacSiLoi);
        assertEquals(TrangThaiLuotKham.CHO_KHAM, luotKhamKhoLuuTru.findTheoId(2025).orElseThrow().getTrangThai());
        PhienThuNganKiemThu.login("RECEPTIONIST");
        String tiepDonLoi = manHinh[0].executeCancelReception(2025, "Bệnh nhân xin về");
        assertNull(tiepDonLoi);
        assertEquals(TrangThaiLuotKham.DA_HUY, luotKhamKhoLuuTru.findTheoId(2025).orElseThrow().getTrangThai());
    }
}
