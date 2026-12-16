package atomicbook;

import java.util.List;

/** Entire market captured after global sequence, including orders needed for replay. */
public record MarketState(long sequence, List<FullBook> books) {
    public MarketState {
        if (sequence < 0) throw new IllegalArgumentException("sequence");
        books = List.copyOf(books);
        for (int i = 0; i < books.size(); i++) {
            if (books.get(i).instrument() != i) throw new IllegalArgumentException("book order");
            for (RestingOrder order : books.get(i).orders()) {
                if (order.priority() > sequence) throw new IllegalArgumentException("future order");
            }
        }
    }

    public long checksum() {
        long h = Digests.add(Digests.BASIS, sequence);
        h = Digests.add(h, books.size());
        for (FullBook book : books) h = Digests.add(h, book.checksum());
        return h;
    }
}
