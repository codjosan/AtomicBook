package atomicbook;

public enum Side {
    BUY, SELL;

    public Side opposite() {
        return this == BUY ? SELL : BUY;
    }

    public boolean crosses(long limit, long resting) {
        return this == BUY ? limit >= resting : limit <= resting;
    }

    public int compare(long first, long second) {
        return this == BUY ? Long.compare(second, first) : Long.compare(first, second);
    }
}
