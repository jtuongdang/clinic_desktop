package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import static org.junit.jupiter.api.Assertions.*;

class LichSuChiXemTest {
    @Test void backgroundLoadCannotEnableWriteActionsWhileViewingHistory() throws Exception {
        var boBaoVe = new LichSuThaoTacBaoVe();
        var nut = new JButton("Lưu");
        SwingUtilities.invokeAndWait(() -> {
            boBaoVe.protect(nut);
            boBaoVe.setReadOnly(true);
            assertFalse(nut.isEnabled());
            nut.setEnabled(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(nut.isEnabled());
            boBaoVe.setReadOnly(false);
            assertTrue(nut.isEnabled());
            nut.setEnabled(false);
            boBaoVe.setReadOnly(true);
            boBaoVe.setReadOnly(false);
            assertFalse(nut.isEnabled());
        });
    }
}
