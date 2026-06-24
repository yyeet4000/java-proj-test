package kg.tunduk.cvscan.candidate.api;

import kg.tunduk.cvscan.candidate.api.dto.CandidatePage;
import kg.tunduk.cvscan.candidate.api.dto.CandidateResponse;
import kg.tunduk.cvscan.candidate.api.dto.CandidateSearchRequest;
import kg.tunduk.cvscan.candidate.api.dto.CandidateWriteRequest;
import kg.tunduk.cvscan.candidate.api.dto.StatusChangeRequest;
import kg.tunduk.cvscan.candidate.api.dto.StatusHistoryEntry;
import kg.tunduk.cvscan.candidate.api.mapper.CandidateApiMapper;
import kg.tunduk.cvscan.candidate.application.port.in.CandidateCommandUseCase;
import kg.tunduk.cvscan.candidate.application.port.in.CandidateQueryUseCase;
import kg.tunduk.cvscan.candidate.application.port.in.CandidateStatusUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/candidates")
@RequiredArgsConstructor
public class CandidateController {

    private final CandidateQueryUseCase queryUseCase;
    private final CandidateCommandUseCase commandUseCase;
    private final CandidateStatusUseCase statusUseCase;
    private final CandidateApiMapper mapper;

    @GetMapping
    public CandidatePage listCandidates(
            @Valid @ModelAttribute @ParameterObject CandidateSearchRequest request
    ) {
        return mapper.toPage(queryUseCase.findCandidates(mapper.toCriteria(request)));
    }

    @GetMapping("/{id}")
    public CandidateResponse getCandidate(@PathVariable String id) {
        return mapper.toResponse(queryUseCase.getCandidate(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CandidateResponse createCandidate(
            @Valid @RequestBody CandidateWriteRequest request
    ) {
        return mapper.toResponse(commandUseCase.createCandidate(mapper.toProfile(request)));
    }

    @PutMapping("/{id}")
    public CandidateResponse updateCandidate(
            @PathVariable String id,
            @Valid @RequestBody CandidateWriteRequest request
    ) {
        return mapper.toResponse(
                commandUseCase.updateCandidate(id, mapper.toProfile(request))
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCandidate(@PathVariable String id) {
        commandUseCase.deleteCandidate(id);
    }

    @PatchMapping("/{id}/status")
    public CandidateResponse changeStatus(
            @PathVariable String id,
            @Valid @RequestBody StatusChangeRequest request
    ) {
        return mapper.toResponse(statusUseCase.changeStatus(
                id,
                request.status(),
                request.comment()
        ));
    }

    @GetMapping("/{id}/status-history")
    public List<StatusHistoryEntry> getStatusHistory(@PathVariable String id) {
        return statusUseCase.getHistory(id).stream()
                .map(mapper::toHistoryEntry)
                .toList();
    }
}
