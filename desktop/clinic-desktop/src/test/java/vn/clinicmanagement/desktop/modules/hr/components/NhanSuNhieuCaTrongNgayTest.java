package vn.clinicmanagement.desktop.modules.hr.components;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.AttendanceRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ScheduleRow;

import javax.swing.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NhanSuNhieuCaTrongNgayTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 19);

    private LichLamViecVaChamCongDieuKhien controller() {
        var port = (INhanSuRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{INhanSuRepository.class}, (proxy, method, args) -> {
                    throw new AssertionError("Rendering must not write to the repository: " + method.getName());
                });
        return new LichLamViecVaChamCongDieuKhien(port,
                () -> List.of(new EmployeeRow(9, "NV0002", "jtuong", "Giám đốc", "", "", "", "", "Khoa", true)),
                null, null, null);
    }

    private ScheduleRow schedule(int id, boolean morning) {
        return new ScheduleRow(id, 9, "NV0002", "Giám đốc", morning ? 1 : 2, morning ? "Ca sáng" : "Ca chiều",
                LocalTime.of(morning ? 7 : 13, 30), LocalTime.of(morning ? 11 : 17, 30), "Khoa", "Phòng", DAY, "LAM_VIEC", "");
    }

    private AttendanceRow attendance(int id, boolean morning, String status) {
        boolean absent = status.equals("NGHI_PHEP");
        return new AttendanceRow(id, "NV0002", "Giám đốc", DAY, morning ? "Ca sáng" : "Ca chiều",
                absent ? null : DAY.atTime(morning ? 7 : 13, status.equals("DI_MUON") ? 45 : 30),
                absent ? null : DAY.atTime(morning ? 11 : 17, 30), status,
                absent ? BigDecimal.ZERO : new BigDecimal(status.equals("DI_MUON") ? "3.75" : "4.00"),
                status.equals("DI_MUON") ? new BigDecimal("0.25") : BigDecimal.ZERO);
    }

    private void data(Object controller, String field, Object value) throws Exception {
        var member = controller.getClass().getDeclaredField(field);
        member.setAccessible(true);
        member.set(controller, value);
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> cellRows(Object controller, String field) throws Exception {
        var member = controller.getClass().getDeclaredField(field);
        member.setAccessible(true);
        return ((Map<String, List<T>>) member.get(controller)).get("0:19");
    }

    private String tooltip(JTable table, boolean selected) {
        return ((JLabel) table.getCellRenderer(0, 21).getTableCellRendererComponent(table,
                table.getValueAt(0, 21), selected, false, 0, 21)).getToolTipText();
    }

    @Test void scheduleShowsBothShiftsAndRetainsBothIdsForViewingOrDeleting() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                var controller = controller();
                var morning = schedule(6109, true);
                var afternoon = schedule(6110, false);
                data(controller, "tatCaCacLichLamViec", List.of(afternoon, morning));
                controller.renderSchedules(12, 2026, "", "Tất cả khoa");
                var table = controller.getTblSchedules();
                assertEquals("S/C", table.getValueAt(0, 21));
                assertEquals(2, table.getValueAt(0, 34));
                assertEquals(List.of(morning, afternoon), cellRows(controller, "anhXaLichLamViecO"));
                for (boolean selected : List.of(false, true)) {
                    String tooltip = tooltip(table, selected);
                    assertTrue(tooltip.contains("Ca sáng (07:30–11:30)"));
                    assertTrue(tooltip.contains("Ca chiều (13:30–17:30)"));
                }
            } catch (Exception error) { throw new RuntimeException(error); }
        });
    }

    @Test void attendanceShowsEachShiftsStatusAndRetainsTheCorrectEditableRecordIds() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                var controller = controller();
                var morning = attendance(8042, true, "DI_MUON");
                var afternoon = attendance(8043, false, "DI_DUNG_GIO");
                data(controller, "tatCaChamCong", List.of(afternoon, morning));
                controller.renderAttendance(12, 2026, "", "Tất cả khoa");
                var table = controller.getTblAttendance();
                assertEquals("S:M C:✓", table.getValueAt(0, 21));
                assertEquals(List.of(morning, afternoon), cellRows(controller, "anhXaChamCongO"));
                assertEquals(1, table.getValueAt(0, 34));
                assertEquals(1, table.getValueAt(0, 35));
                assertEquals(new BigDecimal("7.75"), table.getValueAt(0, 36));
                assertTrue(tooltip(table, true).contains("07:45 19/12/2026"));
                assertTrue(tooltip(table, true).contains("13:30 19/12/2026"));
                assertTrue(table.getColumnModel().getColumn(21).getPreferredWidth() >=
                        table.getFontMetrics(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.NHO.deriveFont(java.awt.Font.BOLD))
                                .stringWidth("S:M C:✓") + 14);
            } catch (Exception error) { throw new RuntimeException(error); }
        });
    }

    @Test void morningLeaveCannotDisappearBehindAnAfternoonOnTimeRecord() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                var controller = controller();
                var morning = attendance(8042, true, "NGHI_PHEP");
                var afternoon = attendance(8043, false, "DI_DUNG_GIO");
                data(controller, "tatCaChamCong", List.of(afternoon, morning));
                controller.renderAttendance(12, 2026, "", "Tất cả khoa");
                assertEquals("S:P C:✓", controller.getTblAttendance().getValueAt(0, 21));
                assertEquals(new BigDecimal("4.00"), controller.getTblAttendance().getValueAt(0, 36));
                assertEquals(List.of(morning, afternoon), cellRows(controller, "anhXaChamCongO"));
            } catch (Exception error) { throw new RuntimeException(error); }
        });
    }

    @Test void singleShiftKeepsItsExistingBadgeAndSingleRecord() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                var controller = controller();
                data(controller, "tatCaCacLichLamViec", List.of(schedule(6109, true)));
                data(controller, "tatCaChamCong", List.of(attendance(8042, true, "DI_DUNG_GIO")));
                controller.renderSchedules(12, 2026, "", "Tất cả khoa");
                controller.renderAttendance(12, 2026, "", "Tất cả khoa");
                assertEquals("S", controller.getTblSchedules().getValueAt(0, 21));
                assertEquals("✓", controller.getTblAttendance().getValueAt(0, 21));
                assertEquals(1, cellRows(controller, "anhXaChamCongO").size());
            } catch (Exception error) { throw new RuntimeException(error); }
        });
    }
}
