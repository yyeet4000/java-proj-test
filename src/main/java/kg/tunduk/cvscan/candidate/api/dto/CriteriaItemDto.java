package kg.tunduk.cvscan.candidate.api.dto;

import jakarta.validation.constraints.NotNull;
import kg.tunduk.cvscan.candidate.domain.CriteriaResult;

public record CriteriaItemDto(
        @NotNull(message = "Обязательное поле") String key,
        @NotNull(message = "Обязательное поле") CriteriaResult result,
        @NotNull(message = "Обязательное поле") String comment
) {
}
