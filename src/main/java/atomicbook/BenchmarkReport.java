package atomicbook;

import java.util.List;
import java.util.Locale;

public record BenchmarkReport(BenchmarkConfig config, long elapsedNanos, long events,
                              long trades, long rejects, long finalState,
                              List<ReaderReport> readers, PublicationStats publication,
                              LatencyHistogram.Summary service,
                              LatencyHistogram.Summary scheduleToPublish) {
    public BenchmarkReport {
        readers = List.copyOf(readers);
        if (config == null || elapsedNanos <= 0 || events < 0 || trades < 0 || rejects < 0)
            throw new IllegalArgumentException("benchmark report");
    }

    public double eventsPerSecond() {
        return events * 1_000_000_000.0 / elapsedNanos;
    }

    public String render() {
        StringBuilder result = new StringBuilder();
        result.append("AtomicBook benchmark\n");
        result.append("java=").append(System.getProperty("java.version")).append('\n');
        result.append("os=").append(System.getProperty("os.name")).append('\n');
        result.append("processors=").append(Runtime.getRuntime().availableProcessors()).append('\n');
        result.append("config=").append(config).append('\n');
        result.append("events=").append(events).append(" trades=").append(trades)
                .append(" rejects=").append(rejects).append('\n');
        result.append("finalState=").append(Long.toUnsignedString(finalState, 16)).append('\n');
        result.append(String.format(Locale.ROOT, "events/s=%.2f%n", eventsPerSecond()));
        result.append("elapsedNanos=").append(elapsedNanos).append('\n');
        result.append("service(ns)=").append(service).append('\n');
        result.append("scheduleToPublish(ns)=").append(scheduleToPublish).append('\n');
        result.append("publication=").append(publication).append('\n');
        for (ReaderReport reader : readers) result.append(reader).append('\n');
        return result.toString();
    }
}
