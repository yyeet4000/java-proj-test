package kg.tunduk.cvscan.candidate.application.service;

import kg.tunduk.cvscan.candidate.application.exception.CandidateNotFoundException;
import kg.tunduk.cvscan.candidate.application.model.CandidateSearchCriteria;
import kg.tunduk.cvscan.candidate.application.model.PageResult;
import kg.tunduk.cvscan.candidate.application.port.in.CandidateQueryUseCase;
import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CandidateQueryService implements CandidateQueryUseCase {

    private final CandidateRepositoryPort candidateRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResult<Candidate> findCandidates(CandidateSearchCriteria criteria) {
        return candidateRepository.search(criteria);
    }

    @Override
    @Transactional(readOnly = true)
    public Candidate getCandidate(String id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));
    }
}
