package kg.tunduk.cvscan.candidate.infrastructure.persistence.repository;

import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.CandidateEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SpringDataCandidateRepository
        extends JpaRepository<CandidateEntity, String>,
        JpaSpecificationExecutor<CandidateEntity> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CandidateEntity c where c.id = :id")
    Optional<CandidateEntity> findByIdForUpdate(@Param("id") String id);
}
