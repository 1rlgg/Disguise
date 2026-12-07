package gg.rl1.disguise.core;

import gg.rl1.disguise.api.Disguise;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class InMemoryDisguiseServiceTest {
    private final UUID subject = UUID.randomUUID();
    private final UUID viewer = UUID.randomUUID();

    @Test public void settingSameInstanceKeepsCachedSnapshots() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        Disguise global = new Disguise(subject, "GlobalName");
        service.setDisguise(global);
        java.util.Map<UUID, Disguise> first = service.effectiveSnapshot(viewer);
        service.setDisguise(global);
        assertSame(first, service.effectiveSnapshot(viewer));

        Disguise override = new Disguise(subject, "ViewerName");
        service.setDisguiseFor(viewer, override);
        java.util.Map<UUID, Disguise> withOverride = service.effectiveSnapshot(viewer);
        service.setDisguiseFor(viewer, override);
        assertSame(withOverride, service.effectiveSnapshot(viewer));
        assertSame(override, service.getViewerOverride(viewer, subject).get());
    }

    @Test public void overrideTakesPriorityAndFallsBackToGlobal() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        service.setDisguise(new Disguise(subject, "GlobalName"));
        service.setDisguiseFor(viewer, new Disguise(subject, "ViewerName"));
        assertEquals("ViewerName", service.getDisguiseFor(viewer, subject).get().getName());
        assertTrue(service.removeDisguiseFor(viewer, subject));
        assertEquals("GlobalName", service.getDisguiseFor(viewer, subject).get().getName());
        assertFalse(service.removeDisguiseFor(viewer, subject));
    }

    @Test public void quitCleanupRemovesSubjectAndViewerReferences() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        service.setDisguise(new Disguise(subject, "GlobalName"));
        service.setDisguiseFor(viewer, new Disguise(subject, "ViewerName"));
        service.setDisguiseFor(subject, new Disguise(viewer, "ThirdName"));
        service.clearPlayer(subject);
        assertFalse(service.getDisguise(subject).isPresent());
        assertFalse(service.getDisguiseFor(viewer, subject).isPresent());
        assertFalse(service.getDisguiseFor(subject, viewer).isPresent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidNameIsRejected() {
        new Disguise(subject, "Invalid Name");
    }

    @Test public void removingUnknownPlayerLeavesOtherViewersDisguised() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        UUID other = UUID.randomUUID();
        service.setDisguise(new Disguise(subject, "GlobalName"));
        service.setDisguiseFor(viewer, new Disguise(subject, "ViewerName"));
        service.clearPlayer(other);
        assertEquals("ViewerName", service.getDisguiseFor(viewer, subject).get().getName());
        assertEquals("GlobalName", service.getDisguiseFor(other, subject).get().getName());
    }

    @Test public void clearingRegistryRemovesOverrides() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        service.setDisguiseFor(viewer, new Disguise(subject, "SomeName"));
        service.clear();
        assertFalse(service.getDisguiseFor(viewer, subject).isPresent());
    }
    @Test public void evictedViewerSnapshotIsRebuiltWithoutLeakingOverrides() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        UUID other = UUID.randomUUID();
        service.setDisguise(new Disguise(subject, "GlobalName"));
        service.setDisguise(new Disguise(other, "OtherName"));
        service.setDisguiseFor(viewer, new Disguise(subject, "OtherName"));
        assertTrue(service.packetSnapshot(viewer).isEmpty());
        for (int i = 0; i < 300; i++) {
            assertEquals(2, service.packetSnapshot(UUID.randomUUID()).size());
        }
        assertTrue(service.packetSnapshot(viewer).isEmpty());
        service.removeDisguiseFor(viewer, subject);
        assertEquals(2, service.packetSnapshot(viewer).size());
    }
}
