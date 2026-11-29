package gg.rl1.disguise.render;

import gg.rl1.disguise.render.restoration.RestorationReconciler;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class RestorationReconcilerTest {
    private RefreshQueue.Pair pair() {
        return new RefreshQueue.Pair(UUID.randomUUID(), UUID.randomUUID());
    }

    @Test public void scansAllEntriesAcrossMultipleBoundedCalls() {
        RestorationReconciler scanner = new RestorationReconciler();
        List<RefreshQueue.Pair> entries = Arrays.asList(pair(), pair(), pair(), pair(), pair());
        assertEquals(entries.subList(0, 2), scanner.scan(entries, p -> true, 2));
        assertEquals(entries.subList(2, 4), scanner.scan(entries, p -> true, 2));
        assertEquals(Arrays.asList(entries.get(4), entries.get(0)),
                scanner.scan(entries, p -> true, 2));
    }

    @Test public void onlySelectsAppliedPairsThatNoLongerHaveDisguises() {
        RestorationReconciler scanner = new RestorationReconciler();
        RefreshQueue.Pair active = pair(), undisguised = pair();
        assertEquals(Collections.singletonList(undisguised),
                scanner.scan(Arrays.asList(active, undisguised), undisguised::equals, 10));
    }

    @Test public void wrapsWithoutMakingAnotherFullCollectionCopy() {
        RestorationReconciler scanner = new RestorationReconciler();
        List<RefreshQueue.Pair> entries = Arrays.asList(pair(), pair(), pair());
        assertEquals(entries.subList(0, 2), scanner.scan(entries, p -> true, 2));
        assertEquals(Arrays.asList(entries.get(2), entries.get(0)),
                scanner.scan(entries, p -> true, 2));
        assertEquals(Arrays.asList(entries.get(1), entries.get(2)),
                scanner.scan(entries, p -> true, 2));
        scanner.reset();
        assertEquals(entries.subList(0, 2), scanner.scan(entries, p -> true, 2));
    }

    @Test public void shutdownSelectionDoesNotChangeScanPosition() {
        RestorationReconciler scanner = new RestorationReconciler();
        List<RefreshQueue.Pair> entries = Arrays.asList(pair(), pair(), pair());
        assertEquals(entries.subList(0, 1), scanner.scan(entries, p -> true, 1));

        assertEquals(entries.subList(0, 2),
                RestorationReconciler.selectPrioritized(entries, Collections.emptyList(), 2));
        assertEquals(1, RestorationReconciler.omitted(entries.size(), 2));
        assertEquals(entries.subList(1, 2), scanner.scan(entries, p -> true, 1));
    }

    @Test public void emptyRegistryAndResetAreSafe() {
        RestorationReconciler scanner = new RestorationReconciler();
        assertTrue(scanner.scan(Collections.emptyList(), pair -> true, 5).isEmpty());
        scanner.reset();
        assertTrue(scanner.scan(Collections.emptyList(), pair -> true, 5).isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectUnboundedInvalidScan() {
        new RestorationReconciler().scan(Collections.emptyList(), pair -> true, 0);
    }
    @Test public void wrapAroundWorksForLinkedHashSet() {
        RestorationReconciler scanner = new RestorationReconciler();
        List<RefreshQueue.Pair> ordered = Arrays.asList(pair(), pair(), pair(), pair());
        java.util.LinkedHashSet<RefreshQueue.Pair> entries =
                new java.util.LinkedHashSet<RefreshQueue.Pair>(ordered);
        assertEquals(ordered.subList(0, 3), scanner.scan(entries, p -> true, 3));
        assertEquals(Arrays.asList(ordered.get(3), ordered.get(0), ordered.get(1)),
                scanner.scan(entries, p -> true, 3));
        assertEquals(Arrays.asList(ordered.get(2), ordered.get(3), ordered.get(0)),
                scanner.scan(entries, p -> true, 3));
    }

    @Test public void scansNonRandomAccessCollectionsWithoutCopyingThem() {
        RestorationReconciler scanner = new RestorationReconciler();
        List<RefreshQueue.Pair> source = Arrays.asList(pair(), pair(), pair());
        java.util.Collection<RefreshQueue.Pair> entries = new java.util.AbstractCollection<RefreshQueue.Pair>() {
            @Override public java.util.Iterator<RefreshQueue.Pair> iterator() {
                return source.iterator();
            }
            @Override public int size() {
                return source.size();
            }
            @Override public Object[] toArray() {
                throw new AssertionError("scan should not copy the collection");
            }
        };
        assertEquals(source.subList(0, 2), scanner.scan(entries, pair -> true, 2));
        assertEquals(Arrays.asList(source.get(2), source.get(0)),
                scanner.scan(entries, pair -> true, 2));
    }

}
