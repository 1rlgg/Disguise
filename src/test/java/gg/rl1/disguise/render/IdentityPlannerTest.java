package gg.rl1.disguise.render;

import gg.rl1.disguise.render.identity.IdentityTransition;

import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.api.SkinProperty;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class IdentityPlannerTest {
    private final UUID viewer = UUID.randomUUID(), subject = UUID.randomUUID();

    @Test public void skipsSemanticallyIdenticalDisguises() {
        assertFalse(IdentityTransition.plan(viewer, subject, new Disguise(subject, "Alias"), new Disguise(subject, "Alias")).isPresent());
    }

    @Test public void ignoresSameSkinValuesFromDifferentInstances() {
        SkinProperty firstSkin = new SkinProperty("dGVzdA==", "c2ln");
        SkinProperty sameSkin = new SkinProperty("dGVzdA==", "c2ln");
        Disguise before = new Disguise(subject, "Alias", firstSkin);
        Disguise after = new Disguise(subject, "Alias", sameSkin);
        assertFalse(IdentityTransition.plan(viewer, subject, before, after).isPresent());
    }

    @Test public void emitsRestoreOnRemoval() {
        IdentityTransition transition = IdentityTransition.plan(viewer, subject, new Disguise(subject, "Alias"), null).get();
        assertFalse(transition.getAfter().isPresent());
        assertEquals(viewer, transition.getViewerId());
    }

    @Test public void detectsSkinChange() {
        Disguise first = new Disguise(subject, "Alias", new SkinProperty("dGVzdA==", "c2ln"));
        Disguise second = new Disguise(subject, "Alias", new SkinProperty("bmV3", "c2ln"));
        assertTrue(IdentityTransition.plan(viewer, subject, first, second).isPresent());
    }
}
