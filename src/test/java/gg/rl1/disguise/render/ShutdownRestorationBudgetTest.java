package gg.rl1.disguise.render;

import gg.rl1.disguise.render.restoration.RestorationReconciler;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class ShutdownRestorationBudgetTest {
    @Test public void respectsBudgetAndStableInsertionOrder() {
        List<RefreshQueue.Pair> applied = new ArrayList<RefreshQueue.Pair>();
        UUID viewer = UUID.randomUUID();
        for (int i = 0; i < 1000; i++) applied.add(
                new RefreshQueue.Pair(viewer, new UUID(i + 1, 42L)));
        
        List<RefreshQueue.Pair> subset = RestorationReconciler.selectPrioritized(applied, java.util.Collections.emptyList(), 256);
        assertEquals(256, subset.size());
        assertEquals(applied.subList(0, 256), subset);
        assertEquals(744, RestorationReconciler.omitted(applied.size(), 256));
        assertEquals(0, RestorationReconciler.omitted(12, 256));
    }

    @Test public void pendingRestorationsBeatOlderCosmeticAppliedPairs() {
        UUID viewer = UUID.randomUUID();
        List<RefreshQueue.Pair> applied = new ArrayList<RefreshQueue.Pair>();
        for (int i = 0; i < 8; i++)
            applied.add(new RefreshQueue.Pair(viewer, new UUID(i + 1, 1)));
        RefreshQueue.Pair unknown = new RefreshQueue.Pair(viewer, UUID.randomUUID());
        
        List<RefreshQueue.Pair> selected = RestorationReconciler.selectPrioritized(applied,
                java.util.Arrays.asList(unknown, applied.get(7), applied.get(6), applied.get(7)), 3);
        assertEquals(java.util.Arrays.asList(applied.get(7), applied.get(6), applied.get(0)), selected);
        assertEquals(5, RestorationReconciler.omitted(applied.size(), 3));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesZeroBudget() { RestorationReconciler.selectPrioritized(java.util.Collections.emptyList(), java.util.Collections.emptyList(), 0); }

    @Test public void emptyAppliedEntriesProduceNoSends() {
        
        assertTrue(RestorationReconciler.selectPrioritized(new ArrayList<RefreshQueue.Pair>(), java.util.Collections.emptyList(), 256).isEmpty());
        assertEquals(0, RestorationReconciler.omitted(0, 256));
    }
}
