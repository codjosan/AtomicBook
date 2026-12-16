package atomicbook;

/** Bounded-memory latency histogram. Units are nanoseconds throughout. */
public final class LatencyHistogram {
    private final long highestTrackable;
    private final int significantDigits;

    public record Summary(long count, long overflow, long maximum, long p50,
                          long p90, long p99, long p999, long p9999) {}

    public LatencyHistogram(long highestTrackable, int significantDigits) {
        if (highestTrackable <= 0 || significantDigits < 1 || significantDigits > 3)
            throw new IllegalArgumentException("histogram parameters");
        this.highestTrackable = highestTrackable;
        this.significantDigits = significantDigits;
    }

    public void record(long nanos) { throw pending(); }

    /** For closed-loop diagnostic measurements only. Do not double-correct open-loop data. */
    public void recordCorrected(long nanos, long expectedIntervalNanos) { throw pending(); }

    public long percentile(double percentile) { throw pending(); }
    public Summary summary() { throw pending(); }
    public void merge(LatencyHistogram other) { throw pending(); }
    public int allocatedBuckets() { throw pending(); }

    private UnsupportedOperationException pending() {
        return new UnsupportedOperationException("latency histogram and coordinated omission correction");
    }
}
