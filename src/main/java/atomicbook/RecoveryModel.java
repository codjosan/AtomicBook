package atomicbook;

import java.util.List;
import java.util.Optional;

/**
 * Finite protocol abstraction, independent of Java threads.
 * Model bounded network queue, duplicate/loss/reorder, sequence-tagged
 * snapshots and buffered incrementals. Use state signatures that distinguish
 * payload identities as well as sequence values.
 */
public final class RecoveryModel implements StateModel<RecoveryModel.State> {
    public enum Variant { CORRECT, APPLY_OUT_OF_ORDER, ACCEPT_STALE_CHECKPOINT, APPLY_DUPLICATE }

    public record Packet(int sequence, boolean snapshot, int payload) {}

    public record State(int writerSequence, int replicaSequence, int replicaPayload,
                        int requests, boolean receiving, List<Packet> network,
                        List<Packet> buffer, int lastAccepted) {
        public State {
            network = List.copyOf(network);
            buffer = List.copyOf(buffer);
        }
    }

    private final Variant variant;
    private final int maxSequence;
    private final int maxPackets;

    public RecoveryModel(Variant variant, int maxSequence, int maxPackets) {
        if (maxSequence < 2 || maxPackets < 2) throw new IllegalArgumentException();
        this.variant = java.util.Objects.requireNonNull(variant);
        this.maxSequence = maxSequence;
        this.maxPackets = maxPackets;
    }

    @Override public State initial() {
        return new State(0, 0, 0, 0, true, List.of(), List.of(), 0);
    }

    @Override public List<Transition<State>> successors(State state) {
        throw new UnsupportedOperationException("recovery protocol transitions and mutants");
    }

    @Override public Optional<String> violation(State state) {
        throw new UnsupportedOperationException("monotonic accepted state and exact payload invariant");
    }
}
