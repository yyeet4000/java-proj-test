package kg.tunduk.cvscan.candidate.infrastructure.persistence.specification;

import kg.tunduk.cvscan.candidate.application.model.CandidateSearchCriteria;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.CandidateEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class CandidateSpecifications {

    private CandidateSpecifications() {
    }

    public static Specification<CandidateEntity> from(CandidateSearchCriteria criteria) {
        return Specification.<CandidateEntity>unrestricted()
                .and(hasVerdict(criteria))
                .and(hasStatus(criteria))
                .and(hasPosition(criteria))
                .and(nameContains(criteria));
    }

    private static Specification<CandidateEntity> hasVerdict(
            CandidateSearchCriteria criteria) {
        return (root, query, cb) -> criteria.verdict() == null
                ? cb.conjunction()
                : cb.equal(root.get("verdict"), criteria.verdict());
    }

    private static Specification<CandidateEntity> hasStatus(
            CandidateSearchCriteria criteria) {
        return (root, query, cb) -> criteria.status() == null
                ? cb.conjunction()
                : cb.equal(root.get("status"), criteria.status());
    }

    private static Specification<CandidateEntity> hasPosition(
            CandidateSearchCriteria criteria) {
        return (root, query, cb) -> isBlank(criteria.position())
                ? cb.conjunction()
                : cb.equal(root.get("position"), criteria.position());
    }

    private static Specification<CandidateEntity> nameContains(
            CandidateSearchCriteria criteria) {
        return (root, query, cb) -> {
            if (isBlank(criteria.search())) {
                return cb.conjunction();
            }
            String pattern = "%" + criteria.search().trim().toLowerCase(Locale.ROOT) + "%";
            return cb.like(cb.lower(root.get("name")), pattern);
        };
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
