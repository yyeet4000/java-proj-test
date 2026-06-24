package kg.tunduk.cvscan.candidate.api.exception;

import kg.tunduk.cvscan.candidate.api.dto.ErrorResponse;
import kg.tunduk.cvscan.candidate.api.dto.ValidationError;
import kg.tunduk.cvscan.candidate.application.exception.CandidateNotFoundException;
import kg.tunduk.cvscan.candidate.application.exception.DuplicateEmailException;
import kg.tunduk.cvscan.candidate.application.exception.InvalidSortException;
import kg.tunduk.cvscan.candidate.domain.InvalidStatusTransitionException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final Clock clock;

    @ExceptionHandler(CandidateNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            CandidateNotFoundException exception,
            HttpServletRequest request
    ) {
        return error(HttpStatus.NOT_FOUND, "CANDIDATE_NOT_FOUND",
                exception.getMessage(), null, request);
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEmail(
            DuplicateEmailException exception,
            HttpServletRequest request
    ) {
        return error(HttpStatus.CONFLICT, "DUPLICATE_EMAIL",
                exception.getMessage(), null, request);
    }

    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTransition(
            InvalidStatusTransitionException exception,
            HttpServletRequest request
    ) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY,
                "INVALID_STATUS_TRANSITION", exception.getMessage(), null, request);
    }

    @ExceptionHandler(InvalidSortException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSort(
            InvalidSortException exception,
            HttpServletRequest request
    ) {
        return validationError(
                List.of(new ValidationError("sort", exception.getMessage())),
                request
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        List<ValidationError> details = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new ValidationError(
                        error.getField(), error.getDefaultMessage()
                ))
                .sorted(Comparator.comparing(ValidationError::field))
                .toList();
        return validationError(details, request);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleQueryValidation(
            BindException exception,
            HttpServletRequest request
    ) {
        List<ValidationError> details = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new ValidationError(
                        error.getField(), error.getDefaultMessage()
                ))
                .sorted(Comparator.comparing(ValidationError::field))
                .toList();
        return validationError(details, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request
    ) {
        List<ValidationError> details = exception.getConstraintViolations()
                .stream()
                .map(violation -> new ValidationError(
                        violation.getPropertyPath().toString(),
                        violation.getMessage()
                ))
                .sorted(Comparator.comparing(ValidationError::field))
                .toList();
        return validationError(details, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request
    ) {
        return validationError(
                List.of(new ValidationError(
                        exception.getName(),
                        "Некорректное значение '" + exception.getValue() + "'"
                )),
                request
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException exception,
            HttpServletRequest request
    ) {
        return validationError(
                List.of(new ValidationError(
                        exception.getParameterName(), "Обязательное поле"
                )),
                request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return validationError(
                List.of(new ValidationError(
                        "request", "Некорректный JSON или значение перечисления"
                )),
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
            Exception exception,
            HttpServletRequest request
    ) {
        log.error("Unhandled request processing error", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Внутренняя ошибка сервиса", null, request);
    }

    private ResponseEntity<ErrorResponse> validationError(
            List<ValidationError> details,
            HttpServletRequest request
    ) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Ошибка валидации входных данных", details, request);
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatus status,
            String code,
            String message,
            List<ValidationError> details,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(status).body(new ErrorResponse(
                status.value(),
                code,
                message,
                details,
                clock.instant(),
                request.getRequestURI()
        ));
    }
}
