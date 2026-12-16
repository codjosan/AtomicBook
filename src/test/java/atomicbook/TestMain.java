package atomicbook;

import java.util.ArrayList;
import java.util.List;

/** Offline test runner. Fails on every thrown assertion or unfinished target. */
public final class TestMain {
    private record Test(String stage, String name, Runnable action) {}

    public static void main(String[] args) {
        String selected = args.length == 0 ? "baseline" : args[0];
        List<Test> tests = new ArrayList<>();
        tests.add(new Test("baseline", "price-time", ReferenceTests::priceTime));
        tests.add(new Test("baseline", "restore", ReferenceTests::restore));
        tests.add(new Test("baseline", "image ownership", ReferenceTests::imageImmutability));
        tests.add(new Test("baseline", "seeded tape", ReferenceTests::tape));
        tests.add(new Test("baseline", "negative torn-read control", ReferenceTests::deterministicTear));
        tests.add(new Test("baseline", "direct memory layout", ReferenceTests::directStorage));
        tests.add(new Test("baseline", "reference checksum oracle", ReferenceTests::referenceChecksums));
        tests.add(new Test("baseline", "channel conservation", ReferenceTests::channel));
        tests.add(new Test("baseline", "exact histogram oracle", ReferenceTests::latencyOracle));
        tests.add(new Test("matching", "fixed matching fixture", MatchingTests::fixture));
        tests.add(new Test("matching", "randomized full parity", MatchingTests::randomizedParity));
        tests.add(new Test("matching", "replace priority", MatchingTests::replacePriority));
        tests.add(new Test("matching", "checkpoint replay", MatchingTests::restore));
        tests.add(new Test("matching", "sequence rejection", MatchingTests::invalidSequence));
        tests.add(new Test("publication", "two readers", PublicationTests::noLoss));
        tests.add(new Test("publication", "slow reader conflation", PublicationTests::overrun));
        tests.add(new Test("publication", "slow reader disconnect", PublicationTests::disconnect));
        tests.add(new Test("publication", "writer stall", PublicationTests::writerStall));
        tests.add(new Test("publication", "reader stall", PublicationTests::readerStall));
        tests.add(new Test("publication", "retained image ownership", PublicationTests::immutableRetained));
        tests.add(new Test("protocol", "gap and lost tail", ProtocolTests::gapAndTail));
        tests.add(new Test("protocol", "stale and corrupt snapshots", ProtocolTests::staleAndInvalid));
        tests.add(new Test("protocol", "buffer overflow", ProtocolTests::outOfOrderAndOverflow));
        tests.add(new Test("protocol", "seeded loss and duplicates", ProtocolTests::seededFaults));
        tests.add(new Test("protocol", "scaled protocol audit", ProtocolTests::scaledSmoke));
        tests.add(new Test("model", "generic exhaustive explorer", ModelTests::genericExplorer));
        tests.add(new Test("model", "slot mutants", ModelTests::slotMutants));
        tests.add(new Test("model", "recovery mutants", ModelTests::recoveryMutants));
        tests.add(new Test("profiler", "histogram percentile oracle", ProfilerTests::histogram));
        tests.add(new Test("profiler", "coordinated omission", ProfilerTests::correction));
        tests.add(new Test("profiler", "merge and overflow", ProfilerTests::mergeAndOverflow));
        tests.add(new Test("profiler", "small benchmark matrix", ProfilerTests::smallMatrix));
        int passed = 0, failed = 0;
        for (Test test : tests) {
            if (!selected.equals("all") && !selected.equals(test.stage())) continue;
            try {
                test.action().run();
                passed++;
                System.out.println("PASS " + test.stage() + " / " + test.name());
            } catch (Throwable failure) {
                failed++;
                System.err.println("FAIL " + test.stage() + " / " + test.name());
                failure.printStackTrace(System.err);
            }
        }
        if (passed + failed == 0) throw new IllegalArgumentException("unknown test stage " + selected);
        System.out.printf("passed=%d failed=%d suite=%s%n", passed, failed, selected);
        if (failed != 0) System.exit(1);
    }
}
