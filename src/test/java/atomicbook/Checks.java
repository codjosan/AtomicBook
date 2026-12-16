package atomicbook;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

final class Checks {
    private Checks() {}

    static void that(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    static void equal(Object expected, Object actual, String description) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError(description + ": expected " + expected + ", got " + actual);
    }

    static void equal(long expected, long actual, String description) {
        if (expected != actual)
            throw new AssertionError(description + ": expected " + expected + ", got " + actual);
    }

    static <T extends Throwable> void throwsType(Class<T> type, Runnable action, String description) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (type.isInstance(thrown)) return;
            throw new AssertionError(description + ": unexpected exception", thrown);
        }
        throw new AssertionError(description + ": no exception");
    }

    static <T> FutureTask<T> start(Callable<T> task, String name) {
        FutureTask<T> future = new FutureTask<>(task);
        Thread thread = new Thread(future, name);
        thread.setDaemon(true);
        thread.start();
        return future;
    }

    static <T> T await(FutureTask<T> task) {
        try {
            return task.get(5, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw new AssertionError("worker failure", e.getCause());
        } catch (Exception e) {
            task.cancel(true);
            throw new AssertionError("worker timeout/interruption", e);
        }
    }
}
