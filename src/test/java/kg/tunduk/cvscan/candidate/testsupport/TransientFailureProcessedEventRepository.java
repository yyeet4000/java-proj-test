package kg.tunduk.cvscan.candidate.testsupport;

import kg.tunduk.cvscan.candidate.application.port.out.ProcessedEventRepositoryPort;
import org.springframework.dao.TransientDataAccessResourceException;

import java.time.Instant;
import java.util.UUID;

public final class TransientFailureProcessedEventRepository
        implements ProcessedEventRepositoryPort {

    private final ProcessedEventRepositoryPort delegate;
    private final FailureSwitches switches;

    public TransientFailureProcessedEventRepository(
            ProcessedEventRepositoryPort delegate,
            FailureSwitches switches
    ) {
        this.delegate = delegate;
        this.switches = switches;
    }

    @Override
    public boolean tryRegister(
            UUID eventId,
            String candidateId,
            Instant parsedAt,
            Instant processedAt
    ) {
        int remainingFailures = switches.registerImportAttemptAndGetRemainingFailures();
        if (remainingFailures > 0) {
            throw new TransientDataAccessResourceException(
                    "Injected temporary database outage"
            );
        }
        return delegate.tryRegister(eventId, candidateId, parsedAt, processedAt);
    }
}
