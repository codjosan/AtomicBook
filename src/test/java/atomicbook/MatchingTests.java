package atomicbook;

import java.util.List;

final class MatchingTests {
    static void fixture() {
        MatchingEngine engine = new IndexedMatchingEngine(2, 4);
        ReferenceEngine reference = new ReferenceEngine(2, 4);
        for (Command command : Fixtures.priceTime()) {
            Checks.equal(reference.apply(command), engine.apply(command), "execution " + command.sequence());
            Checks.equal(reference.capture(), engine.capture(), "state " + command.sequence());
        }
    }

    static void randomizedParity() {
        for (long seed : new long[]{1, 91, 20261216}) {
            Scenario scenario = new Scenario(seed, 8, 15_000, 10, 50, 0, 0);
            MatchingEngine candidate = new IndexedMatchingEngine(8, 10);
            ReferenceEngine reference = new ReferenceEngine(8, 10);
            for (Command command : new Tape(scenario)) {
                Execution expected = reference.apply(command);
                Execution actual = candidate.apply(command);
                Checks.equal(expected, actual, "execution seed=" + seed + " seq=" + command.sequence());
                if (command.sequence() % 257 == 0) {
                    Checks.equal(reference.capture(), candidate.capture(), "full state audit");
                    for (int instrument = 0; instrument < 8; instrument++)
                        Checks.equal(reference.image(instrument), candidate.image(instrument), "all instruments");
                }
            }
            Checks.equal(reference.capture(), candidate.capture(), "terminal state");
        }
    }

    static void replacePriority() {
        MatchingEngine engine = new IndexedMatchingEngine(1, 1);
        engine.apply(Command.add(1, 0, 1, Side.SELL, 100, 10));
        engine.apply(Command.add(2, 0, 2, Side.SELL, 100, 10));
        engine.apply(Command.replace(3, 0, 1, Side.SELL, 100, 9));
        Execution buy = engine.apply(Command.add(4, 0, 3, Side.BUY, 100, 11));
        Checks.equal(List.of(
                new Trade(4, 0, 2, 3, Side.BUY, 100, 10),
                new Trade(4, 0, 1, 3, Side.BUY, 100, 1)), buy.trades(), "replace loses FIFO");
        Checks.equal(new Level(100, 8, 1), engine.image(0).ask(0), "remaining level");
    }

    static void restore() {
        List<Command> commands = Fixtures.commands(new Scenario(8, 2, 1500, 2, 1, 0, 0));
        ReferenceEngine reference = new ReferenceEngine(2, 2);
        for (int i = 0; i < 500; i++) reference.apply(commands.get(i));
        MatchingEngine candidate = new IndexedMatchingEngine(2, 2);
        candidate.restore(reference.capture());
        for (int i = 500; i < commands.size(); i++)
            Checks.equal(reference.apply(commands.get(i)), candidate.apply(commands.get(i)),
                    "restored future matching " + i);
        Checks.equal(reference.capture(), candidate.capture(), "restored final orders");
    }

    static void invalidSequence() {
        MatchingEngine candidate = new IndexedMatchingEngine(1, 1);
        candidate.apply(Command.add(1, 0, 1, Side.BUY, 50, 1));
        MarketState before = candidate.capture();
        Checks.throwsType(IllegalArgumentException.class,
                () -> candidate.apply(Command.add(3, 0, 2, Side.BUY, 51, 1)), "gap rejected");
        Checks.throwsType(IllegalArgumentException.class,
                () -> candidate.apply(Command.cancel(1, 0, 1)), "duplicate global seq rejected");
        Checks.equal(before, candidate.capture(), "rejected sequence cannot mutate");
    }
}
