package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.Test;

import java.awt.event.InputEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KhamBenhPhimTatCheTest {

    @Test
    void headlessModeUsesControlMaskWithoutCallingPlatformProvider() {
        int phimTatChe = KhamBenhManHinh.resolveShortcutMask(true,
                () -> {
                    throw new AssertionError("platform provider should not be called");
                });

        assertEquals(InputEvent.CTRL_DOWN_MASK, phimTatChe);
    }

    @Test
    void nonHeadlessModeUsesPlatformMask() {
        int nenTangChe = InputEvent.META_DOWN_MASK;

        int phimTatChe = KhamBenhManHinh.resolveShortcutMask(false, () -> nenTangChe);

        assertEquals(nenTangChe, phimTatChe);
    }

    @Test
    void runtimeExceptionUsesControlMaskFallback() {
        int phimTatChe = KhamBenhManHinh.resolveShortcutMask(false,
                () -> {
                    throw new IllegalStateException("synthetic platform failure");
                });

        assertEquals(InputEvent.CTRL_DOWN_MASK, phimTatChe);
    }

    @Test
    void errorFromPlatformProviderPropagatesUnchanged() {
        AssertionError mongDoiThatBai = new AssertionError("synthetic fatal platform failure");

        AssertionError thucTeThatBai = assertThrows(AssertionError.class,
                () -> KhamBenhManHinh.resolveShortcutMask(false, () -> {
                    throw mongDoiThatBai;
                }));

        assertSame(mongDoiThatBai, thucTeThatBai);
    }
}
