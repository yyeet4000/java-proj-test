package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxStatus;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OutboxHealthIndicatorTest {

    private static final Instant NOW = Instant.parse("2026-06-24T12:00:00Z");

    private final SpringDataOutboxRepository repository = mock(SpringDataOutboxRepository.class);
    private final OutboxHealthIndicator indicator = new OutboxHealthIndicator(
            repository,
            new OutboxProperties(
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
            ),
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @Test
    void reportsDownWhenDeadEventsExist() {
        when(repository.countByStatus(OutboxStatus.DEAD)).thenReturn(1L);
        when(repository.findOldestUnpublishedCreatedAt()).thenReturn(Optional.empty());

        Health health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
        assertThat(health.getDetails()).containsEntry("dead", 1L);
    }

    @Test
    void reportsDegradedWhenPublicationIsTooOld() {
        when(repository.findOldestUnpublishedCreatedAt())
                .thenReturn(Optional.of(NOW.minus(Duration.ofMinutes(10))));

        Health health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DEGRADED");
        assertThat(health.getDetails())
                .containsEntry("oldestUnpublishedAgeSeconds", 600L);
    }

    @Test
    void reportsUpForHealthyOutbox() {
        when(repository.findOldestUnpublishedCreatedAt())
                .thenReturn(Optional.of(NOW.minusSeconds(30)));

        Health health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("UP");
    }
}
