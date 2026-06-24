package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxEventEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxStatus;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxClaimService {

    private final SpringDataOutboxRepository repository;
    private final OutboxProperties properties;
    private final Clock clock;

    @Transactional
    public Optional<OutboxMessage> claimNext() {
        Instant now = clock.instant();
        return repository.findNextReadyForClaim(
                        now,
                        now.minus(properties.lockTimeout())
                )
                .map(event -> claim(event, now));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean markPublished(UUID id, UUID claimToken) {
        return repository.findClaimedForUpdate(id, claimToken, OutboxStatus.PROCESSING)
                .map(event -> {
                    event.markPublished(clock.instant());
                    return true;
                })
                .orElse(false);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OutboxFailureDisposition markFailed(
            UUID id,
            UUID claimToken,
            Throwable exception
    ) {
        return repository.findClaimedForUpdate(id, claimToken, OutboxStatus.PROCESSING)
                .map(event -> {
                    Instant now = clock.instant();
                    if (event.getAttempts() >= properties.maxAttempts()) {
                        event.markDead(rootMessage(exception), now);
                        return OutboxFailureDisposition.DEAD;
                    }
                    event.markFailed(
                            rootMessage(exception),
                            now,
                            calculateBackoff(event.getAttempts())
                    );
                    return OutboxFailureDisposition.RETRY_SCHEDULED;
                })
                .orElse(OutboxFailureDisposition.CLAIM_LOST);
    }

    private OutboxMessage claim(OutboxEventEntity event, Instant now) {
        UUID claimToken = UUID.randomUUID();
        event.claim(now, claimToken);
        return new OutboxMessage(
                event.getId(),
                claimToken,
                event.getEventKey(),
                event.getTopic(),
                event.getPayload(),
                event.getAttempts()
        );
    }

    private Duration calculateBackoff(int attempt) {
        long maxSeconds = Math.max(1, properties.maxBackoff().toSeconds());
        long delaySeconds = 1L << Math.min(Math.max(attempt - 1, 0), 20);
        return Duration.ofSeconds(Math.min(delaySeconds, maxSeconds));
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank()
                ? current.getClass().getSimpleName()
                : current.getClass().getSimpleName() + ": " + message;
    }
}
