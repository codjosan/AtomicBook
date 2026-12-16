package atomicbook;

public record Trade(long sequence, int instrument, long makerId, long takerId,
                    Side takerSide, long price, long quantity) {
    public Trade {
        if (sequence <= 0 || instrument < 0 || makerId <= 0 || takerId <= 0 ||
                makerId == takerId || price <= 0 || quantity <= 0 || takerSide == null)
            throw new IllegalArgumentException("invalid trade");
    }
}
