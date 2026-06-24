package kg.tunduk.cvscan.candidate.infrastructure.messaging.event;

import jakarta.validation.constraints.NotNull;

public record CvParsedExperience(
        @NotNull String period,
        @NotNull String company,
        @NotNull String title,
        @NotNull String duration
) {
}
