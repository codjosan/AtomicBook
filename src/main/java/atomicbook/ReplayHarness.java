package atomicbook;

/**
 * Last-session target. Pre-generate oracle independently; warm up and discard,
 * then reset engine and publisher. Start readers before writer. Supply fixed
 * scheduled timestamps, not previous completion timestamps. Propagate thread
 * errors, enforce deadlines and drain/account for every sequence per reader.
 */
public final class ReplayHarness {
    public BenchmarkReport run(BenchmarkConfig config) {
        throw new UnsupportedOperationException("benchmark replay, concurrency and profiling");
    }
}
