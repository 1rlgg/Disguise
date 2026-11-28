package gg.rl1.disguise.render;

import org.junit.Test;
import static org.junit.Assert.*;

public class ManualRestorationPolicyTest {
    @Test public void neverQueuesRepairForAnActiveAliasEvenIfItsOldProfileWasApplied() {
        assertFalse(TabListIdentityRenderer.manualRestorationAllowed(true, true, false));
        assertFalse(TabListIdentityRenderer.manualRestorationAllowed(false, true, false));
    }

    @Test public void onlyRestoresPreviouslyAppliedUndisguisedNonSelfEntries() {
        assertTrue(TabListIdentityRenderer.manualRestorationAllowed(true, false, false));
        assertFalse(TabListIdentityRenderer.manualRestorationAllowed(false, false, false));
        assertFalse(TabListIdentityRenderer.manualRestorationAllowed(true, true, false));
        assertFalse(TabListIdentityRenderer.manualRestorationAllowed(true, false, true));
    }
}
