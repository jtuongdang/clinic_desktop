package vn.clinicmanagement.desktop.modules.auth;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DangNhapTacVuNenChanDoanLoiTest {
    @Test
    void unexpectedLoginWorkerFailureUsesSafeBoundedDiagnostic() {
        Logger boGhiNhatKy = Logger.getLogger(UngDungThatBaiChanDoanLoi.class.getName());
        Level truocMuc = boGhiNhatKy.getLevel();
        boolean truocChaCacBoXuLy = boGhiNhatKy.getUseParentHandlers();
        List<String> chanDoan = new ArrayList<>();
        Handler boXuLy = new Handler() {
            @Override public void publish(LogRecord record) {
                chanDoan.add(record.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        };

        boGhiNhatKy.setLevel(Level.ALL);
        boGhiNhatKy.setUseParentHandlers(false);
        boGhiNhatKy.addHandler(boXuLy);
        try {
            IllegalStateException thatBai = new IllegalStateException("SYNTHETIC_CREDENTIALS_AND_PAYLOAD");
            MayTinhTacVuNenChanDoanLoi.logLoginAuthenticationFailure(thatBai);
            MayTinhTacVuNenChanDoanLoi.logLoginSessionCompletionFailure(thatBai);
            MayTinhTacVuNenChanDoanLoi.logDashboardReauthenticationFailure(thatBai);
        } finally {
            boGhiNhatKy.removeHandler(boXuLy);
            boGhiNhatKy.setLevel(truocMuc);
            boGhiNhatKy.setUseParentHandlers(truocChaCacBoXuLy);
        }

        assertEquals(3, chanDoan.size());
        assertDiagnosticIsSafe(chanDoan.get(0), "DESKTOP_LOGIN_AUTHENTICATION",
                "LOGIN_AUTHENTICATION_FAILED");
        assertDiagnosticIsSafe(chanDoan.get(1), "DESKTOP_LOGIN_SESSION_COMPLETION",
                "LOGIN_SESSION_COMPLETION_FAILED");
        assertDiagnosticIsSafe(chanDoan.get(2), "DESKTOP_DASHBOARD_REAUTHENTICATION",
                "DASHBOARD_REAUTHENTICATION_FAILED");
    }

    private static void assertDiagnosticIsSafe(String diagnostic, String operation, String result) {
        assertTrue(diagnostic.contains("operation=" + operation));
        assertTrue(diagnostic.contains("result=" + result));
        assertTrue(diagnostic.matches(".*correlationId=[0-9a-f-]{36}.*"));
        assertTrue(diagnostic.contains("java.lang.IllegalStateException"));
        assertFalse(diagnostic.contains("SYNTHETIC_CREDENTIALS_AND_PAYLOAD"));
    }
}
