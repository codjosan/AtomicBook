package atomicbook;

/**
 * Writer publishes all global sequences (including command rejects) in order.
 * Registration is at sequence 1 before publication; no silent cursor movement.
 * Each reader session is owned by exactly one reader thread.
 */
public interface SnapshotPublisher extends AutoCloseable {
    Reader register();
    void publish(BookImage image);
    long lastPublished();
    PublicationStats stats();
    int capacity();
    int depth();

    interface Reader extends AutoCloseable {
        PollResult poll();
        long nextSequence();
        boolean disconnected();
        @Override void close();
    }

    @Override void close();
}
