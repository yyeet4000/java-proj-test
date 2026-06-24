package kg.tunduk.cvscan.candidate.infrastructure.messaging.event;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;

import java.time.Instant;
import java.util.UUID;

public record CandidateStatusChangedEvent(
        UUID eventId,
        String candidateId,
        CandidateStatus fromStatus,
        CandidateStatus toStatus,
        Instant changedAt
) {
}
