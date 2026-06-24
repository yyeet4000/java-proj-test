package kg.tunduk.cvscan.candidate.application.port.out;

import kg.tunduk.cvscan.candidate.application.model.CandidateSearchCriteria;
import kg.tunduk.cvscan.candidate.application.model.PageResult;
import kg.tunduk.cvscan.candidate.domain.Candidate;

import java.util.Optional;

public interface CandidateRepositoryPort {

    PageResult<Candidate> search(CandidateSearchCriteria criteria);

    Optional<Candidate> findById(String id);

    Optional<Candidate> findByIdForUpdate(String id);

    boolean existsById(String id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, String id);

    Candidate save(Candidate candidate);

    void delete(Candidate candidate);
}
