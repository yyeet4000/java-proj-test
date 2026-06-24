package kg.tunduk.cvscan.candidate.application.exception;

public class EventValidationException extends NonRetryableKafkaEventException {

    public EventValidationException(String message) {
        super(message);
    }
}
