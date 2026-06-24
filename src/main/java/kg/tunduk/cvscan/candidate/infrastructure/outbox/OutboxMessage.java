package kg.tunduk.cvscan.candidate.infrastructure.outbox;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.UUID;

public record OutboxMessage(
        UUID id,
        UUID claimToken,
        String key,
        String topic,
        JsonNode payload,
        int attempt
) {
}
