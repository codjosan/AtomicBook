package atomicbook;

public record ReaderReport(int reader, long delivered, long skipped, long retries,
                           boolean disconnected, long lastSequence, long digest,
                           long corruptFrames, LatencyHistogram.Summary observationLatency) {
    public ReaderReport {
        if (reader < 0 || delivered < 0 || skipped < 0 || retries < 0 ||
                lastSequence < 0 || corruptFrames < 0) throw new IllegalArgumentException();
    }

    public boolean accountsFor(long offered) {
        return !disconnected && lastSequence == offered &&
                delivered + skipped == offered && corruptFrames == 0;
    }
}
