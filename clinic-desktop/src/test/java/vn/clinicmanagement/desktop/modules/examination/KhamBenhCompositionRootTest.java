package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocBienNhan;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class KhamBenhCompositionRootTest {

    @Test
    @DisplayName("CreateDefault must assemble all 11 examination handlers cleanly")
    void testCreateDefaultAssemblesAllHandlers() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();

        assertNotNull(cacDichVu, "Services bundle must not be null");
        assertNotNull(cacDichVu.startExam(), "StartExamHandler must be present");
        assertNotNull(cacDichVu.completeExam(), "CompleteExamHandler must be present");
        assertNotNull(cacDichVu.addDiagnosis(), "AddDiagnosisHandler must be present");
        assertNotNull(cacDichVu.prescribeMedication(), "PrescribeMedicationHandler must be present");
        assertNotNull(cacDichVu.getPrescriptionByVisit(), "GetPrescriptionByVisitHandler must be present");
        assertNotNull(cacDichVu.cancelPrescription(), "CancelPrescriptionHandler must be present");
        assertNotNull(cacDichVu.orderService(), "OrderServiceHandler must be present");
        assertNotNull(cacDichVu.getServicesByVisit(), "GetServicesByVisitHandler must be present");
        assertNotNull(cacDichVu.cancelServiceOrder(), "CancelServiceOrderHandler must be present");
        assertNotNull(cacDichVu.updateEmrClinicalRecord(), "UpdateEmrClinicalRecordHandler must be present");
        assertNotNull(cacDichVu.transferVisit(), "TransferVisitHandler must be present");
    }

    @Test
    @DisplayName("ADMIN can prescribe on CHO_KHAM visit via prescribeWithAutoStart")
    void testPrescribeWithAutoStartAllowsAdminOnWaitingVisit() {
        var luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham luotKham = new LuotKham();
        luotKham.setMaCoSo(1);
        luotKham.setMaKhoa(1);
        luotKham.setId(2020);
        luotKham.setMaBenhNhan(2);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.capNhat(luotKham);

        var benhNhanKhoLuuTru = new KhamBenhCompositionRoot.InMemoryPatientRepository();
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(2);
        benhNhanKhoLuuTru.them(benhNhan);

        var tonKhoKhoLuuTru = new KhamBenhCompositionRoot.InMemoryInventoryRepository();
        MatHang thuoc = new MatHang();
        thuoc.setId(3);
        thuoc.setMaItem("THUOC003");
        thuoc.setTenItem("Paracetamol 500mg");
        thuoc.setLoaiItem(LoaiMatHang.THUOC);
        tonKhoKhoLuuTru.saveMatHang(thuoc);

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
                luotKhamKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryRoomRepository(),
                benhNhanKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryPrescriptionRepository(),
                new KhamBenhCompositionRoot.InMemoryServiceOrderRepository(),
                tonKhoKhoLuuTru,
                new LamSangThuocAnToanDichVu(),
                trucTiepGiaoDich,
                rongKiemToan);

        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenDesktopFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        PrescribeThuocCommand cmd = new PrescribeThuocCommand(
                2020, 1, 1, 1, "Kê đơn", "Uống sau ăn", true,
                List.of(new DonThuocMatHangDauVao(
                        3, BigDecimal.valueOf(4), BigDecimal.valueOf(1000),
                        "Sáng 1", "Uống", "5 ngày", 5,
                        BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "Sau ăn")),
                xacThucQuanTri);

        KetQua<PrescribeThuocBienNhan> ketQua = KhamBenhCompositionRoot.prescribeWithAutoStart(cacDichVu, cmd);

        assertTrue(ketQua.isSuccess(), () -> ketQua.getError().toString());
        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKhamKhoLuuTru.findTheoId(2020).orElseThrow().getTrangThai());
        assertEquals(1, luotKhamKhoLuuTru.findTheoId(2020).orElseThrow().getMaBacSi());
    }

    @Test
    @DisplayName("prescribeWithAutoStart saves selected ICD diagnosis alongside prescription")
    void testPrescribeWithAutoStartPersistsIcdDiagnosis() {
        var luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham luotKham = new LuotKham();
        luotKham.setMaCoSo(1);
        luotKham.setMaKhoa(1);
        luotKham.setId(2021);
        luotKham.setMaBenhNhan(2);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.capNhat(luotKham);

        var benhNhanKhoLuuTru = new KhamBenhCompositionRoot.InMemoryPatientRepository();
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(2);
        benhNhanKhoLuuTru.them(benhNhan);

        var tonKhoKhoLuuTru = new KhamBenhCompositionRoot.InMemoryInventoryRepository();
        MatHang thuoc = new MatHang();
        thuoc.setId(3);
        thuoc.setMaItem("THUOC003");
        thuoc.setTenItem("Paracetamol 500mg");
        thuoc.setLoaiItem(LoaiMatHang.THUOC);
        tonKhoKhoLuuTru.saveMatHang(thuoc);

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
                luotKhamKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryRoomRepository(),
                benhNhanKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryPrescriptionRepository(),
                new KhamBenhCompositionRoot.InMemoryServiceOrderRepository(),
                tonKhoKhoLuuTru,
                new LamSangThuocAnToanDichVu(),
                trucTiepGiaoDich,
                rongKiemToan);

        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenDesktopFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        PrescribeThuocCommand cmd = new PrescribeThuocCommand(
                2021, 1, 1, 1, "Kê đơn", "Uống sau ăn", true,
                List.of(new DonThuocMatHangDauVao(
                        3, BigDecimal.valueOf(4), BigDecimal.valueOf(1000),
                        "Sáng 1", "Uống", "5 ngày", 5,
                        BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "Sau ăn")),
                xacThucQuanTri);

        KetQua<PrescribeThuocBienNhan> ketQua = KhamBenhCompositionRoot.prescribeWithAutoStart(
                cacDichVu, cmd, 4, "Viêm họng cấp", "J02 - Viêm họng cấp", "");

        assertTrue(ketQua.isSuccess(), () -> ketQua.getError().toString());
        LuotKham updated = luotKhamKhoLuuTru.findTheoId(2021).orElseThrow();
        assertEquals(1, updated.getChanDoans().size());
        assertEquals(4, updated.getChanDoans().get(0).getMaICD());
        assertEquals("Viêm họng cấp", updated.getChanDoans().get(0).getChanDoanText());
    }

    @Test
    @DisplayName("completeDispositionWithAutoStart auto-starts CHO_KHAM visit and persists custom ngayHenTaiKham")
    void testCompleteDispositionWithAutoStartPersistsReexamDate() {
        var luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham luotKham = new LuotKham();
        luotKham.setMaCoSo(1);
        luotKham.setMaKhoa(1);
        luotKham.setId(2022);
        luotKham.setMaBenhNhan(2);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.capNhat(luotKham);

        var benhNhanKhoLuuTru = new KhamBenhCompositionRoot.InMemoryPatientRepository();
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(2);
        benhNhanKhoLuuTru.them(benhNhan);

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
                luotKhamKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryRoomRepository(),
                benhNhanKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryPrescriptionRepository(),
                new KhamBenhCompositionRoot.InMemoryServiceOrderRepository(),
                new KhamBenhCompositionRoot.InMemoryInventoryRepository(),
                new LamSangThuocAnToanDichVu(),
                trucTiepGiaoDich,
                rongKiemToan);

        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenDesktopFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        java.time.LocalDate taiKham = java.time.LocalDate.now().plusDays(10);
        var diagCmd = new vn.clinicmanagement.application.examination.add.AddChanDoanCommand(
                2022, 1, 4, "Viêm họng cấp", true, "XAC_DINH", xacThucQuanTri);
        var hoanTatLenh = new vn.clinicmanagement.application.examination.complete.CompleteKhamCommand(
                2022, 1,
                vn.clinicmanagement.domain.common.enums.KetQuaDieuTri.KHOI,
                vn.clinicmanagement.domain.common.enums.HuongXuTri.CHO_VE_TOA,
                "Uống thuốc đủ liều",
                taiKham,
                xacThucQuanTri);

        String err = KhamBenhCompositionRoot.completeDispositionWithAutoStart(cacDichVu, diagCmd, hoanTatLenh, true);

        assertNull(err);
        LuotKham completed = luotKhamKhoLuuTru.findTheoId(2022).orElseThrow();
        assertEquals(TrangThaiLuotKham.HOAN_THANH, completed.getTrangThai());
        assertEquals(taiKham, completed.getNgayHenTaiKham());
        assertEquals(1, completed.getChanDoans().size());
    }

    @Test
    @DisplayName("completeDispositionWithAutoStart persists secondary diagnoses, clinical notes, NOI_TRU and custom timestamp")
    void testCompleteDispositionPersistsSecondaryDiagnosesAndClinicalFields() {
        var luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        LuotKham luotKham = new LuotKham();
        luotKham.setMaCoSo(1);
        luotKham.setMaKhoa(1);
        luotKham.setId(2023);
        luotKham.setMaBenhNhan(2);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTru.capNhat(luotKham);

        var benhNhanKhoLuuTru = new KhamBenhCompositionRoot.InMemoryPatientRepository();
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(2);
        benhNhanKhoLuuTru.them(benhNhan);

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
        var cacPhong = new KhamBenhCompositionRoot.InMemoryRoomRepository();
        var coSo = new vn.clinicmanagement.domain.facility.CoSo();
        coSo.setId(1);
        var khoa = new vn.clinicmanagement.domain.facility.Khoa();
        khoa.setId(8);
        khoa.setMaCoSo(1);
        khoa.setCoSo(coSo);
        khoa.setTenKhoa("Khoa nội nhi tổng hợp");
        var phong = new vn.clinicmanagement.domain.facility.PhongKham();
        phong.setId(9);
        phong.setKhoa(khoa);
        cacPhong.add(phong);
        var cacDichVu = KhamBenhCompositionRoot.create(
                luotKhamKhoLuuTru,
                cacPhong,
                benhNhanKhoLuuTru,
                new KhamBenhCompositionRoot.InMemoryPrescriptionRepository(),
                new KhamBenhCompositionRoot.InMemoryServiceOrderRepository(),
                new KhamBenhCompositionRoot.InMemoryInventoryRepository(),
                new LamSangThuocAnToanDichVu(),
                trucTiepGiaoDich,
                rongKiemToan);

        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenDesktopFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        java.time.LocalDateTime thoiGianTuyChinh = java.time.LocalDateTime.now().withNano(0);
        var chinhChanDoan = new vn.clinicmanagement.application.examination.add.AddChanDoanCommand(
                2023, 1, 4, "Viêm họng cấp", true, "XAC_DINH", xacThucQuanTri);
        var secDiag = new vn.clinicmanagement.application.examination.add.AddChanDoanCommand(
                2023, 1, 7, "Tiêu chảy nhiễm khuẩn", false, "KEM_THEO", xacThucQuanTri);
        var lamSangLenh = new vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand(
                2023, 1, "Sốt 38.5 độ, ho khan", null, null, null, "Họng đỏ sung huyết", null, null, null, xacThucQuanTri);
        var hoanTatLenh = new vn.clinicmanagement.application.examination.complete.CompleteKhamCommand(
                2023, 1,
                vn.clinicmanagement.domain.common.enums.KetQuaDieuTri.DO_GIAM,
                vn.clinicmanagement.domain.common.enums.HuongXuTri.NHAP_VIEN_NOI_TRU,
                "Theo dõi nội trú",
                null,
                thoiGianTuyChinh,
                vn.clinicmanagement.domain.common.enums.HinhThucDieuTri.NOI_TRU,
                "Nhập viện - Khoa nội nhi tổng hợp",
                null,
                xacThucQuanTri).withDestination(8, null, null);

        String err = KhamBenhCompositionRoot.completeDispositionWithAutoStart(
                cacDichVu, chinhChanDoan, List.of(secDiag, secDiag), lamSangLenh, hoanTatLenh, null, true);

        assertNull(err);
        LuotKham daLuu = luotKhamKhoLuuTru.findTheoId(2023).orElseThrow();
        assertEquals(TrangThaiLuotKham.HOAN_THANH, daLuu.getTrangThai());
        assertEquals(2, daLuu.getChanDoans().size());
        assertEquals("KEM_THEO", daLuu.getChanDoans().get(1).getLoaiChanDoan());
        assertEquals("Sốt 38.5 độ, ho khan", daLuu.getQuaTrinhBenhLy());
        assertEquals("Họng đỏ sung huyết", daLuu.getKhamBoPhan());
        assertEquals(vn.clinicmanagement.domain.common.enums.HinhThucDieuTri.NOI_TRU, daLuu.getHinhThucDieuTri());
        assertEquals("Nhập viện - Khoa nội nhi tổng hợp", daLuu.getHuongDieuTri());
        assertEquals(thoiGianTuyChinh, daLuu.getThoiGianKetThucKham());
    }
}
