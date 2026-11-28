package gg.rl1.disguise.render.restoration;

import gg.rl1.disguise.render.RefreshQueue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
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

        List<RefreshQueue.Pair> entries = applied instanceof List && applied instanceof RandomAccess
                ? (List<RefreshQueue.Pair>) applied
                : new ArrayList<RefreshQueue.Pair>(applied);
        List<RefreshQueue.Pair> restore = new ArrayList<RefreshQueue.Pair>();
        int count = Math.min(maxInspect, entries.size());
        int from = offset % entries.size();
        for (int i = 0; i < count; i++) {
            RefreshQueue.Pair pair = entries.get((from + i) % entries.size());
            if (needsRestore.test(pair)) {
                restore.add(pair);
            }
        }
        offset = (from + count) % entries.size();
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
