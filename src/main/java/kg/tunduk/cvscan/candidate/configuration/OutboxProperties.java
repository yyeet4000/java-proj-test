package kg.tunduk.cvscan.candidate.configuration;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.outbox")
public record OutboxProperties(
        @Min(1) int batchSize,
        @NotNull Duration fixedDelay,
        @NotNull Duration lockTimeout,
        @NotNull Duration sendTimeout,
        @NotNull Duration maxBackoff,
        @Min(1) int maxAttempts,
        @NotNull Duration publishedRetention,
        @NotNull Duration cleanupDelay,
        @Min(1) int cleanupBatchSize,
        @NotNull Duration healthMaxPendingAge
) {
    @AssertTrue(message = "app.outbox.lock-timeout must be greater than send-timeout")
    public boolean isLockTimeoutValid() {
        return lockTimeout != null
                && sendTimeout != null
                && lockTimeout.compareTo(sendTimeout) > 0;
    }
}
