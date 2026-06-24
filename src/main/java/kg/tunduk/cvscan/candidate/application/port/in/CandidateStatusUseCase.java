package kg.tunduk.cvscan.candidate.application.port.in;

import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.StatusHistory;

import java.util.List;

public interface CandidateStatusUseCase {

    Candidate changeStatus(String id, CandidateStatus targetStatus, String comment);

    List<StatusHistory> getHistory(String id);
}
