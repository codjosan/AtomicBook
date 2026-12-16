package atomicbook;

/** Fixed-point prices and integral lots; no floating-point matching decisions. */
public record Command(long sequence, long intendedNanos, int instrument,
                      Kind kind, long orderId, Side side, long price, long quantity) {
    public enum Kind { ADD, CANCEL, REPLACE }

    public Command {
        if (sequence <= 0 || intendedNanos < 0 || instrument < 0 || orderId <= 0)
            throw new IllegalArgumentException("invalid command envelope");
        if (kind == null || side == null) throw new NullPointerException("kind/side");
        if (kind != Kind.CANCEL && (price <= 0 || quantity <= 0))
            throw new IllegalArgumentException("nonpositive price/quantity");
        if (kind == Kind.CANCEL && (price != 0 || quantity != 0))
            throw new IllegalArgumentException("cancel must carry zero price/quantity");
    }

    public static Command add(long seq, int instrument, long id, Side side, long price, long qty) {
        return new Command(seq, seq * 100, instrument, Kind.ADD, id, side, price, qty);
    }

    public static Command cancel(long seq, int instrument, long id) {
        return new Command(seq, seq * 100, instrument, Kind.CANCEL, id, Side.BUY, 0, 0);
    }

    public static Command replace(long seq, int instrument, long id, Side side, long price, long qty) {
        return new Command(seq, seq * 100, instrument, Kind.REPLACE, id, side, price, qty);
    }
}
