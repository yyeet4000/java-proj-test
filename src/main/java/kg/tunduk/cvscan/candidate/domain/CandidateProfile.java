package kg.tunduk.cvscan.candidate.domain;

import java.util.List;
import java.util.Objects;

public record CandidateProfile(
        String name,
        String email,
        String phone,
        String position,
        String posLabel,
        String city,
        String telegram,
        String totalExp,
        String stack,
        String education,
        Verdict verdict,
        String summary,
        List<CriteriaItem> criteria,
        List<ExperienceItem> experience,
        List<String> questions
) {
    public CandidateProfile {
        name = requireText(name, "name");
        email = requireText(email, "email");
        position = requireText(position, "position");
        verdict = Objects.requireNonNull(verdict, "verdict");
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
        experience = experience == null ? List.of() : List.copyOf(experience);
        questions = questions == null ? List.of() : List.copyOf(questions);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
