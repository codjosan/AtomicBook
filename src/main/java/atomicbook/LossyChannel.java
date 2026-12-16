package atomicbook;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.SplittableRandom;
import java.util.function.Consumer;

/**
 * Deterministic virtual-time channel with bounded pending messages.
 * Loss and duplicate draws include recovery requests/replies; a reliable
 * phase may be enabled explicitly after a bounded fault phase.
 */
public final class LossyChannel {
    private record Flight(long due, long ordinal, ProtocolMessage message) {}

    private final ChannelConfig config;
    private final SplittableRandom random;
    private final PriorityQueue<Flight> flights = new PriorityQueue<>(
            Comparator.comparingLong(Flight::due).thenComparingLong(Flight::ordinal));
    private long clock;
    private long ordinal;
    private long attempted;
    private long enqueued;
    private long delivered;
    private long lost;
    private long overflowing;
    private long duplicates;
    private int peak;
    private boolean reliable;

    public LossyChannel(ChannelConfig config) {
        this.config = config;
        random = new SplittableRandom(config.seed());
    }

    public void send(ProtocolMessage message) {
        attempted++;
        boolean duplicate = !reliable && random.nextInt(10_000) < config.duplicatePerTenThousand();
        enqueue(message);
        if (duplicate) {
            duplicates++;
            enqueue(message);
        }
    }

    private void enqueue(ProtocolMessage message) {
        if (!reliable && random.nextInt(10_000) < config.lossPerTenThousand()) {
            lost++;
            return;
        }
        if (flights.size() == config.capacity()) {
            overflowing++;
            return;
        }
        int lag = reliable ? 0 : (int) random.nextLong((long) config.maxDelay() + 1);
        flights.add(new Flight(Math.addExact(clock, lag), ordinal++, message));
        enqueued++;
        peak = Math.max(peak, flights.size());
    }

    public void advance(long target, Consumer<ProtocolMessage> consumer) {
        if (target < clock) throw new IllegalArgumentException("time reversal");
        while (!flights.isEmpty() && flights.peek().due() <= target) {
            Flight flight = flights.remove();
            clock = flight.due();
            delivered++;
            consumer.accept(flight.message());
        }
        clock = target;
    }

    public void reliablePhase() { reliable = true; }
    public long clock() { return clock; }
    public ChannelStats stats() {
        return new ChannelStats(attempted, enqueued, delivered, lost, overflowing,
                duplicates, flights.size(), peak);
    }
}
