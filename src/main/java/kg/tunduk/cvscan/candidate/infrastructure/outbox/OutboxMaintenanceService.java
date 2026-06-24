package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import io.micrometer.core.instrument.MeterRegistry;
import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxMaintenanceService {

    private final SpringDataOutboxRepository repository;
    private final OutboxProperties properties;
    private final Clock clock;
    private final MeterRegistry meterRegistry;

    @Scheduled(fixedDelayString = "${app.outbox.cleanup-delay:1h}")
    @Transactional
    public void cleanupPublishedEvents() {
        Instant cutoff = clock.instant().minus(properties.publishedRetention());
        int deleted = repository.deletePublishedBefore(
                cutoff,
                properties.cleanupBatchSize()
        );
        if (deleted > 0) {
            meterRegistry.counter("candidate.outbox.cleanup.deleted").increment(deleted);
            log.info("Deleted {} published outbox events older than {}", deleted, cutoff);
        }
    }
}
