package atomicbook;

@FunctionalInterface
public interface PublicationHook {
    enum Step {
        BEFORE_INVALIDATE, AFTER_INVALIDATE, AFTER_HEADER,
        AFTER_BIDS, AFTER_ASKS, BEFORE_COMMIT, AFTER_COMMIT,
        READER_AFTER_VERSION, READER_AFTER_HEADER, READER_BEFORE_VERSION_RECHECK
    }

    void reach(Step step, long sequence);

    PublicationHook NONE = (step, sequence) -> {};
}
