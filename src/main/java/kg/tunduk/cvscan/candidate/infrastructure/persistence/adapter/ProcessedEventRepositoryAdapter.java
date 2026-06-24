package kg.tunduk.cvscan.candidate.infrastructure.persistence.adapter;

import kg.tunduk.cvscan.candidate.application.port.out.ProcessedEventRepositoryPort;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ProcessedEventRepositoryAdapter implements ProcessedEventRepositoryPort {

    private final SpringDataProcessedEventRepository repository;

    @Override
    public boolean tryRegister(
            UUID eventId,
            String candidateId,
            Instant parsedAt,
            Instant processedAt
    ) {
        return repository.register(eventId, candidateId, parsedAt, processedAt) == 1;
    }
}
