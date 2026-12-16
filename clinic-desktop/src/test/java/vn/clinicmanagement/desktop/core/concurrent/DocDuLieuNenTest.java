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
        CountDownLatch reading = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<String> delivered = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> DocDuLieuNen.load(() -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            reading.countDown();
            assertTrue(release.await(3, TimeUnit.SECONDS));
            return "QA";
        }, value -> delivered.complete(SwingUtilities.isEventDispatchThread() ? value : "wrong thread"),
                delivered::completeExceptionally));
        try {
            assertTrue(reading.await(3, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> assertFalse(delivered.isDone()));
        } finally {
            release.countDown();
        }
        assertEquals("QA", delivered.get(3, TimeUnit.SECONDS));
    }

    @Test
    void forwardsTheOriginalFailureOnTheEdt() throws Exception {
        var failure = new SQLException("QA");
        var delivered = new CompletableFuture<Throwable>();
        SwingUtilities.invokeAndWait(() -> DocDuLieuNen.load(() -> { throw failure; },
                value -> delivered.completeExceptionally(new AssertionError("No result expected")),
                error -> delivered.complete(SwingUtilities.isEventDispatchThread() ? error : null)));
        assertSame(failure, delivered.get(3, TimeUnit.SECONDS));
    }
}
