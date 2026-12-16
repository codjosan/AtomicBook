package atomicbook;

import java.util.List;

/** Consumed sequence even when command is a deterministic reject or no-op. */
public record Execution(long sequence, Status status, List<Trade> trades, BookImage image) {
    public enum Status { ACCEPTED, UNKNOWN_ORDER, DUPLICATE_ORDER, WRONG_SIDE }

    public Execution {
        trades = List.copyOf(trades);
        if (sequence <= 0 || image.sequence() != sequence || status == null)
            throw new IllegalArgumentException("execution identity");
        for (Trade trade : trades) {
            if (trade.sequence() != sequence || trade.instrument() != image.instrument())
                throw new IllegalArgumentException("trade identity");
        }
    }
}
