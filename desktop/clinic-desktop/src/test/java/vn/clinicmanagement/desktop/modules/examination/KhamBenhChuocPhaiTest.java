package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhHangDoiThanhBen;
import javax.swing.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class KhamBenhChuocPhaiTest {
    private record Selected(int row, KhamBenhManHinh.AdminPatientItem patient) {}

    @Test void rightClickControlClickAndPlatformTriggersOpenOnceForClickedPatient() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var cacLanGoi = new ArrayList<Selected>();
            var sidebar = sidebar(cacLanGoi);
            JTable bang = sidebar.getQueueTable();
            int[][] cacCuChi = {
                    {MouseEvent.BUTTON3, 0, 0, 0},
                    {MouseEvent.BUTTON1, InputEvent.CTRL_DOWN_MASK, 0, 0},
                    {MouseEvent.BUTTON3, 0, 1, 1},
                    {MouseEvent.BUTTON3, 0, 0, 1}
            };
            for (int[] cuChi : cacCuChi) {
                bang.setRowSelectionInterval(0, 0);
                cacLanGoi.clear();
                int nut = cuChi[0];
                int cacPhimBoTro = cuChi[1];
                fire(bang, MouseEvent.MOUSE_PRESSED, nut, cacPhimBoTro, 1, cuChi[2] == 1);
                fire(bang, MouseEvent.MOUSE_RELEASED, nut, cacPhimBoTro, 1, cuChi[3] == 1);
                assertEquals(1, cacLanGoi.size());
                assertEquals(1, cacLanGoi.get(0).row());
                assertEquals(42, cacLanGoi.get(0).patient().maLuotKhamThanhVien);
                assertEquals(1, bang.getSelectedRow());
            }
        });
    }

    @Test void emptyAreaAndNormalClickDoNotOpenActionsAndKeyboardUsesSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var cacLanGoi = new ArrayList<Selected>();
            var sidebar = sidebar(cacLanGoi);
            JTable bang = sidebar.getQueueTable();
            bang.setRowSelectionInterval(0, 0);
            fire(bang, MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3, 0, 8, true);
            fire(bang, MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON3, 0, 8, true);
            assertTrue(cacLanGoi.isEmpty());
            fire(bang, MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 0, 1, false);
            fire(bang, MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 0, 1, false);
            assertTrue(cacLanGoi.isEmpty());
            bang.setRowSelectionInterval(1, 1);
            var hanhDong = bang.getActionMap().get("showPatientActions");
            hanhDong.actionPerformed(new ActionEvent(bang, 0, ""));
            assertEquals(42, cacLanGoi.get(0).patient().maLuotKhamThanhVien);
            cacLanGoi.clear();
            bang.clearSelection();
            hanhDong.actionPerformed(new ActionEvent(bang, 0, ""));
            assertTrue(cacLanGoi.isEmpty());
        });
    }

    private static KhamBenhHangDoiThanhBen sidebar(List<Selected> calls) {
        var sidebar = new KhamBenhHangDoiThanhBen(patient -> {},
                (component, x, y, row, patient) -> calls.add(new Selected(row, patient)));
        sidebar.setPatients(List.of(patient(41), patient(42)), null);
        sidebar.getQueueTable().setSize(300, 450);
        return sidebar;
    }

    private static void fire(JTable table, int event, int button, int modifiers, int row, boolean popup) {
        var chuot = new MouseEvent(table, event, System.currentTimeMillis(), modifiers, 90,
                row * table.getRowHeight() + 15, 1, popup, button);
        // Invoke application listener only to avoid OS input dependencies in headless tests.
        for (var boLangNghe : table.getMouseListeners()) {
            if (!boLangNghe.getClass().getName().startsWith(KhamBenhHangDoiThanhBen.class.getName())) continue;
            if (event == MouseEvent.MOUSE_PRESSED) boLangNghe.mousePressed(chuot);
            else boLangNghe.mouseReleased(chuot);
        }
    }

    private static KhamBenhManHinh.AdminPatientItem patient(int id) {
        return new KhamBenhManHinh.AdminPatientItem("01", "QA patient", "QA-" + id, "Viện phí", "30",
                true, "Nam", "1996", "30 tuổi", "30", "", "", "", "", "BA-" + id,
                "", "", "", "", "VP-" + id, 0, id, "DANG_KHAM", "Khám bệnh",
                "", "", "", "", "", "", "", 0, "");
    }
}
