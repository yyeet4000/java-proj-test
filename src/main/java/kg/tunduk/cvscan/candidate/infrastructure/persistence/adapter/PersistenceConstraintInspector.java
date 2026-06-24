package kg.tunduk.cvscan.candidate.infrastructure.persistence.adapter;

import org.hibernate.exception.ConstraintViolationException;

import java.util.Optional;

final class PersistenceConstraintInspector {

    private PersistenceConstraintInspector() {
    }

    static Optional<String> constraintName(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                return Optional.ofNullable(violation.getConstraintName());
            }
            current = current.getCause();
        }
        return Optional.empty();
    }
}
