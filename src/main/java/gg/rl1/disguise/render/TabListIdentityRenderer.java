package gg.rl1.disguise.render;

import gg.rl1.disguise.api.DisguiseService;
import gg.rl1.disguise.protocol.EntityRefreshTransaction;
import gg.rl1.disguise.protocol.LegacyEntityRefresh;
import gg.rl1.disguise.protocol.PacketRewriteBreaker;
import gg.rl1.disguise.protocol.packet.PlayerInfoTabRefresh;
import gg.rl1.disguise.render.identity.IdentityTransition;
import gg.rl1.disguise.render.refresh.DeferredRefreshes;
import gg.rl1.disguise.render.refresh.RefreshRetries;
import gg.rl1.disguise.render.restoration.AppliedTabEntries;
import gg.rl1.disguise.render.restoration.RestorationScan;
import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.function.Predicate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class TabListIdentityRenderer implements Consumer<IdentityTransition> {
    private static final int SHUTDOWN_RESTORE_LIMIT = 256;
    private final PlayerInfoTabRefresh transport;
    private final Logger logger;
    private final RefreshQueue pending;
    private final AppliedTabEntries applied = new AppliedTabEntries();
    private final Set<RefreshQueue.Pair> manualRestores = new HashSet<>();
    private final RefreshRetries retries;
    private final DeferredRefreshes deferred;
    private final RestorationScan reconciler = new RestorationScan();
    private final RefreshStats stats = new RefreshStats();
    private int ticksSinceReconcile;
    private final DisguiseService state;
    private final LegacyEntityRefresh entityRefresh;
    private final PacketRewriteBreaker entityGate = new PacketRewriteBreaker(3);
    private final EntityRefreshTransaction entityAttempt = new EntityRefreshTransaction(entityGate);
    private boolean capacityWarning;

    public TabListIdentityRenderer(PlayerInfoTabRefresh transport, Logger logger) {
        this(transport, logger, 2048, null, null);
    }

    public TabListIdentityRenderer(PlayerInfoTabRefresh transport, Logger logger, int maxQueue) {
        this(transport, logger, maxQueue, null, null);
    }

    public TabListIdentityRenderer(PlayerInfoTabRefresh transport, Logger logger, int maxQueue,
                                   DisguiseService state) {
        this(transport, logger, maxQueue, state, null);
    }

    public TabListIdentityRenderer(PlayerInfoTabRefresh transport, Logger logger, int maxQueue,
                                   DisguiseService state, LegacyEntityRefresh entityRefresh) {
        this.transport = Objects.requireNonNull(transport, "transport");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.pending = new RefreshQueue(maxQueue);
        this.retries = new RefreshRetries(2, maxQueue);
        this.deferred = new DeferredRefreshes(maxQueue);
        this.state = state;
        this.entityRefresh = entityRefresh;
    }

    private void checkThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Refresh requires primary thread");
    }

    static boolean manualRestorationAllowed(boolean applied, boolean disguised, boolean self) {
        return applied && !disguised && !self;
    }

    static int batchSize(int limit, boolean entityRefreshEnabled) {
        if (limit < 1) {
            throw new IllegalArgumentException("Refresh limit must be positive");
        }
        return entityRefreshEnabled ? Math.min(limit, 8) : limit;
    }

    public boolean requestOriginalRestoration(UUID viewer, UUID subject) {
        checkThread();
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(subject, "subject");
        boolean current = isDisguised(viewer, subject);
        if (!manualRestorationAllowed(applied.contains(viewer, subject),
                current, viewer.equals(subject))) return false;
        RefreshQueue.Pair pair = new RefreshQueue.Pair(viewer, subject);
        retries.succeeded(pair);
        if (!enqueueRestoration(pair)) return false;
        manualRestores.add(pair);
        return true;
    }

    public boolean wasApplied(UUID viewer, UUID subject) {
        checkThread();
        return applied.contains(viewer, subject);
    }

    public void enqueue(UUID viewer, UUID subject) {
        checkThread();
        enqueue(new RefreshQueue.Pair(viewer, subject));
    }

    private void enqueue(RefreshQueue.Pair pair) {
        UUID viewer = pair.getViewer();
        UUID subject = pair.getSubject();
        if (viewer.equals(subject)) return;
        boolean currentDisguise = isDisguised(viewer, subject);
        if (state != null && !currentDisguise) {
            if (applied.contains(pair)) enqueueRestoration(pair);
            return;
        }
        if (currentDisguise) {
            manualRestores.remove(pair);
        }
        if (pending.offer(pair)) {
            deferred.cancel(pair);
        } else if (!deferred.offer(pair) && !capacityWarning) {
            capacityWarning = true;
            logger.warning("Tab refresh and deferred queues full; cosmetic updates may be dropped");
        }
    }

    private boolean enqueueRestoration(RefreshQueue.Pair pair) {
        boolean admitted = pending.offerRestoration(pair, deferred::offer);
        if (admitted) {
            deferred.cancel(pair);
        }
        return admitted;
    }

    @Override
    public void accept(IdentityTransition transition) {
        render(transition);
    }

    public void render(IdentityTransition transition) {
        checkThread();

        RefreshQueue.Pair changedPair = new RefreshQueue.Pair(
                transition.getViewerId(), transition.getSubjectId());
        manualRestores.remove(changedPair);

        retries.succeeded(changedPair);

        if (!transition.getAfter().isPresent()) {
            if (state != null && !applied.contains(changedPair)) {
                pending.cancel(changedPair);
                deferred.cancel(changedPair);
                return;
            }
            enqueueRestoration(changedPair);
        } else {
            enqueue(changedPair);
        }
    }

    static Collection<RefreshQueue.Pair> refreshTargets(DisguiseService disguises, UUID changedPlayer, Collection<UUID> onlinePlayers,
                                                Predicate<RefreshQueue.Pair> previouslyApplied) {
        Objects.requireNonNull(previouslyApplied, "previouslyApplied");
        Objects.requireNonNull(changedPlayer, "changedPlayer");
        Objects.requireNonNull(onlinePlayers, "onlinePlayers");
        Set<RefreshQueue.Pair> targets = new LinkedHashSet<>();
        for (UUID other : onlinePlayers) {
            if (other == null || other.equals(changedPlayer)) {
                continue;
            }
            RefreshQueue.Pair asViewer = new RefreshQueue.Pair(changedPlayer, other);
            RefreshQueue.Pair asSubject = new RefreshQueue.Pair(other, changedPlayer);
            if (disguises.getDisguiseFor(changedPlayer, other).isPresent()
                    || previouslyApplied.test(asViewer)) {
                targets.add(asViewer);
            }
            if (disguises.getDisguiseFor(other, changedPlayer).isPresent()
                    || previouslyApplied.test(asSubject)) {
                targets.add(asSubject);
            }
        }
        return targets;
    }

    public void resync(UUID player, Collection<UUID> onlinePlayers) {
        checkThread();
        for (RefreshQueue.Pair pair : refreshTargets(state, player, onlinePlayers, applied::contains)) {
            enqueue(pair);
        }
    }

    public void refreshViewer(UUID viewerId, Collection<UUID> subjects) {
        checkThread();
        for (UUID subject : subjects) enqueue(viewerId, subject);
    }

    public void refreshSubject(UUID subjectId, Collection<UUID> viewers) {
        checkThread();
        for (UUID viewer : viewers) enqueue(viewer, subjectId);
    }

    public void forget(UUID id) {
        checkThread();
        pending.forget(id);
        manualRestores.removeIf(pair -> pair.involves(id));
        deferred.forget(id);
        retries.forget(id);
        applied.forget(id);
    }

    public int pendingCount() { return pending.size(); }
    public int deferredCount() { return deferred.size(); }
    public long deferredOverflowCount() { return deferred.overflowCount(); }
    public int pendingRestorationCount() { return pending.pendingRestorations(); }
    public int retryCount() { return retries.size(); }
    public long measuredFlushes() { return stats.flushes(); }
    public long measuredPairs() { return stats.pairs(); }
    public long averageFlushMicros() { return stats.averageMicros(); }
    public long peakFlushMicros() { return stats.peakMicros(); }
    public long exhaustedRetryCount() { return retries.exhaustedCount(); }
    public long rejectedRetryCount() { return retries.overflowCount(); }
    public long droppedCosmeticCount() { return pending.droppedCosmetic(); }
    public long displacedRestorationCount() { return pending.droppedRestoration(); }
    public boolean entityRefreshCircuitOpen() { return entityRefresh != null && entityGate.isOpen(); }
    public int appliedCount() { return applied.size(); }

    private void deliver(Player viewer, Player subject, boolean tryEntity) throws InvocationTargetException {
        if (!tryEntity || entityRefresh == null || entityGate.isOpen()) {
            transport.refresh(viewer, subject);
            return;
        }
        try {
            entityAttempt.deliver(() -> entityRefresh.refresh(viewer, subject),
                    () -> transport.refresh(viewer, subject));
        } catch (InvocationTargetException | RuntimeException failure) {
            for (Throwable suppressed : failure.getSuppressed()) {
                if (suppressed instanceof EntityRefreshTransaction.EntityCircuitOpenedException) {
                    logger.warning("Entity refresh disabled after repeated errors; tab-only rendering remains enabled");
                    break;
                }
            }
            throw failure;
        }
    }

    private void queueMissingRestores() {
        if (state == null || applied.size() == 0) {
            ticksSinceReconcile = 0;
            return;
        }
        if (++ticksSinceReconcile < 20) {
            return;
        }
        ticksSinceReconcile = 0;
        for (RefreshQueue.Pair pair : reconciler.scan(applied.scanSnapshot(), candidate -> {
            if (retries.suppressed(candidate)
                    || isDisguised(candidate.getViewer(), candidate.getSubject())) {
                return false;
            }
            Player viewer = Bukkit.getPlayer(candidate.getViewer());
            Player subject = Bukkit.getPlayer(candidate.getSubject());
            return canRefresh(viewer, subject);
        }, 128)) {
            enqueueRestoration(pair);
        }
    }

    private boolean isDisguised(UUID viewer, UUID subject) {
        return state != null && state.getDisguiseFor(viewer, subject).isPresent();
    }

    private static boolean canRefresh(Player viewer, Player subject) {
        return viewer != null && subject != null && viewer.isOnline() && subject.isOnline()
                && !viewer.equals(subject) && viewer.canSee(subject);
    }

    private void refresh(RefreshQueue.Pair pair) {
        boolean manualRestore = manualRestores.remove(pair);
        if (retries.suppressed(pair)) {
            return;
        }

        Player viewer = Bukkit.getPlayer(pair.getViewer());
        Player subject = Bukkit.getPlayer(pair.getSubject());
        if (!canRefresh(viewer, subject)) {
            retries.succeeded(pair);
            return;
        }

        boolean currentDisguise = isDisguised(pair.getViewer(), pair.getSubject());
        if (state != null && !currentDisguise && !applied.contains(pair)) {
            retries.succeeded(pair);
            return;
        }

        try {
            deliver(viewer, subject, !manualRestore);
            retries.succeeded(pair);
            if (state != null) {
                if (currentDisguise) {
                    applied.applied(pair);
                } else {
                    applied.restored(pair);
                }
            }
        } catch (InvocationTargetException | RuntimeException ex) {
            if (currentDisguise || applied.contains(pair)) {
                applied.applied(pair);
            }
            boolean retry = retryRefresh(pair, state != null && !currentDisguise, manualRestore);
            logger.log(Level.WARNING, (retry ? "Retrying" : "Giving up on")
                    + " failed refresh for viewer " + viewer.getUniqueId()
                    + " subject " + subject.getUniqueId(), ex);
        }
    }

    private boolean retryRefresh(RefreshQueue.Pair pair, boolean restore, boolean manualRestore) {
        if (!retries.shouldRetry(pair)) return false;
        boolean queued;
        if (restore) {
            queued = enqueueRestoration(pair);
            if (queued && manualRestore) manualRestores.add(pair);
        } else {
            queued = pending.offer(pair) || deferred.offer(pair);
            if (pending.contains(pair)) deferred.cancel(pair);
        }
        if (!queued) retries.succeeded(pair);
        return queued;
    }

    private boolean queuesEmpty() {
        return pending.size() == 0 && deferred.size() == 0;
    }

    public void flush(int maxPerTick) {
        checkThread();
        queueMissingRestores();

        if (queuesEmpty()) {
            capacityWarning = false;
            return;
        }

        int batchSize = batchSize(maxPerTick,
                entityRefresh != null && !entityGate.isOpen());
        long started = System.nanoTime();
        if (pending.size() == 0) {
            deferred.drainTo(pending, batchSize);
        }

        List<RefreshQueue.Pair> work = pending.poll(batchSize);
        for (RefreshQueue.Pair pair : work) {
            refresh(pair);
        }

        deferred.drainTo(pending, 32);
        stats.record(work.size(), Math.max(0L, System.nanoTime() - started));
        if (queuesEmpty()) {
            capacityWarning = false;
        }
    }

    public void restoreApplied() {
        checkThread();
        int restored = 0;
        int failed = 0;
        int unavailable = 0;
        Set<RefreshQueue.Pair> remaining = applied.snapshot();
        int omitted = RestorationScan.omitted(remaining.size(), SHUTDOWN_RESTORE_LIMIT);
        for (RefreshQueue.Pair pair : RestorationScan.selectPrioritized(
                remaining, pending.pendingRestorationSnapshot(), SHUTDOWN_RESTORE_LIMIT)) {
            Player viewer = Bukkit.getPlayer(pair.getViewer());
            Player subject = Bukkit.getPlayer(pair.getSubject());
            if (!canRefresh(viewer, subject)) {
                unavailable++;
                continue;
            }
            try {
                transport.restoreOriginal(viewer, subject);
                applied.restored(pair);
                restored++;
            } catch (InvocationTargetException | RuntimeException ex) {
                failed++;
                if (failed == 1) logger.log(Level.WARNING,
                        "Tab identity restoration failed during plugin disable (further errors summarized)", ex);
            }
        }
        if (failed > 0 || unavailable > 0 || omitted > 0) {
            logger.warning("Shutdown restoration: " + restored + " tab entries attempted successfully; "
                    + failed + " packet failures; " + unavailable
                    + " unavailable/hidden pairs; " + omitted
                    + " not attempted due to safety budget. Restart/reconnect clients if stale identities remain.");
        }
    }

    public void clear() {
        checkThread();
        pending.clear();
        manualRestores.clear();
        deferred.clear();
        retries.clear();
        reconciler.reset();
        stats.reset();
        ticksSinceReconcile = 0;
        applied.clear();
        capacityWarning = false;
    }

    static final class RefreshStats {
        private long flushes;
        private long totalPairs;
        private long totalNanos;
        private long peakNanos;

        public void record(int pairs, long elapsedNanos) {
            if (pairs < 0 || elapsedNanos < 0) {
                throw new IllegalArgumentException("Refresh measurements cannot be negative");
            }
            flushes++;
            totalPairs += pairs;
            totalNanos += elapsedNanos;
            peakNanos = Math.max(peakNanos, elapsedNanos);
        }

        public long flushes() {
            return flushes;
        }

        public long pairs() {
            return totalPairs;
        }

        public long peakMicros() {
            return peakNanos / 1000L;
        }

        public long averageMicros() {
            return flushes == 0 ? 0L : (totalNanos / flushes) / 1000L;
        }
        public void reset() {
            flushes = 0;
            totalPairs = 0;
            totalNanos = 0;
            peakNanos = 0;
        }
    }

}
