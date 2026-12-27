package vn.clinicmanagement.application.common;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UngDungThatBaiChanDoanLoiTest {
    private static final String MA_LIEN_KET = "123e4567-e89b-12d3-a456-426614174000";

    @Test
    void formattedRecordOmitsSyntheticSecretsFromMessagesAndCauses() {
        RuntimeException nguyenNhan = new IllegalArgumentException(
                "SECRET_SQL_STATE SECRET_BIND_VALUE SECRET_PASSWORD secret.patient@example.invalid");
        RuntimeException thatBai = new IllegalStateException(
                "SYNTHETIC_PATIENT_NAME SYNTHETIC_PHONE SYNTHETIC_CCCD clinical-note", nguyenNhan);

        String formatted = UngDungThatBaiChanDoanLoi.format(
                "RECEPTION_SEARCH_PATIENTS", "PATIENT_SEARCH_FAILED", MA_LIEN_KET, thatBai);

        assertTrue(formatted.contains("operation=RECEPTION_SEARCH_PATIENTS"));
        assertTrue(formatted.contains("result=PATIENT_SEARCH_FAILED"));
        assertTrue(formatted.contains("correlationId=" + MA_LIEN_KET));
        assertTrue(formatted.contains("java.lang.IllegalStateException"));
        assertTrue(formatted.contains("java.lang.IllegalArgumentException"));
        assertFalse(formatted.contains("SYNTHETIC_PATIENT_NAME"));
        assertFalse(formatted.contains("SYNTHETIC_PHONE"));
        assertFalse(formatted.contains("SYNTHETIC_CCCD"));
        assertFalse(formatted.contains("SECRET_SQL_STATE"));
        assertFalse(formatted.contains("SECRET_BIND_VALUE"));
        assertFalse(formatted.contains("SECRET_PASSWORD"));
        assertFalse(formatted.contains("clinical-note"));
        assertFalse(formatted.contains("secret.patient@example.invalid"));
    }

    @Test
    void invalidCodesUseStableFallbacksAndInvalidCorrelationIsOmitted() {
        String formatted = UngDungThatBaiChanDoanLoi.format(
                "bad operation; SYNTHETIC_NAME", "result=SECRET", "not-a-uuid-SYNTHETIC_PHONE",
                new IllegalStateException("synthetic message"));

        assertTrue(formatted.contains("operation=UNKNOWN_OPERATION"));
        assertTrue(formatted.contains("result=UNKNOWN_RESULT"));
        assertFalse(formatted.contains("correlationId="));
        assertFalse(formatted.contains("bad operation"));
        assertFalse(formatted.contains("SECRET"));
        assertFalse(formatted.contains("SYNTHETIC"));
    }

    @Test
    void formattedFramesAreSanitizedAndBoundedAcrossCauseChain() {
        RuntimeException nguyenNhan = new IllegalArgumentException("synthetic cause");
        nguyenNhan.setStackTrace(stackFrames(UngDungThatBaiChanDoanLoi.TOI_DA_NGAN_XEP_CAC_KHUNG));
        RuntimeException thatBai = new IllegalStateException("synthetic failure", nguyenNhan);
        thatBai.setStackTrace(stackFrames(UngDungThatBaiChanDoanLoi.TOI_DA_NGAN_XEP_CAC_KHUNG + 3));

        String formatted = UngDungThatBaiChanDoanLoi.format(
                "RECEPTION_GET_QUEUE", "RECEPTION_QUEUE_FAILED", MA_LIEN_KET, thatBai);
        String danhSachKhung = formatted.substring(formatted.indexOf("frames=[") + "frames=[".length(),
                formatted.length() - 1);
        List<String> cacKhung = danhSachKhung.isEmpty() ? List.of() : List.of(danhSachKhung.split(","));

        assertEquals(UngDungThatBaiChanDoanLoi.TOI_DA_NGAN_XEP_CAC_KHUNG, cacKhung.size());
        assertTrue(cacKhung.get(0).startsWith("synthetic.SafeFrame#method0:"));
        assertTrue(cacKhung.stream().allMatch(frame -> frame.matches(
                "synthetic\\.SafeFrame#method[0-9]+:-?[0-9]+")));
    }

    @Test
    void unsafeFrameNamesAreOmitted() {
        RuntimeException thatBai = new IllegalStateException("synthetic message");
        thatBai.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("synthetic.SafeFrame", "safeMethod", "SafeFrame.java", 12),
                new StackTraceElement("synthetic.SECRET_NAME;DROP", "phone:555-123-4567", null, 13)
        });

        String formatted = UngDungThatBaiChanDoanLoi.format(
                "RECEPTION_GET_ACTIVE_ROOMS", "ROOM_CATALOG_FAILED", MA_LIEN_KET, thatBai);

        assertTrue(formatted.contains("synthetic.SafeFrame#safeMethod:12"));
        assertFalse(formatted.contains("SECRET_NAME;DROP"));
        assertFalse(formatted.contains("phone:555-123-4567"));
    }

    @Test
    void formatterNeverCallsThrowableMessageOrToString() {
        assertDoesNotThrow(() -> UngDungThatBaiChanDoanLoi.format(
                "RECEPTION_SEARCH_PATIENTS", "PATIENT_SEARCH_FAILED", MA_LIEN_KET,
                new MessageAccessGuard()));
    }

    @Test
    void loggerFailureDoesNotEscapeAndLoggerReceivesOnlyFormattedText() {
        AtomicReference<String> daGhiNhatKyBanGhi = new AtomicReference<>();
        UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_REGISTER_PATIENT",
                "PATIENT_REGISTRATION_FAILED", MA_LIEN_KET,
                new IllegalStateException("SYNTHETIC_PATIENT_NAME"), daGhiNhatKyBanGhi::set);

        assertNotNull(daGhiNhatKyBanGhi.get());
        assertFalse(daGhiNhatKyBanGhi.get().contains("SYNTHETIC_PATIENT_NAME"));

        assertDoesNotThrow(() -> UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                "RECEPTION_REGISTER_PATIENT", "PATIENT_REGISTRATION_FAILED", MA_LIEN_KET,
                new IllegalStateException("synthetic"), record -> {
                    throw new IllegalStateException("synthetic logger failure");
                }));
    }

    private static StackTraceElement[] stackFrames(int count) {
        List<StackTraceElement> cacKhung = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cacKhung.add(new StackTraceElement("synthetic.SafeFrame", "method" + i, "SafeFrame.java", 20 + i));
        }
        return cacKhung.toArray(StackTraceElement[]::new);
    }

    private static final class MessageAccessGuard extends RuntimeException {
        @Override public String getMessage() { throw new AssertionError("message must not be read"); }
        @Override public String toString() { throw new AssertionError("throwable must not be stringified"); }
    }
}
