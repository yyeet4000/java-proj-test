package kg.tunduk.cvscan.candidate.api.dto;

public record ValidationError(
        String field,
        String message
) {
}
