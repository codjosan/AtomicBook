package atomicbook;

/** Stable 64-bit non-cryptographic diagnostic hash, not a security boundary. */
public final class Digests {
    public static final long BASIS = 0xcbf29ce484222325L;
    private Digests() {}

    public static long add(long h, long value) {
        for (int i = 0; i < Long.BYTES; i++) {
            h ^= (value >>> (8 * i)) & 255L;
            h *= 0x100000001b3L;
        }
        return h;
    }

    public static long levels(long h, Side side, Level[] levels) {
        h = add(h, side.ordinal());
        h = add(h, levels.length);
        for (Level level : levels) {
            h = add(h, level.price());
            h = add(h, level.quantity());
            h = add(h, level.orderCount());
        }
        return h;
    }

    public static long orders(long h, java.util.List<RestingOrder> orders) {
        h = add(h, orders.size());
        for (RestingOrder order : orders) {
            h = add(h, order.id());
            h = add(h, order.side().ordinal());
            h = add(h, order.price());
            h = add(h, order.quantity());
            h = add(h, order.priority());
        }
        return h;
    }
}
