package atomicbook;

import java.util.Objects;
import java.util.function.Consumer;

/** Writer-side protocol adapter. Must never regenerate an old snapshot from current state. */
public final class ProtocolWriter {
    private final MatchingEngine engine;
    private final int readers;
    private final Consumer<ProtocolMessage> outbound;

    public ProtocolWriter(MatchingEngine engine, int readers, Consumer<ProtocolMessage> outbound) {
        if (readers <= 0) throw new IllegalArgumentException();
        this.engine = Objects.requireNonNull(engine);
        this.readers = readers;
        this.outbound = Objects.requireNonNull(outbound);
    }

    public Execution apply(Command command) {
        Execution result = engine.apply(command);
        for (int reader = 0; reader < readers; reader++)
            outbound.accept(new ProtocolMessage.Incremental(reader, command, result.image().checksum()));
        return result;
    }

    public void receive(ProtocolMessage.Request request) {
        if (request.reader() >= readers || request.lastApplied() > engine.sequence())
            throw new IllegalArgumentException("invalid recovery request");
        MarketState state = engine.capture();
        outbound.accept(new ProtocolMessage.Snapshot(request.reader(), request.requestId(),
                state, state.checksum()));
    }

    public void heartbeat() {
        for (int reader = 0; reader < readers; reader++)
            outbound.accept(new ProtocolMessage.Watermark(reader, engine.sequence()));
    }

    public long sequence() { return engine.sequence(); }
    public MarketState capture() { return engine.capture(); }
}
