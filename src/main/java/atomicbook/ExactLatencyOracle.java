package atomicbook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Small-sample exact oracle for percentile and correction tests, never for 5M recording. */
public final class ExactLatencyOracle {
    private final List<Long> values = new ArrayList<>();

    public void record(long nanos) {
        if (nanos < 0) throw new IllegalArgumentException("negative latency");
        values.add(nanos);
    }

    public void corrected(long nanos, long interval) {
        if (interval <= 0) throw new IllegalArgumentException("interval");
        record(nanos);
        for (long omitted = nanos - interval; omitted >= interval; omitted -= interval)
            record(omitted);
    }

    public long count() { return values.size(); }

    public long percentile(double p) {
        if (p < 0 || p > 100 || Double.isNaN(p)) throw new IllegalArgumentException("percentile");
        if (values.isEmpty()) return 0;
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int index = Math.max(0, (int) Math.ceil(p * sorted.size() / 100.0) - 1);
        return sorted.get(index);
    }
}
