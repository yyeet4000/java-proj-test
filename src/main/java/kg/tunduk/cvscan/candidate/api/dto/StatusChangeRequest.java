package kg.tunduk.cvscan.candidate.api.dto;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import jakarta.validation.constraints.NotNull;

public record StatusChangeRequest(
        @NotNull(message = "Обязательное поле") CandidateStatus status,
        String comment
) {
}
