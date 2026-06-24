package kg.tunduk.cvscan.candidate.infrastructure.messaging;

import io.micrometer.core.instrument.MeterRegistry;
import kg.tunduk.cvscan.candidate.application.exception.EventValidationException;
import kg.tunduk.cvscan.candidate.application.model.ImportResult;
import kg.tunduk.cvscan.candidate.application.port.in.ImportCandidateUseCase;
import kg.tunduk.cvscan.candidate.infrastructure.messaging.event.CvParsedEvent;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class CvParsedConsumer {

    private final ImportCandidateUseCase importCandidateUseCase;
    private final CvParsedEventMapper mapper;
    private final Validator validator;
    private final MeterRegistry meterRegistry;

    @KafkaListener(topics = "${app.kafka.topics.cv-parsed}")
    public void consume(CvParsedEvent event) {
        validate(event);
        try (MDC.MDCCloseable eventId = MDC.putCloseable("eventId", event.eventId().toString());
             MDC.MDCCloseable candidateId = MDC.putCloseable("candidateId", event.candidateId())) {
            ImportResult result = importCandidateUseCase.importCandidate(mapper.toCommand(event));
            meterRegistry.counter(
                    "candidate.kafka.cv_parsed.processed",
                    "result",
                    result.name().toLowerCase(Locale.ROOT)
            ).increment();
            if (result == ImportResult.DUPLICATE_IGNORED) {
                log.info("Duplicate cv.parsed event ignored");
            } else {
                log.info("Candidate imported from cv.parsed");
            }
        }
    }

    private void validate(CvParsedEvent event) {
        if (event == null) {
            meterRegistry.counter(
                    "candidate.kafka.cv_parsed.validation.failures",
                    "reason",
                    "null_body"
            ).increment();
            throw new EventValidationException("Kafka event body is null");
        }
        Set<ConstraintViolation<CvParsedEvent>> violations = validator.validate(event);
        if (violations.isEmpty()) {
            return;
        }
        meterRegistry.counter(
                "candidate.kafka.cv_parsed.validation.failures",
                "reason",
                "bean_validation"
        ).increment();
        String message = violations.stream()
                .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        throw new EventValidationException(message);
    }
}
