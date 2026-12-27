package vn.clinicmanagement.desktop.modules.catalog;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.table.DefaultTableModel;
import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("CatalogPanel Wiring & Clean Architecture Integration Tests (HD-INTEG-04)")
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class DanhMucManHinhKetNoiTest {

    private DanhMucManHinh bangDieuKhienThanhVien;

    @BeforeEach
    void setUp() {
        DanhMucCompositionRoot.reset();
        bangDieuKhienThanhVien = new DanhMucManHinh();
        bangDieuKhienThanhVien.addNewRecord("I10", "Bệnh tăng huyết áp vô căn (nguyên phát)", "Tăng huyết áp");
        bangDieuKhienThanhVien.addNewRecord("E11", "Bệnh đái tháo đường không phụ thuộc insulin (typ 2)", "Tiểu đường typ 2");
        bangDieuKhienThanhVien.addNewRecord("J00", "Viêm mũi họng cấp [cảm thường]", "Cảm cúm thông thường");
    }

    @AfterEach
    void tearDown() {
        DanhMucCompositionRoot.reset();
    }

    @Test
    @DisplayName("Khởi tạo CatalogPanel thành công và hiển thị danh mục mặc định")
    void testInitializationInHeadlessMode() {
        assertNotNull(bangDieuKhienThanhVien, "CatalogPanel không được null");
        assertEquals("catalog", bangDieuKhienThanhVien.getViewKey(), "ViewKey của CatalogPanel phải là 'catalog' đồng bộ với Dashboard");
        assertNotNull(bangDieuKhienThanhVien.getTable(), "Table bảng danh mục phải khởi tạo");
        assertNotNull(bangDieuKhienThanhVien.getTableModel(), "TableModel không được null");
        assertEquals(0, bangDieuKhienThanhVien.getCurrentCategoryIndex(), "Mặc định mở danh mục ICD-10");
        assertEquals("ICD-10 (Bệnh tật BYT)", bangDieuKhienThanhVien.getCurrentCategory());

        DefaultTableModel moHinh = bangDieuKhienThanhVien.getTableModel();
        assertTrue(moHinh.getRowCount() > 0, "Bảng ICD-10 phải có dữ liệu mặc định hiển thị");
        assertEquals("Mã ICD-10", moHinh.getColumnName(0));
    }

    @Test
    @DisplayName("Chuyển đổi qua lại giữa 4 danh mục và xác nhận cột tương ứng")
    void testSwitchingAcrossAllFourCategories() {
        for (int i = 0; i < DanhMucManHinh.DANH_MUC_CAC_TEN.length; i++) {
            bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(i);
            assertEquals(i, bangDieuKhienThanhVien.getCurrentCategoryIndex());
            assertEquals(DanhMucManHinh.DANH_MUC_CAC_TEN[i], bangDieuKhienThanhVien.getCurrentCategory());

            DefaultTableModel moHinh = bangDieuKhienThanhVien.getTableModel();
            String[] mongDoiCacTieuDe = DanhMucManHinh.COT_CAC_TIEU_DE[i];
            assertEquals(mongDoiCacTieuDe.length, moHinh.getColumnCount(), "Số cột danh mục " + i + " phải khớp");

            for (int col = 0; col < mongDoiCacTieuDe.length; col++) {
                assertEquals(mongDoiCacTieuDe[col], moHinh.getColumnName(col), "Tiêu đề cột " + col + " phải khớp");
            }
            assertTrue(moHinh.getRowCount() > 0, "Danh mục " + DanhMucManHinh.DANH_MUC_CAC_TEN[i] + " phải nạp được dữ liệu");
        }
    }

    @Test
    @DisplayName("Tìm kiếm lọc dữ liệu thời gian thực (Realtime Search)")
    void testRealtimeSearchFiltering() {
        // 1. Tìm kiếm trên ICD-10
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(0);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("huyết áp");
        DefaultTableModel moHinh = bangDieuKhienThanhVien.getTableModel();
        assertTrue(moHinh.getRowCount() >= 1, "Tìm 'huyết áp' phải có ít nhất 1 kết quả");
        boolean matched = false;
        for (int r = 0; r < moHinh.getRowCount(); r++) {
            String ten = String.valueOf(moHinh.getValueAt(r, 1));
            if (ten.toLowerCase().contains("huyết áp")) {
                matched = true;
                break;
            }
        }
        assertTrue(matched, "Tên bệnh phải chứa từ khóa tìm kiếm");

        // Tìm từ khóa không tồn tại
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("NON_EXISTENT_KEYWORD_XYZ");
        assertEquals(0, bangDieuKhienThanhVien.getTableModel().getRowCount(), "Từ khóa không tồn tại phải trả về 0 dòng");

        // 2. Tìm kiếm trên Dược / Thuốc
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(2);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("Amox");
        moHinh = bangDieuKhienThanhVien.getTableModel();
        assertTrue(moHinh.getRowCount() >= 1, "Tìm 'Amox' phải tìm thấy Amoxicillin");
        String tenThuoc = String.valueOf(moHinh.getValueAt(0, 1));
        assertTrue(tenThuoc.toLowerCase().contains("amox"));
    }

    @Test
    @DisplayName("Thực hiện hành động thêm mới an toàn qua Clean Architecture Handlers")
    void testProgrammaticAddNewRecordsAcrossCategories() {
        // Thêm ICD-10 mới
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(0);
        boolean daThemIcd = bangDieuKhienThanhVien.addNewRecord("B01", "Bệnh thủy đậu do Varicella", "Thủy đậu");
        assertTrue(daThemIcd);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("B01");
        assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());
        assertEquals("B01", bangDieuKhienThanhVien.getTableModel().getValueAt(0, 0));

        // Thêm Dịch vụ kỹ thuật mới
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(1);
        boolean daThemDichVu = bangDieuKhienThanhVien.addNewRecord("DV-TEST-99", "Đo mật độ xương DEXA", "DICH_VU_KY_THUAT", "350000", "200000");
        assertTrue(daThemDichVu);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("DV-TEST-99");
        assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());
        assertEquals("DV-TEST-99", bangDieuKhienThanhVien.getTableModel().getValueAt(0, 0));

        // Thêm Thuốc mới (gọi CreateItemHandler)
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(2);
        boolean daThemThuoc = bangDieuKhienThanhVien.addNewRecord("MED-VITC-500", "Vitamin C 500mg", "Acid ascorbic", "500mg", "Viên", "1200");
        assertTrue(daThemThuoc);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("MED-VITC-500");
        assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());
        assertEquals("MED-VITC-500", bangDieuKhienThanhVien.getTableModel().getValueAt(0, 0));

        // Thêm Phòng khám mới (gọi CreateRoomHandler)
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(3);
        boolean daThemPhong = bangDieuKhienThanhVien.addNewRecord("PK-VIP-88", "Phòng Khám VIP 88", "1", "Tầng 8");
        assertTrue(daThemPhong);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("PK-VIP-88");
        assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());
        assertEquals("PK-VIP-88", bangDieuKhienThanhVien.getTableModel().getValueAt(0, 0));
    }

    @Test
    @DisplayName("Cập nhật trạng thái Khóa / Mở khóa an toàn")
    void testUpdateStatusSafeInHeadless() {
        bangDieuKhienThanhVien.selectDanhMucQuanLyNhom(0);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("I10");
        assertEquals(1, bangDieuKhienThanhVien.getTableModel().getRowCount());

        // Chọn dòng I10
        bangDieuKhienThanhVien.getTable().setRowSelectionInterval(0, 0);
        boolean updated = bangDieuKhienThanhVien.updateSelectedStatus(false);
        assertTrue(updated);

        // Xác nhận trạng thái chuyển thành 'Đã khóa'
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("I10");
        int cuoiCot = bangDieuKhienThanhVien.getTableModel().getColumnCount() - 1;
        assertEquals("Đã khóa", bangDieuKhienThanhVien.getTableModel().getValueAt(0, cuoiCot));

        // Mở khóa lại
        bangDieuKhienThanhVien.getTable().setRowSelectionInterval(0, 0);
        boolean daMoKhoa = bangDieuKhienThanhVien.updateSelectedStatus(true);
        assertTrue(daMoKhoa);
        bangDieuKhienThanhVien.findDanhMucQuanLyTheoTuKhoa("I10");
        assertEquals("Hoạt động", bangDieuKhienThanhVien.getTableModel().getValueAt(0, cuoiCot));
    }

    @Test
    @DisplayName("Các nút bấm UI được bọc an toàn trong môi trường Headless không văng Exception")
    void testGuiButtonsDoNotThrowInHeadless() {
        assertDoesNotThrow(() -> {
            bangDieuKhienThanhVien.getBtnAdd().doClick();
            bangDieuKhienThanhVien.getBtnEdit().doClick();
            bangDieuKhienThanhVien.getBtnLock().doClick();
            bangDieuKhienThanhVien.getBtnRefresh().doClick();
        }, "Bấm các nút trong môi trường Headless không được ném HeadlessException");
    }
}
