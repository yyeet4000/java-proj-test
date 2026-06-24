package kg.tunduk.cvscan.candidate.application.exception;

public class CandidateNotFoundException extends RuntimeException {

    public CandidateNotFoundException(String candidateId) {
        super("Кандидат '" + candidateId + "' не найден");
    }
}
