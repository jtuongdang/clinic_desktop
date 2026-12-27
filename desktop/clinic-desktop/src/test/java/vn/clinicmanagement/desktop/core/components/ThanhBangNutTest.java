package vn.clinicmanagement.desktop.core.components;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThanhBangNutTest {
    @Test
    void usesStandardButtonActionAndIgnoresContextClick() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            List<String> opened = new ArrayList<>();
            ThanhBangNut nut = new ThanhBangNut("Khám Bệnh", "", "examination", opened::add);
            nut.setSize(100, 26);

            nut.dispatchEvent(new MouseEvent(nut, MouseEvent.MOUSE_PRESSED,
                    0, 0, 10, 10, 1, true, MouseEvent.BUTTON3));
            nut.dispatchEvent(new MouseEvent(nut, MouseEvent.MOUSE_RELEASED,
                    1, 0, 10, 10, 1, true, MouseEvent.BUTTON3));
            assertEquals(List.of(), opened);

            nut.doClick(0);
            assertEquals(List.of("examination"), opened);

            nut.setEnabled(false);
            nut.doClick(0);
            assertEquals(List.of("examination"), opened);
        });
    }
}
