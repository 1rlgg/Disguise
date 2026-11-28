package gg.rl1.disguise.protocol;


import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.core.InMemoryDisguiseService;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpawnIdentityDecisionTest {
    @Test public void selectsViewerOverrideWithoutAlteringVisibility() {
        InMemoryDisguiseService service = new InMemoryDisguiseService();
        UUID subject = UUID.randomUUID(), viewer = UUID.randomUUID(), other = UUID.randomUUID();
        service.setDisguise(new Disguise(subject, "GlobalAlias"));
        service.setDisguiseFor(viewer, new Disguise(subject, "ViewerAlias"));
        
        assertEquals("ViewerAlias", service.getDisguiseFor(viewer, subject).get().getName());
        assertEquals("GlobalAlias", service.getDisguiseFor(other, subject).get().getName());
        assertFalse(service.getDisguiseFor(viewer, UUID.randomUUID()).isPresent());
    }

    @Test public void leavesUndisguisedSpawnAlone() {
        assertFalse(new InMemoryDisguiseService()
                .getDisguiseFor(UUID.randomUUID(), UUID.randomUUID()).isPresent());
    }
}
