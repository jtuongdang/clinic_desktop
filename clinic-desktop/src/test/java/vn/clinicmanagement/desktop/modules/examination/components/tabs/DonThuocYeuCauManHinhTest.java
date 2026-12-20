package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PrescriptionOrderPanel Behavior Tests")
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class DonThuocYeuCauManHinhTest {

    @Test
    @DisplayName("Loads real catalog items from IKhoRepository, drafts items on OK, and builds exact PrescribeThuocCommand")
    void loadsCatalogFromRepositoryDraftsAndBuildsCommand() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        MatHang gastro = new MatHang();
        gastro.setId(42);
        gastro.setMaItem("THUOC004");
        gastro.setTenItem("Gastropulgite 2.5g");
        gastro.setLoaiItem(LoaiMatHang.THUOC);
        gastro.setDonViCoBan("Gói");
        gastro.setQuyCachDongGoi("Hộp 30 gói");
        gastro.setGiaBanMacDinh(new BigDecimal("3500"));
        gastro.setDangBaoChe("Uống");
        gastro.setHoatDong(true);
        TonKho tk = new TonKho();
        tk.setId(1);
        tk.setMaKho(1);
        tk.setMaItem(42);
        tk.setSoLuongTon(new BigDecimal("1000"));
        tk.setHanSuDung(LocalDate.of(2028, 12, 31));
        gastro.setTonKhos(List.of(tk));
        cacDichVu.inventoryRepository().saveMatHang(gastro);

        ChiDinhThuocBieuMau bangDieuKhien = new ChiDinhThuocBieuMau(() -> {}, cacDichVu);
        bangDieuKhien.setVisitContext(15, 2, 1);
        bangDieuKhien.setPatientContext(new KhamBenhManHinh.AdminPatientItem(
                "01", "TRẦN MINH KHÔI", "BN260002", "Viện phí", "4", true,
                "Nam", "2022", "4 tuổi", "4 tuổi", "01/01/2022",
                "TP Bắc Ninh", "TP Bắc Ninh", "0912345002", "BA-15",
                "18/11/2026", "Khoa Khám Bệnh", "BS. Lê Văn An", "Viêm họng cấp", "VP-15"));

        bangDieuKhien.showSelectedMedicineDemoState("THUOC004");
        bangDieuKhien.showPrescribedAfterOkDemoState();

        PhanQuyenNguCanh auth = PhanQuyenDesktopFixture.nguCanh(
                2, 1, "DOCTOR", 1, 1, UUID.randomUUID());
        PrescribeThuocCommand cmd = bangDieuKhien.buildPrescribeCommand(auth);

        assertEquals(15, cmd.idLuotKham());
        assertEquals(2, cmd.idBacSi());
        assertEquals(1, cmd.idCoSo());
        assertEquals(1, cmd.cacMatHang().size());
        assertEquals(42, cmd.cacMatHang().get(0).idMatHang());
        assertEquals(0, cmd.cacMatHang().get(0).soLuongKe().compareTo(new BigDecimal("10")));
        assertEquals("Uống", cmd.cacMatHang().get(0).duongDung());
        assertTrue(bangDieuKhien.isOrderStatusBarVisible());
        assertTrue(bangDieuKhien.getOrderStatusText().contains("Đã kê: 1 thuốc"));

        bangDieuKhien.removeDraftItemAt(0);
        assertEquals(0, bangDieuKhien.getDraftItemCount());
        assertFalse(bangDieuKhien.isOrderStatusBarVisible());
        assertEquals("0", bangDieuKhien.getTienDonText());

        java.util.concurrent.atomic.AtomicBoolean daDong = new java.util.concurrent.atomic.AtomicBoolean(false);
        ChiDinhThuocBieuMau bangDieuKhienDong = new ChiDinhThuocBieuMau(() -> daDong.set(true), cacDichVu);
        bangDieuKhienDong.closeWithoutSaving();
        assertTrue(daDong.get(), "Nút Đóng phải gọi onCloseCallback quay lại màn hình Khám Bệnh");
    }

    @Test
    @DisplayName("ICD selector loads catalog from examQueue and syncs selected code, name, and ICD id")
    void icdSelectorLoadsCatalogAndSyncsSelection() {
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        ChiDinhThuocBieuMau bangDieuKhien = new ChiDinhThuocBieuMau(() -> {}, cacDichVu, false);

        var boChon = bangDieuKhien.getIcdSelector();
        assertNotNull(boChon);
        assertFalse(boChon.getIcdCatalog().isEmpty(), "Phải nạp danh mục ICD từ CSDL / examQueue");

        boChon.applyKhamBenhChonChanDoanIcd("J02", "Viêm họng cấp");
        assertNotNull(boChon.getSelectedIcdId());
        assertEquals("Viêm họng cấp", boChon.getDiagnosisTextOnly());
        assertEquals("J02 - Viêm họng cấp", boChon.getDiagnosisDisplay());

        boChon.setDiagnosis("I10 - Tăng huyết áp vô căn");
        assertNotNull(boChon.getSelectedIcdId());
        assertEquals("I10 - Tăng huyết áp vô căn", boChon.getDiagnosisDisplay());
    }
}
