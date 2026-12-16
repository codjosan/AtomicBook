package atomicbook;

public record ChannelStats(long attempted, long enqueued, long delivered,
                           long randomLoss, long overflow, long duplicates,
                           int pending, int peakPending) {
    public boolean reconciled() {
        return attempted + duplicates == enqueued + randomLoss + overflow &&
                enqueued == delivered + pending;
    }
}
