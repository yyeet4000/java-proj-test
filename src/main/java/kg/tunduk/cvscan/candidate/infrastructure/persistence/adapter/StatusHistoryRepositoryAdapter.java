package kg.tunduk.cvscan.candidate.infrastructure.persistence.adapter;

import kg.tunduk.cvscan.candidate.application.port.out.StatusHistoryRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.StatusHistory;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.StatusHistoryEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class StatusHistoryRepositoryAdapter implements StatusHistoryRepositoryPort {

    private final SpringDataStatusHistoryRepository repository;

    @Override
    public void save(StatusHistory history) {
        repository.save(new StatusHistoryEntity(
                history.id(),
                history.candidateId(),
                history.fromStatus(),
                history.toStatus(),
                history.comment(),
                history.changedAt()
        ));
    }

    @Override
    public List<StatusHistory> findByCandidateId(String candidateId) {
        return repository
                .findAllByCandidateIdOrderByChangedAtDescIdDesc(candidateId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private StatusHistory toDomain(StatusHistoryEntity entity) {
        return new StatusHistory(
                entity.getId(),
                entity.getCandidateId(),
                entity.getFromStatus(),
                entity.getToStatus(),
                entity.getComment(),
                entity.getChangedAt()
        );
    }
}
