package atomicbook;

final class ProfilerTests {
    static void histogram() {
        LatencyHistogram histogram = new LatencyHistogram(1_000_000_000L, 3);
        ExactLatencyOracle oracle = new ExactLatencyOracle();
        for (int i = 0; i < 10_000; i++) {
            long value = (long) i * i + 13;
            oracle.record(value);
            histogram.record(value);
        }
        Checks.equal(oracle.count(), histogram.summary().count(), "histogram count");
        for (double percentile : new double[]{0, 50, 90, 99, 99.9, 99.99, 100}) {
            long exact = oracle.percentile(percentile);
            long estimate = histogram.percentile(percentile);
            Checks.that(Math.abs(estimate - exact) <= Math.max(1, exact / 100),
                    "percentile within 1%: " + percentile + " exact=" + exact + " estimate=" + estimate);
        }
        Checks.that(histogram.allocatedBuckets() < 100_000, "bounded histogram storage");
    }

    static void correction() {
        LatencyHistogram histogram = new LatencyHistogram(1_000_000, 3);
        ExactLatencyOracle oracle = new ExactLatencyOracle();
        for (int i = 0; i < 9; i++) {
            histogram.recordCorrected(100, 100);
            oracle.corrected(100, 100);
        }
        histogram.recordCorrected(10_000, 100);
        oracle.corrected(10_000, 100);
        Checks.equal(109L, histogram.summary().count(), "corrected count");
        Checks.that(Math.abs(oracle.percentile(50) - histogram.percentile(50)) <= 50, "corrected median");
        Checks.that(Math.abs(oracle.percentile(99) - histogram.percentile(99)) <= 100, "corrected tail");
        Checks.that(histogram.percentile(50) > 100, "stall cannot hide from corrected median");
    }

    static void mergeAndOverflow() {
        LatencyHistogram first = new LatencyHistogram(1000, 3);
        LatencyHistogram second = new LatencyHistogram(1000, 3);
        first.record(10);
        second.record(20);
        second.record(1001);
        first.merge(second);
        Checks.equal(3L, first.summary().count(), "overflow included in count");
        Checks.equal(1L, first.summary().overflow(), "overflow explicit");
        Checks.equal(1001L, first.summary().maximum(), "actual observed maximum");
        Checks.throwsType(IllegalArgumentException.class, () -> first.record(-1), "negative sample");
        Checks.throwsType(IllegalArgumentException.class, () -> first.recordCorrected(1, 0), "zero interval");
    }

    static void smallMatrix() {
        for (int readers : new int[]{1, 4, 8}) {
            for (String traffic : new String[]{"steady", "burst"}) {
                BenchmarkConfig config = BenchmarkConfig.parse(new String[]{"--events=12000",
                        "--instruments=32", "--readers=" + readers, "--traffic=" + traffic,
                        "--slots=64", "--warmup=1000", "--paced=false"});
                BenchmarkReport report = new ReplayHarness().run(config);
                SequenceOracle oracle = SequenceOracle.build(config.scenario());
                Checks.equal(12000L, report.events(), "reported event count");
                Checks.equal(oracle.finalState(), report.finalState(), "final matching state");
                Checks.equal(oracle.trades(), report.trades(), "trade count");
                Checks.equal(oracle.rejects(), report.rejects(), "reject count");
                Checks.equal(readers, report.readers().size(), "reader count");
                Checks.equal(12000L, report.publication().published(), "published events");
                Checks.equal(12000L, report.service().count(), "all events service latency");
                Checks.equal(12000L, report.scheduleToPublish().count(), "all events arrival latency");
                for (ReaderReport reader : report.readers())
                    Checks.that(reader.accountsFor(12000), "reconcile delivered + skipped per reader");
            }
        }
    }
}
