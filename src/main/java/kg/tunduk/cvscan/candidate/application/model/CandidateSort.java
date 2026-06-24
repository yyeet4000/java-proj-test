package kg.tunduk.cvscan.candidate.application.model;

import java.util.Objects;

public record CandidateSort(
        CandidateSortField field,
        SortDirection direction
) {
    public CandidateSort {
        field = Objects.requireNonNull(field, "field");
        direction = Objects.requireNonNull(direction, "direction");
    }
}
