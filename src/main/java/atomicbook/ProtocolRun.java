package atomicbook;

/** Dedicated deterministic recovery load; wall-clock latency is measured separately. */
public record ProtocolRun(Scenario scenario, int readers, ChannelConfig channel,
                          int reorderCapacity, long retryTicks, long drainTicks) {
    public ProtocolRun {
        if (scenario == null || readers < 1 || channel == null || reorderCapacity < 1 ||
                retryTicks < 1 || drainTicks < 1) throw new IllegalArgumentException();
    }

    public static ProtocolRun standard(long events, int readers) {
        Scenario scenario = new Scenario(20261216, 32, events, 10, 1, 0, 0);
        return new ProtocolRun(scenario, readers, ChannelConfig.unreliable(12), 64, 10, 500);
    }
}
