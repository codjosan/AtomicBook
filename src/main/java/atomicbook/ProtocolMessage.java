package atomicbook;

/** In-process message model; no sockets and no real exchange dependency. */
public sealed interface ProtocolMessage permits ProtocolMessage.Incremental,
        ProtocolMessage.Snapshot, ProtocolMessage.Request, ProtocolMessage.Watermark {

    int reader();

    /** The image hash covers the affected instrument after applying this command. */
    record Incremental(int reader, Command command, long imageChecksum) implements ProtocolMessage {
        public Incremental {
            if (reader < 0 || command == null) throw new IllegalArgumentException();
        }
        public long sequence() { return command.sequence(); }
    }

    /** Full checkpoint at its actual global sequence, not the request sequence. */
    record Snapshot(int reader, long requestId, MarketState market,
                    long checksum) implements ProtocolMessage {
        public Snapshot {
            if (reader < 0 || requestId <= 0 || market == null) throw new IllegalArgumentException();
        }
    }

    record Request(int reader, long requestId, long lastApplied) implements ProtocolMessage {
        public Request {
            if (reader < 0 || requestId <= 0 || lastApplied < 0) throw new IllegalArgumentException();
        }
    }

    /** Exposes a lost tail even when no later incremental is delivered. */
    record Watermark(int reader, long sequence) implements ProtocolMessage {
        public Watermark {
            if (reader < 0 || sequence < 0) throw new IllegalArgumentException();
        }
    }
}
