package atomicbook;

/**
 * Test hook invoked after each contiguous apply and checkpoint install,
 * before processing another message. Benchmark may disable it explicitly.
 */
@FunctionalInterface
public interface CommitAudit {
    enum Kind { INCREMENTAL, CHECKPOINT }

    void committed(Kind kind, MatchingEngine replica);

    CommitAudit NONE = (kind, replica) -> {};
}
