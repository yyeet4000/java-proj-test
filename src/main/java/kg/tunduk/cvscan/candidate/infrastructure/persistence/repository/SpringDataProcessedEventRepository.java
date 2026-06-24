package kg.tunduk.cvscan.candidate.infrastructure.persistence.repository;

import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.ProcessedCvEventEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.ProcessedCvEventId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface SpringDataProcessedEventRepository
        extends JpaRepository<ProcessedCvEventEntity, ProcessedCvEventId> {

    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO processed_cv_events (
                candidate_id,
                parsed_at,
                event_id,
                processed_at
            ) VALUES (
                :candidateId,
                :parsedAt,
                :eventId,
                :processedAt
            )
            ON CONFLICT (candidate_id, parsed_at) DO NOTHING
            """, nativeQuery = true)
    int register(
            @Param("eventId") UUID eventId,
            @Param("candidateId") String candidateId,
            @Param("parsedAt") Instant parsedAt,
            @Param("processedAt") Instant processedAt
    );
}
