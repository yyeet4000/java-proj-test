package kg.tunduk.cvscan.candidate.domain;

import java.util.Objects;

public record CriteriaItem(
        String key,
        CriteriaResult result,
        String comment
) {
    public CriteriaItem {
        key = Objects.requireNonNull(key, "key");
        result = Objects.requireNonNull(result, "result");
        comment = Objects.requireNonNull(comment, "comment");
    }
}
