package atomicbook;

/**
 * Byte offsets of each fixed-size direct-memory slot, aligned to 64-byte
 * boundaries. Every numeric field is represented as a long for alignment.
 */
public final class SlotLayout {
    public static final int VERSION = 0;
    public static final int SEQUENCE = 8;
    public static final int INSTRUMENT = 16;
    public static final int BID_COUNT = 24;
    public static final int ASK_COUNT = 32;
    public static final int CHECKSUM = 40;
    public static final int HEADER_BYTES = 64;
    public static final int LEVEL_BYTES = 24;
    private final int depth;
    private final int stride;

    public SlotLayout(int depth) {
        if (depth <= 0) throw new IllegalArgumentException("depth");
        this.depth = depth;
        int size = Math.addExact(HEADER_BYTES, Math.multiplyExact(depth, 2 * LEVEL_BYTES));
        stride = Math.multiplyExact(Math.addExact(size, 63) / 64, 64);
    }

    public int depth() { return depth; }
    public int stride() { return stride; }

    public int bidOffset(int level) {
        check(level);
        return HEADER_BYTES + level * LEVEL_BYTES;
    }

    public int askOffset(int level) {
        check(level);
        return HEADER_BYTES + (depth + level) * LEVEL_BYTES;
    }

    private void check(int level) {
        if (level < 0 || level >= depth) throw new IndexOutOfBoundsException(level);
    }

    public int bytes(int capacity) {
        if (capacity < 2) throw new IllegalArgumentException("capacity >= 2");
        return Math.multiplyExact(capacity, stride);
    }

    public int slot(long sequence, int capacity) {
        if (sequence <= 0 || capacity < 2) throw new IllegalArgumentException();
        return Math.toIntExact((sequence - 1) % capacity) * stride;
    }
}
