package kg.tunduk.cvscan.candidate.infrastructure.persistence.entity;

public enum OutboxStatus {
    PENDING,
    PROCESSING,
    PUBLISHED,
    DEAD
}
