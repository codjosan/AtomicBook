package atomicbook;

import java.util.Comparator;
import java.util.List;

/** Recovery state contains order identities and priority, not just top-of-book. */
public record FullBook(int instrument, List<RestingOrder> orders) {
    public FullBook {
        if (instrument < 0) throw new IllegalArgumentException("instrument");
        orders = List.copyOf(orders);
        java.util.HashSet<Long> identifiers = new java.util.HashSet<>();
        for (RestingOrder order : orders) {
            if (!identifiers.add(order.id())) throw new IllegalArgumentException("duplicate order");
        }
        orders = orders.stream().sorted(Comparator.comparingLong(RestingOrder::id)).toList();
    }

    public long checksum() {
        return Digests.orders(Digests.add(Digests.BASIS, instrument), orders);
    }
}
