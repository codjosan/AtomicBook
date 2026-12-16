package atomicbook;

/** Virtual submission schedule; the benchmark must not pace from completions. */
public record Scenario(long seed, int instruments, long events, int depth,
                       long intervalNanos, int burstSize, long burstPauseNanos) {
    public Scenario {
        if (instruments <= 0 || events <= 0 || depth <= 0 || intervalNanos <= 0 ||
                burstSize < 0 || burstPauseNanos < 0) throw new IllegalArgumentException("scenario");
    }

    public static Scenario steady(long seed, long events) {
        return new Scenario(seed, 32, events, 10, 2_000, 0, 0);
    }

    public static Scenario burst(long seed, long events) {
        return new Scenario(seed, 32, events, 10, 100, 2_000, 9_000_000);
    }

    public long intendedNanos(long sequence) {
        if (sequence <= 0 || sequence > events) throw new IllegalArgumentException("sequence");
        long index = sequence - 1;
        long base = Math.multiplyExact(index, intervalNanos);
        return burstSize == 0 ? base :
                Math.addExact(base, Math.multiplyExact(index / burstSize, burstPauseNanos));
    }
}
