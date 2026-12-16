package atomicbook;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** One-shot deterministic scheduling gate. Never enabled in performance runs. */
public final class Gate implements PublicationHook {
    private final Step step;
    private final long sequence;
    private final Duration deadline;
    private final CountDownLatch entered = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);

    public Gate(Step step, long sequence, Duration deadline) {
        this.step = step;
        this.sequence = sequence;
        this.deadline = deadline;
    }

    @Override public void reach(Step candidate, long seq) {
        if (candidate != step || seq != sequence) return;
        entered.countDown();
        await(release, "release");
    }

    public void awaitEntered() { await(entered, "entry"); }
    public void open() { release.countDown(); }

    private void await(CountDownLatch latch, String stage) {
        try {
            if (!latch.await(deadline.toMillis(), TimeUnit.MILLISECONDS))
                throw new AssertionError("gate timeout: " + stage + " " + step + " seq=" + sequence);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted gate", e);
        }
    }
}
