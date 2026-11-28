package gg.rl1.disguise.api;

import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface DisguiseService {
    void setDisguise(Disguise disguise);
    Optional<Disguise> getDisguise(UUID playerId);
    boolean removeDisguise(UUID playerId);

    void setDisguiseFor(UUID viewerId, Disguise disguise);

    Optional<Disguise> getDisguiseFor(UUID viewerId, UUID playerId);

    default Optional<Disguise> getViewerOverride(UUID viewerId, UUID playerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(playerId, "playerId");
        return Optional.empty();
    }

    default Optional<Disguise> desiredIdentity(UUID viewerId, UUID subjectId, boolean visible) {
        Objects.requireNonNull(viewerId, "viewerId");
        Objects.requireNonNull(subjectId, "subjectId");
        return !visible || viewerId.equals(subjectId)
                ? Optional.empty() : getDisguiseFor(viewerId, subjectId);
    }

    // Implementations that track disguises can override these for efficient lookups.
    default Set<UUID> subjectIds() {
        return Collections.emptySet();
    }

    default boolean hasAnySubjects() {
        return !subjectIds().isEmpty();
    }

    default boolean hasAnySubjectsFor(UUID viewerId) {
        Objects.requireNonNull(viewerId, "viewerId");
        return hasAnySubjects();
    }

    boolean removeDisguiseFor(UUID viewerId, UUID playerId);

    void clearPlayer(UUID playerId);

    void clear();
}
