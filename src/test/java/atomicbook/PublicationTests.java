package atomicbook;

import java.time.Duration;
import java.util.concurrent.FutureTask;

final class PublicationTests {
    private static void verify(PollResult result) {
        if (result.status() == PollResult.Status.FRAME)
            Checks.equal(Fixtures.image(result.image().sequence()), result.image(), "exact published payload");
    }

    private static PollResult frame(SnapshotPublisher.Reader reader) {
        for (int i = 0; i < 10_000; i++) {
            PollResult current = reader.poll();
            if (current.status() == PollResult.Status.FRAME) {
                verify(current);
                return current;
            }
            if (current.status() == PollResult.Status.DISCONNECTED)
                throw new AssertionError("unexpected disconnect");
            Thread.onSpinWait();
        }
        throw new AssertionError("no committed frame");
    }

    static void noLoss() {
        try (SnapshotPublisher publisher = new VersionedPublisher(4, 2, PublicationPolicy.CONFLATE,
                PublicationHook.NONE);
             SnapshotPublisher.Reader a = publisher.register();
             SnapshotPublisher.Reader b = publisher.register()) {
            Checks.equal(PollResult.Status.EMPTY, a.poll().status(), "before first publication");
            for (long seq = 1; seq <= 30; seq++) {
                publisher.publish(Fixtures.image(seq));
                Checks.equal(seq, frame(a).image().sequence(), "reader A exact sequence");
                Checks.equal(seq, frame(b).image().sequence(), "reader B exact sequence");
            }
            Checks.equal(30L, publisher.lastPublished(), "commit watermark");
            Checks.equal(60L, publisher.stats().delivered(), "two readers");
            Checks.equal(0L, publisher.stats().skipped(), "no loss");
        }
    }

    static void overrun() {
        try (SnapshotPublisher publisher = new VersionedPublisher(4, 1,
                PublicationPolicy.CONFLATE, PublicationHook.NONE);
             SnapshotPublisher.Reader slow = publisher.register();
             SnapshotPublisher.Reader fast = publisher.register()) {
            for (int seq = 1; seq <= 19; seq++) {
                publisher.publish(Fixtures.image(seq));
                Checks.equal(seq, frame(fast).image().sequence(), "fast not blocked by slow");
            }
            PollResult first = frame(slow);
            Checks.equal(16L, first.image().sequence(), "oldest retained sequence");
            Checks.equal(15L, first.skipped(), "exact conflation accounting");
            for (int seq = 17; seq <= 19; seq++)
                Checks.equal(seq, frame(slow).image().sequence(), "slow drains retained data");
            Checks.equal(15L, publisher.stats().skipped(), "aggregate skip");
            Checks.equal(19L, publisher.lastPublished(), "writer no backpressure");
            Checks.that(publisher.stats().allocatedBytes() <= new SlotLayout(1).bytes(4) + 64L,
                    "fixed off-heap allocation");
        }
    }

    static void disconnect() {
        try (SnapshotPublisher publisher = new VersionedPublisher(2, 1,
                PublicationPolicy.DISCONNECT, PublicationHook.NONE);
             SnapshotPublisher.Reader slow = publisher.register()) {
            for (int seq = 1; seq <= 3; seq++) publisher.publish(Fixtures.image(seq));
            PollResult result = slow.poll();
            Checks.equal(PollResult.Status.DISCONNECTED, result.status(), "overrun disconnect");
            Checks.that(slow.disconnected(), "terminal disconnect");
            Checks.equal(PollResult.Status.DISCONNECTED, slow.poll().status(), "cannot silently reconnect");
            Checks.equal(1L, publisher.stats().disconnects(), "single disconnect accounting");
        }
    }

    static void writerStall() {
        Gate gate = new Gate(PublicationHook.Step.AFTER_HEADER, 3, Duration.ofSeconds(3));
        try (SnapshotPublisher publisher = new VersionedPublisher(2, 1, PublicationPolicy.CONFLATE, gate);
             SnapshotPublisher.Reader reader = publisher.register()) {
            FutureTask<Void> writer = Checks.start(() -> {
                publisher.publish(Fixtures.image(1));
                publisher.publish(Fixtures.image(2));
                publisher.publish(Fixtures.image(3));
                return null;
            }, "stalled-writer");
            try {
                gate.awaitEntered();
                FutureTask<PollResult> poll = Checks.start(reader::poll, "nonblocking-reader");
                PollResult result = poll.get(1, java.util.concurrent.TimeUnit.SECONDS);
                verify(result);
                Checks.that(result.image() == null || result.image().sequence() < 3, "uncommitted frame forbidden");
            } catch (Exception ex) {
                throw new AssertionError("reader blocked behind writer", ex);
            } finally {
                gate.open();
            }
            Checks.await(writer);
            // Reader ownership is no longer transferred; the concurrent poll above examined the stalled window.
        }
    }

    static void readerStall() {
        Gate gate = new Gate(PublicationHook.Step.READER_AFTER_VERSION, 1, Duration.ofSeconds(3));
        try (SnapshotPublisher publisher = new VersionedPublisher(2, 1, PublicationPolicy.CONFLATE, gate);
             SnapshotPublisher.Reader reader = publisher.register()) {
            publisher.publish(Fixtures.image(1));
            FutureTask<PollResult> poll = Checks.start(reader::poll, "stalled-reader");
            try {
                gate.awaitEntered();
                for (int seq = 2; seq <= 10; seq++) publisher.publish(Fixtures.image(seq));
                Checks.equal(10L, publisher.lastPublished(), "writer ignores stalled reader");
            } finally {
                gate.open();
            }
            verify(Checks.await(poll));
        }
    }

    static void immutableRetained() {
        try (SnapshotPublisher publisher = new VersionedPublisher(2, 1,
                PublicationPolicy.CONFLATE, PublicationHook.NONE);
             SnapshotPublisher.Reader reader = publisher.register()) {
            publisher.publish(Fixtures.image(1));
            BookImage hold = frame(reader).image();
            for (int seq = 2; seq <= 15; seq++) publisher.publish(Fixtures.image(seq));
            Checks.equal(Fixtures.image(1), hold, "retained image cannot alias reused memory");
        }
    }
}
