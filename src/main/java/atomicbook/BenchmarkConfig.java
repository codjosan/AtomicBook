package atomicbook;

import java.util.LinkedHashMap;
import java.util.Map;

public record BenchmarkConfig(Scenario scenario, int readers, int slots,
                              PublicationPolicy policy, long warmupEvents, boolean paced,
                              int stalledReader, long stallEvery, long stallNanos) {
    public BenchmarkConfig {
        if (scenario == null || readers < 1 || slots < 2 || policy == null || warmupEvents < 0 ||
                stalledReader >= readers || stalledReader < -1 || stallEvery < 0 || stallNanos < 0)
            throw new IllegalArgumentException("benchmark config");
    }

    public static BenchmarkConfig parse(String[] args) {
        Map<String, String> options = new LinkedHashMap<>();
        for (String arg : args) {
            if (!arg.startsWith("--") || !arg.contains("="))
                throw new IllegalArgumentException("expected --key=value: " + arg);
            String[] parts = arg.substring(2).split("=", 2);
            if (options.put(parts[0], parts[1]) != null)
                throw new IllegalArgumentException("duplicate option " + parts[0]);
        }
        long seed = Long.parseLong(take(options, "seed", "20261216"));
        long events = Long.parseLong(take(options, "events", "5000000"));
        int instruments = Integer.parseInt(take(options, "instruments", "32"));
        int depth = Integer.parseInt(take(options, "depth", "10"));
        String shape = take(options, "traffic", "steady");
        Scenario base = switch (shape) {
            case "steady" -> Scenario.steady(seed, events);
            case "burst" -> Scenario.burst(seed, events);
            default -> throw new IllegalArgumentException("traffic");
        };
        Scenario scenario = new Scenario(seed, instruments, events, depth,
                base.intervalNanos(), base.burstSize(), base.burstPauseNanos());
        int readers = Integer.parseInt(take(options, "readers", "1"));
        int slots = Integer.parseInt(take(options, "slots", "1024"));
        PublicationPolicy policy = PublicationPolicy.valueOf(take(options, "policy", "CONFLATE"));
        long warmup = Long.parseLong(take(options, "warmup", "200000"));
        boolean paced = parseBoolean(take(options, "paced", "true"));
        int stalled = Integer.parseInt(take(options, "stall-reader", "-1"));
        long every = Long.parseLong(take(options, "stall-every", "10000"));
        long nanos = Long.parseLong(take(options, "stall-nanos", "2000000"));
        if (!options.isEmpty()) throw new IllegalArgumentException("unknown options " + options.keySet());
        return new BenchmarkConfig(scenario, readers, slots, policy, warmup, paced, stalled, every, nanos);
    }

    private static boolean parseBoolean(String value) {
        if (!value.equals("true") && !value.equals("false"))
            throw new IllegalArgumentException("boolean: " + value);
        return Boolean.parseBoolean(value);
    }

    private static String take(Map<String, String> options, String key, String fallback) {
        String found = options.remove(key);
        return found == null ? fallback : found;
    }
}
