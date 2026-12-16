package atomicbook;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Low-level storage only. The solver must choose ordering and validate slot versions. */
public final class DirectSlots {
    private static final VarHandle LONGS =
            MethodHandles.byteBufferViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private final ByteBuffer memory;

    public DirectSlots(int bytes) {
        if (bytes <= 0 || bytes % 8 != 0) throw new IllegalArgumentException("bytes");
        // Extra space permits selecting a cache-line-aligned view.
        ByteBuffer raw = ByteBuffer.allocateDirect(Math.addExact(bytes, 63));
        raw.position((64 - raw.alignmentOffset(0, 64)) % 64);
        raw.limit(raw.position() + bytes);
        memory = raw.slice().order(ByteOrder.LITTLE_ENDIAN);
    }

    public int bytes() { return memory.capacity(); }

    public long plain(int byteOffset) {
        return (long) LONGS.get(memory, byteOffset);
    }

    public void plain(int byteOffset, long value) {
        LONGS.set(memory, byteOffset, value);
    }

    public long acquire(int byteOffset) {
        return (long) LONGS.getAcquire(memory, byteOffset);
    }

    public void release(int byteOffset, long value) {
        LONGS.setRelease(memory, byteOffset, value);
    }

    public long volatileRead(int byteOffset) {
        return (long) LONGS.getVolatile(memory, byteOffset);
    }

    public void volatileWrite(int byteOffset, long value) {
        LONGS.setVolatile(memory, byteOffset, value);
    }

    public void writeLevel(int offset, Level level) {
        plain(offset, level.price());
        plain(offset + 8, level.quantity());
        plain(offset + 16, level.orderCount());
    }

    public Level readLevel(int offset) {
        return new Level(plain(offset), plain(offset + 8), Math.toIntExact(plain(offset + 16)));
    }
}
