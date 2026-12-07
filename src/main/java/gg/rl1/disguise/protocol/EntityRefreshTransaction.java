package gg.rl1.disguise.protocol;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EntityRefreshTransaction {
    @FunctionalInterface
    public interface Sender<T> {
        void send(T packet) throws InvocationTargetException;
    }

    public static <T> void execute(T destroy, T respawn, T recoverySpawn, T head,
                                   List<T> equipment, Sender<T> transport)
            throws InvocationTargetException {
        Objects.requireNonNull(destroy, "destroy");
        Objects.requireNonNull(respawn, "respawn");
        Objects.requireNonNull(recoverySpawn, "recoverySpawn");
        Objects.requireNonNull(head, "head");
        Objects.requireNonNull(equipment, "equipment");
        Objects.requireNonNull(transport, "transport");
        List<T> prepared = new ArrayList<>(equipment);
        for (T item : prepared) Objects.requireNonNull(item, "equipment packet");
        try {
            transport.send(destroy);
            transport.send(respawn);
            transport.send(head);
            for (T item : prepared) {
                transport.send(item);
            }
        } catch (InvocationTargetException | RuntimeException failure) {
            trySend(transport, destroy, failure);
            trySend(transport, recoverySpawn, failure);
            trySend(transport, head, failure);
            for (T item : prepared) {
                trySend(transport, item, failure);
            }
            throw failure;
        }
    }

    private static <T> void trySend(Sender<T> transport, T packet, Throwable original) {
        try {
            transport.send(packet);
        } catch (InvocationTargetException | RuntimeException error) {
            if (error != original) {
                original.addSuppressed(error);
            }
        }
    }

    @FunctionalInterface
    public interface WorldSender {
        boolean refresh() throws InvocationTargetException;
    }

    @FunctionalInterface
    public interface TabSender {
        void refresh() throws InvocationTargetException;
    }

    private final PacketRewriteBreaker gate;

    public EntityRefreshTransaction(PacketRewriteBreaker gate) {
        this.gate = Objects.requireNonNull(gate, "gate");
    }

    public boolean deliver(WorldSender world, TabSender tab) throws InvocationTargetException {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(tab, "tab");
        if (gate.isOpen()) {
            tab.refresh();
            return false;
        }

        boolean changed;
        try {
            changed = world.refresh();
        } catch (InvocationTargetException | RuntimeException failure) {
            if (gate.recordFailure()) {
                failure.addSuppressed(new EntityCircuitOpenedException());
            }
            try {
                tab.refresh();
            } catch (InvocationTargetException | RuntimeException fallbackFailure) {
                if (fallbackFailure != failure) {
                    failure.addSuppressed(fallbackFailure);
                }
            }
            throw failure;
        }

        if (changed) {
            gate.recordSuccess();
        } else {
            tab.refresh();
        }
        return changed;
    }

    public static final class EntityCircuitOpenedException extends RuntimeException {
        public EntityCircuitOpenedException() {
            super("Experimental entity refresh circuit opened");
        }
    }
}
