package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxMaintenanceServiceTest {

    @Test
    void deletesPublishedEventsOlderThanRetention() {
        Instant now = Instant.parse("2026-06-24T12:00:00Z");
        SpringDataOutboxRepository repository = mock(SpringDataOutboxRepository.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        OutboxProperties properties = properties();
        Instant expectedCutoff = now.minus(properties.publishedRetention());
        when(repository.deletePublishedBefore(expectedCutoff, 500)).thenReturn(7);

        OutboxMaintenanceService service = new OutboxMaintenanceService(
                repository,
                properties,
                Clock.fixed(now, ZoneOffset.UTC),
                meterRegistry
        );

        service.cleanupPublishedEvents();

        ArgumentCaptor<Instant> cutoff = ArgumentCaptor.forClass(Instant.class);
        verify(repository).deletePublishedBefore(cutoff.capture(), org.mockito.ArgumentMatchers.eq(500));
        assertThat(cutoff.getValue()).isEqualTo(expectedCutoff);
        assertThat(meterRegistry.counter("candidate.outbox.cleanup.deleted").count())
                .isEqualTo(7.0);
    }

    private OutboxProperties properties() {
        return new OutboxProperties(
                50,
                Duration.ofSeconds(1),
                Duration.ofMinutes(1),
                Duration.ofSeconds(10),
                Duration.ofMinutes(5),
                10,
                Duration.ofDays(7),
                Duration.ofHours(1),
                500,
                Duration.ofMinutes(5)
        );
    }
}
