package kg.tunduk.cvscan.candidate.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        int status,
        String error,
        String message,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<ValidationError> details,
        Instant timestamp,
        String path
) {
}
