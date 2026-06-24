package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import kg.tunduk.cvscan.candidate.application.port.out.StatusEventOutboxPort;
import kg.tunduk.cvscan.candidate.configuration.KafkaProperties;
import kg.tunduk.cvscan.candidate.domain.CandidateStatusChanged;
import kg.tunduk.cvscan.candidate.infrastructure.messaging.event.CandidateStatusChangedEvent;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxEventEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Clock;

@Repository
@RequiredArgsConstructor
public class StatusEventOutboxAdapter implements StatusEventOutboxPort {

    private final SpringDataOutboxRepository repository;
    private final ObjectMapper objectMapper;
    private final KafkaProperties kafkaProperties;
    private final Clock clock;

    @Override
    public void enqueue(CandidateStatusChanged event) {
        CandidateStatusChangedEvent payload = new CandidateStatusChangedEvent(
                event.eventId(),
                event.candidateId(),
                event.fromStatus(),
                event.toStatus(),
                event.changedAt()
        );
        repository.save(OutboxEventEntity.pending(
                event.eventId(),
                event.candidateId(),
                event.candidateId(),
                CandidateStatusChangedEvent.class.getSimpleName(),
                kafkaProperties.topics().statusChanged(),
                objectMapper.valueToTree(payload),
                clock.instant()
        ));
    }
}
