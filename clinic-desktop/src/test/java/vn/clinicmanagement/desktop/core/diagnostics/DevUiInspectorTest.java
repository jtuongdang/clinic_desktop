package vn.clinicmanagement.desktop.core.diagnostics;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.*;

class DevUiInspectorTest {

    static class FakeClinicScreenPanel extends JPanel {
        final JButton payButton = new JButton("<html><b>Thu Tiền (F2)</b></html>");

        FakeClinicScreenPanel() {
            payButton.setName("btnPay");
            payButton.addActionListener(e -> {});
            add(payButton);
        }
    }

    @Test
    void inspectComponent_resolvesNearestAppOwnerAndButtonDetails() {
        FakeClinicScreenPanel screen = new FakeClinicScreenPanel();

        DevUiInspector.InspectionResult result = DevUiInspector.inspectComponent(screen.payButton);

        assertEquals("DevUiInspectorTest.java", result.simpleFileName());
        assertEquals("payButton", result.fieldName());
        assertTrue(result.primaryLineNumber() > 0, "Should resolve exact line number in source file");
        assertTrue(result.fileAndLine().startsWith("DevUiInspectorTest.java:"));
        assertFalse(result.sourceMatches().isEmpty());
        assertEquals("Gắn sự kiện", result.sourceMatches().get(0).kind());
        assertTrue(result.sourceMatches().get(0).codeLine().contains("payButton.addActionListener"));
        assertEquals("JButton", result.componentType());
        assertEquals("Thu Tiền (F2)", result.componentText());
        assertEquals("btnPay", result.componentName());
        assertFalse(result.listenerOwners().isEmpty());
        assertTrue(result.appAncestors().contains(DevUiInspectorTest.class.getName()));
    }

    @Test
    void toSourceRelativePath_mapsAllFourModulesCorrectly() {
        assertEquals(
                "clinic-desktop/src/main/java/vn/clinicmanagement/desktop/modules/billing/VienPhiHoaDonDesktop.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.desktop.modules.billing.VienPhiHoaDonDesktop"));
        assertEquals(
                "clinic-application/src/main/java/vn/clinicmanagement/application/billing/create/CreateHoaDonHandler.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.application.billing.create.CreateHoaDonHandler"));
        assertEquals(
                "clinic-domain/src/main/java/vn/clinicmanagement/domain/billing/HoaDon.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.domain.billing.HoaDon"));
        assertEquals(
                "clinic-infrastructure/src/main/java/vn/clinicmanagement/infrastructure/persistence/billing/HoaDonRepository.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository"));
    }

    @Test
    void toTopLevelClassName_stripsInnerAndAnonymousClassSuffixes() {
        assertEquals(
                "vn.clinicmanagement.desktop.modules.billing.VienPhiHoaDonDesktop",
                DevUiInspector.toTopLevelClassName("vn.clinicmanagement.desktop.modules.billing.VienPhiHoaDonDesktop$1"));
        assertEquals(
                "vn.clinicmanagement.desktop.modules.billing.VienPhiHoaDonDesktop",
                DevUiInspector.toTopLevelClassName("vn.clinicmanagement.desktop.modules.billing.VienPhiHoaDonDesktop$InnerPanel"));
    }

    @Test
    void isToggleShortcut_matchesF12AndCtrlOrCmdShiftI() {
        JPanel source = new JPanel();
        KeyEvent f12 = new KeyEvent(source, KeyEvent.KEY_PRESSED, 0L, 0, KeyEvent.VK_F12, KeyEvent.CHAR_UNDEFINED);
        KeyEvent ctrlShiftI = new KeyEvent(source, KeyEvent.KEY_PRESSED, 0L,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, KeyEvent.VK_I, 'I');
        KeyEvent cmdShiftI = new KeyEvent(source, KeyEvent.KEY_PRESSED, 0L,
                InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, KeyEvent.VK_I, 'I');
        KeyEvent plainI = new KeyEvent(source, KeyEvent.KEY_PRESSED, 0L, 0, KeyEvent.VK_I, 'i');

        assertTrue(DevUiInspector.isToggleShortcut(f12));
        assertTrue(DevUiInspector.isToggleShortcut(ctrlShiftI));
        assertTrue(DevUiInspector.isToggleShortcut(cmdShiftI));
        assertFalse(DevUiInspector.isToggleShortcut(plainI));
    }
}
