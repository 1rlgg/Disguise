package gg.rl1.disguise.core;

import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.api.DisguiseService;
import gg.rl1.disguise.render.identity.IdentityTransition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ObservableDisguiseService implements DisguiseService {
    private final DisguiseService delegate;
    private final Consumer<IdentityTransition> renderer;
    private final Supplier<Collection<UUID>> viewers;
    private final Runnable mutationGuard;

    public ObservableDisguiseService(DisguiseService delegate, Consumer<IdentityTransition> renderer,
                                     Supplier<Collection<UUID>> viewers) {
        this(delegate, renderer, viewers, () -> { });
    }

    public ObservableDisguiseService(DisguiseService delegate, Consumer<IdentityTransition> renderer,
                                     Supplier<Collection<UUID>> viewers,
                                     Runnable mutationGuard) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        this.viewers = Objects.requireNonNull(viewers, "viewers");
        this.mutationGuard = Objects.requireNonNull(mutationGuard, "mutationGuard");
    }

    private void refreshAliasNeighbours(UUID viewer, UUID changedSubject,
                                        Disguise before, Disguise after) {
        String oldName = before == null ? null : before.getName();
        String newName = after == null ? null : after.getName();
        if (oldName == null && newName == null) {
            return;
        }
        if (oldName != null && oldName.equalsIgnoreCase(newName)) {
            return;
        }
        for (UUID other : delegate.subjectIds()) {
            if (other.equals(changedSubject) || other.equals(viewer)) {
                continue;
            }
            Disguise active = delegate.getDisguiseFor(viewer, other).orElse(null);
            if (active == null) {
                continue;
            }
            String name = active.getName();
            if ((oldName != null && name.equalsIgnoreCase(oldName))
                    || (newName != null && name.equalsIgnoreCase(newName))) {
                renderer.accept(new IdentityTransition(viewer, other, active, active));
            }
        }
    }

    private void notifyChange(UUID viewer, UUID subject, Disguise before, Disguise after) {
        if (!Objects.equals(before, after)) {
            renderer.accept(new IdentityTransition(viewer, subject, before, after));
            refreshAliasNeighbours(viewer, subject, before, after);
        }
    }

    private void update(UUID subject, Runnable mutation) {
        Collection<UUID> onlineViewers = viewers.get();
        Map<UUID, Disguise> previous = new LinkedHashMap<UUID, Disguise>();
        for (UUID viewer : onlineViewers) {
            if (!subject.equals(viewer)) {
                previous.put(viewer, delegate.getDisguiseFor(viewer, subject).orElse(null));
            }
        }
        mutation.run();
        for (Map.Entry<UUID, Disguise> entry : previous.entrySet()) {
            UUID viewer = entry.getKey();
            Disguise after = delegate.getDisguiseFor(viewer, subject).orElse(null);
            notifyChange(viewer, subject, entry.getValue(), after);
        }
    }

    @Override
    public Set<UUID> subjectIds() {
        return delegate.subjectIds();
    }

    @Override
    public boolean hasAnySubjects() {
        return delegate.hasAnySubjects();
    }

    @Override
    public boolean hasAnySubjectsFor(UUID viewerId) {
        return delegate.hasAnySubjectsFor(viewerId);
    }

    @Override public void setDisguise(Disguise disguise) {
        mutationGuard.run();
        Objects.requireNonNull(disguise, "disguise");
        update(disguise.getPlayerId(), () -> delegate.setDisguise(disguise));
    }

    @Override public Optional<Disguise> getDisguise(UUID playerId) { return delegate.getDisguise(playerId); }

    @Override
    public boolean removeDisguise(UUID playerId) {
        mutationGuard.run();
        if (!delegate.getDisguise(playerId).isPresent()) {
            return false;
        }
        update(playerId, () -> delegate.removeDisguise(playerId));
        return true;
    }

    @Override
    public void setDisguiseFor(UUID viewerId, Disguise disguise) {
        mutationGuard.run();
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(disguise, "disguise");
        boolean online = viewers.get().contains(viewerId);
        Disguise before = online
                ? delegate.getDisguiseFor(viewerId, disguise.getPlayerId()).orElse(null) : null;
        delegate.setDisguiseFor(viewerId, disguise);
        if (online) {
            Disguise after = delegate.getDisguiseFor(viewerId, disguise.getPlayerId()).orElse(null);
            notifyChange(viewerId, disguise.getPlayerId(), before, after);
        }
    }

    @Override public Optional<Disguise> getDisguiseFor(UUID viewerId, UUID subjectId) {
        return delegate.getDisguiseFor(viewerId, subjectId);
    }

    @Override public Optional<Disguise> getViewerOverride(UUID viewerId, UUID subjectId) {
        return delegate.getViewerOverride(viewerId, subjectId);
    }

    @Override public boolean removeDisguiseFor(UUID viewerId, UUID subjectId) {
        mutationGuard.run();
        boolean online = viewers.get().contains(viewerId);
        Disguise before = online ? delegate.getDisguiseFor(viewerId, subjectId).orElse(null) : null;
        boolean removed = delegate.removeDisguiseFor(viewerId, subjectId);
        if (removed && online) {
            Disguise after = delegate.getDisguiseFor(viewerId, subjectId).orElse(null);
            notifyChange(viewerId, subjectId, before, after);
        }
        return removed;
    }

    @Override public void clearPlayer(UUID id) {
        mutationGuard.run();
        Objects.requireNonNull(id, "id");

        Collection<UUID> onlineViewers = viewers.get();
        Map<UUID, Disguise> beforeSubject = new LinkedHashMap<UUID, Disguise>();
        for (UUID viewer : onlineViewers) {
            Disguise previous = delegate.getDisguiseFor(viewer, id).orElse(null);
            if (previous != null) {
                beforeSubject.put(viewer, previous);
            }
        }
        Map<UUID, Disguise> beforeViewer = new LinkedHashMap<UUID, Disguise>();
        if (onlineViewers.contains(id)) {
            for (UUID subject : delegate.subjectIds()) {
                if (!subject.equals(id)) {
                    Disguise previous = delegate.getDisguiseFor(id, subject).orElse(null);
                    if (previous != null) {
                        beforeViewer.put(subject, previous);
                    }
                }
            }
        }
        delegate.clearPlayer(id);
        for (Map.Entry<UUID, Disguise> entry : beforeSubject.entrySet()) {
            UUID viewer = entry.getKey();
            Disguise after = delegate.getDisguiseFor(viewer, id).orElse(null);
            notifyChange(viewer, id, entry.getValue(), after);
        }
        for (Map.Entry<UUID, Disguise> entry : beforeViewer.entrySet()) {
            Disguise after = delegate.getDisguiseFor(id, entry.getKey()).orElse(null);
            notifyChange(id, entry.getKey(), entry.getValue(), after);
        }
    }

    @Override public void clear() {
        mutationGuard.run();
        Collection<UUID> recipients = new ArrayList<UUID>(viewers.get());
        List<IdentityTransition> restorations = new ArrayList<IdentityTransition>();
        for (UUID subject : delegate.subjectIds()) {
            for (UUID viewer : recipients) {
                Disguise previous = delegate.getDisguiseFor(viewer, subject).orElse(null);
                if (previous != null) {
                    restorations.add(new IdentityTransition(viewer, subject, previous, null));
                }
            }
        }
        delegate.clear();
        for (IdentityTransition transition : restorations) {
            renderer.accept(transition);
        }
    }
}
