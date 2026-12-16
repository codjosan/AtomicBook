package atomicbook;

public record Level(long price, long quantity, int orderCount) {
    public Level {
        if (price <= 0 || quantity <= 0 || orderCount <= 0 || quantity < orderCount)
            throw new IllegalArgumentException("invalid level");
    }
}
