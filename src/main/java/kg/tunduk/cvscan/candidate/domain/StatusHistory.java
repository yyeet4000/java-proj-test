package kg.tunduk.cvscan.candidate.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StatusHistory(
        UUID id,
        String candidateId,
        CandidateStatus fromStatus,
        CandidateStatus toStatus,
        String comment,
        Instant changedAt
) {
    public StatusHistory {
        id = Objects.requireNonNull(id, "id");
        if (candidateId == null || candidateId.isBlank()) {
            throw new IllegalArgumentException("candidateId must not be blank");
        }
        candidateId = candidateId.trim();
        fromStatus = Objects.requireNonNull(fromStatus, "fromStatus");
        toStatus = Objects.requireNonNull(toStatus, "toStatus");
        changedAt = Objects.requireNonNull(changedAt, "changedAt");
    }
}
