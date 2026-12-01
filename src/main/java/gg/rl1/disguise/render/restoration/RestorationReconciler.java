package gg.rl1.disguise.render.restoration;

import gg.rl1.disguise.render.RefreshQueue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.Set;
import java.util.function.Predicate;

public final class RestorationReconciler {
    private int offset;

    public List<RefreshQueue.Pair> scan(Collection<RefreshQueue.Pair> applied,
                                        Predicate<RefreshQueue.Pair> needsRestore, int maxInspect) {
        Objects.requireNonNull(applied, "applied");
        Objects.requireNonNull(needsRestore, "needsRestore");
        if (maxInspect < 1) {
            throw new IllegalArgumentException("maxInspect must be positive");
        }
        if (applied.isEmpty()) {
            offset = 0;
            return Collections.emptyList();
        }

        int size = applied.size();
        int count = Math.min(maxInspect, size);
        int from = offset % size;
        List<RefreshQueue.Pair> restore = new ArrayList<>();

        // Avoid copying the entire collection when only a few entries are checked.
        if (applied instanceof List && applied instanceof RandomAccess) {
            List<RefreshQueue.Pair> indexed = (List<RefreshQueue.Pair>) applied;
            for (int i = 0; i < count; i++) {
                RefreshQueue.Pair pair = indexed.get((from + i) % size);
                if (needsRestore.test(pair)) restore.add(pair);
            }
        } else {
            Iterator<RefreshQueue.Pair> iterator = applied.iterator();
            for (int i = 0; i < from; i++) iterator.next();
            for (int i = 0; i < count; i++) {
                if (!iterator.hasNext()) iterator = applied.iterator();
                RefreshQueue.Pair pair = iterator.next();
                if (needsRestore.test(pair)) restore.add(pair);
            }
        }
        offset = (from + count) % size;
        return restore;
    }

    public void reset() {
        offset = 0;
    }

    public static List<RefreshQueue.Pair> selectPrioritized(Collection<RefreshQueue.Pair> applied,
                                                             Collection<RefreshQueue.Pair> urgent,
                                                             int limit) {
        Objects.requireNonNull(applied, "applied");
        Objects.requireNonNull(urgent, "urgent");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be positive");
        }
        Set<RefreshQueue.Pair> eligible = applied instanceof Set
                ? (Set<RefreshQueue.Pair>) applied : new LinkedHashSet<>(applied);
        LinkedHashSet<RefreshQueue.Pair> result = new LinkedHashSet<>();
        for (RefreshQueue.Pair pair : urgent) {
            if (result.size() >= limit) {
                break;
            }
            if (eligible.contains(pair)) {
                result.add(pair);
            }
        }
        for (RefreshQueue.Pair pair : applied) {
            if (result.size() >= limit) {
                break;
            }
            result.add(pair);
        }
        return Collections.unmodifiableList(new ArrayList<>(result));
    }

    public static int omitted(int total, int limit) {
        if (total < 0) throw new IllegalArgumentException("total cannot be negative");
        if (limit < 1) throw new IllegalArgumentException("limit must be positive");
        return Math.max(0, total - limit);
    }
}
