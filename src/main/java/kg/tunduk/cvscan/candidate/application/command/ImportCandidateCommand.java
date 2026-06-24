package kg.tunduk.cvscan.candidate.application.command;

import kg.tunduk.cvscan.candidate.domain.CandidateProfile;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ImportCandidateCommand(
        UUID eventId,
        String candidateId,
        Instant parsedAt,
        CandidateProfile profile
) {
    public ImportCandidateCommand {
        eventId = Objects.requireNonNull(eventId, "eventId");
        if (candidateId == null || candidateId.isBlank()) {
            throw new IllegalArgumentException("candidateId must not be blank");
        }
        candidateId = candidateId.trim();
        parsedAt = Objects.requireNonNull(parsedAt, "parsedAt");
        profile = Objects.requireNonNull(profile, "profile");
    }
}
