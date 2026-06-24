package kg.tunduk.cvscan.candidate.application.port.in;

import kg.tunduk.cvscan.candidate.application.model.CandidateSearchCriteria;
import kg.tunduk.cvscan.candidate.application.model.PageResult;
import kg.tunduk.cvscan.candidate.domain.Candidate;

public interface CandidateQueryUseCase {

    PageResult<Candidate> findCandidates(CandidateSearchCriteria criteria);

    Candidate getCandidate(String id);
}
