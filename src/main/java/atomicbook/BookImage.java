package atomicbook;

import java.util.Arrays;
import java.util.Objects;

/** Immutable top-depth image. Sequence is the global event that produced this view. */
public final class BookImage {
    private final long sequence;
    private final int instrument;
    private final Level[] bids;
    private final Level[] asks;
    private final long checksum;

    public BookImage(long sequence, int instrument, Level[] bids, Level[] asks) {
        if (sequence < 0 || instrument < 0) throw new IllegalArgumentException("invalid identity");
        this.sequence = sequence;
        this.instrument = instrument;
        this.bids = Objects.requireNonNull(bids).clone();
        this.asks = Objects.requireNonNull(asks).clone();
        checkSide(this.bids, Side.BUY);
        checkSide(this.asks, Side.SELL);
        if (bids.length > 0 && asks.length > 0 && bids[0].price() >= asks[0].price())
            throw new IllegalArgumentException("crossed book");
        checksum = calculate(sequence, instrument, this.bids, this.asks);
    }

    private static void checkSide(Level[] levels, Side side) {
        for (int i = 0; i < levels.length; i++) {
            Objects.requireNonNull(levels[i], "level");
            if (i > 0 && side.compare(levels[i - 1].price(), levels[i].price()) >= 0)
                throw new IllegalArgumentException("levels not strictly sorted");
        }
    }

    public static long calculate(long seq, int instrument, Level[] bids, Level[] asks) {
        long h = Digests.add(Digests.add(Digests.BASIS, seq), instrument);
        h = Digests.levels(h, Side.BUY, bids);
        return Digests.levels(h, Side.SELL, asks);
    }

    public long sequence() { return sequence; }
    public int instrument() { return instrument; }
    public int bidCount() { return bids.length; }
    public int askCount() { return asks.length; }
    public Level bid(int index) { return bids[index]; }
    public Level ask(int index) { return asks[index]; }
    public Level[] bids() { return bids.clone(); }
    public Level[] asks() { return asks.clone(); }
    public long checksum() { return checksum; }

    @Override public boolean equals(Object object) {
        return object instanceof BookImage other && sequence == other.sequence &&
                instrument == other.instrument && Arrays.equals(bids, other.bids) &&
                Arrays.equals(asks, other.asks);
    }

    @Override public int hashCode() {
        return Long.hashCode(checksum);
    }

    @Override public String toString() {
        return "BookImage[seq=" + sequence + ", instrument=" + instrument +
                ", bids=" + Arrays.toString(bids) + ", asks=" + Arrays.toString(asks) + "]";
    }
}
