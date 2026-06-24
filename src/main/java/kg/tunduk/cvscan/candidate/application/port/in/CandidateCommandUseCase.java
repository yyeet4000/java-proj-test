package kg.tunduk.cvscan.candidate.application.port.in;

import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;

public interface CandidateCommandUseCase {

    Candidate createCandidate(CandidateProfile profile);

    Candidate updateCandidate(String id, CandidateProfile profile);

    void deleteCandidate(String id);
}
