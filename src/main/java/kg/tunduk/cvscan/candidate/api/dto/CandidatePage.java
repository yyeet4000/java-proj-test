package kg.tunduk.cvscan.candidate.api.dto;

import java.util.List;

public record CandidatePage(
        List<CandidateResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
