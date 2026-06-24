package kg.tunduk.cvscan.candidate.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Candidate {

    private final String id;
    private String name;
    private String email;
    private String phone;
    private String position;
    private String posLabel;
    private String city;
    private String telegram;
    private String totalExp;
    private String stack;
    private String education;
    private Verdict verdict;
    private String summary;
    private List<CriteriaItem> criteria;
    private List<ExperienceItem> experience;
    private List<String> questions;
    private CandidateStatus status;
    private final Instant createdAt;
    private Instant updatedAt;
    private final Long version;

    public static Candidate create(String id, CandidateProfile profile, Instant createdAt) {
        String candidateId = requireText(id, "id");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(createdAt, "createdAt");

        return new Candidate(
                candidateId,
                profile.name(),
                normalizeEmail(profile.email()),
                profile.phone(),
                profile.position(),
                profile.posLabel(),
                profile.city(),
                profile.telegram(),
                profile.totalExp(),
                profile.stack(),
                profile.education(),
                profile.verdict(),
                profile.summary(),
                immutable(profile.criteria()),
                immutable(profile.experience()),
                immutable(profile.questions()),
                CandidateStatus.NEW,
                createdAt,
                createdAt,
                null
        );
    }

    public static Candidate restore(
            String id,
            CandidateProfile profile,
            CandidateStatus status,
            Instant createdAt,
            Instant updatedAt,
            Long version
    ) {
        Objects.requireNonNull(profile, "profile");
        return new Candidate(
                requireText(id, "id"),
                profile.name(),
                normalizeEmail(profile.email()),
                profile.phone(),
                profile.position(),
                profile.posLabel(),
                profile.city(),
                profile.telegram(),
                profile.totalExp(),
                profile.stack(),
                profile.education(),
                profile.verdict(),
                profile.summary(),
                immutable(profile.criteria()),
                immutable(profile.experience()),
                immutable(profile.questions()),
                Objects.requireNonNull(status, "status"),
                Objects.requireNonNull(createdAt, "createdAt"),
                Objects.requireNonNull(updatedAt, "updatedAt"),
                Objects.requireNonNull(version, "version")
        );
    }

    public void updateProfile(CandidateProfile profile, Instant changedAt) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(changedAt, "changedAt");

        name = profile.name();
        email = normalizeEmail(profile.email());
        phone = profile.phone();
        position = profile.position();
        posLabel = profile.posLabel();
        city = profile.city();
        telegram = profile.telegram();
        totalExp = profile.totalExp();
        stack = profile.stack();
        education = profile.education();
        verdict = profile.verdict();
        summary = profile.summary();
        criteria = immutable(profile.criteria());
        experience = immutable(profile.experience());
        questions = immutable(profile.questions());
        updatedAt = changedAt;
    }

    public StatusTransition changeStatus(
            CandidateStatus targetStatus,
            Instant changedAt,
            StatusTransitionPolicy policy
    ) {
        Objects.requireNonNull(targetStatus, "targetStatus");
        Objects.requireNonNull(changedAt, "changedAt");
        Objects.requireNonNull(policy, "policy");

        policy.validate(status, targetStatus);
        CandidateStatus previousStatus = status;
        status = targetStatus;
        updatedAt = changedAt;
        return new StatusTransition(previousStatus, targetStatus, changedAt);
    }

    public CandidateProfile profile() {
        return new CandidateProfile(
                name,
                email,
                phone,
                position,
                posLabel,
                city,
                telegram,
                totalExp,
                stack,
                education,
                verdict,
                summary,
                criteria,
                experience,
                questions
        );
    }

    private static String normalizeEmail(String email) {
        return requireText(email, "email").toLowerCase(Locale.ROOT);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static <T> List<T> immutable(List<T> value) {
        return value == null ? List.of() : List.copyOf(value);
    }
}
