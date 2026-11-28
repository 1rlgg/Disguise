package gg.rl1.disguise.skin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class SkinRequestTracker {
    private static final class Target {
        final UUID viewer;
        final UUID subject;

        Target(UUID viewer, UUID subject) {
            this.viewer = viewer;
            this.subject = Objects.requireNonNull(subject, "subject");
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Target)) return false;
            Target target = (Target) other;
            return Objects.equals(viewer, target.viewer) && subject.equals(target.subject);
        }

        @Override
        public int hashCode() {
            return 31 * (viewer == null ? 0 : viewer.hashCode()) + subject.hashCode();
        }
    }

    private static final class Request {
        final long token;
        CompletableFuture<?> callback;

        Request(long token) {
            this.token = token;
        }

        void cancelCallback() {
            CompletableFuture<?> previous = callback;
            callback = null;
            if (previous != null) {
                previous.cancel(false);
            }
        }
    }

    private final int capacity;
    private final Map<Target, Request> active = new HashMap<>();
    private long sequence;

    public SkinRequestTracker(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    public synchronized long begin(UUID viewer, UUID subject) {
        Target target = new Target(viewer, subject);
        Request previous = active.get(target);
        if (previous == null && active.size() >= capacity) {
            throw new IllegalStateException("Too many active skin requests");
        }
        long token = ++sequence;
        active.put(target, new Request(token));
        if (previous != null) {
            previous.cancelCallback();
        }
        return token;
    }

    public synchronized boolean isCurrent(UUID viewer, UUID subject, long token) {
        Request request = active.get(new Target(viewer, subject));
        return request != null && request.token == token;
    }

    public synchronized void finish(UUID viewer, UUID subject, long token) {
        Target target = new Target(viewer, subject);
        Request request = active.get(target);
        if (request != null && request.token == token) {
            active.remove(target);
        }
    }

    public synchronized boolean cancel(UUID viewer, UUID subject) {
        Request request = active.remove(new Target(viewer, subject));
        if (request == null) return false;
        request.cancelCallback();
        return true;
    }

    public synchronized void forgetPlayer(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Request> removed = new ArrayList<>();
        Iterator<Map.Entry<Target, Request>> iterator = active.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Target, Request> entry = iterator.next();
            Target target = entry.getKey();
            if (player.equals(target.subject) || player.equals(target.viewer)) {
                removed.add(entry.getValue());
                iterator.remove();
            }
        }
        for (Request request : removed) {
            request.cancelCallback();
        }
    }

    public synchronized void attach(UUID viewer, UUID subject, long token,
                                    CompletableFuture<?> callback) {
        Objects.requireNonNull(callback, "callback");
        Target target = new Target(viewer, subject);
        Request request = active.get(target);
        if (request == null || request.token != token) {
            callback.cancel(false);
            return;
        }

        request.cancelCallback();
        if (active.get(target) != request) {
            callback.cancel(false);
            return;
        }
        request.callback = callback;
    }

    public synchronized int size() {
        return active.size();
    }

    public synchronized void clear() {
        List<Request> removed = new ArrayList<>(active.values());
        active.clear();
        for (Request request : removed) {
            request.cancelCallback();
        }
    }
}
