package kg.tunduk.cvscan.candidate.application.exception;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("Кандидат с email '" + email + "' уже существует");
    }
}
