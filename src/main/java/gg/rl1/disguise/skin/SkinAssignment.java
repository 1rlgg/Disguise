package gg.rl1.disguise.skin;

import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.api.DisguiseService;
import gg.rl1.disguise.api.SkinProperty;
import java.util.Objects;
import java.util.UUID;

public final class SkinAssignment {
    private final DisguiseService disguises;

    public SkinAssignment(DisguiseService disguises) {
        this.disguises = Objects.requireNonNull(disguises, "disguises");
    }

    private static void validate(UUID playerId, Disguise expected, SkinProperty skin) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(skin, "skin");
        if (!skin.isSigned()) {
            throw new IllegalArgumentException("Skin must include a signature");
        }
        if (!playerId.equals(expected.getPlayerId())) {
            throw new IllegalArgumentException("Target mismatch");
        }
    }

    private boolean update(UUID viewerId, UUID playerId, Disguise expected, SkinProperty skin) {
        validate(playerId, expected, skin);
        Disguise current = viewerId == null
                ? disguises.getDisguise(playerId).orElse(null)
                : disguises.getViewerOverride(viewerId, playerId).orElse(null);
        if (current != expected) {
            return false;
        }

        Disguise updated = new Disguise(playerId, expected.getName(), skin);
        if (viewerId == null) {
            disguises.setDisguise(updated);
        } else {
            disguises.setDisguiseFor(viewerId, updated);
        }
        return true;
    }

    public boolean applyIfCurrent(UUID playerId, Disguise expected, SkinProperty skin) {
        return update(null, playerId, expected, skin);
    }

    public boolean applyForViewerIfCurrent(UUID viewerId, UUID playerId,
                                           Disguise expected, SkinProperty skin) {
        Objects.requireNonNull(viewerId, "viewerId");
        return update(viewerId, playerId, expected, skin);
    }
}
