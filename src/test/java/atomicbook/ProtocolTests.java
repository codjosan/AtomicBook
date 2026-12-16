package atomicbook;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

final class ProtocolTests {
    static void gapAndTail() {
        List<Command> commands = Fixtures.priceTime();
        List<MarketState> history = Fixtures.history(commands, 2, 4);
        List<ProtocolMessage> sent = new ArrayList<>();
        AtomicInteger auditCount = new AtomicInteger();
        RecoveryReader reader = new RecoveryReader(0, new ReferenceEngine(2, 4), 4, 3, sent::add,
                (kind, replica) -> {
                    Checks.equal(history.get((int) replica.sequence()), replica.capture(), "commit equals writer");
                    auditCount.incrementAndGet();
                });
        reader.receive(Fixtures.incremental(0, commands, 1, 2, 4), 1);
        Checks.equal(1L, reader.sequence(), "first incremental");
        reader.receive(Fixtures.incremental(0, commands, 3, 2, 4), 3);
        Checks.equal(1L, reader.sequence(), "gap cannot advance");
        reader.receive(Fixtures.incremental(0, commands, 3, 2, 4), 4);
        reader.tick(10);
        ProtocolMessage.Request request = sent.stream().filter(ProtocolMessage.Request.class::isInstance)
                .map(ProtocolMessage.Request.class::cast).reduce((a, b) -> b).orElseThrow();
        MarketState checkpoint = history.get(3);
        reader.receive(new ProtocolMessage.Snapshot(0, request.requestId(), checkpoint,
                checkpoint.checksum()), 11);
        Checks.equal(3L, reader.sequence(), "checkpoint recovery");
        reader.receive(Fixtures.incremental(0, commands, 4, 2, 4), 12);
        Checks.equal(4L, reader.sequence(), "live resumed");
        reader.receive(new ProtocolMessage.Watermark(0, 12), 13);
        reader.tick(20);
        ProtocolMessage.Request tail = sent.stream().filter(ProtocolMessage.Request.class::isInstance)
                .map(ProtocolMessage.Request.class::cast).reduce((a, b) -> b).orElseThrow();
        Checks.that(tail.lastApplied() == 4, "watermark exposes missing tail");
        MarketState end = history.get(12);
        reader.receive(new ProtocolMessage.Snapshot(0, tail.requestId(), end, end.checksum()), 21);
        Checks.equal(end, reader.capture(), "tail converges");
        Checks.that(auditCount.get() >= 4, "all commit types audited");
        Checks.that(reader.stats().gaps() > 0, "gap detected");
    }

    static void staleAndInvalid() {
        List<Command> commands = Fixtures.priceTime();
        List<MarketState> history = Fixtures.history(commands, 2, 4);
        List<ProtocolMessage> sent = new ArrayList<>();
        RecoveryReader reader = new RecoveryReader(0, new ReferenceEngine(2, 4), 2, 2, sent::add);
        reader.receive(Fixtures.incremental(0, commands, 1, 2, 4), 1);
        reader.receive(new ProtocolMessage.Watermark(0, 5), 2);
        reader.tick(6);
        ProtocolMessage.Request request = sent.stream().filter(ProtocolMessage.Request.class::isInstance)
                .map(ProtocolMessage.Request.class::cast).reduce((a, b) -> b).orElseThrow();
        MarketState correct = history.get(5);
        reader.receive(new ProtocolMessage.Snapshot(0, request.requestId(), correct,
                correct.checksum() ^ 1), 7);
        Checks.equal(1L, reader.sequence(), "corrupt snapshot cannot commit");
        reader.receive(new ProtocolMessage.Snapshot(0, request.requestId(), correct,
                correct.checksum()), 8);
        Checks.equal(5L, reader.sequence(), "valid snapshot");
        MarketState stale = history.get(3);
        reader.receive(new ProtocolMessage.Snapshot(0, request.requestId(), stale, stale.checksum()), 9);
        reader.receive(Fixtures.incremental(0, commands, 4, 2, 4), 10);
        Checks.equal(correct, reader.capture(), "no rollback on stale messages");
        Checks.that(reader.stats().invalidMessages() > 0, "invalid checksum counter");
    }

    static void outOfOrderAndOverflow() {
        List<Command> commands = Fixtures.priceTime();
        List<MarketState> history = Fixtures.history(commands, 2, 4);
        List<ProtocolMessage> sent = new ArrayList<>();
        RecoveryReader reader = new RecoveryReader(0, new ReferenceEngine(2, 4), 2, 2, sent::add,
                (kind, replica) -> Checks.equal(history.get((int) replica.sequence()), replica.capture(), "state audit"));
        long time = 10;
        for (int seq : new int[]{4, 6, 8, 7, 5, 3})
            reader.receive(Fixtures.incremental(0, commands, seq, 2, 4), time++);
        Checks.equal(0L, reader.sequence(), "noncontiguous data never applied");
        Checks.that(reader.stats().peakBuffered() <= 2, "bounded reorder buffer");
        Checks.that(reader.stats().bufferEvictions() > 0, "explicit buffer overflow");
        reader.tick(30);
        ProtocolMessage.Request request = sent.stream().filter(ProtocolMessage.Request.class::isInstance)
                .map(ProtocolMessage.Request.class::cast).reduce((a, b) -> b).orElseThrow();
        MarketState state = history.get(8);
        reader.receive(new ProtocolMessage.Snapshot(0, request.requestId(), state, state.checksum()), 31);
        Checks.equal(state, reader.capture(), "resync despite overflow");
    }

    static void seededFaults() {
        for (int readers : new int[]{1, 4, 8}) {
            List<Command> commands = Fixtures.commands(new Scenario(123, 4, 1200, 6, 1, 0, 0));
            List<MarketState> history = Fixtures.history(commands, 4, 6);
            LossyChannel channel = new LossyChannel(new ChannelConfig(991 + readers, 500, 750, 12, 2048));
            ProtocolWriter writer = new ProtocolWriter(new ReferenceEngine(4, 6), readers, channel::send);
            RecoveryReader[] replicas = new RecoveryReader[readers];
            long[] lastAudited = new long[readers];
            for (int id = 0; id < readers; id++) {
                int index = id;
                replicas[id] = new RecoveryReader(id, new ReferenceEngine(4, 6), 24, 5, channel::send,
                        (kind, replica) -> {
                            long seq = replica.sequence();
                            Checks.that(seq > lastAudited[index], "accepted sequence monotonic");
                            Checks.equal(history.get(Math.toIntExact(seq)), replica.capture(), "full-state oracle at " + seq);
                            lastAudited[index] = seq;
                        });
            }
            java.util.function.Consumer<ProtocolMessage> route = message -> {
                if (message instanceof ProtocolMessage.Request request) writer.receive(request);
                else replicas[message.reader()].receive(message, channel.clock());
            };
            for (Command command : commands) {
                channel.advance(command.sequence(), route);
                writer.apply(command);
                if (command.sequence() % 10 == 0) writer.heartbeat();
                for (RecoveryReader replica : replicas) replica.tick(channel.clock());
            }
            channel.reliablePhase();
            for (int tick = 1201; tick <= 1300; tick++) {
                channel.advance(tick, route);
                writer.heartbeat();
                for (RecoveryReader reader : replicas) reader.tick(tick);
            }
            channel.advance(1310, route);
            for (RecoveryReader replica : replicas) {
                Checks.equal(writer.capture(), replica.capture(), "final convergence");
                Checks.equal(RecoveryReader.Status.LIVE, replica.status(), "reader live");
                Checks.that(replica.stats().peakBuffered() <= 24, "buffer cap");
            }
            Checks.that(channel.stats().randomLoss() > 0, "loss exercised");
            Checks.that(channel.stats().duplicates() > 0, "duplicate exercised");
            Checks.that(channel.stats().reconciled(), "channel conservation");
        }
    }
    static void scaledSmoke() {
        ProtocolRun config = ProtocolRun.standard(5000, 4);
        ProtocolReport report = new ProtocolHarness().run(config);
        report.verify(config.readers());
        Checks.equal(config.scenario().events(), report.finalSequence(), "scaled sequence");
        ReferenceEngine reference = new ReferenceEngine(config.scenario().instruments(), config.scenario().depth());
        for (Command command : new Tape(config.scenario())) reference.apply(command);
        Checks.equal(reference.capture().checksum(), report.writerChecksum(), "independent terminal state");
        Checks.that(report.channel().randomLoss() > 0, "scaled audit must include loss");
        Checks.that(report.channel().duplicates() > 0, "scaled audit must include duplicates");
    }
}
