package kg.tunduk.cvscan.candidate.infrastructure.outbox;

public enum OutboxFailureDisposition {
    RETRY_SCHEDULED,
    DEAD,
    CLAIM_LOST
}
