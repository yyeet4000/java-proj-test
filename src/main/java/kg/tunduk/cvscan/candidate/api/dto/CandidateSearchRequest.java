package kg.tunduk.cvscan.candidate.api.dto;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.Verdict;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CandidateSearchRequest {

    private Verdict verdict;
    private CandidateStatus status;
    private String position;
    private String search;

    @Min(value = 0, message = "Значение не может быть меньше 0")
    private int page = 0;

    @Min(value = 1, message = "Размер страницы должен быть не меньше 1")
    @Max(value = 100, message = "Размер страницы должен быть не больше 100")
    private int size = 10;

    private String sort = "createdAt,desc";
}
