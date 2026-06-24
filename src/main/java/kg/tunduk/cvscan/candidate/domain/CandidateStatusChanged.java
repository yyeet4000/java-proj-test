package kg.tunduk.cvscan.candidate.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record CandidateStatusChanged(
        UUID eventId,
        String candidateId,
        CandidateStatus fromStatus,
        CandidateStatus toStatus,
        Instant changedAt
) {
    public CandidateStatusChanged {
        eventId = Objects.requireNonNull(eventId, "eventId");
        if (candidateId == null || candidateId.isBlank()) {
            throw new IllegalArgumentException("candidateId must not be blank");
        }
        candidateId = candidateId.trim();
        fromStatus = Objects.requireNonNull(fromStatus, "fromStatus");
        toStatus = Objects.requireNonNull(toStatus, "toStatus");
        changedAt = Objects.requireNonNull(changedAt, "changedAt");
    }
}
