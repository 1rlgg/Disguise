package gg.rl1.disguise.skin.cache;

import gg.rl1.disguise.api.SkinProperty;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

public final class SkinCache {
    private static final class Entry {
        final SkinProperty skin;
        final long storedAt;
        Entry(SkinProperty skin, long storedAt) {
            this.skin = skin;
            this.storedAt = storedAt;
        }
    }

    private final int maxEntries;
    private final long ttlNanos;
    private final LongSupplier ticker;
    private final LinkedHashMap<UUID, Entry> entries =
            new LinkedHashMap<UUID, Entry>(16, 0.75f, true);

    public SkinCache(int maxEntries, long ttlNanos) {
        this(maxEntries, ttlNanos, System::nanoTime);
    }

    public SkinCache(int maxEntries, long ttlNanos, LongSupplier ticker) {
        if (maxEntries < 1 || ttlNanos < 1) throw new IllegalArgumentException("Cache limits must be positive");
        this.maxEntries = maxEntries;
        this.ttlNanos = ttlNanos;
        this.ticker = Objects.requireNonNull(ticker, "ticker");
    }

    public synchronized Optional<SkinProperty> get(UUID id) {
        Entry entry = entries.get(Objects.requireNonNull(id, "id"));
        if (entry == null) return Optional.empty();
        if (ticker.getAsLong() - entry.storedAt >= ttlNanos) {
            entries.remove(id);
            return Optional.empty();
        }
        return Optional.of(entry.skin);
    }

    public synchronized void put(UUID id, SkinProperty skin) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(skin, "skin");
        long now = ticker.getAsLong();
        entries.put(id, new Entry(skin, now));
        purgeExpired(now);
        while (entries.size() > maxEntries) {
            Iterator<UUID> oldest = entries.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
    }

    public synchronized int size() {
        purgeExpired(ticker.getAsLong());
        return entries.size();
    }

    private void purgeExpired(long now) {
        entries.entrySet().removeIf(entry ->
                now - entry.getValue().storedAt >= ttlNanos);
    }

    public synchronized void clear() {
        entries.clear();
    }
}
