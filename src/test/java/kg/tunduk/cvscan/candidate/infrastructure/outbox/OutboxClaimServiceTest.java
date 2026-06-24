package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxEventEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxStatus;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OutboxClaimServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-24T12:00:00Z");

    private final SpringDataOutboxRepository repository = mock(SpringDataOutboxRepository.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void claimNextAssignsTokenAndIncrementsAttempt() {
        OutboxEventEntity event = event();
        when(repository.findNextReadyForClaim(
                NOW,
                NOW.minus(Duration.ofMinutes(1))
        )).thenReturn(Optional.of(event));

        Optional<OutboxMessage> result = service(3).claimNext();

        assertThat(result).isPresent();
        OutboxMessage message = result.orElseThrow();
        assertThat(message.claimToken()).isNotNull();
        assertThat(message.attempt()).isEqualTo(1);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PROCESSING);
        assertThat(event.getClaimToken()).isEqualTo(message.claimToken());
    }

    @Test
    void sendFailureReturnsEventToPendingWithBackoff() {
        OutboxEventEntity event = event();
        UUID token = UUID.randomUUID();
        event.claim(NOW.minusSeconds(1), token);
        when(repository.findClaimedForUpdate(
                event.getId(), token, OutboxStatus.PROCESSING
        )).thenReturn(Optional.of(event));

        OutboxFailureDisposition result = service(3).markFailed(
                event.getId(),
                token,
                new IllegalStateException("broker unavailable")
        );

        assertThat(result).isEqualTo(OutboxFailureDisposition.RETRY_SCHEDULED);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getNextAttemptAt()).isEqualTo(NOW.plusSeconds(1));
        assertThat(event.getClaimToken()).isNull();
        assertThat(event.getLastError()).contains("IllegalStateException");
    }

    @Test
    void maximumAttemptMovesEventToDead() {
        OutboxEventEntity event = event();
        UUID firstToken = UUID.randomUUID();
        event.claim(NOW.minusSeconds(2), firstToken);
        event.markFailed("first", NOW.minusSeconds(2), Duration.ZERO);

        UUID secondToken = UUID.randomUUID();
        event.claim(NOW.minusSeconds(1), secondToken);
        when(repository.findClaimedForUpdate(
                event.getId(), secondToken, OutboxStatus.PROCESSING
        )).thenReturn(Optional.of(event));

        OutboxFailureDisposition result = service(2).markFailed(
                event.getId(),
                secondToken,
                new RuntimeException("send failed")
        );

        assertThat(result).isEqualTo(OutboxFailureDisposition.DEAD);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.DEAD);
        assertThat(event.getDeadAt()).isEqualTo(NOW);
        assertThat(event.getClaimToken()).isNull();
    }

    @Test
    void staleWorkerCannotCompleteAnotherWorkersClaim() {
        OutboxEventEntity event = event();
        UUID staleToken = UUID.randomUUID();
        when(repository.findClaimedForUpdate(
                event.getId(), staleToken, OutboxStatus.PROCESSING
        )).thenReturn(Optional.empty());

        OutboxClaimService service = service(3);

        assertThat(service.markPublished(event.getId(), staleToken)).isFalse();
        assertThat(service.markFailed(
                event.getId(), staleToken, new RuntimeException("failed")
        )).isEqualTo(OutboxFailureDisposition.CLAIM_LOST);
    }

    private OutboxClaimService service(int maxAttempts) {
        return new OutboxClaimService(repository, properties(maxAttempts), clock);
    }

    private OutboxEventEntity event() {
        return OutboxEventEntity.pending(
                UUID.randomUUID(),
                "candidate-1",
                "candidate-1",
                "CandidateStatusChangedEvent",
                "candidate.status.changed",
                JsonNodeFactory.instance.objectNode().put("candidateId", "candidate-1"),
                NOW.minusSeconds(10)
        );
    }

    private OutboxProperties properties(int maxAttempts) {
        return new OutboxProperties(
                50,
                Duration.ofSeconds(1),
                Duration.ofMinutes(1),
                Duration.ofSeconds(10),
                Duration.ofMinutes(5),
                maxAttempts,
                Duration.ofDays(7),
                Duration.ofHours(1),
                500,
                Duration.ofMinutes(5)
        );
    }
}
