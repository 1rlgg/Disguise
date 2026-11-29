package gg.rl1.disguise.core;

import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.api.DisguiseService;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class InMemoryDisguiseService implements DisguiseService {
    private final Map<UUID, Disguise> global = new HashMap<UUID, Disguise>();
    private final Map<UUID, Map<UUID, Disguise>> perViewer = new HashMap<UUID, Map<UUID, Disguise>>();
    private Set<UUID> cachedSubjectIds;
    private final Map<UUID, Map<UUID, Disguise>> effectiveSnapshots =
            new LinkedHashMap<UUID, Map<UUID, Disguise>>(16, 0.75f, true);
    private static final int SNAPSHOT_LIMIT = 256;
    private final Map<UUID, Map<UUID, Disguise>> packetSnapshots = new HashMap<>();

    @Override
    public synchronized void setDisguise(Disguise disguise) {
        Objects.requireNonNull(disguise, "disguise");
        UUID playerId = disguise.getPlayerId();
        if (global.get(playerId) == disguise) {
            return;
        }
        if (global.put(playerId, disguise) == null) {
            cachedSubjectIds = null;
        }
        invalidateAllSnapshots();
    }

    @Override
    public synchronized Optional<Disguise> getDisguise(UUID playerId) {
        return Optional.ofNullable(global.get(Objects.requireNonNull(playerId, "playerId")));
    }

    @Override
    public synchronized boolean removeDisguise(UUID playerId) {
        boolean removed = global.remove(Objects.requireNonNull(playerId, "playerId")) != null;
        if (removed) {
            cachedSubjectIds = null;
            invalidateAllSnapshots();
        }
        return removed;
    }

    @Override
    public synchronized boolean hasAnySubjects() {
        return !global.isEmpty() || !perViewer.isEmpty();
    }

    @Override
    public synchronized boolean hasAnySubjectsFor(UUID viewerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        Map<UUID, Disguise> overrides = perViewer.get(viewerId);
        return !global.isEmpty() || (overrides != null && !overrides.isEmpty());
    }

    @Override
    public synchronized Set<UUID> subjectIds() {
        if (cachedSubjectIds == null) {
            Set<UUID> ids = new HashSet<UUID>(global.keySet());
            for (Map<UUID, Disguise> overrides : perViewer.values()) {
                ids.addAll(overrides.keySet());
            }
            cachedSubjectIds = Collections.unmodifiableSet(ids);
        }
        return cachedSubjectIds;
    }

    public synchronized Map<UUID, Disguise> effectiveSnapshot(UUID viewerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        Map<UUID, Disguise> overrides = perViewer.get(viewerId);
        if (global.isEmpty() && overrides == null) {
            return Collections.emptyMap();
        }
        Map<UUID, Disguise> cached = effectiveSnapshots.get(viewerId);
        if (cached != null) {
            return cached;
        }
        Map<UUID, Disguise> effective = new HashMap<UUID, Disguise>(global);
        if (overrides != null) {
            effective.putAll(overrides);
        }
        effective.remove(viewerId);
        Map<UUID, Disguise> snapshot = Collections.unmodifiableMap(effective);
        effectiveSnapshots.put(viewerId, snapshot);
        if (effectiveSnapshots.size() > SNAPSHOT_LIMIT) {
            Iterator<UUID> oldest = effectiveSnapshots.keySet().iterator();
            UUID evicted = oldest.next();
            oldest.remove();
            packetSnapshots.remove(evicted);
        }
        return snapshot;
    }

    public synchronized Map<UUID, Disguise> packetSnapshot(UUID viewerId) {
        Map<UUID, Disguise> effective = effectiveSnapshot(viewerId);
        if (effective.size() <= 1) {
            return effective;
        }
        Map<UUID, Disguise> cached = packetSnapshots.get(viewerId);
        if (cached != null) {
            return cached;
        }
        Set<String> names = new HashSet<String>();
        Set<String> duplicates = new HashSet<String>();
        for (Disguise disguise : effective.values()) {
            String name = disguise.getName().toLowerCase(Locale.ROOT);
            if (!names.add(name)) {
                duplicates.add(name);
            }
        }

        if (duplicates.isEmpty()) {
            packetSnapshots.put(viewerId, effective);
            return effective;
        }

        Map<UUID, Disguise> filtered = new HashMap<UUID, Disguise>(effective);
        filtered.values().removeIf(disguise ->
                duplicates.contains(disguise.getName().toLowerCase(Locale.ROOT)));
        Map<UUID, Disguise> safe = Collections.unmodifiableMap(filtered);
        packetSnapshots.put(viewerId, safe);
        return safe;
    }

    private void invalidateAllSnapshots() {
        effectiveSnapshots.clear();
        packetSnapshots.clear();
    }

    private void invalidateViewerSnapshot(UUID viewerId) {
        effectiveSnapshots.remove(viewerId);
        packetSnapshots.remove(viewerId);
    }

    @Override
    public synchronized void clear() {
        global.clear();
        perViewer.clear();
        invalidateAllSnapshots();
        cachedSubjectIds = null;
    }

    @Override
    public synchronized void setDisguiseFor(UUID viewerId, Disguise disguise) {
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(disguise, "disguise");
        Map<UUID, Disguise> overrides = perViewer.computeIfAbsent(viewerId,
                ignored -> new HashMap<UUID, Disguise>());
        UUID playerId = disguise.getPlayerId();
        if (overrides.get(playerId) == disguise) {
            return;
        }
        if (overrides.put(playerId, disguise) == null) {
            cachedSubjectIds = null;
        }
        invalidateViewerSnapshot(viewerId);
    }

    @Override
    public synchronized Optional<Disguise> getDisguiseFor(UUID viewerId, UUID playerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(playerId, "playerId");
        Map<UUID, Disguise> overrides = perViewer.get(viewerId);
        Disguise override = overrides == null ? null : overrides.get(playerId);
        if (override != null) {
            return Optional.of(override);
        }
        return Optional.ofNullable(global.get(playerId));
    }

    @Override
    public synchronized Optional<Disguise> getViewerOverride(UUID viewerId, UUID playerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(playerId, "playerId");
        Map<UUID, Disguise> overrides = perViewer.get(viewerId);
        return Optional.ofNullable(overrides == null ? null : overrides.get(playerId));
    }

    @Override
    public synchronized boolean removeDisguiseFor(UUID viewerId, UUID playerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(playerId, "playerId");
        Map<UUID, Disguise> overrides = perViewer.get(viewerId);
        if (overrides == null) {
            return false;
        }
        boolean removed = overrides.remove(playerId) != null;
        if (overrides.isEmpty()) {
            perViewer.remove(viewerId);
        }
        if (removed) {
            cachedSubjectIds = null;
            invalidateViewerSnapshot(viewerId);
        }
        return removed;
    }

    @Override
    public synchronized void clearPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        boolean globalRemoved = global.remove(playerId) != null;
        boolean changed = globalRemoved;
        if (perViewer.remove(playerId) != null) {
            changed = true;
        }
        invalidateViewerSnapshot(playerId);

        Iterator<Map.Entry<UUID, Map<UUID, Disguise>>> iterator = perViewer.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Map<UUID, Disguise>> entry = iterator.next();
            Map<UUID, Disguise> overrides = entry.getValue();
            if (overrides.remove(playerId) != null) {
                changed = true;
                invalidateViewerSnapshot(entry.getKey());
            }
            if (overrides.isEmpty()) {
                iterator.remove();
            }
        }
        if (changed) {
            cachedSubjectIds = null;
        }
        if (globalRemoved) {
            invalidateAllSnapshots();
        }
    }
}
