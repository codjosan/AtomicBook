package atomicbook;

public record RestingOrder(long id, Side side, long price, long quantity, long priority) {
    public RestingOrder {
        if (id <= 0 || side == null || price <= 0 || quantity <= 0 || priority <= 0)
            throw new IllegalArgumentException("invalid resting order");
    }

    public RestingOrder reduce(long amount) {
        if (amount <= 0 || amount >= quantity) throw new IllegalArgumentException("invalid reduction");
        return new RestingOrder(id, side, price, quantity - amount, priority);
    }
}
