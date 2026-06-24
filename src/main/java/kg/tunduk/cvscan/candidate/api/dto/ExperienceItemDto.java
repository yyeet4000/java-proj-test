package kg.tunduk.cvscan.candidate.api.dto;

import jakarta.validation.constraints.NotNull;

public record ExperienceItemDto(
        @NotNull(message = "Обязательное поле") String period,
        @NotNull(message = "Обязательное поле") String company,
        @NotNull(message = "Обязательное поле") String title,
        @NotNull(message = "Обязательное поле") String duration
) {
}
