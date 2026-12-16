package atomicbook;

/**
 * SESSION 2 target. Implement a bounded, direct-memory publication ring.
 * No shared-monitor or lock acquisition in reader.poll or writer.publish.
 * A reader must copy to an immutable frame or equivalent lifetime-safe view.
 *
 * Warning: acquire/release on the final version alone does not establish
 * all required ordering around payload reads and slot reuse. Document the
 * actual Java memory-model argument and test both sides of the version check.
 */
public final class VersionedPublisher implements SnapshotPublisher {
    private final int capacity;
    private final SlotLayout layout;
    private final DirectSlots slots;
    private final PublicationPolicy policy;
    private final PublicationHook hook;

    public VersionedPublisher(int capacity, int depth, PublicationPolicy policy,
                              PublicationHook hook) {
        this.capacity = capacity;
        layout = new SlotLayout(depth);
        slots = new DirectSlots(layout.bytes(capacity));
        this.policy = java.util.Objects.requireNonNull(policy);
        this.hook = java.util.Objects.requireNonNull(hook);
    }

    @Override public Reader register() { throw pending(); }
    @Override public void publish(BookImage image) { throw pending(); }
    @Override public long lastPublished() { throw pending(); }
    @Override public PublicationStats stats() { throw pending(); }
    @Override public int capacity() { return capacity; }
    @Override public int depth() { return layout.depth(); }
    @Override public void close() { /* implement lifecycle and ownership semantics */ }

    private UnsupportedOperationException pending() {
        return new UnsupportedOperationException("SESSION 2: off-heap versioned publication");
    }
}
