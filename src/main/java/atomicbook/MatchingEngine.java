package atomicbook;

/** Single writer. All commands must arrive in exact global sequence order. */
public interface MatchingEngine {
    Execution apply(Command command);
    BookImage image(int instrument);
    MarketState capture();
    void restore(MarketState state);
    long sequence();
    int instrumentCount();
    int depth();
}
