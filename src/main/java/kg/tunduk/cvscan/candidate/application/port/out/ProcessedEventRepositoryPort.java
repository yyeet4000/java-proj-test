package kg.tunduk.cvscan.candidate.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface ProcessedEventRepositoryPort {

    boolean tryRegister(
            UUID eventId,
            String candidateId,
            Instant parsedAt,
            Instant processedAt
    );
}
