package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import kg.tunduk.cvscan.candidate.configuration.OutboxProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxClaimService claimService;
    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final OutboxProperties properties;
    private final MeterRegistry meterRegistry;

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay:1s}")
    public void publishPendingEvents() {
        for (int processed = 0; processed < properties.batchSize(); processed++) {
            Optional<OutboxMessage> claimed;
            try {
                claimed = claimService.claimNext();
            } catch (Exception exception) {
                log.error("Failed to claim an outbox event", exception);
                meterRegistry.counter("candidate.outbox.claim.failures").increment();
                return;
            }

            if (claimed.isEmpty()) {
                return;
            }

            publish(claimed.get());
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
        }
    }

    private void publish(OutboxMessage message) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            kafkaTemplate.send(message.topic(), message.key(), message.payload())
                    .get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            handleSendFailure(message, exception, sample);
            return;
        } catch (Exception exception) {
            handleSendFailure(message, exception, sample);
            return;
        }

        try {
            boolean completed = claimService.markPublished(
                    message.id(),
                    message.claimToken()
            );
            if (completed) {
                meterRegistry.counter("candidate.outbox.published").increment();
                sample.stop(meterRegistry.timer(
                        "candidate.outbox.publish.duration", "result", "success"
                ));
            } else {
                meterRegistry.counter("candidate.outbox.claim.lost").increment();
                sample.stop(meterRegistry.timer(
                        "candidate.outbox.publish.duration", "result", "claim_lost"
                ));
                log.warn(
                        "Outbox event was acknowledged by Kafka, but its claim is no longer active. eventId={}",
                        message.id()
                );
            }
        } catch (Exception exception) {
            // Kafka has already acknowledged the message. The row stays PROCESSING and
            // will be reclaimed after lock-timeout, which may cause a safe duplicate.
            meterRegistry.counter("candidate.outbox.completion.failures").increment();
            sample.stop(meterRegistry.timer(
                    "candidate.outbox.publish.duration", "result", "completion_failure"
            ));
            log.error(
                    "Kafka acknowledged the outbox event, but PUBLISHED status could not be saved. eventId={}",
                    message.id(),
                    exception
            );
        }
    }

    private void handleSendFailure(
            OutboxMessage message,
            Exception exception,
            Timer.Sample sample
    ) {
        try {
            OutboxFailureDisposition disposition = claimService.markFailed(
                    message.id(),
                    message.claimToken(),
                    exception
            );
            meterRegistry.counter(
                    "candidate.outbox.publish.failures",
                    "disposition",
                    disposition.name().toLowerCase(Locale.ROOT)
            ).increment();
            sample.stop(meterRegistry.timer(
                    "candidate.outbox.publish.duration", "result", "failure"
            ));

            switch (disposition) {
                case DEAD -> log.error(
                        "Outbox event exhausted retries and was marked DEAD. eventId={}, attempt={}",
                        message.id(), message.attempt(), exception
                );
                case CLAIM_LOST -> log.warn(
                        "Outbox send failed after the claim was lost. eventId={}, attempt={}",
                        message.id(), message.attempt(), exception
                );
                case RETRY_SCHEDULED -> log.warn(
                        "Outbox publication failed; retry scheduled. eventId={}, attempt={}",
                        message.id(), message.attempt(), exception
                );
            }
        } catch (Exception stateUpdateException) {
            meterRegistry.counter("candidate.outbox.failure_recording.failures").increment();
            sample.stop(meterRegistry.timer(
                    "candidate.outbox.publish.duration", "result", "state_update_failure"
            ));
            log.error(
                    "Could not record outbox publication failure. eventId={}",
                    message.id(),
                    stateUpdateException
            );
        }
    }
}
