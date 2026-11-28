package gg.rl1.disguise.render;

import org.junit.Test;
import static org.junit.Assert.*;

public class RefreshBatchPolicyTest {
    @Test public void expensiveWorldRefreshUsesEightPairLimit() {
        assertEquals(8, TabListIdentityRenderer.batchSize(32, true));
        assertEquals(3, TabListIdentityRenderer.batchSize(3, true));
    }

    @Test public void disabledWorldRefreshRestoresFullTabOnlyThroughput() {
        assertEquals(32, TabListIdentityRenderer.batchSize(32, false));
        assertEquals(128, TabListIdentityRenderer.batchSize(128, false));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesNonpositiveTickBudget() {
        TabListIdentityRenderer.batchSize(0, false);
    }
}
