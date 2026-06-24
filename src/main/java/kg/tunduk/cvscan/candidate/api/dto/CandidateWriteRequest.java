package kg.tunduk.cvscan.candidate.api.dto;

import kg.tunduk.cvscan.candidate.domain.Verdict;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CandidateWriteRequest(
        @NotBlank(message = "Обязательное поле")
        @Size(min = 2, max = 100, message = "Длина должна быть от 2 до 100 символов")
        String name,

        @NotBlank(message = "Обязательное поле")
        @Email(message = "Некорректный формат email")
        String email,

        @Pattern(
                regexp = "^\\+\\d[\\d ]{6,20}$",
                message = "Некорректный формат телефона"
        )
        String phone,

        @NotBlank(message = "Обязательное поле")
        @Pattern(
                regexp = "^[a-z0-9-]+$",
                message = "Допустимы строчные латинские буквы, цифры и дефис"
        )
        String position,

        String posLabel,
        String city,
        String telegram,
        String totalExp,
        String stack,
        String education,

        @NotNull(message = "Обязательное поле")
        Verdict verdict,

        String summary,
        List<@Valid CriteriaItemDto> criteria,
        List<@Valid ExperienceItemDto> experience,
        List<@NotNull(message = "Вопрос не может быть null") String> questions
) {
    public CandidateWriteRequest {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
        experience = experience == null ? List.of() : List.copyOf(experience);
        questions = questions == null ? List.of() : List.copyOf(questions);
    }
}
