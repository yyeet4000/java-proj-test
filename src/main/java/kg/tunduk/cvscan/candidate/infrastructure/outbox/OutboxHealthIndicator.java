package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxStatus;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Component("outbox")
@RequiredArgsConstructor
public class OutboxHealthIndicator implements HealthIndicator {

    private final SpringDataOutboxRepository repository;
    private final OutboxProperties properties;
    private final Clock clock;

    @Override
    public Health health() {
        long dead = repository.countByStatus(OutboxStatus.DEAD);
        long pending = repository.countByStatus(OutboxStatus.PENDING);
        long processing = repository.countByStatus(OutboxStatus.PROCESSING);
        Optional<Instant> oldest = repository.findOldestUnpublishedCreatedAt();
        Instant now = clock.instant();
        Duration oldestAge = oldest
                .map(value -> Duration.between(value, now))
                .filter(value -> !value.isNegative())
                .orElse(Duration.ZERO);

        Health.Builder builder;
        if (dead > 0) {
            builder = Health.down()
                    .withDetail("reason", "Outbox contains events that exhausted retries");
        } else if (oldestAge.compareTo(properties.healthMaxPendingAge()) > 0) {
            builder = Health.status("DEGRADED")
                    .withDetail("reason", "Outbox publication is delayed");
        } else {
            builder = Health.up();
        }

        return builder
                .withDetail("pending", pending)
                .withDetail("processing", processing)
                .withDetail("dead", dead)
                .withDetail("oldestUnpublishedAgeSeconds", oldestAge.toSeconds())
                .build();
    }
}
