package kg.tunduk.cvscan.candidate.domain;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(
            CandidateStatus fromStatus,
            CandidateStatus toStatus
    ) {
        super("Переход " + fromStatus + " → " + toStatus + " недопустим");
    }
}
