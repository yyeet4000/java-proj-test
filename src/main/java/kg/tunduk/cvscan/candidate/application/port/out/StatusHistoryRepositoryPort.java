package kg.tunduk.cvscan.candidate.application.port.out;

import kg.tunduk.cvscan.candidate.domain.StatusHistory;

import java.util.List;

public interface StatusHistoryRepositoryPort {

    void save(StatusHistory history);

    List<StatusHistory> findByCandidateId(String candidateId);
}
