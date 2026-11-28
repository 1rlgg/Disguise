package gg.rl1.disguise.render;

import gg.rl1.disguise.render.refresh.RefreshRetryLedger;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class RefreshAdmissionPolicyTest {
    @Test public void staleQueuedWorkCannotBypassRetryExhaustion() {
        RefreshRetryLedger ledger = new RefreshRetryLedger(1, 4);
        RefreshQueue.Pair pair = new RefreshQueue.Pair(UUID.randomUUID(), UUID.randomUUID());
        assertTrue(ledger.shouldRetry(pair));
        assertFalse(ledger.shouldRetry(pair));
        assertTrue(ledger.suppressed(pair));
        ledger.newTransition(pair);
        assertFalse(ledger.suppressed(pair));
    }

    @Test public void disconnectForgetsQuarantine() {
        RefreshRetryLedger ledger = new RefreshRetryLedger(0, 4);
        RefreshQueue.Pair pair = new RefreshQueue.Pair(UUID.randomUUID(), UUID.randomUUID());
        assertFalse(ledger.shouldRetry(pair));
        assertTrue(ledger.suppressed(pair));
        ledger.forget(pair.getViewer());
        assertFalse(ledger.suppressed(pair));
    }
}
