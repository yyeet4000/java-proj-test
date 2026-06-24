package kg.tunduk.cvscan.candidate.api.dto;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;

import java.time.Instant;
import java.util.UUID;

public record StatusHistoryEntry(
        UUID id,
        String candidateId,
        CandidateStatus fromStatus,
        CandidateStatus toStatus,
        String comment,
        Instant changedAt
) {
}
