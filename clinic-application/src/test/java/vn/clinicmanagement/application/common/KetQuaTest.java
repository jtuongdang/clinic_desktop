package vn.clinicmanagement.application.common;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class KetQuaTest {

    @Test
    void successWithValueReturnsSuccessfulResultWithValue() {
        KetQua<String> ketQua = KetQua.success("synthetic-value");

        assertTrue(ketQua.isSuccess());
        assertFalse(ketQua.isFailure());
        assertEquals(Optional.of("synthetic-value"), ketQua.getValue());
        assertEquals("synthetic-value", ketQua.valueOrThrow());
        assertTrue(ketQua.getError().isEmpty());
    }

    @Test
    void successWithNullValueReturnsSuccessfulResultWithEmptyOptional() {
        KetQua<String> ketQua = KetQua.success(null);

        assertTrue(ketQua.isSuccess());
        assertFalse(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertNull(ketQua.valueOrThrow());
        assertTrue(ketQua.getError().isEmpty());
    }

    @Test
    void failureWithCodeAndMessageReturnsFailureResultWithExpectedError() {
        KetQua<Integer> ketQua = KetQua.failure("INVALID_INPUT", "Synthetic input error description");

        assertFalse(ketQua.isSuccess());
        assertTrue(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertTrue(ketQua.getError().isPresent());

        KetQua.ApplicationError loi = ketQua.getError().get();
        assertEquals("INVALID_INPUT", loi.ma());
        assertEquals("Synthetic input error description", loi.thongDiep());
    }

    @Test
    void failureMatchesApplicationErrorRecord() {
        KetQua.ApplicationError mongDoiLoi = new KetQua.ApplicationError("ROOM_CATALOG_FAILED", "Không thể tải danh sách phòng khám.");
        KetQua<String> ketQua = KetQua.failure("ROOM_CATALOG_FAILED", "Không thể tải danh sách phòng khám.");

        assertTrue(ketQua.isFailure());
        assertEquals(mongDoiLoi, ketQua.getError().orElseThrow());
    }

    @Test
    void valueOrThrowOnFailureThrowsIllegalStateExceptionWithCodeAndMessage() {
        KetQua<String> ketQua = KetQua.failure("ACCESS_DENIED", "Permission missing");

        IllegalStateException ngoaiLe = assertThrows(IllegalStateException.class, ketQua::valueOrThrow);
        assertEquals("ACCESS_DENIED: Permission missing", ngoaiLe.getMessage());
    }

    @Test
    void applicationErrorRecordValidatesNonNullCodeAndMessage() {
        KetQua.ApplicationError loi = new KetQua.ApplicationError("CODE_01", "Valid message");
        assertEquals("CODE_01", loi.ma());
        assertEquals("Valid message", loi.thongDiep());

        assertThrows(NullPointerException.class, () -> new KetQua.ApplicationError(null, "Valid message"));
        assertThrows(NullPointerException.class, () -> new KetQua.ApplicationError("CODE_01", null));
    }

    @Test
    void failureMethodValidatesNonNullCodeAndMessage() {
        assertThrows(NullPointerException.class, () -> KetQua.failure(null, "Valid message"));
        assertThrows(NullPointerException.class, () -> KetQua.failure("CODE_01", null));
    }

    @Test
    void applicationErrorRecordSupportsEqualityAndHashCode() {
        KetQua.ApplicationError err1 = new KetQua.ApplicationError("CODE_01", "Message");
        KetQua.ApplicationError err2 = new KetQua.ApplicationError("CODE_01", "Message");
        KetQua.ApplicationError err3 = new KetQua.ApplicationError("CODE_02", "Message");
        KetQua.ApplicationError err4 = new KetQua.ApplicationError("CODE_01", "Other message");

        assertEquals(err1, err2);
        assertEquals(err1.hashCode(), err2.hashCode());
        assertNotEquals(err1, err3);
        assertNotEquals(err1, err4);
        assertNotEquals(null, err1);
        assertNotNull(err1.toString());
    }
}
