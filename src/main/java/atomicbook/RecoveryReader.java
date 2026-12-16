package atomicbook;

import java.util.function.Consumer;

/**
 * SESSION 3 target. Apply incrementals exactly once and in contiguous order.
 * A bounded window handles reorder; overflow or missing tail triggers recovery.
 * Snapshot install and buffered replay must preserve monotonic accepted sequence.
 */
public final class RecoveryReader {
    public enum Status { LIVE, RECOVERING }
    private final int id;
    private final MatchingEngine replica;
    private final int capacity;
    private final long retryTicks;
    private final Consumer<ProtocolMessage> outbound;
    private final CommitAudit audit;

    public RecoveryReader(int id, MatchingEngine replica, int capacity, long retryTicks,
                          Consumer<ProtocolMessage> outbound) {
        this(id, replica, capacity, retryTicks, outbound, CommitAudit.NONE);
    }

    public RecoveryReader(int id, MatchingEngine replica, int capacity, long retryTicks,
                          Consumer<ProtocolMessage> outbound, CommitAudit audit) {
        if (id < 0 || capacity < 1 || retryTicks < 1) throw new IllegalArgumentException();
        this.id = id;
        this.replica = java.util.Objects.requireNonNull(replica);
        this.capacity = capacity;
        this.retryTicks = retryTicks;
        this.outbound = java.util.Objects.requireNonNull(outbound);
        this.audit = java.util.Objects.requireNonNull(audit);
    }

    public void receive(ProtocolMessage message, long now) { throw pending(); }
    public void tick(long now) { throw pending(); }
    public Status status() { throw pending(); }
    public long sequence() { throw pending(); }
    public MarketState capture() { throw pending(); }
    public RecoveryStats stats() { throw pending(); }

    private UnsupportedOperationException pending() {
        return new UnsupportedOperationException("SESSION 3: loss/reorder and checkpoint recovery");
    }
}
