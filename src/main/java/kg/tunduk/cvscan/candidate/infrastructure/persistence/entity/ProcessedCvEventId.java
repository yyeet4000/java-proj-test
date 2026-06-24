package kg.tunduk.cvscan.candidate.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

@Getter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class ProcessedCvEventId implements Serializable {

    @Column(name = "candidate_id", columnDefinition = "text", nullable = false)
    private String candidateId;

    @Column(name = "parsed_at", nullable = false)
    private Instant parsedAt;
}
