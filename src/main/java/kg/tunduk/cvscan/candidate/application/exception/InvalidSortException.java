package kg.tunduk.cvscan.candidate.application.exception;

public class InvalidSortException extends RuntimeException {

    public InvalidSortException(String value) {
        super("Недопустимая сортировка: " + value);
    }
}
