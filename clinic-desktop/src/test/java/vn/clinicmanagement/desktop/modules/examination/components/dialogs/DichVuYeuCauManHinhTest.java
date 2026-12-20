package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;

import javax.swing.tree.DefaultMutableTreeNode;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DichVuYeuCauManHinhTest {

    @Test
    void preselectsImagingAfterCatalogLoadsAndRestoresNormalDefaultForOtherEntryPoints() throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien = new ChiDinhDichVuBieuMau(() -> {}, null, false);
            bangDieuKhien.preferImagingCategory(true);
            bangDieuKhien.loadCatalogItems(sampleCatalog());
            assertEquals(List.of("CDHA_XQ_TIMPHOI"),
                    bangDieuKhien.getCurrentFilteredServices().stream().map(service -> service.maThanhVien).toList());
            bangDieuKhien.preferImagingCategory(false);
            assertEquals(2, bangDieuKhien.getCurrentFilteredServices().size());
            assertTrue(bangDieuKhien.getCurrentFilteredServices().stream().allMatch(svc -> "Hóa sinh".equals(svc.danhMucThanhVien)));
        });
    }

    @Test
    void buildsDynamicCategoryTreeAndFiltersByGroupTypeAndSearch() {
        ChiDinhDichVuBieuMau bangDieuKhien = new ChiDinhDichVuBieuMau(() -> {}, null, false);
        bangDieuKhien.loadCatalogItems(sampleCatalog());

        DefaultMutableTreeNode goc = (DefaultMutableTreeNode) bangDieuKhien.getCategoryTree().getModel().getRoot();
        assertEquals("Dịch vụ cận lâm sàng (4)", goc.getUserObject().toString());
        assertEquals(2, goc.getChildCount());
        assertEquals("Xét nghiệm (3)", ((DefaultMutableTreeNode) goc.getChildAt(0)).getUserObject().toString());
        assertEquals("Chẩn đoán hình ảnh (1)", ((DefaultMutableTreeNode) goc.getChildAt(1)).getUserObject().toString());

        // Tự động lọc theo nhóm đầu tiên ("Hóa sinh") khi nạp xong
        assertEquals(2, bangDieuKhien.getCurrentFilteredServices().size());
        assertTrue(bangDieuKhien.getCurrentFilteredServices().stream().allMatch(s -> "Hóa sinh".equals(s.danhMucThanhVien)));

        // Lọc theo nhóm Huyết học (kèm count trên nhãn cây)
        bangDieuKhien.locKhamBenhChiDinhDichVuTheoDanhMuc("Huyết học (1)");
        assertEquals(1, bangDieuKhien.getCurrentFilteredServices().size());
        assertEquals("XN_CTM", bangDieuKhien.getCurrentFilteredServices().get(0).maThanhVien);

        // Lọc toàn bộ Xét nghiệm
        bangDieuKhien.locKhamBenhChiDinhDichVuTheoDanhMuc("Xét nghiệm (3)");
        assertEquals(3, bangDieuKhien.getCurrentFilteredServices().size());

        // Lọc tất cả + tìm kiếm từ khóa
        bangDieuKhien.locKhamBenhChiDinhDichVuTheoDanhMuc("Tất cả");
        assertEquals(4, bangDieuKhien.getCurrentFilteredServices().size());
        bangDieuKhien.getSearchField().setText("Glucose");
        assertEquals(1, bangDieuKhien.getCurrentFilteredServices().size());
        assertEquals("XN_GLUCOSE", bangDieuKhien.getCurrentFilteredServices().get(0).maThanhVien);
    }

    @Test
    void bindsRealPatientContextAndBuildsMultiServiceOrderCommands() {
        ChiDinhDichVuBieuMau bangDieuKhien = new ChiDinhDichVuBieuMau(() -> {}, null, false);
        bangDieuKhien.loadCatalogItems(sampleCatalog());

        KhamBenhManHinh.AdminPatientItem benhNhan = new KhamBenhManHinh.AdminPatientItem(
                "1", "TRẦN MINH KHÔI", "BN260002", "Viện phí", "4", true,
                "Nam", "2022", "4 tuổi", "4 tuổi", "2022-10-20",
                "Phường Võ Cường, TP Bắc Ninh", "Phường Võ Cường, TP Bắc Ninh", "0912345002",
                "BA-2020", "09:10 18/11/2026", "Khoa Khám Bệnh", "BS. Tiến",
                "J06 - Viêm đường hô hấp trên cấp", "VP-2020");

        bangDieuKhien.setVisitContext(2020, 2, 1);
        bangDieuKhien.setPatientContext(benhNhan);

        assertTrue(bangDieuKhien.getBannerPatientText().contains("TRẦN MINH KHÔI"));
        assertTrue(bangDieuKhien.getBannerPatientText().contains("BN260002"));
        assertFalse(bangDieuKhien.getBannerPatientText().contains("NGUYỄN HOÀNG LONG"));

        bangDieuKhien.locKhamBenhChiDinhDichVuTheoDanhMuc("Tất cả");
        List<ChiDinhDichVuBieuMau.ServiceItem> cacPhanTu = bangDieuKhien.getCurrentFilteredServices();
        bangDieuKhien.toggleServiceSelection(cacPhanTu.get(0));
        bangDieuKhien.toggleServiceSelection(cacPhanTu.get(1));

        assertEquals(2, bangDieuKhien.getSelectedServices().size());
        assertTrue(bangDieuKhien.getTotalCostLabelText().contains("85,000"));
        assertFalse(bangDieuKhien.getTotalCostLabelText().contains("21,611,700"));

        PhanQuyenNguCanh nguCanh = new PhanQuyenNguCanh(2, 1, "DOCTOR", 1, 1, java.util.UUID.randomUUID());
        List<YeuCauDichVuCommand> cmds = bangDieuKhien.buildOrderCommands(nguCanh);
        assertEquals(2, cmds.size());
        assertEquals(2020, cmds.get(0).idLuotKham());
        assertEquals(cacPhanTu.get(0).maDichVuThanhVien, cmds.get(0).idDichVu());
        assertEquals(cacPhanTu.get(1).maDichVuThanhVien, cmds.get(1).idDichVu());
    }

    @Test
    void orderedServicesTabFiltersOutCanceledAndExamFeeRows() {
        ChiDinhDichVuBieuMau bangDieuKhien = new ChiDinhDichVuBieuMau(() -> {}, null, false);
        bangDieuKhien.loadCatalogItems(sampleCatalog());

        bangDieuKhien.applyOrderedVisitServices(List.of(
                new DichVuYeuCauDTO(
                        21, 2020, 4, "XN_GLUCOSE", "Định lượng Glucose máu", "XET_NGHIEM",
                        2, BigDecimal.ONE, new BigDecimal("45000"), "DA_CHI_DINH",
                        null, null, null, null, null,
                        LocalDateTime.of(2026, 11, 18, 9, 20), null, null, List.of()),
                new DichVuYeuCauDTO(
                        22, 2020, 1, "DV_KHAM_NHI", "Khám Nhi chuyên khoa", "KHAM_BENH",
                        2, BigDecimal.ONE, new BigDecimal("120000"), "DA_CHI_DINH",
                        null, null, null, null, null,
                        LocalDateTime.of(2026, 11, 18, 9, 10), null, null, List.of()),
                new DichVuYeuCauDTO(
                        23, 2020, 3, "XN_CTM", "Tổng phân tích tế bào máu", "XET_NGHIEM",
                        2, BigDecimal.ONE, new BigDecimal("85000"), "DA_HUY",
                        null, null, null, null, null,
                        LocalDateTime.of(2026, 11, 18, 9, 22), null, null, List.of())
        ));

        assertEquals(1, bangDieuKhien.getOrderedServicesRowCount());
    }

    @Test
    void mergeOrdersForPrintDeduplicatesNewlySavedOrderAlreadyRefreshedFromDatabase() {
        var daLuuChiDinh = new DichVuYeuCauDTO(
                55, 2020, 3, "XN_CTM", "Tổng phân tích tế bào máu", "XET_NGHIEM",
                2, BigDecimal.ONE, new BigDecimal("85000"), "DA_CHI_DINH",
                null, null, null, null, null,
                LocalDateTime.of(2026, 11, 18, 23, 38), null, null, List.of());
        var banSaoVuaLuu = new DichVuYeuCauDTO(
                55, 2020, 3, "XN_CTM", "Tổng phân tích tế bào máu", "XET_NGHIEM",
                2, BigDecimal.ONE, new BigDecimal("85000"), "DA_CHI_DINH",
                null, null, null, null, null,
                LocalDateTime.of(2026, 11, 18, 23, 38), null, null, List.of());
        var thuHaiChiDinh = new DichVuYeuCauDTO(
                56, 2020, 4, "XN_GLUCOSE", "Định lượng Glucose máu", "XET_NGHIEM",
                2, BigDecimal.ONE, new BigDecimal("45000"), "DA_CHI_DINH",
                null, null, null, null, null,
                LocalDateTime.of(2026, 11, 18, 23, 38), null, null, List.of());

        List<DichVuYeuCauDTO> merged = ChiDinhDichVuBieuMau.mergeOrdersForPrint(
                List.of(daLuuChiDinh),
                List.of(banSaoVuaLuu, thuHaiChiDinh));

        assertEquals(2, merged.size());
        assertEquals(55, merged.get(0).idChiDinh());
        assertEquals(56, merged.get(1).idChiDinh());
    }

    private static List<ChiDinhDichVuBieuMau.ServiceItem> sampleCatalog() {
        return List.of(
                new ChiDinhDichVuBieuMau.ServiceItem(
                        4, "XET_NGHIEM", "Hóa sinh", "XN_GLUCOSE", "", "Định lượng Glucose máu",
                        0, new BigDecimal("25000"), new BigDecimal("45000"),
                        "25,000", "45,000", "45,000", "45,000", "", "Phòng Xét nghiệm", false),
                new ChiDinhDichVuBieuMau.ServiceItem(
                        18, "XET_NGHIEM", "Hóa sinh", "XN_HS_URE_CRE", "", "Định lượng Ure máu",
                        0, new BigDecimal("21500"), new BigDecimal("40000"),
                        "21,500", "40,000", "40,000", "40,000", "", "Phòng Xét nghiệm", false),
                new ChiDinhDichVuBieuMau.ServiceItem(
                        3, "XET_NGHIEM", "Huyết học", "XN_CTM", "", "Tổng phân tích tế bào máu",
                        0, new BigDecimal("42000"), new BigDecimal("85000"),
                        "42,000", "85,000", "85,000", "85,000", "", "Phòng Xét nghiệm", false),
                new ChiDinhDichVuBieuMau.ServiceItem(
                        5, "CDHA", "X-Quang", "CDHA_XQ_TIMPHOI", "", "Chụp X-quang ngực thẳng",
                        0, new BigDecimal("65000"), new BigDecimal("120000"),
                        "65,000", "120,000", "120,000", "120,000", "", "Phòng CĐHA", false)
        );
    }
}
