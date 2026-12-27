package vn.clinicmanagement.desktop.core.concurrent;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DocDuLieuNenTest {
    @Test
    void keepsTheEdtAvailableAndDeliversTheResultOnIt() throws Exception {
        CountDownLatch dangDoc = new CountDownLatch(1);
        CountDownLatch giaiPhong = new CountDownLatch(1);
        CompletableFuture<String> delivered = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> DocDuLieuNen.load(() -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            dangDoc.countDown();
            assertTrue(giaiPhong.await(3, TimeUnit.SECONDS));
            return "QA";
        }, value -> delivered.complete(SwingUtilities.isEventDispatchThread() ? value : "wrong thread"),
                delivered::completeExceptionally));
        try {
            assertTrue(dangDoc.await(3, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> assertFalse(delivered.isDone()));
        } finally {
            giaiPhong.countDown();
        }
        assertEquals("QA", delivered.get(3, TimeUnit.SECONDS));
    }

    @Test
    void forwardsTheOriginalFailureOnTheEdt() throws Exception {
        var thatBai = new SQLException("QA");
        var delivered = new CompletableFuture<Throwable>();
        SwingUtilities.invokeAndWait(() -> DocDuLieuNen.load(() -> { throw thatBai; },
                value -> delivered.completeExceptionally(new AssertionError("No result expected")),
                error -> delivered.complete(SwingUtilities.isEventDispatchThread() ? error : null)));
        assertSame(thatBai, delivered.get(3, TimeUnit.SECONDS));
    }
}
