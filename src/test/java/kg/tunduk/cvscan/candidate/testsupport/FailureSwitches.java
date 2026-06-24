package kg.tunduk.cvscan.candidate.testsupport;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class FailureSwitches {

    private final AtomicBoolean failHistorySave = new AtomicBoolean();
    private final AtomicInteger transientImportFailures = new AtomicInteger();
    private final AtomicInteger importAttempts = new AtomicInteger();

    public void failHistorySave(boolean value) {
        failHistorySave.set(value);
    }

    public boolean shouldFailHistorySave() {
        return failHistorySave.get();
    }

    public void failNextImports(int count) {
        transientImportFailures.set(Math.max(0, count));
        importAttempts.set(0);
    }

    public int registerImportAttemptAndGetRemainingFailures() {
        importAttempts.incrementAndGet();
        return transientImportFailures.getAndUpdate(current -> Math.max(0, current - 1));
    }

    public int importAttempts() {
        return importAttempts.get();
    }

    public void reset() {
        failHistorySave.set(false);
        transientImportFailures.set(0);
        importAttempts.set(0);
    }
}
