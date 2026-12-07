package gg.rl1.disguise.render;

import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class RefreshQueueTest {
    @Test public void coalescesAndKeepsInsertionOrder() {
        RefreshQueue queue = new RefreshQueue(2);
        UUID viewer = UUID.randomUUID(), one = UUID.randomUUID(), two = UUID.randomUUID(), three = UUID.randomUUID();
        assertTrue(queue.offer(viewer, one));
        assertTrue(queue.offer(viewer, one));
        assertTrue(queue.offer(viewer, two));
        assertFalse(queue.offer(viewer, three));
        assertEquals(2, queue.size());
        List<RefreshQueue.Pair> first = queue.poll(1);
        assertEquals(one, first.get(0).getSubject());
        assertTrue(queue.offer(viewer, three));
        assertEquals(two, queue.poll(1).get(0).getSubject());
        assertEquals(three, queue.poll(1).get(0).getSubject());
        assertEquals(0, queue.size());
    }

    @Test public void discardsAllQueuedWorkForDisconnectedPlayer() {
        RefreshQueue queue = new RefreshQueue(5);
        UUID one = UUID.randomUUID(), two = UUID.randomUUID(), three = UUID.randomUUID();
        queue.offer(one, two);
        queue.offer(three, one);
        queue.offer(two, three);
        queue.forget(one);
        assertEquals(1, queue.size());
        assertEquals(three, queue.poll(3).get(0).getSubject());
    }

    @Test public void skipsSelfAndClears() {
        RefreshQueue queue = new RefreshQueue(1);
        UUID one = UUID.randomUUID(), two = UUID.randomUUID();
        assertTrue(queue.offer(one, one));
        assertEquals(0, queue.size());
        assertTrue(queue.offer(one, two));
        queue.clear();
        assertEquals(0, queue.size());
    }

    @Test public void restorationReplacesOldestPendingCosmeticWhenFull() {
        RefreshQueue queue = new RefreshQueue(2);
        UUID viewer = UUID.randomUUID(), a = UUID.randomUUID(),
                b = UUID.randomUUID(), restored = UUID.randomUUID();
        assertTrue(queue.offer(viewer, a));
        assertTrue(queue.offer(viewer, b));
        assertTrue(queue.offerRestoration(viewer, restored));
        assertEquals(2, queue.size());
        assertEquals(restored, queue.poll(1).get(0).getSubject());
        assertEquals(b, queue.poll(1).get(0).getSubject());
        assertEquals(0, queue.size());
    }

    @Test public void evictionCallbackReportsOnlyActualDisplacedCosmetics() {
        RefreshQueue queue = new RefreshQueue(2);
        UUID viewer = UUID.randomUUID(), first = UUID.randomUUID(),
                second = UUID.randomUUID(), restore = UUID.randomUUID(), extra = UUID.randomUUID();
        java.util.List<RefreshQueue.Pair> evicted = new java.util.ArrayList<RefreshQueue.Pair>();
        queue.offer(viewer, first);
        queue.offer(viewer, second);
        assertTrue(queue.offerRestoration(viewer, restore, evicted::add));
        assertEquals(1, evicted.size());
        assertEquals(first, evicted.get(0).getSubject());
        assertTrue(queue.offerRestoration(viewer, restore, evicted::add));
        assertEquals(1, evicted.size());
        queue.offerRestoration(viewer, extra, evicted::add);
        assertEquals(2, evicted.size());
        assertEquals(second, evicted.get(1).getSubject());
    }

    @Test public void saturationEvictsOldestCosmeticWithoutTouchingUrgentWork() {
        RefreshQueue queue = new RefreshQueue(3);
        UUID viewer = UUID.randomUUID(), first = UUID.randomUUID(),
                second = UUID.randomUUID(), third = UUID.randomUUID(), restore = UUID.randomUUID();
        queue.offer(viewer, first);
        queue.offer(viewer, second);
        queue.offer(viewer, third);
        queue.offerRestoration(viewer, restore);
        assertEquals(restore, queue.poll(1).get(0).getSubject());
        assertEquals(second, queue.poll(1).get(0).getSubject());
        assertEquals(third, queue.poll(1).get(0).getSubject());
        assertEquals(1, queue.droppedCosmetic());
    }

    @Test public void restoringAlreadyQueuedPairDoesNotDuplicate() {
        RefreshQueue queue = new RefreshQueue(1);
        UUID viewer = UUID.randomUUID(), subject = UUID.randomUUID();
        assertTrue(queue.offer(viewer, subject));
        assertTrue(queue.offerRestoration(viewer, subject));
        assertEquals(1, queue.poll(10).size());
    }

    @Test public void repeatedPromotionPreservesUrgentOrderingAndDeduplication() {
        RefreshQueue queue = new RefreshQueue(16);
        UUID viewer = UUID.randomUUID(), a = UUID.randomUUID(),
                b = UUID.randomUUID(), c = UUID.randomUUID();
        queue.offer(viewer, a);
        queue.offer(viewer, b);
        queue.offerRestoration(viewer, b);
        queue.offerRestoration(viewer, c);
        queue.offerRestoration(viewer, b);
        assertEquals(2, queue.pendingRestorations());
        assertEquals(b, queue.poll(1).get(0).getSubject());
        assertEquals(c, queue.poll(1).get(0).getSubject());
        assertEquals(a, queue.poll(1).get(0).getSubject());
    }

    @Test public void restorationPromotesAlreadyQueuedPairAheadOfCosmeticWork() {
        RefreshQueue queue = new RefreshQueue(3);
        UUID viewer = UUID.randomUUID(), a = UUID.randomUUID(), b = UUID.randomUUID();
        queue.offer(viewer, a);
        queue.offer(viewer, b);
        queue.offerRestoration(viewer, b);
        assertEquals(2, queue.size());
        assertEquals(b, queue.poll(1).get(0).getSubject());
        assertEquals(a, queue.poll(1).get(0).getSubject());
    }

    @Test public void restoredEntriesSurviveWhenCosmeticQueueOverflows() {
        RefreshQueue queue = new RefreshQueue(2);
        UUID viewer = UUID.randomUUID(), a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        queue.offerRestoration(viewer, a);
        queue.offer(viewer, b);
        queue.offerRestoration(viewer, c);
        assertEquals(a, queue.poll(1).get(0).getSubject());
        assertEquals(c, queue.poll(1).get(0).getSubject());
    }

    @Test public void reportsDropsAndKeepsPendingRestorationSetConsistent() {
        RefreshQueue queue = new RefreshQueue(2);
        UUID viewer = UUID.randomUUID(), a = UUID.randomUUID(),
                b = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();
        queue.offerRestoration(viewer, a);
        queue.offerRestoration(viewer, b);
        assertFalse(queue.offer(viewer, c));
        assertEquals(1, queue.droppedCosmetic());
        assertFalse(queue.offerRestoration(viewer, d));
        assertEquals(1, queue.droppedRestoration());
        assertEquals(2, queue.pendingRestorations());
        assertEquals(a, queue.poll(1).get(0).getSubject());
        assertEquals(1, queue.pendingRestorations());
        queue.forget(viewer);
        assertEquals(0, queue.pendingRestorations());
        assertEquals(0, queue.size());
        queue.clear();
        assertEquals(0, queue.droppedCosmetic());
        assertEquals(0, queue.droppedRestoration());
    }

    @Test public void fullRestorationQueueNeverDisplacesOldestPendingRestore() {
        RefreshQueue queue = new RefreshQueue(2);
        UUID viewer = UUID.randomUUID(), first = UUID.randomUUID(),
                second = UUID.randomUUID(), rejected = UUID.randomUUID();
        assertTrue(queue.offerRestoration(viewer, first));
        assertTrue(queue.offerRestoration(viewer, second));
        assertFalse(queue.offerRestoration(viewer, rejected));
        assertEquals(first, queue.poll(1).get(0).getSubject());
        assertEquals(second, queue.poll(1).get(0).getSubject());
        assertEquals(1, queue.droppedRestoration());
        assertTrue(queue.offerRestoration(viewer, rejected));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidCapacity() { new RefreshQueue(0); }

    @Test public void batchCrossesPriorityTiersWithoutLosingOrder() {
        RefreshQueue queue = new RefreshQueue(12);
        UUID viewer = UUID.randomUUID();
        for (int i = 1; i <= 6; i++) queue.offer(viewer, new UUID(0, i));
        queue.offerRestoration(viewer, new UUID(0, 4));
        queue.offerRestoration(viewer, new UUID(0, 2));
        List<RefreshQueue.Pair> first = queue.poll(4);
        long[] expected = {4, 2, 1, 3};
        for (int i = 0; i < expected.length; i++)
            assertEquals(new UUID(0, expected[i]), first.get(i).getSubject());
        assertEquals(0, queue.pendingRestorations());
        List<RefreshQueue.Pair> tail = queue.poll(4);
        assertEquals(2, tail.size());
        assertEquals(new UUID(0, 5), tail.get(0).getSubject());
        assertEquals(new UUID(0, 6), tail.get(1).getSubject());
        assertEquals(0, queue.size());
    }

    @Test public void evictionCallbackCannotOverfillReservedRestorationSlot() {
        RefreshQueue queue = new RefreshQueue(1);
        UUID viewer = UUID.randomUUID(), first = UUID.randomUUID(), restore = UUID.randomUUID();
        queue.offer(viewer, first);
        assertTrue(queue.offerRestoration(viewer, restore, evicted -> {
            assertEquals(1, queue.size());
            assertFalse(queue.offer(evicted));
        }));
        assertEquals(1, queue.size());
        assertEquals(restore, queue.poll(1).get(0).getSubject());
    }
    @Test public void cancellingEitherPriorityReleasesCapacityWithoutReordering() {
        RefreshQueue queue = new RefreshQueue(3);
        UUID viewer = UUID.randomUUID();
        RefreshQueue.Pair cosmetic = new RefreshQueue.Pair(viewer, new UUID(0, 1));
        RefreshQueue.Pair urgent = new RefreshQueue.Pair(viewer, new UUID(0, 2));
        RefreshQueue.Pair retained = new RefreshQueue.Pair(viewer, new UUID(0, 3));
        queue.offer(cosmetic);
        queue.offerRestoration(viewer, urgent.getSubject());
        queue.offer(retained);
        assertTrue(queue.cancel(cosmetic));
        assertTrue(queue.cancel(urgent));
        assertFalse(queue.cancel(urgent));
        assertEquals(0, queue.pendingRestorations());
        assertEquals(1, queue.size());
        assertSame(retained, queue.poll(3).get(0));
    }
    @org.junit.Test public void saturationPreservesUrgentWorkAndQueueCapacity() {
        RefreshQueue queue = new RefreshQueue(32);
        java.util.UUID viewer = java.util.UUID.randomUUID();
        java.util.Set<RefreshQueue.Pair> urgent = new java.util.HashSet<>();
        for (int i = 0; i < 32; i++) queue.offer(viewer, new java.util.UUID(1, i));
        for (int i = 0; i < 32; i++) {
            java.util.UUID subject = new java.util.UUID(2, i);
            org.junit.Assert.assertTrue(queue.offerRestoration(viewer, subject));
            urgent.add(new RefreshQueue.Pair(viewer, subject));
            org.junit.Assert.assertEquals(32, queue.size());
        }
        org.junit.Assert.assertFalse(queue.offer(viewer, new java.util.UUID(3, 0)));
        org.junit.Assert.assertEquals(urgent, new java.util.HashSet<>(queue.poll(32)));
        org.junit.Assert.assertEquals(0, queue.size());
    }
}
