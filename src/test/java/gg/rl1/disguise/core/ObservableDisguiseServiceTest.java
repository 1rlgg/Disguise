package gg.rl1.disguise.core;

import gg.rl1.disguise.api.Disguise;
import gg.rl1.disguise.render.identity.IdentityTransition;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class ObservableDisguiseServiceTest {
    @Test public void globalChangesRespectViewerOverrides() {
        UUID subject = UUID.randomUUID(), viewerA = UUID.randomUUID(), viewerB = UUID.randomUUID();
        List<IdentityTransition> events = new ArrayList<IdentityTransition>();
        ObservableDisguiseService service = new ObservableDisguiseService(
                new InMemoryDisguiseService(), events::add, () -> Arrays.asList(viewerA, viewerB));
        service.setDisguiseFor(viewerA, new Disguise(subject, "PrivateName"));
        events.clear();
        service.setDisguise(new Disguise(subject, "GlobalName"));
        assertEquals(1, events.size());
        assertEquals(viewerB, events.get(0).getViewerId());
        events.clear();
        service.setDisguise(new Disguise(subject, "GlobalName"));
        assertTrue(events.isEmpty());
        service.removeDisguiseFor(viewerA, subject);
        assertEquals(1, events.size());
        assertEquals("GlobalName", events.get(0).getAfter().get().getName());
    }
    @Test public void viewerOverrideUsesOnlineStateCapturedBeforeMutation() {
        UUID viewer = UUID.randomUUID(), subject = UUID.randomUUID();
        List<UUID> online = new ArrayList<UUID>(Arrays.asList(viewer));
        List<IdentityTransition> events = new ArrayList<IdentityTransition>();
        ObservableDisguiseService service = new ObservableDisguiseService(
                new InMemoryDisguiseService(), transition -> {
                    events.add(transition);
                    online.clear();
                }, () -> online);
        service.setDisguiseFor(viewer, new Disguise(subject, "PrivateName"));
        assertEquals(1, events.size());
        assertFalse(online.contains(viewer));
        assertEquals("PrivateName", service.getViewerOverride(viewer, subject).get().getName());
    }

    @Test public void subjectQueriesIncludeViewerOverrides() {
        UUID viewer = UUID.randomUUID();
        UUID otherViewer = UUID.randomUUID();
        UUID subject = UUID.randomUUID();
        ObservableDisguiseService service = new ObservableDisguiseService(
                new InMemoryDisguiseService(), transition -> { }, () -> Arrays.asList(viewer));

        assertFalse(service.hasAnySubjects());
        service.setDisguiseFor(viewer, new Disguise(subject, "PrivateAlias"));
        assertTrue(service.hasAnySubjects());
        assertTrue(service.hasAnySubjectsFor(viewer));
        assertFalse(service.hasAnySubjectsFor(otherViewer));
        assertTrue(service.subjectIds().contains(subject));

        service.clear();
        assertFalse(service.hasAnySubjects());
        assertTrue(service.subjectIds().isEmpty());
    }

}
