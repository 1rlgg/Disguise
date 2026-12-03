package gg.rl1.disguise.render;

import gg.rl1.disguise.render.refresh.RefreshRetries;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class RefreshAdmissionPolicyTest {
    @Test public void staleQueuedWorkCannotBypassRetryExhaustion() {
        RefreshRetries ledger = new RefreshRetries(1, 4);
        RefreshQueue.Pair pair = new RefreshQueue.Pair(UUID.randomUUID(), UUID.randomUUID());
        assertTrue(ledger.shouldRetry(pair));
        assertFalse(ledger.shouldRetry(pair));
        assertTrue(ledger.suppressed(pair));
        ledger.succeeded(pair);
        assertFalse(ledger.suppressed(pair));
    }

    @Test public void disconnectForgetsQuarantine() {
        RefreshRetries ledger = new RefreshRetries(0, 4);
        RefreshQueue.Pair pair = new RefreshQueue.Pair(UUID.randomUUID(), UUID.randomUUID());
        assertFalse(ledger.shouldRetry(pair));
        assertTrue(ledger.suppressed(pair));
        ledger.forget(pair.getViewer());
        assertFalse(ledger.suppressed(pair));
    }
}
