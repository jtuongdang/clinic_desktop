package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import static org.junit.jupiter.api.Assertions.*;

class LichSuChiXemTest {
    @Test void backgroundLoadCannotEnableWriteActionsWhileViewingHistory() throws Exception {
        var guard = new LichSuThaoTacBaoVe();
        var button = new JButton("Lưu");
        SwingUtilities.invokeAndWait(() -> {
            guard.protect(button);
            guard.setReadOnly(true);
            assertFalse(button.isEnabled());
            button.setEnabled(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(button.isEnabled());
            guard.setReadOnly(false);
            assertTrue(button.isEnabled());
            button.setEnabled(false);
            guard.setReadOnly(true);
            guard.setReadOnly(false);
            assertFalse(button.isEnabled());
        });
    }
}
