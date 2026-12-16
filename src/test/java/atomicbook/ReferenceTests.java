package atomicbook;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.FutureTask;

final class ReferenceTests {
    static void priceTime() {
        ReferenceEngine engine = new ReferenceEngine(2, 4);
        List<Command> commands = Fixtures.priceTime();
        Execution execution = null;
        for (int index = 0; index < 4; index++) execution = engine.apply(commands.get(index));
        Checks.equal(List.of(
                new Trade(4, 0, 3, 4, Side.BUY, 103, 4),
                new Trade(4, 0, 1, 4, Side.BUY, 105, 5),
                new Trade(4, 0, 2, 4, Side.BUY, 105, 1)),
                execution.trades(), "best price then FIFO");
        Checks.equal(new Level(105, 6, 1), engine.image(0).ask(0), "partial maker residual");
        engine.apply(commands.get(4));
        Checks.equal(new Level(104, 6, 1), engine.image(0).ask(0), "replace");
        engine.apply(commands.get(5));
        Checks.equal(new Level(104, 4, 1), engine.image(0).ask(0), "remaining after crossing");
        Checks.equal(Execution.Status.UNKNOWN_ORDER, engine.apply(commands.get(6)).status(), "filled taker cancel");
        engine.apply(commands.get(7));
        Checks.equal(new Level(50, 8, 1), engine.image(1).bid(0), "instrument isolation");
        engine.apply(commands.get(8));
        engine.apply(commands.get(9));
        Checks.equal(Execution.Status.DUPLICATE_ORDER, engine.apply(commands.get(10)).status(), "duplicate id");
        Checks.equal(Execution.Status.WRONG_SIDE, engine.apply(commands.get(11)).status(), "wrong side replace");
        Checks.equal(12L, engine.sequence(), "rejections consume sequence");
    }

    static void restore() {
        List<Command> commands = Fixtures.priceTime();
        ReferenceEngine original = new ReferenceEngine(2, 4);
        for (int i = 0; i < 3; i++) original.apply(commands.get(i));
        MarketState checkpoint = original.capture();
        ReferenceEngine replica = new ReferenceEngine(2, 4);
        replica.restore(checkpoint);
        for (int i = 3; i < commands.size(); i++) {
            Checks.equal(original.apply(commands.get(i)), replica.apply(commands.get(i)), "post recovery trade parity");
            Checks.equal(original.capture(), replica.capture(), "full state parity");
        }
    }

    static void imageImmutability() {
        Level[] bids = {new Level(99, 10, 1)};
        Level[] asks = {new Level(101, 20, 2)};
        BookImage image = new BookImage(5, 0, bids, asks);
        bids[0] = new Level(98, 30, 3);
        image.asks()[0] = new Level(102, 40, 4);
        Checks.equal(new Level(99, 10, 1), image.bid(0), "constructor copy");
        Checks.equal(new Level(101, 20, 2), image.ask(0), "getter copy");
        Checks.throwsType(IllegalArgumentException.class,
                () -> new BookImage(1, 0, new Level[]{new Level(100, 1, 1)},
                        new Level[]{new Level(99, 1, 1)}), "crossed image");
    }

    static void tape() {
        Scenario first = Scenario.steady(19, 30_000);
        Tape one = new Tape(first);
        Checks.equal(one.digest(), new Tape(first).digest(), "seed determinism");
        Checks.that(one.digest() != new Tape(Scenario.steady(20, 30_000)).digest(), "seed matters");
        long last = 0;
        boolean[] instruments = new boolean[32];
        long[] kinds = new long[Command.Kind.values().length];
        for (Command command : one) {
            Checks.equal(++last, command.sequence(), "contiguous tape");
            instruments[command.instrument()] = true;
            kinds[command.kind().ordinal()]++;
        }
        Checks.equal(first.events(), last, "event count");
        for (boolean seen : instruments) Checks.that(seen, "every instrument covered");
        for (long count : kinds) Checks.that(count > 0, "all command kinds covered");
        Scenario burst = Scenario.burst(19, 5000);
        Checks.that(burst.intendedNanos(2001) - burst.intendedNanos(2000) > 1_000_000, "burst pause");
        Checks.equal(100L, burst.intendedNanos(2000) - burst.intendedNanos(1999), "burst intra arrivals");
    }

    static void deterministicTear() {
        Gate gate = new Gate(PublicationHook.Step.AFTER_HEADER, 2, Duration.ofSeconds(3));
        BrokenPublication broken = new BrokenPublication(gate);
        broken.publish(Fixtures.image(1));
        Checks.that(broken.read().intact(), "initial image intact");
        FutureTask<Void> writer = Checks.start(() -> {
            broken.publish(Fixtures.image(2));
            return null;
        }, "broken-writer");
        try {
            gate.awaitEntered();
            Checks.that(!broken.read().intact(), "negative control must detect torn read");
        } finally {
            gate.open();
        }
        Checks.await(writer);
        Checks.that(broken.read().intact(), "final image intact");
    }

    static void directStorage() {
        SlotLayout layout = new SlotLayout(7);
        DirectSlots storage = new DirectSlots(layout.bytes(5));
        Checks.equal(0L, layout.slot(6, 5), "slot wrap");
        int offset = layout.slot(3, 5);
        storage.writeLevel(offset + layout.bidOffset(4), new Level(10, 11, 2));
        storage.release(offset + SlotLayout.VERSION, 42);
        Checks.equal(42L, storage.acquire(offset + SlotLayout.VERSION), "release/acquire API");
        Checks.equal(new Level(10, 11, 2), storage.readLevel(offset + layout.bidOffset(4)), "level layout");
        Checks.equal(0L, storage.plain(layout.slot(2, 5) + SlotLayout.VERSION), "slot isolation");
    }

    static void referenceChecksums() {
        Scenario scenario = new Scenario(41, 4, 5000, 4, 10, 0, 0);
        SequenceOracle oracle = SequenceOracle.build(scenario);
        SequenceOracle again = SequenceOracle.build(scenario);
        Checks.equal(oracle.finalState(), again.finalState(), "reference deterministic");
        Checks.that(oracle.trades() > 0 && oracle.rejects() > 0, "nontrivial tape");
        ReferenceEngine engine = new ReferenceEngine(4, 4);
        for (Command command : new Tape(scenario)) oracle.verify(engine.apply(command).image());
        Checks.equal(oracle.finalState(), engine.capture().checksum(), "terminal checksum");
        Checks.throwsType(AssertionError.class, () -> oracle.verify(Fixtures.image(1)), "bad checksum");
    }

    static void channel() {
        LossyChannel channel = new LossyChannel(new ChannelConfig(10, 0, 10_000, 8, 4));
        java.util.ArrayList<ProtocolMessage> received = new java.util.ArrayList<>();
        for (int i = 1; i <= 3; i++) channel.send(new ProtocolMessage.Watermark(0, i));
        Checks.equal(4L, channel.stats().pending(), "bounded queue");
        channel.advance(10, received::add);
        Checks.equal(4L, received.size(), "delivered messages");
        Checks.equal(2L, channel.stats().overflow(), "overflow accounting");
        Checks.equal(3L, channel.stats().duplicates(), "duplicate accounting");
        Checks.that(channel.stats().reconciled(), "channel conservation");
        LossyChannel drop = new LossyChannel(new ChannelConfig(11, 10_000, 0, 0, 2));
        drop.send(new ProtocolMessage.Watermark(0, 1));
        Checks.equal(1L, drop.stats().randomLoss(), "deterministic loss");
        drop.reliablePhase();
        drop.send(new ProtocolMessage.Watermark(0, 2));
        drop.advance(0, received::add);
        Checks.equal(new ProtocolMessage.Watermark(0, 2), received.get(received.size() - 1),
                "recoverable reliable phase");
    }

    static void latencyOracle() {
        ExactLatencyOracle oracle = new ExactLatencyOracle();
        oracle.corrected(100, 10);
        Checks.equal(10L, oracle.count(), "synthetic omitted samples");
        Checks.equal(50L, oracle.percentile(50), "nearest rank median");
        Checks.equal(100L, oracle.percentile(99.9), "tail");
    }
}
