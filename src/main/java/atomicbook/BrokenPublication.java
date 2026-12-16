package atomicbook;

/**
 * Negative control, not a candidate. A header change precedes overwriting its
 * payload. Deterministic hooks make the torn read reproducible without sleeps.
 */
public final class BrokenPublication {
    private volatile long sequence;
    private volatile int instrument;
    private volatile Level bid;
    private volatile Level ask;
    private volatile long checksum;
    private final PublicationHook hook;

    public record Raw(long sequence, int instrument, Level bid, Level ask, long checksum) {
        public boolean intact() {
            if (bid == null || ask == null) return false;
            try {
                return BookImage.calculate(sequence, instrument,
                        new Level[]{bid}, new Level[]{ask}) == checksum;
            } catch (RuntimeException invalid) {
                return false;
            }
        }
    }

    public BrokenPublication(PublicationHook hook) {
        this.hook = hook;
    }

    public void publish(BookImage image) {
        if (image.bidCount() != 1 || image.askCount() != 1)
            throw new IllegalArgumentException("negative control expects one level each");
        sequence = image.sequence();
        instrument = image.instrument();
        checksum = image.checksum();
        hook.reach(PublicationHook.Step.AFTER_HEADER, sequence);
        bid = image.bid(0);
        hook.reach(PublicationHook.Step.AFTER_BIDS, sequence);
        ask = image.ask(0);
    }

    public Raw read() {
        return new Raw(sequence, instrument, bid, ask, checksum);
    }
}
