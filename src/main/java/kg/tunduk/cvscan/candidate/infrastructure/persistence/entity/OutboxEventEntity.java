package kg.tunduk.cvscan.candidate.infrastructure.persistence.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "outbox_events")
public class OutboxEventEntity {

    @Id
    private UUID id;

    @Column(name = "aggregate_id", columnDefinition = "text", nullable = false)
    private String aggregateId;

    @Column(name = "event_key", columnDefinition = "text", nullable = false)
    private String eventKey;

    @Column(name = "event_type", length = 100, nullable = false)
    private String eventType;

    @Column(columnDefinition = "text", nullable = false)
    private String topic;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private JsonNode payload;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private OutboxStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "locked_at")
    private Instant lockedAt;

    @Column(name = "claim_token")
    private UUID claimToken;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "dead_at")
    private Instant deadAt;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static OutboxEventEntity pending(
            UUID id,
            String aggregateId,
            String eventKey,
            String eventType,
            String topic,
            JsonNode payload,
            Instant now
    ) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.id = id;
        entity.aggregateId = aggregateId;
        entity.eventKey = eventKey;
        entity.eventType = eventType;
        entity.topic = topic;
        entity.payload = payload;
        entity.status = OutboxStatus.PENDING;
        entity.attempts = 0;
        entity.nextAttemptAt = now;
        entity.createdAt = now;
        return entity;
    }

    public void claim(Instant now, UUID token) {
        status = OutboxStatus.PROCESSING;
        lockedAt = now;
        claimToken = token;
        attempts++;
    }

    public void markPublished(Instant now) {
        status = OutboxStatus.PUBLISHED;
        publishedAt = now;
        deadAt = null;
        lockedAt = null;
        claimToken = null;
        lastError = null;
    }

    public void markFailed(String error, Instant now, Duration backoff) {
        status = OutboxStatus.PENDING;
        nextAttemptAt = now.plus(backoff);
        lockedAt = null;
        claimToken = null;
        lastError = truncate(error, 4000);
    }

    public void markDead(String error, Instant now) {
        status = OutboxStatus.DEAD;
        deadAt = now;
        lockedAt = null;
        claimToken = null;
        lastError = truncate(error, 4000);
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
