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
    private final int limit;

    public RestorationReconciler() {
        this(256);
    }

    public RestorationReconciler(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be positive");
        }
        this.limit = limit;
    }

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
        List<RefreshQueue.Pair> restore = new ArrayList<RefreshQueue.Pair>();

        // Avoid copying the entire collection when only a few entries are checked.
        List<RefreshQueue.Pair> indexed = applied instanceof List && applied instanceof RandomAccess
                ? (List<RefreshQueue.Pair>) applied : null;
        Iterator<RefreshQueue.Pair> iterator = indexed == null ? applied.iterator() : null;
        if (iterator != null) {
            for (int i = 0; i < from; i++) iterator.next();
        }
        for (int i = 0; i < count; i++) {
            RefreshQueue.Pair pair;
            if (indexed != null) {
                pair = indexed.get((from + i) % size);
            } else {
                if (!iterator.hasNext()) iterator = applied.iterator();
                pair = iterator.next();
            }
            if (needsRestore.test(pair)) restore.add(pair);
        }
        offset = (from + count) % size;
        return restore;
    }

    public void reset() {
        offset = 0;
    }

    public List<RefreshQueue.Pair> select(Collection<RefreshQueue.Pair> applied) {
        Objects.requireNonNull(applied, "applied");
        List<RefreshQueue.Pair> result = new ArrayList<RefreshQueue.Pair>();
        for (RefreshQueue.Pair pair : applied) {
            if (result.size() >= limit) break;
            result.add(pair);
        }
        return Collections.unmodifiableList(result);
    }

    public List<RefreshQueue.Pair> selectPrioritized(Collection<RefreshQueue.Pair> applied,
                                                      Collection<RefreshQueue.Pair> urgent) {
        Objects.requireNonNull(applied, "applied");
        Objects.requireNonNull(urgent, "urgent");
        Set<RefreshQueue.Pair> eligible = applied instanceof Set
                ? (Set<RefreshQueue.Pair>) applied
                : new LinkedHashSet<RefreshQueue.Pair>(applied);
        LinkedHashSet<RefreshQueue.Pair> result = new LinkedHashSet<RefreshQueue.Pair>();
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
        return Collections.unmodifiableList(new ArrayList<RefreshQueue.Pair>(result));
    }

    public int omitted(int total) {
        if (total < 0) throw new IllegalArgumentException("total cannot be negative");
        return Math.max(0, total - limit);
    }
}
