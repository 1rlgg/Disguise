package gg.rl1.disguise.skin;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class SkinRequestTrackerTest {
    @Test public void supersededCallbackCannotConsumeNewerToken() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID viewer = UUID.randomUUID(), subject = UUID.randomUUID();
        long first = tracker.begin(viewer, subject);
        long second = tracker.begin(viewer, subject);
        assertFalse(tracker.isCurrent(viewer, subject, first));
        tracker.finish(viewer, subject, first);
        assertTrue(tracker.isCurrent(viewer, subject, second));
        assertEquals(1, tracker.size());
        tracker.finish(viewer, subject, second);
        assertEquals(0, tracker.size());
    }

    @Test public void emergencyResetInvalidatesPendingCallbacksAcrossAllScopes() {
        SkinRequestTracker tracker = new SkinRequestTracker(4);
        UUID subject = UUID.randomUUID(), viewer = UUID.randomUUID();
        long global = tracker.begin(null, subject);
        long privateRequest = tracker.begin(viewer, subject);
        tracker.clear();
        assertEquals(0, tracker.size());
        assertFalse(tracker.isCurrent(null, subject, global));
        assertFalse(tracker.isCurrent(viewer, subject, privateRequest));
        long fresh = tracker.begin(null, subject);
        tracker.finish(null, subject, global);
        assertTrue(tracker.isCurrent(null, subject, fresh));
    }

    @Test public void latestRequestWinsOutOfOrderCompletion() {
        SkinRequestTracker tracker = new SkinRequestTracker(2);
        UUID subject = UUID.randomUUID();
        long first = tracker.begin(null, subject);
        long second = tracker.begin(null, subject);
        assertFalse(tracker.isCurrent(null, subject, first));
        assertTrue(tracker.isCurrent(null, subject, second));
        tracker.finish(null, subject, first);
        assertTrue(tracker.isCurrent(null, subject, second));
        tracker.finish(null, subject, second);
        assertFalse(tracker.isCurrent(null, subject, second));
    }

    @Test public void globalAndViewerRequestsAreIndependent() {
        SkinRequestTracker tracker = new SkinRequestTracker(2);
        UUID subject = UUID.randomUUID(), viewer = UUID.randomUUID();
        long global = tracker.begin(null, subject);
        long privateRequest = tracker.begin(viewer, subject);
        assertTrue(tracker.isCurrent(null, subject, global));
        assertTrue(tracker.isCurrent(viewer, subject, privateRequest));
        tracker.forgetPlayer(viewer);
        assertFalse(tracker.isCurrent(viewer, subject, privateRequest));
        assertTrue(tracker.isCurrent(null, subject, global));
    }

    @Test public void boundedPendingTargetsButAllowsReplacingOwnRequest() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID first = UUID.randomUUID(), other = UUID.randomUUID();
        tracker.begin(null, first);
        try {
            tracker.begin(null, other);
            fail("Expected overload rejection");
        } catch (IllegalStateException expected) {
            assertEquals(1, tracker.size());
        }
        assertTrue(tracker.isCurrent(null, first, tracker.begin(null, first)));
    }

    @Test public void forgetSubjectRejectsLateCallbacks() {
        SkinRequestTracker tracker = new SkinRequestTracker(3);
        UUID subject = UUID.randomUUID(), viewer = UUID.randomUUID();
        long token = tracker.begin(viewer, subject);
        tracker.forgetPlayer(subject);
        assertFalse(tracker.isCurrent(viewer, subject, token));
        assertEquals(0, tracker.size());
    }

    @Test public void cancellationFreesCapacityWithoutAffectingOtherScopes() {
        SkinRequestTracker tracker = new SkinRequestTracker(2);
        UUID viewer = UUID.randomUUID(), subject = UUID.randomUUID();
        long global = tracker.begin(null, subject);
        long old = tracker.begin(viewer, subject);
        assertTrue(tracker.cancel(viewer, subject));
        assertFalse(tracker.cancel(viewer, subject));
        assertFalse(tracker.isCurrent(viewer, subject, old));
        assertTrue(tracker.isCurrent(null, subject, global));
        long replacement = tracker.begin(viewer, subject);
        tracker.finish(viewer, subject, old);
        assertTrue(tracker.isCurrent(viewer, subject, replacement));
    }

    @Test public void supersededCallbacksAreCancelledWithoutCancellingReplacement() {
        SkinRequestTracker tracker = new SkinRequestTracker(2);
        UUID subject = UUID.randomUUID();
        long first = tracker.begin(null, subject);
        java.util.concurrent.CompletableFuture<Void> old = new java.util.concurrent.CompletableFuture<>();
        tracker.attach(null, subject, first, old);
        long next = tracker.begin(null, subject);
        assertTrue(old.isCancelled());
        java.util.concurrent.CompletableFuture<Void> current = new java.util.concurrent.CompletableFuture<>();
        tracker.attach(null, subject, next, current);
        tracker.finish(null, subject, first);
        assertFalse(current.isDone());
        tracker.clear();
        assertTrue(current.isCancelled());
    }

    @Test public void lateAttachmentIsCancelledAfterTargetRemoval() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID subject = UUID.randomUUID();
        long token = tracker.begin(null, subject);
        tracker.cancel(null, subject);
        java.util.concurrent.CompletableFuture<Void> callback = new java.util.concurrent.CompletableFuture<>();
        tracker.attach(null, subject, token, callback);
        assertTrue(callback.isCancelled());
        assertEquals(0, tracker.size());
    }

    @Test public void cancellingOldCallbackCanStartReplacementRequest() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID subject = UUID.randomUUID();
        long oldToken = tracker.begin(null, subject);
        java.util.concurrent.CompletableFuture<Void> old = new java.util.concurrent.CompletableFuture<>();
        final long[] replacement = {0L};
        old.whenComplete((value, error) -> replacement[0] = tracker.begin(null, subject));
        tracker.attach(null, subject, oldToken, old);

        long current = tracker.begin(null, subject);
        assertTrue(old.isCancelled());
        assertFalse(tracker.isCurrent(null, subject, current));
        assertTrue(tracker.isCurrent(null, subject, replacement[0]));
        assertEquals(1, tracker.size());
    }

    @Test public void forgettingOnePlayerAllowsCancellationCallbacksToModifyOtherRequests() {
        SkinRequestTracker tracker = new SkinRequestTracker(3);
        UUID viewer = UUID.randomUUID(), subject = UUID.randomUUID(), another = UUID.randomUUID();
        long first = tracker.begin(viewer, subject);
        long second = tracker.begin(null, another);
        java.util.concurrent.CompletableFuture<Void> old = new java.util.concurrent.CompletableFuture<>();
        old.whenComplete((value, error) -> tracker.cancel(null, another));
        tracker.attach(viewer, subject, first, old);

        tracker.forgetPlayer(viewer);
        assertTrue(old.isCancelled());
        assertFalse(tracker.isCurrent(null, another, second));
        assertEquals(0, tracker.size());
    }

    @Test public void resetCanBeReenteredFromCancelledCallbacks() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID subject = UUID.randomUUID();
        long oldToken = tracker.begin(null, subject);
        java.util.concurrent.CompletableFuture<Void> old = new java.util.concurrent.CompletableFuture<>();
        final long[] fresh = {0L};
        old.whenComplete((value, error) -> fresh[0] = tracker.begin(null, subject));
        tracker.attach(null, subject, oldToken, old);

        tracker.clear();
        assertTrue(old.isCancelled());
        assertEquals(1, tracker.size());
        assertTrue(tracker.isCurrent(null, subject, fresh[0]));
    }

    @Test public void replacementAttachmentIsCancelledWhenOldCallbackRemovesTarget() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID subject = UUID.randomUUID();
        long token = tracker.begin(null, subject);
        java.util.concurrent.CompletableFuture<Void> old = new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Void> replacement = new java.util.concurrent.CompletableFuture<>();
        old.whenComplete((value, error) -> tracker.cancel(null, subject));
        tracker.attach(null, subject, token, old);
        tracker.attach(null, subject, token, replacement);
        assertTrue(replacement.isCancelled());
        assertEquals(0, tracker.size());
    }

    @Test public void attachingSameCallbackDoesNotCancelIt() {
        SkinRequestTracker tracker = new SkinRequestTracker(1);
        UUID subject = UUID.randomUUID();
        long token = tracker.begin(null, subject);
        java.util.concurrent.CompletableFuture<Void> callback = new java.util.concurrent.CompletableFuture<>();
        tracker.attach(null, subject, token, callback);
        tracker.attach(null, subject, token, callback);
        assertFalse(callback.isDone());
    }
}
