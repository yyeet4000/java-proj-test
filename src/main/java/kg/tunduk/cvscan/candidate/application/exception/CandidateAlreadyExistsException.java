package kg.tunduk.cvscan.candidate.application.exception;

public class CandidateAlreadyExistsException extends RuntimeException {

    public CandidateAlreadyExistsException(String candidateId) {
        super("Кандидат '" + candidateId + "' уже существует");
    }
}
