package gg.rl1.disguise.api;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class DisguiseTest {
    @Test public void supportsOptionalSkinAndLegacyConstructor() {
        UUID id = UUID.randomUUID();
        assertFalse(new Disguise(id, "Player123").getSkin().isPresent());
        SkinProperty skin = new SkinProperty("dGVzdA==", "c2ln");
        assertSame(skin, new Disguise(id, "Player123", skin).getSkin().get());
    }

    @Test public void equalDisguisesHaveEqualHashCodes() {
        UUID player = UUID.randomUUID();
        SkinProperty firstSkin = new SkinProperty("dGVzdA==", "c2ln");
        SkinProperty sameSkin = new SkinProperty("dGVzdA==", "c2ln");

        assertEquals(firstSkin, sameSkin);
        assertEquals(firstSkin.hashCode(), sameSkin.hashCode());

        Disguise first = new Disguise(player, "Player123", firstSkin);
        Disguise same = new Disguise(player, "Player123", sameSkin);
        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
        assertNotEquals(first, new Disguise(player, "Player456", sameSkin));
        assertNotEquals(first, new Disguise(player, "Player123"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsOversizedNames() {
        new Disguise(UUID.randomUUID(), "ThisNameIsWayTooLong");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMalformedSkinData() {
        new SkinProperty("not-base64!", "c2ln");
    }
}
