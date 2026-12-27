package vn.clinicmanagement.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MainGiaoDienVaCamNhanTest {

    @Test
    void fallsBackWhenOptionalLookAndFeelIsMissing() {
        assertDoesNotThrow(() -> Main.configureLookAndFeel("missing.optional.LookAndFeel"));
    }

    @Test
    void rethrowsFatalErrorFromLookAndFeelSetup() {
        AssertionError mongDoiThatBai = FatalLookAndFeel.THAT_BAI;

        AssertionError thucTeThatBai = assertThrows(AssertionError.class,
                () -> Main.configureLookAndFeel(FatalLookAndFeel.class.getName()));

        assertSame(mongDoiThatBai, thucTeThatBai);
    }

    public static class FatalLookAndFeel {
        private static final AssertionError THAT_BAI = new AssertionError("synthetic setup failure");

        public static void setup() {
            throw THAT_BAI;
        }
    }
}
