package atomicbook;

import java.util.ArrayList;
import java.util.List;

final class Fixtures {
    private Fixtures() {}

    static BookImage image(long sequence) {
        return new BookImage(sequence, (int) (sequence % 4),
                new Level[]{new Level(100 + sequence, sequence + 2, 1)},
                new Level[]{new Level(200 + sequence, 2 * sequence + 3, 1)});
    }

    static List<Command> priceTime() {
        return List.of(
                Command.add(1, 0, 1, Side.SELL, 105, 5),
                Command.add(2, 0, 2, Side.SELL, 105, 7),
                Command.add(3, 0, 3, Side.SELL, 103, 4),
                Command.add(4, 0, 4, Side.BUY, 105, 10),
                Command.replace(5, 0, 2, Side.SELL, 104, 6),
                Command.add(6, 0, 5, Side.BUY, 104, 2),
                Command.cancel(7, 0, 5),
                Command.add(8, 1, 2, Side.BUY, 50, 8),
                Command.cancel(9, 0, 2),
                Command.add(10, 0, 6, Side.BUY, 100, 1),
                Command.add(11, 0, 6, Side.BUY, 100, 1),
                Command.replace(12, 0, 6, Side.SELL, 99, 1));
    }

    static List<MarketState> history(List<Command> commands, int instruments, int depth) {
        ReferenceEngine engine = new ReferenceEngine(instruments, depth);
        List<MarketState> states = new ArrayList<>();
        states.add(engine.capture());
        for (Command command : commands) {
            engine.apply(command);
            states.add(engine.capture());
        }
        return states;
    }

    static List<Command> commands(Scenario scenario) {
        List<Command> commands = new ArrayList<>();
        for (Command command : new Tape(scenario)) commands.add(command);
        return commands;
    }

    static ProtocolMessage.Incremental incremental(int reader, List<Command> commands, int seq,
                                                    int instruments, int depth) {
        ReferenceEngine reference = new ReferenceEngine(instruments, depth);
        Execution last = null;
        for (int i = 0; i < seq; i++) last = reference.apply(commands.get(i));
        return new ProtocolMessage.Incremental(reader, commands.get(seq - 1),
                java.util.Objects.requireNonNull(last).image().checksum());
    }
}
