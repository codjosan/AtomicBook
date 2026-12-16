package atomicbook;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Intentionally independent list-scan oracle. It is not a latency candidate.
 * A replacement always loses priority, including same-price size reductions.
 */
public final class ReferenceEngine implements MatchingEngine {
    private final List<List<RestingOrder>> books;
    private final int depth;
    private long sequence;

    public ReferenceEngine(int instruments, int depth) {
        if (instruments <= 0 || depth <= 0) throw new IllegalArgumentException();
        this.depth = depth;
        books = new ArrayList<>(instruments);
        for (int i = 0; i < instruments; i++) books.add(new ArrayList<>());
    }

    @Override public Execution apply(Command command) {
        if (command.sequence() != sequence + 1)
            throw new IllegalArgumentException("noncontiguous sequence: " + command.sequence());
        List<RestingOrder> book = books.get(command.instrument());
        int existing = indexOf(book, command.orderId());
        List<Trade> trades = new ArrayList<>();
        Execution.Status status;
        switch (command.kind()) {
            case ADD -> {
                if (existing >= 0) status = Execution.Status.DUPLICATE_ORDER;
                else {
                    match(book, command, trades);
                    status = Execution.Status.ACCEPTED;
                }
            }
            case CANCEL -> {
                if (existing < 0) status = Execution.Status.UNKNOWN_ORDER;
                else {
                    book.remove(existing);
                    status = Execution.Status.ACCEPTED;
                }
            }
            case REPLACE -> {
                if (existing < 0) status = Execution.Status.UNKNOWN_ORDER;
                else if (book.get(existing).side() != command.side())
                    status = Execution.Status.WRONG_SIDE;
                else {
                    book.remove(existing);
                    match(book, command, trades);
                    status = Execution.Status.ACCEPTED;
                }
            }
            default -> throw new AssertionError();
        }
        sequence = command.sequence();
        return new Execution(sequence, status, trades, image(command.instrument()));
    }

    private static int indexOf(List<RestingOrder> book, long id) {
        for (int i = 0; i < book.size(); i++) if (book.get(i).id() == id) return i;
        return -1;
    }

    private static int bestMaker(List<RestingOrder> book, Command incoming) {
        int best = -1;
        for (int i = 0; i < book.size(); i++) {
            RestingOrder candidate = book.get(i);
            if (candidate.side() == incoming.side() ||
                    !incoming.side().crosses(incoming.price(), candidate.price())) continue;
            if (best < 0) {
                best = i;
                continue;
            }
            RestingOrder current = book.get(best);
            int order = candidate.side().compare(candidate.price(), current.price());
            if (order < 0 || (order == 0 && candidate.priority() < current.priority()))
                best = i;
        }
        return best;
    }

    private static void match(List<RestingOrder> book, Command incoming, List<Trade> trades) {
        long remaining = incoming.quantity();
        while (remaining > 0) {
            int index = bestMaker(book, incoming);
            if (index < 0) break;
            RestingOrder maker = book.get(index);
            long executed = Math.min(remaining, maker.quantity());
            trades.add(new Trade(incoming.sequence(), incoming.instrument(), maker.id(),
                    incoming.orderId(), incoming.side(), maker.price(), executed));
            remaining -= executed;
            if (executed == maker.quantity()) book.remove(index);
            else book.set(index, maker.reduce(executed));
        }
        if (remaining > 0) book.add(new RestingOrder(incoming.orderId(), incoming.side(),
                incoming.price(), remaining, incoming.sequence()));
    }

    @Override public BookImage image(int instrument) {
        return new BookImage(sequence, instrument, aggregate(books.get(instrument), Side.BUY),
                aggregate(books.get(instrument), Side.SELL));
    }

    private Level[] aggregate(List<RestingOrder> book, Side side) {
        Comparator<Long> order = side == Side.BUY ? Comparator.reverseOrder() : Comparator.naturalOrder();
        Map<Long, long[]> grouped = new TreeMap<>(order);
        for (RestingOrder resting : book) {
            if (resting.side() != side) continue;
            long[] level = grouped.computeIfAbsent(resting.price(), p -> new long[2]);
            level[0] = Math.addExact(level[0], resting.quantity());
            level[1]++;
        }
        return grouped.entrySet().stream().limit(depth).map(entry ->
                new Level(entry.getKey(), entry.getValue()[0], Math.toIntExact(entry.getValue()[1])))
                .toArray(Level[]::new);
    }

    @Override public MarketState capture() {
        List<FullBook> state = new ArrayList<>();
        for (int i = 0; i < books.size(); i++) state.add(new FullBook(i, books.get(i)));
        return new MarketState(sequence, state);
    }

    @Override public void restore(MarketState state) {
        if (state.books().size() != books.size()) throw new IllegalArgumentException("instrument count");
        // Validate the complete replacement prior to mutation.
        for (FullBook full : state.books()) {
            long bestBid = 0, bestAsk = Long.MAX_VALUE;
            for (RestingOrder order : full.orders()) {
                if (order.side() == Side.BUY) bestBid = Math.max(bestBid, order.price());
                else bestAsk = Math.min(bestAsk, order.price());
            }
            if (bestBid >= bestAsk) throw new IllegalArgumentException("crossed recovery state");
        }
        for (int i = 0; i < books.size(); i++) {
            books.get(i).clear();
            books.get(i).addAll(state.books().get(i).orders());
        }
        sequence = state.sequence();
    }

    @Override public long sequence() { return sequence; }
    @Override public int instrumentCount() { return books.size(); }
    @Override public int depth() { return depth; }
}
