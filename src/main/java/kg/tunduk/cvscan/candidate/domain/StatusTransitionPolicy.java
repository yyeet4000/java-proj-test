package kg.tunduk.cvscan.candidate.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class StatusTransitionPolicy {

    private final Map<CandidateStatus, Set<CandidateStatus>> allowedTransitions =
            new EnumMap<>(CandidateStatus.class);

    public StatusTransitionPolicy() {
        allowedTransitions.put(CandidateStatus.NEW, EnumSet.of(CandidateStatus.IN_REVIEW));
        allowedTransitions.put(
                CandidateStatus.IN_REVIEW,
                EnumSet.of(CandidateStatus.INVITED, CandidateStatus.REJECTED)
        );
        allowedTransitions.put(
                CandidateStatus.INVITED,
                EnumSet.of(CandidateStatus.APPROVED, CandidateStatus.REJECTED)
        );
        allowedTransitions.put(CandidateStatus.APPROVED, EnumSet.noneOf(CandidateStatus.class));
        allowedTransitions.put(CandidateStatus.REJECTED, EnumSet.noneOf(CandidateStatus.class));
    }

    public boolean isAllowed(CandidateStatus fromStatus, CandidateStatus toStatus) {
        if (fromStatus == null || toStatus == null) {
            return false;
        }
        return allowedTransitions
                .getOrDefault(fromStatus, EnumSet.noneOf(CandidateStatus.class))
                .contains(toStatus);
    }

    public void validate(CandidateStatus fromStatus, CandidateStatus toStatus) {
        if (!isAllowed(fromStatus, toStatus)) {
            throw new InvalidStatusTransitionException(fromStatus, toStatus);
        }
    }
}
