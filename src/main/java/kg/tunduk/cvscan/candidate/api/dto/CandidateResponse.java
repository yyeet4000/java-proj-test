package kg.tunduk.cvscan.candidate.api.dto;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.Verdict;

import java.time.Instant;
import java.util.List;

public record CandidateResponse(
        String name,
        String email,
        String phone,
        String position,
        String posLabel,
        String city,
        String telegram,
        String totalExp,
        String stack,
        String education,
        Verdict verdict,
        String summary,
        List<CriteriaItemDto> criteria,
        List<ExperienceItemDto> experience,
        List<String> questions,
        String id,
        CandidateStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
