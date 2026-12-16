package atomicbook;

/**
 * Precompute expected view checksums outside the measured interval. A full
 * acceptance run needs ~40MB for 5M checksums, not 5M full book images.
 * Sampled direct equality and full matching oracle are separate tests.
 */
public final class SequenceOracle {
    private final long[] checksums;
    private final int[] instruments;
    private final long finalState;
    private final long trades;
    private final long rejects;

    private SequenceOracle(long[] checksums, int[] instruments, long finalState, long trades, long rejects) {
        this.checksums = checksums;
        this.instruments = instruments;
        this.finalState = finalState;
        this.trades = trades;
        this.rejects = rejects;
    }

    public static SequenceOracle build(Scenario scenario) {
        int count = Math.toIntExact(scenario.events());
        long[] checksums = new long[Math.addExact(count, 1)];
        int[] instruments = new int[checksums.length];
        ReferenceEngine reference = new ReferenceEngine(scenario.instruments(), scenario.depth());
        long trades = 0;
        long rejects = 0;
        for (Command command : new Tape(scenario)) {
            Execution execution = reference.apply(command);
            int index = Math.toIntExact(command.sequence());
            checksums[index] = execution.image().checksum();
            instruments[index] = command.instrument();
            trades += execution.trades().size();
            if (execution.status() != Execution.Status.ACCEPTED) rejects++;
        }
        return new SequenceOracle(checksums, instruments, reference.capture().checksum(), trades, rejects);
    }

    public void verify(BookImage candidate) {
        int index = Math.toIntExact(candidate.sequence());
        if (index <= 0 || index >= checksums.length)
            throw new AssertionError("sequence outside oracle: " + candidate.sequence());
        if (candidate.instrument() != instruments[index] || candidate.checksum() != checksums[index])
            throw new AssertionError("incorrect image at sequence " + candidate.sequence());
    }

    public long finalState() { return finalState; }
    public long trades() { return trades; }
    public long rejects() { return rejects; }
    public int events() { return checksums.length - 1; }
}
