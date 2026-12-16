package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhHangDoiThanhBen;
import javax.swing.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class KhamBenhChuocPhaiTest {
    private record Selected(int row, KhamBenhDesktop.AdminPatientItem patient) {}

    @Test void rightClickControlClickAndPlatformTriggersOpenOnceForClickedPatient() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var calls = new ArrayList<Selected>();
            var sidebar = sidebar(calls);
            JTable table = sidebar.getQueueTable();
            int[][] gestures = {
                    {MouseEvent.BUTTON3, 0, 0, 0},
                    {MouseEvent.BUTTON1, InputEvent.CTRL_DOWN_MASK, 0, 0},
                    {MouseEvent.BUTTON3, 0, 1, 1},
                    {MouseEvent.BUTTON3, 0, 0, 1}
            };
            for (int[] gesture : gestures) {
                table.setRowSelectionInterval(0, 0);
                calls.clear();
                int button = gesture[0];
                int modifiers = gesture[1];
                fire(table, MouseEvent.MOUSE_PRESSED, button, modifiers, 1, gesture[2] == 1);
                fire(table, MouseEvent.MOUSE_RELEASED, button, modifiers, 1, gesture[3] == 1);
                assertEquals(1, calls.size());
                assertEquals(1, calls.get(0).row());
                assertEquals(42, calls.get(0).patient().visitId);
                assertEquals(1, table.getSelectedRow());
            }
        });
    }

    @Test void emptyAreaAndNormalClickDoNotOpenActionsAndKeyboardUsesSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var calls = new ArrayList<Selected>();
            var sidebar = sidebar(calls);
            JTable table = sidebar.getQueueTable();
            table.setRowSelectionInterval(0, 0);
            fire(table, MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3, 0, 8, true);
            fire(table, MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON3, 0, 8, true);
            assertTrue(calls.isEmpty());
            fire(table, MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1, 0, 1, false);
            fire(table, MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON1, 0, 1, false);
            assertTrue(calls.isEmpty());
            table.setRowSelectionInterval(1, 1);
            var action = table.getActionMap().get("showPatientActions");
            action.actionPerformed(new ActionEvent(table, 0, ""));
            assertEquals(42, calls.get(0).patient().visitId);
            calls.clear();
            table.clearSelection();
            action.actionPerformed(new ActionEvent(table, 0, ""));
            assertTrue(calls.isEmpty());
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
        var mouse = new MouseEvent(table, event, System.currentTimeMillis(), modifiers, 90,
                row * table.getRowHeight() + 15, 1, popup, button);
        // Invoke application listener only to avoid OS input dependencies in headless tests.
        for (var listener : table.getMouseListeners()) {
            if (!listener.getClass().getName().startsWith(KhamBenhHangDoiThanhBen.class.getName())) continue;
            if (event == MouseEvent.MOUSE_PRESSED) listener.mousePressed(mouse);
            else listener.mouseReleased(mouse);
        }
    }

    private static KhamBenhDesktop.AdminPatientItem patient(int id) {
        return new KhamBenhDesktop.AdminPatientItem("01", "QA patient", "QA-" + id, "Viện phí", "30",
                true, "Nam", "1996", "30 tuổi", "30", "", "", "", "", "BA-" + id,
                "", "", "", "", "VP-" + id, 0, id, "DANG_KHAM", "Khám bệnh",
                "", "", "", "", "", "", "", 0, "");
    }
}
