package atomicbook;

import java.util.Arrays;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        if (args.length == 0 || args[0].equals("help")) {
            System.out.println("java atomicbook.Main reference|benchmark|matrix|protocol|model");
            System.out.println("benchmark options: --events=5000000 --readers=1 --traffic=steady");
            return;
        }
        switch (args[0]) {
            case "reference" -> {
                long events = args.length > 1 ? Long.parseLong(args[1]) : 10_000;
                Scenario scenario = Scenario.steady(20261216L, events);
                SequenceOracle oracle = SequenceOracle.build(scenario);
                System.out.printf("reference events=%d trades=%d rejects=%d state=%016x%n",
                        events, oracle.trades(), oracle.rejects(), oracle.finalState());
            }
            case "benchmark" -> {
                BenchmarkConfig config = BenchmarkConfig.parse(Arrays.copyOfRange(args, 1, args.length));
                System.out.print(new ReplayHarness().run(config).render());
            }
            case "matrix" -> {
                long events = args.length > 1 ? Long.parseLong(args[1]) : 5_000_000;
                for (String traffic : new String[]{"steady", "burst"}) {
                    for (int readers : new int[]{1, 4, 8}) {
                        BenchmarkConfig config = BenchmarkConfig.parse(new String[]{"--events=" + events,
                                "--traffic=" + traffic, "--readers=" + readers, "--paced=true"});
                        System.out.print(new ReplayHarness().run(config).render());
                    }
                }
            }
            case "protocol" -> {
                long events = args.length > 1 ? Long.parseLong(args[1]) : 100_000;
                int readers = args.length > 2 ? Integer.parseInt(args[2]) : 8;
                ProtocolReport report = new ProtocolHarness().run(ProtocolRun.standard(events, readers));
                report.verify(readers);
                System.out.println(report);
            }
            case "model" -> {
                InterleavingExplorer explorer = new InterleavingExplorer();
                for (SlotModel.Variant variant : SlotModel.Variant.values())
                    System.out.println(variant + ": " + explorer.explore(new SlotModel(variant, 2), 40, 1_000_000));
                for (RecoveryModel.Variant variant : RecoveryModel.Variant.values())
                    System.out.println(variant + ": " + explorer.explore(new RecoveryModel(variant, 3, 3), 20, 1_000_000));
            }
            default -> throw new IllegalArgumentException("unknown command: " + args[0]);
        }
    }
}
