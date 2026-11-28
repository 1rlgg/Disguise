package gg.rl1.disguise.protocol;

import gg.rl1.disguise.protocol.spawn.TrackedSpawnPackets;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpawnSnapshotExpiryTest {
    @Test public void onlyExpiresAfterLimit() {
        AtomicLong time = new AtomicLong(100);
        
        assertFalse(TrackedSpawnPackets.expiredSince(100, 10, time::get));
        time.set(109);
        assertFalse(TrackedSpawnPackets.expiredSince(100, 10, time::get));
        time.set(110);
        assertTrue(TrackedSpawnPackets.expiredSince(100, 10, time::get));
    }
    @Test public void handlesNanoTimeWrap() {
        AtomicLong time = new AtomicLong(Long.MAX_VALUE - 2);
        
        long captured = time.get();
        time.set(Long.MIN_VALUE + 2);
        assertTrue(TrackedSpawnPackets.expiredSince(captured, 5, time::get));
    }
    @Test public void newTrackerStartsEmpty() {
        TrackedSpawnPackets packets = new TrackedSpawnPackets(4);
        assertTrue(packets.isEmpty());
        assertEquals(0, packets.size());
    }
    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidTtl() { TrackedSpawnPackets.expiredSince(0, 0, System::nanoTime); }

    @Test public void destroyIgnoresUnknownEntitiesAndPreservesOtherViewers() {
        TrackedSpawnPackets packets = new TrackedSpawnPackets(4);
        java.util.UUID viewer = java.util.UUID.randomUUID();
        java.util.UUID anotherViewer = java.util.UUID.randomUUID();
        packets.destroy(viewer, new int[] {1, 1, 2, 3});
        packets.destroy(anotherViewer, new int[] {});
        assertTrue(packets.isEmpty());
    }

    @Test public void maintenanceOfEmptyTrackerIsIdempotent() {
        AtomicLong time = new AtomicLong(100);
        TrackedSpawnPackets tracker = new TrackedSpawnPackets(4, 10, time::get);
        java.util.UUID viewer = java.util.UUID.randomUUID();
        for (int i = 0; i < 20; i++) {
            time.incrementAndGet();
            tracker.destroy(viewer, new int[] {1, 2, 3});
            assertEquals(0, tracker.purgeExpired());
            assertTrue(tracker.isEmpty());
        }
        tracker.clear();
        assertEquals(0, tracker.purgeExpired());
    }
}
