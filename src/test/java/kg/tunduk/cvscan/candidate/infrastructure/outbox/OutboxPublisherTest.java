package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private OutboxClaimService claimService;

    @Mock
    private KafkaTemplate<Object, Object> kafkaTemplate;

    private SimpleMeterRegistry meterRegistry;
    private OutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        publisher = new OutboxPublisher(
                claimService,
                kafkaTemplate,
                properties(),
                meterRegistry
        );
    }

    @Test
    void successfulSendCompletesCurrentClaim() {
        OutboxMessage message = message();
        when(claimService.claimNext())
                .thenReturn(Optional.of(message), Optional.empty());
        when(kafkaTemplate.send(message.topic(), message.key(), message.payload()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(claimService.markPublished(message.id(), message.claimToken()))
                .thenReturn(true);

        publisher.publishPendingEvents();

        verify(claimService).markPublished(message.id(), message.claimToken());
        assertThat(meterRegistry.counter("candidate.outbox.published").count())
                .isEqualTo(1.0);
    }

    @Test
    void failedSendSchedulesRetryAndDoesNotCompleteClaim() {
        OutboxMessage message = message();
        when(claimService.claimNext())
                .thenReturn(Optional.of(message), Optional.empty());
        when(kafkaTemplate.send(message.topic(), message.key(), message.payload()))
                .thenReturn(failedFuture(new IllegalStateException("Kafka unavailable")));
        when(claimService.markFailed(
                eq(message.id()),
                eq(message.claimToken()),
                any(Throwable.class)
        )).thenReturn(OutboxFailureDisposition.RETRY_SCHEDULED);

        publisher.publishPendingEvents();

        verify(claimService).markFailed(
                eq(message.id()),
                eq(message.claimToken()),
                any(Throwable.class)
        );
        verify(claimService, never()).markPublished(any(), any());
        assertThat(meterRegistry.counter(
                "candidate.outbox.publish.failures",
                "disposition",
                "retry_scheduled"
        ).count()).isEqualTo(1.0);
    }

    @Test
    void databaseFailureAfterKafkaAckLeavesEventForStaleRecovery() {
        OutboxMessage message = message();
        when(claimService.claimNext())
                .thenReturn(Optional.of(message), Optional.empty());
        when(kafkaTemplate.send(message.topic(), message.key(), message.payload()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(claimService.markPublished(message.id(), message.claimToken()))
                .thenThrow(new IllegalStateException("database unavailable"));

        publisher.publishPendingEvents();

        verify(claimService, never()).markFailed(any(), any(), any());
        assertThat(meterRegistry.counter(
                "candidate.outbox.completion.failures"
        ).count()).isEqualTo(1.0);
    }

    @Test
    void lostClaimIsNotCountedAsPublished() {
        OutboxMessage message = message();
        when(claimService.claimNext())
                .thenReturn(Optional.of(message), Optional.empty());
        when(kafkaTemplate.send(message.topic(), message.key(), message.payload()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(claimService.markPublished(message.id(), message.claimToken()))
                .thenReturn(false);

        publisher.publishPendingEvents();

        assertThat(meterRegistry.counter("candidate.outbox.published").count())
                .isZero();
        assertThat(meterRegistry.counter("candidate.outbox.claim.lost").count())
                .isEqualTo(1.0);
    }

    @Test
    void claimFailureDoesNotAttemptKafkaSend() {
        when(claimService.claimNext())
                .thenThrow(new IllegalStateException("database unavailable"));

        publisher.publishPendingEvents();

        verify(kafkaTemplate, never()).send(any(), any(), any());
        assertThat(meterRegistry.counter("candidate.outbox.claim.failures").count())
                .isEqualTo(1.0);
    }

    private CompletableFuture<SendResult<Object, Object>> failedFuture(Throwable throwable) {
        CompletableFuture<SendResult<Object, Object>> future = new CompletableFuture<>();
        future.completeExceptionally(throwable);
        return future;
    }

    private OutboxMessage message() {
        UUID eventId = UUID.randomUUID();
        return new OutboxMessage(
                eventId,
                UUID.randomUUID(),
                "candidate-1",
                "candidate.status.changed",
                JsonNodeFactory.instance.objectNode()
                        .put("eventId", eventId.toString())
                        .put("candidateId", "candidate-1"),
                1
        );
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
