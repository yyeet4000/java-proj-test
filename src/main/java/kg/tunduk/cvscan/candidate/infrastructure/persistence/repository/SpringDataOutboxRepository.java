package kg.tunduk.cvscan.candidate.infrastructure.persistence.repository;

import jakarta.persistence.LockModeType;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxEventEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataOutboxRepository extends JpaRepository<OutboxEventEntity, UUID> {

    @Query(value = """
            SELECT *
            FROM outbox_events
            WHERE (
                status = 'PENDING'
                AND next_attempt_at <= :now
            ) OR (
                status = 'PROCESSING'
                AND locked_at <= :staleBefore
            )
            ORDER BY created_at ASC
            FOR UPDATE SKIP LOCKED
            LIMIT 1
            """, nativeQuery = true)
    Optional<OutboxEventEntity> findNextReadyForClaim(
            @Param("now") Instant now,
            @Param("staleBefore") Instant staleBefore
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select e
            from OutboxEventEntity e
            where e.id = :id
              and e.status = :status
              and e.claimToken = :claimToken
            """)
    Optional<OutboxEventEntity> findClaimedForUpdate(
            @Param("id") UUID id,
            @Param("claimToken") UUID claimToken,
            @Param("status") OutboxStatus status
    );

    long countByStatus(OutboxStatus status);

    @Query(value = """
            SELECT MIN(created_at)
            FROM outbox_events
            WHERE status IN ('PENDING', 'PROCESSING')
            """, nativeQuery = true)
    Optional<Instant> findOldestUnpublishedCreatedAt();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            DELETE FROM outbox_events
            WHERE id IN (
                SELECT id
                FROM outbox_events
                WHERE status = 'PUBLISHED'
                  AND published_at < :cutoff
                ORDER BY published_at ASC
                LIMIT :batchSize
            )
            """, nativeQuery = true)
    int deletePublishedBefore(
            @Param("cutoff") Instant cutoff,
            @Param("batchSize") int batchSize
    );
}
