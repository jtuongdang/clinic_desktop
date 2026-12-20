package vn.clinicmanagement.desktop.core.diagnostics;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.*;

class DevUiInspectorTest {

    static class FakeClinicScreenPanel extends JPanel {
        final JButton nutThanhToan = new JButton("<html><b>Thu Tiền (F2)</b></html>");

        FakeClinicScreenPanel() {
            nutThanhToan.setName("btnPay");
            nutThanhToan.addActionListener(e -> {});
            add(nutThanhToan);
        }
    }

    @Test
    void inspectComponent_resolvesNearestAppOwnerAndButtonDetails() {
        FakeClinicScreenPanel manHinh = new FakeClinicScreenPanel();

        DevUiInspector.InspectionResult ketQua = DevUiInspector.inspectComponent(manHinh.nutThanhToan);

        assertEquals("DevUiInspectorTest.java", ketQua.simpleFileName());
        assertEquals("nutThanhToan", ketQua.fieldName());
        assertTrue(ketQua.primaryLineNumber() > 0, "Should resolve exact line number in source file");
        assertTrue(ketQua.fileAndLine().startsWith("DevUiInspectorTest.java:"));
        assertFalse(ketQua.sourceMatches().isEmpty());
        assertEquals("Gắn sự kiện", ketQua.sourceMatches().get(0).kind());
        assertTrue(ketQua.sourceMatches().get(0).codeLine().contains("nutThanhToan.addActionListener"));
        assertEquals("JButton", ketQua.componentType());
        assertEquals("Thu Tiền (F2)", ketQua.componentText());
        assertEquals("btnPay", ketQua.componentName());
        assertFalse(ketQua.listenerOwners().isEmpty());
        assertTrue(ketQua.appAncestors().contains(DevUiInspectorTest.class.getName()));
    }

    @Test
    void toSourceRelativePath_mapsAllFourModulesCorrectly() {
        assertEquals(
                "clinic-desktop/src/main/java/vn/clinicmanagement/desktop/modules/billing/DanhSachVienPhiManHinh.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.desktop.modules.billing.DanhSachVienPhiManHinh"));
        assertEquals(
                "clinic-application/src/main/java/vn/clinicmanagement/application/billing/create/CreateHoaDonHandler.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.application.billing.create.CreateHoaDonHandler"));
        assertEquals(
                "clinic-domain/src/main/java/vn/clinicmanagement/domain/billing/HoaDon.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.domain.billing.HoaDon"));
        assertEquals(
                "clinic-infrastructure/src/main/java/vn/clinicmanagement/infrastructure/persistence/vienphi/hoadon/HoaDonRepository.java",
                DevUiInspector.toSourceRelativePath("vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository"));
    }

    @Test
    void toTopLevelClassName_stripsInnerAndAnonymousClassSuffixes() {
        assertEquals(
                "vn.clinicmanagement.desktop.modules.billing.DanhSachVienPhiManHinh",
                DevUiInspector.toTopLevelClassName("vn.clinicmanagement.desktop.modules.billing.DanhSachVienPhiManHinh$1"));
        assertEquals(
                "vn.clinicmanagement.desktop.modules.billing.DanhSachVienPhiManHinh",
                DevUiInspector.toTopLevelClassName("vn.clinicmanagement.desktop.modules.billing.DanhSachVienPhiManHinh$InnerPanel"));
    }

    @Test
    void isToggleShortcut_matchesF12AndCtrlOrCmdShiftI() {
        JPanel nguon = new JPanel();
        KeyEvent f12 = new KeyEvent(nguon, KeyEvent.KEY_PRESSED, 0L, 0, KeyEvent.VK_F12, KeyEvent.CHAR_UNDEFINED);
        KeyEvent dieuKhienCaTrucI = new KeyEvent(nguon, KeyEvent.KEY_PRESSED, 0L,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, KeyEvent.VK_I, 'I');
        KeyEvent lenhCaTrucI = new KeyEvent(nguon, KeyEvent.KEY_PRESSED, 0L,
                InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, KeyEvent.VK_I, 'I');
        KeyEvent thuongI = new KeyEvent(nguon, KeyEvent.KEY_PRESSED, 0L, 0, KeyEvent.VK_I, 'i');

        assertTrue(DevUiInspector.isToggleShortcut(f12));
        assertTrue(DevUiInspector.isToggleShortcut(dieuKhienCaTrucI));
        assertTrue(DevUiInspector.isToggleShortcut(lenhCaTrucI));
        assertFalse(DevUiInspector.isToggleShortcut(thuongI));
    }
}
