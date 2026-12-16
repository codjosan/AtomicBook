package atomicbook;

/**
 * Implementation target: price-indexed levels, FIFO, order-id index.
 * Do not benchmark the deliberately simple oracle as the production engine.
 */
public final class IndexedMatchingEngine implements MatchingEngine {
    private final int instruments;
    private final int depth;

    public IndexedMatchingEngine(int instruments, int depth) {
        if (instruments <= 0 || depth <= 0) throw new IllegalArgumentException();
        this.instruments = instruments;
        this.depth = depth;
    }

    @Override public Execution apply(Command command) { throw pending(); }
    @Override public BookImage image(int instrument) { throw pending(); }
    @Override public MarketState capture() { throw pending(); }
    @Override public void restore(MarketState state) { throw pending(); }
    @Override public long sequence() { throw pending(); }
    @Override public int instrumentCount() { return instruments; }
    @Override public int depth() { return depth; }

    private UnsupportedOperationException pending() {
        return new UnsupportedOperationException("SESSION 1: indexed matching engine");
    }
}
