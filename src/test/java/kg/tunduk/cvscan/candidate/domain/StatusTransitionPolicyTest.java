package kg.tunduk.cvscan.candidate.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatusTransitionPolicyTest {

    private final StatusTransitionPolicy policy = new StatusTransitionPolicy();

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void allowsConfiguredTransitions(CandidateStatus from, CandidateStatus to) {
        assertThat(policy.isAllowed(from, to)).isTrue();
        policy.validate(from, to);
    }

    @ParameterizedTest
    @MethodSource("forbiddenTransitions")
    void rejectsAllOtherTransitions(CandidateStatus from, CandidateStatus to) {
        assertThat(policy.isAllowed(from, to)).isFalse();
        assertThatThrownBy(() -> policy.validate(from, to))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("Переход " + from + " → " + to + " недопустим");
    }

    @Test
    void rejectsNullValues() {
        assertThat(policy.isAllowed(null, CandidateStatus.NEW)).isFalse();
        assertThat(policy.isAllowed(CandidateStatus.NEW, null)).isFalse();
    }

    static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(CandidateStatus.NEW, CandidateStatus.IN_REVIEW),
                Arguments.of(CandidateStatus.IN_REVIEW, CandidateStatus.INVITED),
                Arguments.of(CandidateStatus.IN_REVIEW, CandidateStatus.REJECTED),
                Arguments.of(CandidateStatus.INVITED, CandidateStatus.APPROVED),
                Arguments.of(CandidateStatus.INVITED, CandidateStatus.REJECTED)
        );
    }

    static Stream<Arguments> forbiddenTransitions() {
        return Stream.of(CandidateStatus.values())
                .flatMap(from -> Stream.of(CandidateStatus.values())
                        .filter(to -> !new StatusTransitionPolicy().isAllowed(from, to))
                        .map(to -> Arguments.of(from, to)));
    }
}
