package kg.tunduk.cvscan.candidate.infrastructure.persistence.repository;

import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.StatusHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataStatusHistoryRepository
        extends JpaRepository<StatusHistoryEntity, UUID> {

    List<StatusHistoryEntity> findAllByCandidateIdOrderByChangedAtDescIdDesc(
            String candidateId
    );
}
