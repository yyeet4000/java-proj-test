package kg.tunduk.cvscan.candidate.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CandidateTest {

    private static final Instant CREATED_AT = Instant.parse("2026-06-24T08:00:00Z");

    @Test
    void normalizesEmailWhenCandidateIsCreated() {
        Candidate candidate = Candidate.create("candidate-1", profile(" User@Example.COM "), CREATED_AT);

        assertThat(candidate.getEmail()).isEqualTo("user@example.com");
    }

    @Test
    void invalidStatusChangeDoesNotMutateCandidate() {
        Candidate candidate = Candidate.create("candidate-1", profile("user@example.com"), CREATED_AT);

        assertThatThrownBy(() -> candidate.changeStatus(
                CandidateStatus.IN_REVIEW,
                null,
                new StatusTransitionPolicy()
        )).isInstanceOf(NullPointerException.class);

        assertThat(candidate.getStatus()).isEqualTo(CandidateStatus.NEW);
        assertThat(candidate.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void invalidProfileUpdateDoesNotMutateCandidate() {
        Candidate candidate = Candidate.create("candidate-1", profile("user@example.com"), CREATED_AT);

        assertThatThrownBy(() -> candidate.updateProfile(
                profile("updated@example.com"),
                null
        )).isInstanceOf(NullPointerException.class);

        assertThat(candidate.getEmail()).isEqualTo("user@example.com");
        assertThat(candidate.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    private CandidateProfile profile(String email) {
        return new CandidateProfile(
                "Candidate Name",
                email,
                null,
                "java-middle",
                null,
                null,
                null,
                null,
                null,
                null,
                Verdict.FIT,
                null,
                List.of(),
                List.of(),
                List.of()
        );
    }
}
