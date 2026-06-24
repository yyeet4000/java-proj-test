package kg.tunduk.cvscan.candidate.domain;

import java.time.Instant;
import java.util.Objects;

public record StatusTransition(
        CandidateStatus fromStatus,
        CandidateStatus toStatus,
        Instant changedAt
) {
    public StatusTransition {
        fromStatus = Objects.requireNonNull(fromStatus, "fromStatus");
        toStatus = Objects.requireNonNull(toStatus, "toStatus");
        changedAt = Objects.requireNonNull(changedAt, "changedAt");
    }
}
