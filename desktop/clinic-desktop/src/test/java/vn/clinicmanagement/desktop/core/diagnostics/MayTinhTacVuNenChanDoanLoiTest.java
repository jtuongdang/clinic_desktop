package vn.clinicmanagement.desktop.core.diagnostics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MayTinhTacVuNenChanDoanLoiTest {
    @Test
    void restoreInterruptStatusSetsAndClearsCurrentThreadInterruptFlag() {
        boolean daBiGianDoanTruoc = Thread.interrupted();
        try {
            MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
            if (daBiGianDoanTruoc) Thread.currentThread().interrupt();
        }
    }

    @Test
    void failureLoggingHandlesNonNullExceptions() {
        IllegalStateException thatBai = new IllegalStateException("synthetic failure");

        assertDoesNotThrow(() -> MayTinhTacVuNenChanDoanLoi.logLoginAuthenticationFailure(thatBai));
        assertDoesNotThrow(() -> MayTinhTacVuNenChanDoanLoi.logLoginSessionCompletionFailure(thatBai));
        assertDoesNotThrow(() -> MayTinhTacVuNenChanDoanLoi.logDashboardReauthenticationFailure(thatBai));
    }

    @Test
    void failureLoggingHandlesNullExceptions() {
        assertDoesNotThrow(() -> MayTinhTacVuNenChanDoanLoi.logLoginAuthenticationFailure(null));
        assertDoesNotThrow(() -> MayTinhTacVuNenChanDoanLoi.logLoginSessionCompletionFailure(null));
        assertDoesNotThrow(() -> MayTinhTacVuNenChanDoanLoi.logDashboardReauthenticationFailure(null));
    }
}
