package vn.clinicmanagement.desktop.modules.pharmacy.thuoc;


import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc.CategoryFilter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PharmacyCategoryTreeWiringTest - Kiểm thử Cây Danh Mục Kho Dược (Task 2.2 - HD-INTEG-02)")
class NhaThuocDanhMucCayKetNoiTest {

    private CayDanhMucKhoThuoc bangDieuKhienCayThanhVien;

    @BeforeEach
    void setUp() {
        bangDieuKhienCayThanhVien = new CayDanhMucKhoThuoc();
    }

    @Test
    @DisplayName("Khởi tạo panel không lỗi, thiết lập kích thước và nhãn mặc định chuẩn EHC")
    void testPanelInitialization() {
        assertNotNull(bangDieuKhienCayThanhVien, "PharmacyCategoryTreePanel không được null");
        assertEquals(318, bangDieuKhienCayThanhVien.getPreferredSize().width, "Chiều rộng cố định phải là 215px");
        assertEquals(0, bangDieuKhienCayThanhVien.getSelectedIndex(), "Chỉ số hàng chọn mặc định phải là 0 (Tất cả phiếu)");
        assertEquals(CayDanhMucKhoThuoc.TIEU_DE_MAC_DINH_KHO, bangDieuKhienCayThanhVien.getWarehouseTitle());
        assertNull(bangDieuKhienCayThanhVien.getWarehouseId(), "Mã kho ban đầu là null khi chưa gán");

        // Kiểm tra sự tồn tại của các thành phần giao diện
        assertNotNull(bangDieuKhienCayThanhVien.getLblTitle());
        assertNotNull(bangDieuKhienCayThanhVien.getLblAll());
        assertNotNull(bangDieuKhienCayThanhVien.getLblImport());
        assertNotNull(bangDieuKhienCayThanhVien.getLblExport());
        assertNotNull(bangDieuKhienCayThanhVien.getLblPrescription());

        assertNotNull(bangDieuKhienCayThanhVien.getRowAllTickets());
        assertNotNull(bangDieuKhienCayThanhVien.getRowImport());
        assertNotNull(bangDieuKhienCayThanhVien.getRowExport());
        assertNotNull(bangDieuKhienCayThanhVien.getRowPrescription());

        // Kiểm tra màu sắc mặc định của hàng đầu tiên (đang chọn)
        assertEquals(Color.WHITE, bangDieuKhienCayThanhVien.getLblAll().getForeground());
        assertEquals(Color.BLACK, bangDieuKhienCayThanhVien.getLblImport().getForeground());
    }

    @Test
    @DisplayName("Thiết lập tiêu đề kho và mã kho hoạt động chính xác")
    void testSetWarehouseTitleAndId() {
        bangDieuKhienCayThanhVien.setWarehouseTitle("Kho Tổng Dược Ngoại Trú");
        assertEquals("Kho Tổng Dược Ngoại Trú", bangDieuKhienCayThanhVien.getWarehouseTitle());
        assertEquals("Kho Tổng Dược Ngoại Trú", bangDieuKhienCayThanhVien.getLblTitle().getText());

        bangDieuKhienCayThanhVien.setWarehouseId(10);
        assertEquals(10, bangDieuKhienCayThanhVien.getWarehouseId());

        // Thiết lập đồng thời cả id và tên kho
        bangDieuKhienCayThanhVien.setWarehouse(25, "Tủ Trực Cấp Cứu A1");
        assertEquals(25, bangDieuKhienCayThanhVien.getWarehouseId());
        assertEquals("Tủ Trực Cấp Cứu A1", bangDieuKhienCayThanhVien.getWarehouseTitle());
        assertEquals("Tủ Trực Cấp Cứu A1", bangDieuKhienCayThanhVien.getLblTitle().getText());

        // Khi truyền null hoặc rỗng, quay về tiêu đề mặc định
        bangDieuKhienCayThanhVien.setWarehouseTitle("");
        assertEquals(CayDanhMucKhoThuoc.TIEU_DE_MAC_DINH_KHO, bangDieuKhienCayThanhVien.getWarehouseTitle());
        bangDieuKhienCayThanhVien.setWarehouseTitle(null);
        assertEquals(CayDanhMucKhoThuoc.TIEU_DE_MAC_DINH_KHO, bangDieuKhienCayThanhVien.getWarehouseTitle());
    }

    @Test
    @DisplayName("Cập nhật số lượng badge cho các mục danh mục phiếu")
    void testUpdateTicketCounts() {
        bangDieuKhienCayThanhVien.updateTicketCounts(50, 15, 20, 15);

        assertEquals(50, bangDieuKhienCayThanhVien.getAllCount());
        assertEquals(15, bangDieuKhienCayThanhVien.getImportCount());
        assertEquals(20, bangDieuKhienCayThanhVien.getExportCount());
        assertEquals(15, bangDieuKhienCayThanhVien.getPrescriptionCount());

        assertEquals("Tất Cả Phiếu (50)", bangDieuKhienCayThanhVien.getLblAll().getText());
        assertEquals("Nhập nhà cung cấp (15)", bangDieuKhienCayThanhVien.getLblImport().getText());
        assertEquals("Xuất lẻ (20)", bangDieuKhienCayThanhVien.getLblExport().getText());
        assertEquals("Xuất bệnh nhân (15)", bangDieuKhienCayThanhVien.getLblPrescription().getText());
    }

    @Test
    @DisplayName("Chọn dòng bằng selectRow và selectCategory kích hoạt đúng callback CategoryFilter")
    void testSelectRowAndCategoryFilterCallback() {
        AtomicReference<CategoryFilter> daGiuBoLoc = new AtomicReference<>();
        bangDieuKhienCayThanhVien.setOnCategorySelected(daGiuBoLoc::set);
        bangDieuKhienCayThanhVien.setWarehouseId(101);

        // Chọn Phiếu Nhập Kho (index 1)
        bangDieuKhienCayThanhVien.selectRow(1);
        assertEquals(1, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertNotNull(daGiuBoLoc.get());
        assertEquals(101, daGiuBoLoc.get().warehouseId());
        assertEquals(CategoryFilter.NHAP_KHO, daGiuBoLoc.get().ticketType());
        assertEquals(Color.WHITE, bangDieuKhienCayThanhVien.getLblImport().getForeground());
        assertEquals(Color.BLACK, bangDieuKhienCayThanhVien.getLblAll().getForeground());

        // Chọn Phiếu Xuất Kho (index 2)
        bangDieuKhienCayThanhVien.selectCategory(CategoryFilter.XUAT_KHO);
        assertEquals(2, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertEquals(CategoryFilter.XUAT_LE, daGiuBoLoc.get().ticketType());
        assertEquals(Color.WHITE, bangDieuKhienCayThanhVien.getLblExport().getForeground());
        assertEquals(Color.BLACK, bangDieuKhienCayThanhVien.getLblImport().getForeground());

        // Chọn Đơn Thuốc Chờ Phát (index 3)
        bangDieuKhienCayThanhVien.selectCategory(CategoryFilter.DON_THUOC);
        assertEquals(3, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertEquals(CategoryFilter.XUAT_BENH_NHAN, daGiuBoLoc.get().ticketType());
        assertEquals(Color.WHITE, bangDieuKhienCayThanhVien.getLblPrescription().getForeground());
        assertEquals(Color.BLACK, bangDieuKhienCayThanhVien.getLblExport().getForeground());

        // Quay lại Tất Cả Phiếu (index 0)
        bangDieuKhienCayThanhVien.selectCategory(CategoryFilter.TAT_CA_THANH_VIEN);
        assertEquals(0, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertEquals(CategoryFilter.TAT_CA_THANH_VIEN, daGiuBoLoc.get().ticketType());
        assertEquals(Color.WHITE, bangDieuKhienCayThanhVien.getLblAll().getForeground());
        assertEquals(Color.BLACK, bangDieuKhienCayThanhVien.getLblPrescription().getForeground());
    }

    @Test
    @DisplayName("Giả lập sự kiện chuột click trên các hàng panel kích hoạt chuyển chọn và listener")
    void testSimulatedMouseClicksTriggerSelection() {
        AtomicReference<CategoryFilter> daGiuBoLoc = new AtomicReference<>();
        bangDieuKhienCayThanhVien.setOnCategorySelected(daGiuBoLoc::set);
        bangDieuKhienCayThanhVien.setWarehouseId(200);

        // Click vào Hàng Đơn Thuốc Chờ Phát
        simulateMouseClick(bangDieuKhienCayThanhVien.getRowPrescription());
        assertEquals(3, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertNotNull(daGiuBoLoc.get());
        assertEquals(CategoryFilter.XUAT_BENH_NHAN, daGiuBoLoc.get().ticketType());
        assertEquals(200, daGiuBoLoc.get().warehouseId());

        // Click vào Hàng Phiếu Xuất Kho
        simulateMouseClick(bangDieuKhienCayThanhVien.getRowExport());
        assertEquals(2, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertEquals(CategoryFilter.XUAT_LE, daGiuBoLoc.get().ticketType());

        // Click vào Hàng Phiếu Nhập Kho
        simulateMouseClick(bangDieuKhienCayThanhVien.getRowImport());
        assertEquals(1, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertEquals(CategoryFilter.NHAP_KHO, daGiuBoLoc.get().ticketType());

        // Click vào Hàng Tất Cả Phiếu
        simulateMouseClick(bangDieuKhienCayThanhVien.getRowAllTickets());
        assertEquals(0, bangDieuKhienCayThanhVien.getSelectedIndex());
        assertEquals(CategoryFilter.TAT_CA_THANH_VIEN, daGiuBoLoc.get().ticketType());
    }

    private void simulateMouseClick(Component component) {
        for (MouseListener boLangNghe : component.getMouseListeners()) {
            boLangNghe.mousePressed(new MouseEvent(
                    component,
                    MouseEvent.MOUSE_PRESSED,
                    System.currentTimeMillis(),
                    0,
                    10,
                    10,
                    1,
                    false
            ));
        }
    }
}
