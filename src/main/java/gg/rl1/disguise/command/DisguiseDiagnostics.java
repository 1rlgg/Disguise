package gg.rl1.disguise.command;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class DisguiseDiagnostics {
    private final List<String> lines;

    public DisguiseDiagnostics(boolean tabEnabled, boolean entityEnabled,
                              int pendingRefreshes, int appliedEntries,
                              int trackedSpawns, int pendingSkins) {
        this(tabEnabled, entityEnabled, pendingRefreshes, appliedEntries, trackedSpawns, pendingSkins,
                0, 0, 0, false, 0, 0, 0, 0);
    }

    public DisguiseDiagnostics(boolean tabEnabled, boolean entityEnabled,
                              int pendingRefreshes, int appliedEntries,
                              int trackedSpawns, int pendingSkins,
                              int urgentRestorations, long lostCosmetic,
                              long lostRestorations, boolean entityCircuitOpen) {
        this(tabEnabled, entityEnabled, pendingRefreshes, appliedEntries, trackedSpawns, pendingSkins,
                urgentRestorations, lostCosmetic, lostRestorations, entityCircuitOpen, 0, 0, 0, 0);
    }

    public DisguiseDiagnostics(boolean tabEnabled, boolean entityEnabled,
                              int pendingRefreshes, int appliedEntries,
                              int trackedSpawns, int pendingSkins,
                              int urgentRestorations, long lostCosmetic,
                              long lostRestorations, boolean entityCircuitOpen,
                              int queuedRetries, long exhaustedRetries, long rejectedRetries) {
        this(tabEnabled, entityEnabled, pendingRefreshes, appliedEntries, trackedSpawns, pendingSkins,
                urgentRestorations, lostCosmetic, lostRestorations, entityCircuitOpen,
                queuedRetries, exhaustedRetries, rejectedRetries, 0);
    }

    public DisguiseDiagnostics(boolean tabEnabled, boolean entityEnabled,
                              int pendingRefreshes, int appliedEntries,
                              int trackedSpawns, int pendingSkins,
                              int urgentRestorations, long lostCosmetic,
                              long lostRestorations, boolean entityCircuitOpen,
                              int queuedRetries, long exhaustedRetries, long rejectedRetries,
                              int coolingDownSkins) {
        this(tabEnabled, entityEnabled, pendingRefreshes, appliedEntries,
                trackedSpawns, pendingSkins, urgentRestorations, lostCosmetic,
                lostRestorations, entityCircuitOpen, queuedRetries, exhaustedRetries,
                rejectedRetries, coolingDownSkins, 0, 0, 0, 0);
    }

    public DisguiseDiagnostics(boolean tabEnabled, boolean entityEnabled,
                              int pendingRefreshes, int appliedEntries,
                              int trackedSpawns, int pendingSkins,
                              int urgentRestorations, long lostCosmetic,
                              long lostRestorations, boolean entityCircuitOpen,
                              int queuedRetries, long exhaustedRetries, long rejectedRetries,
                              int coolingDownSkins, long flushes, long processedPairs,
                              long averageMicros, long peakMicros) {
        this(tabEnabled, entityEnabled, pendingRefreshes, appliedEntries, trackedSpawns, pendingSkins,
                urgentRestorations, lostCosmetic, lostRestorations, entityCircuitOpen,
                queuedRetries, exhaustedRetries, rejectedRetries, coolingDownSkins,
                flushes, processedPairs, averageMicros, peakMicros, 0, 0);
    }

    public DisguiseDiagnostics(boolean tabEnabled, boolean entityEnabled,
                              int pendingRefreshes, int appliedEntries,
                              int trackedSpawns, int pendingSkins,
                              int urgentRestorations, long lostCosmetic,
                              long lostRestorations, boolean entityCircuitOpen,
                              int queuedRetries, long exhaustedRetries, long rejectedRetries,
                              int coolingDownSkins, long flushes, long processedPairs,
                              long averageMicros, long peakMicros,
                              int deferredCount, long deferredOverflows) {
        requireNonNegative(deferredCount, deferredOverflows);
        requireNonNegative(flushes, processedPairs, averageMicros, peakMicros);
        requireNonNegative(coolingDownSkins);
        requireNonNegative(queuedRetries, exhaustedRetries, rejectedRetries);
        requireNonNegative(urgentRestorations, lostCosmetic, lostRestorations);
        if (entityEnabled && !tabEnabled) throw new IllegalArgumentException("Entity refresh requires tab refresh");
        requireNonNegative(pendingRefreshes, appliedEntries, trackedSpawns, pendingSkins);
        this.lines = Collections.unmodifiableList(Arrays.asList(
                "Experimental tab refresh: " + (tabEnabled ? "ON" : "OFF"),
                "Experimental entity refresh configured: " + (entityEnabled ? "ON" : "OFF"),
                "Queued refreshes: " + pendingRefreshes + "; applied tab pairs: " + appliedEntries,
                "Tracked spawn snapshots: " + trackedSpawns + "; pending skin lookups: " + pendingSkins,
                "Counters do not prove successful client disguise rendering",
                "Urgent restorations waiting: " + urgentRestorations,
                "Dropped cosmetic refreshes: " + lostCosmetic
                        + "; displaced restorations: " + lostRestorations,
                "Entity refresh circuit: " + (entityEnabled && entityCircuitOpen ? "OPEN (tab only)" : "not tripped"),
                "Pending refresh retries: " + queuedRetries + "; exhausted: " + exhaustedRetries
                        + "; denied by capacity: " + rejectedRetries,
                "Skin sources in short failure cooldown: " + coolingDownSkins,
                "Refresh flushes: " + flushes + "; processed pairs: " + processedPairs,
                "Refresh flush wall us (average / peak): " + averageMicros + " / " + peakMicros,
                "Deferred cosmetic pairs: " + deferredCount + "; overflow: " + deferredOverflows
        ));
    }

    private static void requireNonNegative(long... values) {
        for (long value : values) {
            if (value < 0) {
                throw new IllegalArgumentException("Diagnostic counters cannot be negative");
            }
        }
    }

    public List<String> lines() {
        return lines;
    }
}
