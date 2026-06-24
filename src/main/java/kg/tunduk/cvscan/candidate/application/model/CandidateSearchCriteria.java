package kg.tunduk.cvscan.candidate.application.model;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.Verdict;

import java.util.Objects;

public record CandidateSearchCriteria(
        Verdict verdict,
        CandidateStatus status,
        String position,
        String search,
        int page,
        int size,
        CandidateSort sort
) {
    public CandidateSearchCriteria {
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative");
        }
        if (size < 1) {
            throw new IllegalArgumentException("size must be positive");
        }
        sort = Objects.requireNonNull(sort, "sort");
    }
}
