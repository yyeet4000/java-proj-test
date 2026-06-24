package kg.tunduk.cvscan.candidate.infrastructure.persistence.entity;

import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "candidate_status_history")
public class StatusHistoryEntity {

    @Id
    private UUID id;

    @Column(name = "candidate_id", columnDefinition = "text", nullable = false)
    private String candidateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20, nullable = false)
    private CandidateStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 20, nullable = false)
    private CandidateStatus toStatus;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    public StatusHistoryEntity(
            UUID id,
            String candidateId,
            CandidateStatus fromStatus,
            CandidateStatus toStatus,
            String comment,
            Instant changedAt
    ) {
        this.id = id;
        this.candidateId = candidateId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.comment = comment;
        this.changedAt = changedAt;
    }
}
