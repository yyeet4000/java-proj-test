package kg.tunduk.cvscan.candidate.infrastructure.messaging.event;

import kg.tunduk.cvscan.candidate.domain.Verdict;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CvParsedEvent(
        @NotNull UUID eventId,
        @NotBlank String candidateId,
        @NotNull Instant parsedAt,
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") String position,
        String posLabel,
        @NotBlank @Email String email,
        @Pattern(regexp = "^\\+\\d[\\d ]{6,20}$") String phone,
        String city,
        String telegram,
        String totalExp,
        String stack,
        String education,
        @NotNull Verdict verdict,
        String summary,
        List<@Valid CvParsedCriterion> criteria,
        List<@Valid CvParsedExperience> experience,
        List<@NotNull String> questions
) {
    public CvParsedEvent {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
        experience = experience == null ? List.of() : List.copyOf(experience);
        questions = questions == null ? List.of() : List.copyOf(questions);
    }
}
