package kg.tunduk.cvscan.candidate.api.mapper;

import kg.tunduk.cvscan.candidate.api.dto.CandidatePage;
import kg.tunduk.cvscan.candidate.api.dto.CandidateResponse;
import kg.tunduk.cvscan.candidate.api.dto.CandidateSearchRequest;
import kg.tunduk.cvscan.candidate.api.dto.CandidateWriteRequest;
import kg.tunduk.cvscan.candidate.api.dto.CriteriaItemDto;
import kg.tunduk.cvscan.candidate.api.dto.ExperienceItemDto;
import kg.tunduk.cvscan.candidate.api.dto.StatusHistoryEntry;
import kg.tunduk.cvscan.candidate.application.exception.InvalidSortException;
import kg.tunduk.cvscan.candidate.application.model.CandidateSearchCriteria;
import kg.tunduk.cvscan.candidate.application.model.CandidateSort;
import kg.tunduk.cvscan.candidate.application.model.CandidateSortField;
import kg.tunduk.cvscan.candidate.application.model.PageResult;
import kg.tunduk.cvscan.candidate.application.model.SortDirection;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;
import kg.tunduk.cvscan.candidate.domain.CriteriaItem;
import kg.tunduk.cvscan.candidate.domain.ExperienceItem;
import kg.tunduk.cvscan.candidate.domain.StatusHistory;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class CandidateApiMapper {

    public CandidateProfile toProfile(CandidateWriteRequest request) {
        return new CandidateProfile(
                request.name(),
                request.email(),
                request.phone(),
                request.position(),
                request.posLabel(),
                request.city(),
                request.telegram(),
                request.totalExp(),
                request.stack(),
                request.education(),
                request.verdict(),
                request.summary(),
                request.criteria().stream()
                        .map(item -> new CriteriaItem(
                                item.key(), item.result(), item.comment()
                        ))
                        .toList(),
                request.experience().stream()
                        .map(item -> new ExperienceItem(
                                item.period(), item.company(),
                                item.title(), item.duration()
                        ))
                        .toList(),
                request.questions()
        );
    }

    public CandidateResponse toResponse(Candidate candidate) {
        return new CandidateResponse(
                candidate.getName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getPosition(),
                candidate.getPosLabel(),
                candidate.getCity(),
                candidate.getTelegram(),
                candidate.getTotalExp(),
                candidate.getStack(),
                candidate.getEducation(),
                candidate.getVerdict(),
                candidate.getSummary(),
                candidate.getCriteria().stream()
                        .map(item -> new CriteriaItemDto(
                                item.key(), item.result(), item.comment()
                        ))
                        .toList(),
                candidate.getExperience().stream()
                        .map(item -> new ExperienceItemDto(
                                item.period(), item.company(),
                                item.title(), item.duration()
                        ))
                        .toList(),
                candidate.getQuestions(),
                candidate.getId(),
                candidate.getStatus(),
                candidate.getCreatedAt(),
                candidate.getUpdatedAt()
        );
    }

    public CandidatePage toPage(PageResult<Candidate> result) {
        return new CandidatePage(
                result.content().stream().map(this::toResponse).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }

    public StatusHistoryEntry toHistoryEntry(StatusHistory history) {
        return new StatusHistoryEntry(
                history.id(),
                history.candidateId(),
                history.fromStatus(),
                history.toStatus(),
                history.comment(),
                history.changedAt()
        );
    }

    public CandidateSearchCriteria toCriteria(CandidateSearchRequest request) {
        return new CandidateSearchCriteria(
                request.getVerdict(),
                request.getStatus(),
                blankToNull(request.getPosition()),
                blankToNull(request.getSearch()),
                request.getPage(),
                request.getSize(),
                parseSort(request.getSort())
        );
    }

    private CandidateSort parseSort(String rawSort) {
        String value = rawSort == null || rawSort.isBlank()
                ? "createdAt,desc"
                : rawSort.trim();
        String[] parts = value.split(",", -1);
        if (parts.length != 2) {
            throw new InvalidSortException(value);
        }

        CandidateSortField field = switch (parts[0]) {
            case "name" -> CandidateSortField.NAME;
            case "totalExp" -> CandidateSortField.TOTAL_EXP;
            case "createdAt" -> CandidateSortField.CREATED_AT;
            default -> throw new InvalidSortException(value);
        };

        SortDirection direction;
        try {
            direction = SortDirection.valueOf(parts[1].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidSortException(value);
        }
        return new CandidateSort(field, direction);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
