package vn.clinicmanagement.desktop.modules.pharmacy;

import vn.clinicmanagement.desktop.modules.pharmacy.phieu.ChiTietPhieuKhoThuocKhung;

import vn.clinicmanagement.desktop.modules.pharmacy.phieu.DanhSachPhieuKhoThuocKhung;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocPhuThanhCongCu;

import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc.CategoryFilter;

import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PharmacyTicketTable & Integration Wiring Tests (HD-INTEG-02)")
class NhaThuocPhieuBangKetNoiTest {

    @Test
    @DisplayName("Pharmacy ticket search defaults to the last 30 calendar days")
    void ticketSearchDefaultsToRecentHistory() {
        var toolbar = new NhaThuocPhuThanhCongCu();
        var formatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

        assertEquals("00:00 " + java.time.LocalDate.now().minusDays(29).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                toolbar.getTxtFromDate().getText());
        assertEquals("23:59 " + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                toolbar.getTxtToDate().getText());
        assertDoesNotThrow(() -> java.time.LocalDateTime.parse(toolbar.getTxtFromDate().getText(), formatter));
    }

    @Test
    @DisplayName("PharmacyTicketTablePanel initializes cleanly with default and injected services")
    void tablePanelInitializesCleanly() {
        DanhSachPhieuKhoThuocKhung bangDieuKhienMacDinh = new DanhSachPhieuKhoThuocKhung();
        assertNotNull(bangDieuKhienMacDinh, "Default table panel must not be null");
        assertNotNull(bangDieuKhienMacDinh.getServices(), "Services must be initialized via fallback");

        NhaThuocCompositionRoot.Services cacDichVuTuyChinh = NhaThuocCompositionRoot.createDefault();
        DanhSachPhieuKhoThuocKhung bangDieuKhien = new DanhSachPhieuKhoThuocKhung(cacDichVuTuyChinh);
        assertNotNull(bangDieuKhien, "Custom services table panel must not be null");
        assertSame(cacDichVuTuyChinh, bangDieuKhien.getServices(), "Services must match injected instance");

        assertNotNull(bangDieuKhien.getTable(), "JTable must be initialized");
        assertNotNull(bangDieuKhien.getTableModel(), "TableModel must be initialized");
        assertNotNull(bangDieuKhien.getTxtSearch(), "Search field must be initialized");
    }

    @Test
    @DisplayName("PharmacyTicketTablePanel filters by CategoryFilter properly")
    void tablePanelFiltersByCategory() {
        NhaThuocCompositionRoot.Services cacDichVuTuyChinh = NhaThuocCompositionRoot.createDefault();

        // Tạo dữ liệu ban đầu cho đơn thuốc trong repository.
        DonThuoc dt = new DonThuoc();
        dt.setId(10);
        dt.setMaLuotKham(100);
        dt.setMaBacSi(1);
        dt.setTrangThai(TrangThaiDonThuoc.DA_DUYET);
        cacDichVuTuyChinh.prescriptionRepository().them(dt);

        DanhSachPhieuKhoThuocKhung bangDieuKhien = new DanhSachPhieuKhoThuocKhung(cacDichVuTuyChinh);
        CayDanhMucKhoThuoc bangDieuKhienCay = new CayDanhMucKhoThuoc();
        bangDieuKhien.setCategoryTreePanel(bangDieuKhienCay);

        assertDoesNotThrow(() -> bangDieuKhien.loadNhaThuocDanhSachPhieu());

        // Kiểm tra chức năng lọc.
        assertDoesNotThrow(() -> bangDieuKhien.locNhaThuocDanhSachPhieuTheoBoLoc(new CategoryFilter(null, CategoryFilter.NHAP_KHO)));
        assertEquals(CategoryFilter.NHAP_KHO, bangDieuKhien.getCurrentFilter().ticketType());

        assertDoesNotThrow(() -> bangDieuKhien.locNhaThuocDanhSachPhieuTheoBoLoc(new CategoryFilter(null, CategoryFilter.DON_THUOC)));
        assertEquals(CategoryFilter.DON_THUOC, bangDieuKhien.getCurrentFilter().ticketType());

        assertDoesNotThrow(() -> bangDieuKhien.locNhaThuocDanhSachPhieuTheoBoLoc(new CategoryFilter(null, CategoryFilter.TAT_CA_THANH_VIEN)));
        assertEquals(CategoryFilter.TAT_CA_THANH_VIEN, bangDieuKhien.getCurrentFilter().ticketType());
    }

    @Test
    @DisplayName("PharmacyTicketTablePanel handles prescription dispensing safely")
    void tablePanelHandlesDispensingSafely() {
        NhaThuocCompositionRoot.Services cacDichVuTuyChinh = NhaThuocCompositionRoot.createDefault();
        DanhSachPhieuKhoThuocKhung bangDieuKhien = new DanhSachPhieuKhoThuocKhung(cacDichVuTuyChinh);

        // Kiểm tra hợp lệ khi chưa chọn dòng nào.
        assertDoesNotThrow(() -> bangDieuKhien.dispensePrescription(null));

        // Khi truyền vào một dòng không phải đơn thuốc.
        DanhSachPhieuKhoThuocKhung.TicketRow dongKhongDonThuoc = new DanhSachPhieuKhoThuocKhung.TicketRow(
                1, "NHAP_KHO", "Đã nhập kho", "10:00", "2021-09-14", "PNK01", "", "Nhập kho",
                "Nội bộ", "Khoa Dược", "Kho Tổng", 1, null, false
        );
        assertDoesNotThrow(() -> bangDieuKhien.dispensePrescription(dongKhongDonThuoc));

        var bangDieuKhienChiTiet = new vn.clinicmanagement.desktop.modules.pharmacy.phieu.ChiTietPhieuKhoThuocKhung(
                dongKhongDonThuoc, null, cacDichVuTuyChinh, null);
        assertEquals(13, bangDieuKhienChiTiet.getTable().getColumnCount());
        assertNotNull(bangDieuKhienChiTiet.getSearchField());
    }
}
