package vn.clinicmanagement.desktop.modules.reports;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import javax.swing.table.TableModel;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ClinicReportPanel UI Preservation Tests")
class PhongKhamBaoCaoManHinhGiaoDienBaoToanTest {

    private BaoCaoThongKeManHinh bangDieuKhienThanhVien;

    @BeforeEach
    void setUp() {
        bangDieuKhienThanhVien = new BaoCaoThongKeManHinh();
    }

    @Test
    @DisplayName("Module identity and title are preserved")
    void moduleIdentityPreserved() {
        assertEquals("report-mgmt", bangDieuKhienThanhVien.getViewKey());
        assertEquals("Báo Cáo Thống Kê", bangDieuKhienThanhVien.getViewTitle());
        assertEquals("📊", bangDieuKhienThanhVien.getIconEmoji());
    }

    @Test
    @DisplayName("7 table columns match legacy specifications exactly")
    void tableColumnsPreserved() {
        TableModel moHinh = bangDieuKhienThanhVien.getTableModel();
        assertNotNull(moHinh);
        assertEquals(7, moHinh.getColumnCount());
        assertEquals("STT", moHinh.getColumnName(0));
        assertEquals("Chỉ Tiêu / Hạng Mục", moHinh.getColumnName(1));
        assertEquals("Đơn Vị Tính", moHinh.getColumnName(2));
        assertEquals("Kỳ Trước", moHinh.getColumnName(3));
        assertEquals("Kỳ Này", moHinh.getColumnName(4));
        assertEquals("Tăng/Giảm (%)", moHinh.getColumnName(5));
        assertEquals("Ghi Chú", moHinh.getColumnName(6));
    }

    @Test
    @DisplayName("Filter controls and buttons are instantiated correctly")
    void controlsArePreserved() {
        JComboBox<String> cbo = bangDieuKhienThanhVien.getCboReportType();
        assertNotNull(cbo);
        assertEquals(5, cbo.getItemCount());
        assertEquals("Báo cáo tổng hợp lượt khám theo ngày", cbo.getItemAt(0));
        assertEquals("Báo cáo doanh thu viện phí theo khoa/phòng", cbo.getItemAt(1));
        assertEquals("Báo cáo xuất nhập tồn kho dược & vật tư", cbo.getItemAt(2));
        assertEquals("Báo cáo tỷ lệ bệnh tật theo nhóm ICD-10", cbo.getItemAt(3));
        assertEquals("Báo cáo hiệu suất phục vụ theo bác sĩ", cbo.getItemAt(4));

        assertNotNull(bangDieuKhienThanhVien.getTxtFromDate());
        assertNotNull(bangDieuKhienThanhVien.getTxtToDate());
        assertNotNull(bangDieuKhienThanhVien.getBtnView());
        assertNotNull(bangDieuKhienThanhVien.getBtnExport());
        assertNotNull(bangDieuKhienThanhVien.getBtnPrint());

        assertEquals("Xem Báo Cáo", bangDieuKhienThanhVien.getBtnView().getText());
        assertEquals("Xuất Dữ Liệu", bangDieuKhienThanhVien.getBtnExport().getText());
        assertEquals("In Báo Cáo", bangDieuKhienThanhVien.getBtnPrint().getText());
    }

    @Test
    @DisplayName("Table cells are non-editable")
    void tableCellsNonEditable() {
        TableModel moHinh = bangDieuKhienThanhVien.getTableModel();
        assertFalse(moHinh.isCellEditable(0, 0));
        assertFalse(moHinh.isCellEditable(0, 1));
    }
}
