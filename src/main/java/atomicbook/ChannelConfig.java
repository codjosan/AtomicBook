package atomicbook;

public record ChannelConfig(long seed, int lossPerTenThousand,
                            int duplicatePerTenThousand, int maxDelay,
                            int capacity) {
    public ChannelConfig {
        if (lossPerTenThousand < 0 || lossPerTenThousand > 10_000 ||
                duplicatePerTenThousand < 0 || duplicatePerTenThousand > 10_000 ||
                maxDelay < 0 || capacity < 1) throw new IllegalArgumentException("channel config");
    }

    public static ChannelConfig unreliable(long seed) {
        return new ChannelConfig(seed, 180, 250, 15, 4096);
    }
}
