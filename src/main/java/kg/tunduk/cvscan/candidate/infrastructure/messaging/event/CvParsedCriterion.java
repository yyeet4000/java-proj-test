package kg.tunduk.cvscan.candidate.infrastructure.messaging.event;

import jakarta.validation.constraints.NotNull;
import kg.tunduk.cvscan.candidate.domain.CriteriaResult;

public record CvParsedCriterion(
        @NotNull String key,
        @NotNull CriteriaResult result,
        @NotNull String comment
) {
}
