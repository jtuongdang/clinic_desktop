package vn.clinicmanagement.desktop.core.session;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class PhienKhoaLopPhuTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @Test void visibleGlassPaneBlocksWorkspaceInputAndOffersOnlyReauthenticationOrLogout() throws Exception {
        AtomicBoolean authenticated = new AtomicBoolean();
        AtomicBoolean daGhiNhatKyDauRa = new AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> {
            PhienKhoaLopPhu lopPhu = new PhienKhoaLopPhu(credentials -> {
                authenticated.set(true);
                credentials.clear();
            }, () -> daGhiNhatKyDauRa.set(true));
            lopPhu.setSize(800, 600);
            lopPhu.setVisible(true);
            assertTrue(lopPhu.isInputBlocked());
            assertTrue(lopPhu.contains(400, 300));
            assertEquals(1, lopPhu.getComponentCount());
            lopPhu.getUnlockButton().doClick();
            assertTrue(authenticated.get());
            lopPhu.getLogoutButton().doClick();
            assertTrue(daGhiNhatKyDauRa.get());
            lopPhu.setVisible(false);
            assertFalse(lopPhu.isInputBlocked());
        });
    }
}
