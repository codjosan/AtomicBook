package atomicbook;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.SplittableRandom;

/**
 * Seeded streaming workload, no 5M element allocation. Each instrument gets a
 * bounded reusable order-id namespace. Stale cancel/replaces are intentional.
 */
public final class Tape implements Iterable<Command> {
    private static final int ID_SPACE = 256;
    private final Scenario scenario;

    public Tape(Scenario scenario) {
        this.scenario = scenario;
    }

    @Override public Iterator<Command> iterator() {
        return new Iterator<>() {
            private final SplittableRandom random = new SplittableRandom(scenario.seed());
            private long next = 1;

            @Override public boolean hasNext() { return next <= scenario.events(); }

            @Override public Command next() {
                if (!hasNext()) throw new NoSuchElementException();
                long seq = next++;
                int instrument = random.nextInt(scenario.instruments());
                long id = 1 + random.nextInt(ID_SPACE);
                Side side = (id & 1) == 0 ? Side.BUY : Side.SELL;
                int action = random.nextInt(100);
                Command.Kind kind = action < 58 ? Command.Kind.ADD :
                        action < 82 ? Command.Kind.CANCEL : Command.Kind.REPLACE;
                long mid = 100_000L + 2500L * instrument;
                int offset = random.nextInt(1, 21);
                // Cross a fraction of the time to actually exercise matching.
                boolean aggressive = random.nextInt(100) < 24;
                long price = mid + (side == Side.BUY ?
                        (aggressive ? offset : -offset) : (aggressive ? -offset : offset));
                long qty = random.nextLong(1, 101);
                if (kind == Command.Kind.CANCEL) {
                    price = 0;
                    qty = 0;
                }
                return new Command(seq, scenario.intendedNanos(seq), instrument,
                        kind, id, side, price, qty);
            }
        };
    }

    public long digest() {
        long h = Digests.BASIS;
        for (Command c : this) {
            h = Digests.add(h, c.sequence());
            h = Digests.add(h, c.intendedNanos());
            h = Digests.add(h, c.instrument());
            h = Digests.add(h, c.kind().ordinal());
            h = Digests.add(h, c.orderId());
            h = Digests.add(h, c.side().ordinal());
            h = Digests.add(h, c.price());
            h = Digests.add(h, c.quantity());
        }
        return h;
    }
}
